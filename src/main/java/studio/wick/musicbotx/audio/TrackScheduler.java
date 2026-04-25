package studio.wick.musicbotx.audio;

import com.sedmelluq.discord.lavaplayer.player.AudioPlayer;
import com.sedmelluq.discord.lavaplayer.player.event.AudioEventAdapter;
import com.sedmelluq.discord.lavaplayer.track.AudioTrack;
import com.sedmelluq.discord.lavaplayer.track.AudioTrackEndReason;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import studio.wick.musicbotx.settings.LoopMode;

public final class TrackScheduler extends AudioEventAdapter {
    private static final Logger log = LoggerFactory.getLogger(TrackScheduler.class);

    private final AudioPlayer player;
    private final LinkedList<QueuedTrack> queue = new LinkedList<>();
    private LoopMode loopMode = LoopMode.OFF;

    public TrackScheduler(AudioPlayer player) {
        this.player = player;
    }

    public synchronized int queue(AudioTrack track, TrackRequest request, boolean front) {
        TrackRequest metadata = request == null ? TrackRequest.system(track.getInfo().uri) : request;
        track.setUserData(metadata);
        if (player.startTrack(track, true)) {
            return -1;
        }

        QueuedTrack queuedTrack = new QueuedTrack(track, metadata);
        if (front) {
            queue.addFirst(queuedTrack);
            return 0;
        }
        queue.addLast(queuedTrack);
        return queue.size() - 1;
    }

    public synchronized boolean skip() {
        if (player.getPlayingTrack() == null) {
            return false;
        }
        if (queue.isEmpty()) {
            player.stopTrack();
            return true;
        }
        playNextLocked();
        return true;
    }

    public synchronized void stop() {
        queue.clear();
        player.stopTrack();
        player.setPaused(false);
    }

    public synchronized boolean remove(int oneBasedPosition) {
        int index = oneBasedPosition - 1;
        if (index < 0 || index >= queue.size()) {
            return false;
        }
        queue.remove(index);
        return true;
    }

    public synchronized int shuffle() {
        Collections.shuffle(queue);
        return queue.size();
    }

    public synchronized void setLoopMode(LoopMode loopMode) {
        this.loopMode = loopMode == null ? LoopMode.OFF : loopMode;
    }

    public synchronized LoopMode loopMode() {
        return loopMode;
    }

    public synchronized QueueSnapshot snapshot(int volume) {
        AudioTrack playing = player.getPlayingTrack();
        QueuedTrack now = null;
        if (playing != null) {
            TrackRequest request = playing.getUserData(TrackRequest.class);
            now = new QueuedTrack(playing, request == null ? TrackRequest.system(playing.getInfo().uri) : request);
        }
        return new QueueSnapshot(now, new ArrayList<>(queue), loopMode, volume, player.isPaused());
    }

    @Override
    public void onTrackEnd(AudioPlayer player, AudioTrack track, AudioTrackEndReason endReason) {
        if (!endReason.mayStartNext) {
            return;
        }

        synchronized (this) {
            TrackRequest request = track.getUserData(TrackRequest.class);
            if (endReason == AudioTrackEndReason.FINISHED && loopMode == LoopMode.TRACK) {
                AudioTrack clone = track.makeClone();
                clone.setUserData(request);
                player.startTrack(clone, false);
                return;
            }
            if (endReason == AudioTrackEndReason.FINISHED && loopMode == LoopMode.QUEUE) {
                AudioTrack clone = track.makeClone();
                clone.setUserData(request);
                queue.addLast(new QueuedTrack(clone, request == null ? TrackRequest.system(clone.getInfo().uri) : request));
            }
            playNextLocked();
        }
    }

    @Override
    public void onTrackException(AudioPlayer player, AudioTrack track, com.sedmelluq.discord.lavaplayer.tools.FriendlyException exception) {
        log.warn("Track failed: {}", track.getInfo().identifier, exception);
    }

    private void playNextLocked() {
        QueuedTrack next = queue.pollFirst();
        if (next == null) {
            player.stopTrack();
            return;
        }
        next.track().setUserData(next.request());
        player.startTrack(next.track(), false);
    }

    public synchronized List<QueuedTrack> drainCopy() {
        return List.copyOf(queue);
    }
}
