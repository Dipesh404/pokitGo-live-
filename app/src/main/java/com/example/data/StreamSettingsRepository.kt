package com.example.data

import android.content.Context
import android.content.SharedPreferences

class StreamSettingsRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): StreamSettings {
        return StreamSettings(
            rtmpUrl = prefs.getString(KEY_RTMP_URL, StreamSettings.DEFAULT_RTMP_URL)
                ?.takeIf { it.isNotBlank() } ?: StreamSettings.DEFAULT_RTMP_URL,
            streamKey = prefs.getString(KEY_STREAM_KEY, "") ?: "",
            overlayUrl = prefs.getString(KEY_OVERLAY_URL, StreamSettings.DEFAULT_OVERLAY_URL)
                ?.takeIf { it.isNotBlank() } ?: StreamSettings.DEFAULT_OVERLAY_URL,
            qualityPreset = VideoQualityPreset.fromId(prefs.getString(KEY_QUALITY_ID, null)),
            adaptiveBitrateEnabled = prefs.getBoolean(KEY_ADAPTIVE_BITRATE, true),
            autoReconnectEnabled = prefs.getBoolean(KEY_AUTO_RECONNECT, true),
            internalAudioEnabled = prefs.getBoolean(KEY_INTERNAL_AUDIO, false),
        )
    }

    fun save(settings: StreamSettings) {
        prefs.edit()
            .putString(KEY_RTMP_URL, settings.rtmpUrl.trim())
            .putString(KEY_STREAM_KEY, settings.streamKey.trim())
            .putString(KEY_OVERLAY_URL, settings.overlayUrl.trim())
            .putString(KEY_QUALITY_ID, settings.qualityPreset.id)
            .putBoolean(KEY_ADAPTIVE_BITRATE, settings.adaptiveBitrateEnabled)
            .putBoolean(KEY_AUTO_RECONNECT, settings.autoReconnectEnabled)
            .putBoolean(KEY_INTERNAL_AUDIO, settings.internalAudioEnabled)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "pokitgo_live_studio_prefs"
        private const val KEY_RTMP_URL = "rtmp_url"
        private const val KEY_STREAM_KEY = "youtube_stream_key"
        private const val KEY_OVERLAY_URL = "overlay_url"
        private const val KEY_QUALITY_ID = "quality_preset_id"
        private const val KEY_ADAPTIVE_BITRATE = "adaptive_bitrate_enabled"
        private const val KEY_AUTO_RECONNECT = "auto_reconnect_enabled"
        private const val KEY_INTERNAL_AUDIO = "internal_audio_enabled"
    }
}
