package com.example.data

enum class VideoQualityPreset(
    val id: String,
    val title: String,
    val badge: String,
    val subtitle: String,
    val width: Int,
    val height: Int,
    val bitrateBps: Int,
    val fps: Int,
    val minAdaptiveBps: Int,
) {
    FULL_HD_1080P(
        id = "1080p",
        title = "1080p Full HD",
        badge = "6000 kbps",
        subtitle = "30fps • Best for Wi-Fi / strong 5G",
        width = 1920,
        height = 1080,
        bitrateBps = 6_000 * 1000,
        fps = 30,
        minAdaptiveBps = 2_400 * 1000,
    ),
    HD_720P(
        id = "720p",
        title = "720p HD",
        badge = "3500 kbps",
        subtitle = "30fps • Recommended for 4G/5G ground streaming",
        width = 1280,
        height = 720,
        bitrateBps = 3_500 * 1000,
        fps = 30,
        minAdaptiveBps = 1_400 * 1000,
    ),
    DATA_SAVER_480P(
        id = "480p",
        title = "480p Data Saver",
        badge = "1800 kbps",
        subtitle = "30fps • Stable on weak mobile networks",
        width = 854,
        height = 480,
        bitrateBps = 1_800 * 1000,
        fps = 30,
        minAdaptiveBps = 800 * 1000,
    );

    companion object {
        fun fromId(id: String?): VideoQualityPreset =
            entries.firstOrNull { it.id == id } ?: HD_720P
    }
}

enum class BroadcastState {
    OFFLINE,
    CONNECTING,
    LIVE,
    RECONNECTING,
}

enum class OverlayLoadStatus {
    IDLE,
    LOADING,
    READY,
    ERROR,
}

data class StreamSettings(
    val rtmpUrl: String = DEFAULT_RTMP_URL,
    val streamKey: String = "",
    val overlayUrl: String = DEFAULT_OVERLAY_URL,
    val qualityPreset: VideoQualityPreset = VideoQualityPreset.HD_720P,
    val adaptiveBitrateEnabled: Boolean = true,
    val autoReconnectEnabled: Boolean = true,
    val internalAudioEnabled: Boolean = false,
) {
    fun buildPublishEndpoint(): String {
        val trimmedBase = rtmpUrl.trim().trimEnd('/')
        val trimmedKey = streamKey.trim().trimStart('/')
        return "$trimmedBase/$trimmedKey"
    }

    companion object {
        const val DEFAULT_RTMP_URL = "rtmp://a.rtmp.youtube.com/live2"
        const val DEFAULT_OVERLAY_URL = "https://yourdomain.epizy.com/overlay.html"
    }
}

data class BroadcastUiState(
    val settings: StreamSettings = StreamSettings(),
    val broadcastState: BroadcastState = BroadcastState.OFFLINE,
    val streamDurationSec: Long = 0L,
    val currentBitrateBps: Long = 0L,
    val targetBitrateBps: Int = VideoQualityPreset.HD_720P.bitrateBps,
    val currentFps: Int = 0,
    val batteryPercent: Int = 100,
    val isCharging: Boolean = false,
    val isMicMuted: Boolean = false,
    val isInternalAudioActive: Boolean = false,
    val isOverlayVisible: Boolean = true,
    val overlayLoadStatus: OverlayLoadStatus = OverlayLoadStatus.IDLE,
    val isFrontCamera: Boolean = false,
    val zoomLevel: Float = 1.0f,
    val maxZoom: Float = 8.0f,
    val exposureValue: Int = 0,
    val minExposure: Int = -6,
    val maxExposure: Int = 6,
    val reconnectCountdownSec: Int = 0,
    val reconnectAttempts: Int = 0,
    val statusBannerMessage: String? = null,
    val isBannerError: Boolean = false,
) {
    val isLiveOrConnecting: Boolean
        get() = broadcastState == BroadcastState.LIVE ||
            broadcastState == BroadcastState.CONNECTING ||
            broadcastState == BroadcastState.RECONNECTING

    val isBatteryLow: Boolean
        get() = batteryPercent <= 20 && !isCharging
}
