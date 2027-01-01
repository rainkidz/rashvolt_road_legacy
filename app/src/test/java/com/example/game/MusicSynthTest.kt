package com.example.game

import com.example.engine.MUSIC_STEPS
import com.example.engine.ThemeMusic
import com.example.engine.music
import com.example.engine.musicStepFreq
import com.example.model.TrackTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MusicSynthTest {
    @Test
    fun all_theme_frequencies_in_audible_range() {
        for (theme in ThemeMusic.entries) {
            for (step in 0 until MUSIC_STEPS) {
                val freq = musicStepFreq(theme, step)
                assertTrue("$theme step $step = $freq", freq in 80.0..1200.0)
            }
        }
    }

    @Test
    fun themes_use_distinct_patterns() {
        val patterns = ThemeMusic.entries.map { theme ->
            (0 until MUSIC_STEPS).map { musicStepFreq(theme, it) }
        }.toSet()
        assertEquals(ThemeMusic.entries.size, patterns.size)
    }

    @Test
    fun pattern_loops_every_32_steps() {
        for (theme in ThemeMusic.entries) {
            for (step in 0 until MUSIC_STEPS) {
                assertEquals(musicStepFreq(theme, step), musicStepFreq(theme, step + MUSIC_STEPS), 0.0001)
                assertEquals(musicStepFreq(theme, step), musicStepFreq(theme, step + MUSIC_STEPS * 2), 0.0001)
            }
        }
    }

    @Test
    fun tempo_increases_by_theme() {
        ThemeMusic.entries.zipWithNext { slow, fast -> assertTrue(slow.bpm < fast.bpm) }
    }

    @Test
    fun every_track_theme_maps_to_music() {
        assertEquals(ThemeMusic.entries.size, TrackTheme.entries.map { it.music }.toSet().size)
    }
}
