package studio.wick.musicbotx.audio;

import com.sedmelluq.discord.lavaplayer.filter.AudioFilter;
import com.sedmelluq.discord.lavaplayer.filter.FloatPcmAudioFilter;
import com.sedmelluq.discord.lavaplayer.filter.PcmFilterFactory;
import com.sedmelluq.discord.lavaplayer.filter.ResamplingPcmAudioFilter;
import com.sedmelluq.discord.lavaplayer.filter.equalizer.EqualizerFactory;
import com.sedmelluq.discord.lavaplayer.player.AudioConfiguration;
import java.util.List;
import studio.wick.musicbotx.settings.FilterPreset;

final class AudioFilterPresets {
    private static final float[] BASS_BOOST_GAINS = {
            0.55f, 0.42f, 0.30f, 0.18f, 0.08f,
            0.02f, 0.0f, 0.0f, 0.0f, 0.0f,
            0.0f, 0.0f, 0.0f, 0.0f, 0.0f
    };
    private static final float[] EQUALIZER_GAINS = {
            0.18f, 0.14f, 0.08f, 0.02f, -0.04f,
            -0.08f, -0.05f, 0.0f, 0.04f, 0.08f,
            0.12f, 0.15f, 0.18f, 0.20f, 0.22f
    };

    private AudioFilterPresets() {
    }

    static PcmFilterFactory create(FilterPreset preset, AudioConfiguration configuration) {
        FilterPreset safePreset = preset == null ? FilterPreset.OFF : preset;
        return switch (safePreset) {
            case OFF -> null;
            case BASS_BOOST -> equalizer(BASS_BOOST_GAINS);
            case EQUALIZER -> equalizer(EQUALIZER_GAINS);
            case KARAOKE -> (track, format, output) -> format.channelCount < 2
                    ? List.of()
                    : List.of(new KaraokeFilter(output));
            case NIGHTCORE -> (track, format, output) -> List.of(new ResamplingPcmAudioFilter(
                    configuration,
                    format.channelCount,
                    output,
                    Math.max(1, Math.round(format.sampleRate * 1.20f)),
                    format.sampleRate));
        };
    }

    private static EqualizerFactory equalizer(float[] gains) {
        EqualizerFactory factory = new EqualizerFactory();
        for (int band = 0; band < gains.length; band++) {
            factory.setGain(band, gains[band]);
        }
        return factory;
    }

    private static final class KaraokeFilter implements FloatPcmAudioFilter {
        private static final float VOCAL_REDUCTION = 0.92f;
        private static final float OUTPUT_GAIN = 0.72f;

        private final FloatPcmAudioFilter downstream;

        private KaraokeFilter(FloatPcmAudioFilter downstream) {
            this.downstream = downstream;
        }

        @Override
        public void process(float[][] input, int offset, int length) throws InterruptedException {
            float[] left = input[0];
            float[] right = input[1];
            int end = offset + length;
            for (int index = offset; index < end; index++) {
                float originalLeft = left[index];
                float originalRight = right[index];
                left[index] = clamp((originalLeft - originalRight * VOCAL_REDUCTION) * OUTPUT_GAIN);
                right[index] = clamp((originalRight - originalLeft * VOCAL_REDUCTION) * OUTPUT_GAIN);
            }
            downstream.process(input, offset, length);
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

        private static float clamp(float sample) {
            return Math.max(-1.0f, Math.min(1.0f, sample));
        }
    }
}
