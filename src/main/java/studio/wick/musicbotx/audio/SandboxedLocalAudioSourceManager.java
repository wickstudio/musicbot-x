package studio.wick.musicbotx.audio;

import com.sedmelluq.discord.lavaplayer.player.AudioPlayerManager;
import com.sedmelluq.discord.lavaplayer.source.local.LocalAudioSourceManager;
import com.sedmelluq.discord.lavaplayer.tools.FriendlyException;
import com.sedmelluq.discord.lavaplayer.track.AudioItem;
import com.sedmelluq.discord.lavaplayer.track.AudioReference;
import java.nio.file.Path;
import java.util.Optional;

final class SandboxedLocalAudioSourceManager extends LocalAudioSourceManager {
    private final PlaybackSourcePolicy policy;

    SandboxedLocalAudioSourceManager(PlaybackSourcePolicy policy) {
        this.policy = policy;
    }

    @Override
    public AudioItem loadItem(AudioPlayerManager manager, AudioReference reference) {
        try {
            Optional<Path> safeFile = policy.resolveLocalFile(reference.identifier);
            if (safeFile.isEmpty()) {
                return null;
            }
            AudioReference safeReference = new AudioReference(
                    safeFile.get().toString(),
                    reference.title,
                    reference.containerDescriptor);
            return super.loadItem(manager, safeReference);
        } catch (PlaybackSourcePolicy.RejectedSourceException ex) {
            throw new FriendlyException(
                    "Local playback is limited to files in the bot media folder.",
                    FriendlyException.Severity.COMMON,
                    ex);
        }
    }
}
