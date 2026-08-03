package studio.wick.musicbotx.audio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.sedmelluq.discord.lavaplayer.filter.AudioFilter;
import com.sedmelluq.discord.lavaplayer.filter.FloatPcmAudioFilter;
import com.sedmelluq.discord.lavaplayer.filter.UniversalPcmAudioFilter;
import com.sedmelluq.discord.lavaplayer.format.StandardAudioDataFormats;
import com.sedmelluq.discord.lavaplayer.player.AudioConfiguration;
import java.nio.ShortBuffer;
import java.util.List;
import org.junit.jupiter.api.Test;
import studio.wick.musicbotx.settings.FilterPreset;

class AudioFilterPresetsTest {
    @Test
    void createsEveryRequestedFilterAndDisablesOff() {
        AudioConfiguration configuration = new AudioConfiguration();
        assertNull(AudioFilterPresets.create(FilterPreset.OFF, configuration));

        for (FilterPreset preset : List.of(
                FilterPreset.BASS_BOOST,
                FilterPreset.EQUALIZER,
                FilterPreset.KARAOKE,
                FilterPreset.NIGHTCORE)) {
            List<AudioFilter> chain = AudioFilterPresets.create(preset, configuration)
                    .buildChain(null, StandardAudioDataFormats.DISCORD_PCM_S16_LE, new NoOpOutput());
            assertFalse(chain.isEmpty(), preset.name());
            chain.forEach(AudioFilter::close);
        }
    }

    @Test
    void karaokeReducesCenteredStereoAudio() throws Exception {
        List<AudioFilter> chain = AudioFilterPresets.create(FilterPreset.KARAOKE, new AudioConfiguration())
                .buildChain(null, StandardAudioDataFormats.DISCORD_PCM_S16_LE, new NoOpOutput());
        FloatPcmAudioFilter filter = (FloatPcmAudioFilter) chain.get(0);
        float[][] samples = {{0.5f}, {0.5f}};

        filter.process(samples, 0, 1);

        assertEquals(0.0288f, samples[0][0], 0.0001f);
        assertEquals(0.0288f, samples[1][0], 0.0001f);
    }

    private static final class NoOpOutput implements UniversalPcmAudioFilter {
        @Override
        public void process(short[] input, int offset, int length) {
        }

        @Override
        public void process(ShortBuffer input) {
        }

        @Override
        public void process(short[][] input, int offset, int length) {
        }

        @Override
        public void process(float[][] input, int offset, int length) {
        }

        @Override
        public void seekPerformed(long requestedTime, long providedTime) {
        }

        @Override
        public void flush() {
        }

        @Override
        public void close() {
        }
    }
}
