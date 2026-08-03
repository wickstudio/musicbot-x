package studio.wick.musicbotx.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class FilterPresetTest {
    @Test
    void acceptsFriendlyBassBoostSpellings() {
        assertEquals(FilterPreset.BASS_BOOST, FilterPreset.parse("bass_boost"));
        assertEquals(FilterPreset.BASS_BOOST, FilterPreset.parse("bass boost"));
        assertEquals(FilterPreset.BASS_BOOST, FilterPreset.parse("bassboost"));
    }

    @Test
    void validatesKnownPresetsAndRejectsUnknownOnes() {
        assertTrue(FilterPreset.isSupported("off"));
        assertTrue(FilterPreset.isSupported("equalizer"));
        assertTrue(FilterPreset.isSupported("karaoke"));
        assertTrue(FilterPreset.isSupported("nightcore"));
        assertFalse(FilterPreset.isSupported("chipmunk"));
    }
}
