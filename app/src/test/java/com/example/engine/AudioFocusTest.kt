package com.example.engine

import android.content.Context
import android.media.AudioManager
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AudioFocusTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val audioManager: AudioManager
        get() = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    @Test
    fun focus_loss_pauses_audio_and_focus_gain_resumes_it() {
        val engine = RetroSoundEngine(context)
        engine.startEngineSound()
        val listener = Shadows.shadowOf(audioManager).lastAudioFocusRequest.listener
        assertNotNull("starting engine sound must request audio focus", listener)

        listener.onAudioFocusChange(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT)
        assertTrue(engine.isAudioFocusPaused)

        listener.onAudioFocusChange(AudioManager.AUDIOFOCUS_GAIN)
        assertFalse(engine.isAudioFocusPaused)

        engine.release()
    }

    @Test
    fun permanent_focus_loss_abandons_focus_and_stays_paused() {
        val engine = RetroSoundEngine(context)
        engine.startEngineSound()
        val listener = Shadows.shadowOf(audioManager).lastAudioFocusRequest.listener

        listener.onAudioFocusChange(AudioManager.AUDIOFOCUS_LOSS)

        assertTrue(engine.isAudioFocusPaused)
        assertNotNull(Shadows.shadowOf(audioManager).lastAbandonedAudioFocusRequest)
        engine.release()
    }

    @Test
    fun denied_focus_request_keeps_audio_paused() {
        Shadows.shadowOf(audioManager)
            .setNextFocusRequestResponse(AudioManager.AUDIOFOCUS_REQUEST_FAILED)
        val engine = RetroSoundEngine(context)
        engine.startEngineSound()

        assertTrue(engine.isAudioFocusPaused)
        engine.release()
    }

    @Test
    fun transient_duck_lowers_volume_without_stopping_audio() {
        val engine = RetroSoundEngine(context)
        engine.startEngineSound()
        val listener = Shadows.shadowOf(audioManager).lastAudioFocusRequest.listener

        listener.onAudioFocusChange(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK)

        assertFalse(engine.isAudioFocusPaused)
        assertEquals(0.3f, engine.audioDuckGain, 0.001f)

        listener.onAudioFocusChange(AudioManager.AUDIOFOCUS_GAIN)

        assertEquals(1f, engine.audioDuckGain, 0.001f)
        engine.release()
    }

    @Test
    fun engine_abandons_audio_focus_when_released() {
        val engine = RetroSoundEngine(context)
        engine.startEngineSound()
        assertNotNull(Shadows.shadowOf(audioManager).lastAudioFocusRequest)

        engine.release()

        assertNotNull(Shadows.shadowOf(audioManager).lastAbandonedAudioFocusRequest)
    }
}
