package io.legado.app.service

import android.service.notification.NotificationListenerService

/**
 * 双屏音乐动态使用的通知使用权服务。
 *
 * 申请通知使用权后，双屏阅读页可以通过 MediaSessionManager 读取 QQ 音乐 /
 * 网易云音乐的媒体会话并在下屏显示音乐卡片。
 */
class DualMusicNotificationListenerService : NotificationListenerService()
