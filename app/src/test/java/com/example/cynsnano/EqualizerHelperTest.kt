package com.example.cynsnano

import org.junit.Assert.assertEquals
import org.junit.Test

class EqualizerHelperTest {

    @Test
    fun clampBandLevelRespectsMinAndMaxBounds() {
        assertEquals(-1500, EqualizerHelper.clampBandLevel(-2000, -1500, 1500))
        assertEquals(1500, EqualizerHelper.clampBandLevel(2200, -1500, 1500))
        assertEquals(350, EqualizerHelper.clampBandLevel(350, -1500, 1500))
    }

    @Test
    fun formatFrequencyHandlesHzAndKHz() {
        assertEquals("60 Hz", EqualizerHelper.formatFrequency(60))
        assertEquals("230 Hz", EqualizerHelper.formatFrequency(230))
        assertEquals("1 kHz", EqualizerHelper.formatFrequency(1000))
        assertEquals("3.6 kHz", EqualizerHelper.formatFrequency(3600))
        assertEquals("14 kHz", EqualizerHelper.formatFrequency(14000))
    }

    @Test
    fun formatDecibelsShowsSignAndOneDecimalPlace() {
        assertEquals("+3.0 dB", EqualizerHelper.formatDecibels(300))
        assertEquals("0.0 dB", EqualizerHelper.formatDecibels(0))
        assertEquals("-2.5 dB", EqualizerHelper.formatDecibels(-250))
    }

    @Test
    fun serializeAndDeserializeBandLevelsRoundTripCleanly() {
        val levels = listOf(300, 150, 0, -100, 250)
        val encoded = EqualizerHelper.serializeBandLevels(levels)
        assertEquals("300,150,0,-100,250", encoded)
        assertEquals(levels, EqualizerHelper.deserializeBandLevels(encoded))
    }

    @Test
    fun deserializeBandLevelsIgnoresBlankOrMalformedEntries() {
        assertEquals(emptyList<Int>(), EqualizerHelper.deserializeBandLevels(null))
        assertEquals(emptyList<Int>(), EqualizerHelper.deserializeBandLevels(""))
        assertEquals(listOf(100, -200), EqualizerHelper.deserializeBandLevels("100, bad, -200"))
    }

    @Test
    fun bluetoothDeviceKeyAndLabel_normalizeNamesSafely() {
        assertEquals("bt_sony_wh_1000xm5", EqualizerHelper.bluetoothDeviceKey("Sony WH-1000XM5"))
        assertEquals("bt_audio", EqualizerHelper.bluetoothDeviceKey("   "))
        assertEquals("Bluetooth: AirPods Pro", EqualizerHelper.bluetoothDeviceLabel("AirPods Pro"))
        assertEquals("Bluetooth Audio", EqualizerHelper.bluetoothDeviceLabel(null))
    }

    @Test
    fun resolveEffectiveSettings_prioritizesTrackOverrideOverDeviceProfile() {
        val device = SavedEqualizerSettings(isEnabled = true, selectedPresetIndex = 2)
        val track = SavedEqualizerSettings(isEnabled = true, selectedPresetIndex = 5)
        assertEquals(track, EqualizerHelper.resolveEffectiveSettings(device, track))
        assertEquals(device, EqualizerHelper.resolveEffectiveSettings(device, null))
    }
}
