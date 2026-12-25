package com.example.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.PrivateChat

object ChatNotificationHelper {
  const val EXTRA_OPEN_CHAT_ID = "open_chat_id"
  private const val CHANNEL_ID = "mascotapp_private_chats"
  private const val PREFS_NAME = "mascotapp_notif_prefs"

  fun ensureChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = context.getSystemService(NotificationManager::class.java) ?: return
      if (manager.getNotificationChannel(CHANNEL_ID) == null) {
        val channel =
          NotificationChannel(
            CHANNEL_ID,
            "Mensajes privados",
            NotificationManager.IMPORTANCE_HIGH,
          ).apply {
            description = "Avisos cuando recibes un mensaje nuevo en tus chats privados de MascotApp."
            enableVibration(true)
          }
        manager.createNotificationChannel(channel)
      }
    }
  }

  fun hasNotificationPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS,
      ) == PackageManager.PERMISSION_GRANTED
    } else {
      true
    }
  }

  fun processChatsSnapshot(
    context: Context,
    chats: List<PrivateChat>,
    currentUserId: String,
    activeChatId: String?,
    isAppInForeground: Boolean,
  ) {
    ensureChannel(context)
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val seededKey = "seeded_$currentUserId"
    val isSeeded = prefs.getBoolean(seededKey, false)
    val editor = prefs.edit()

    if (!isSeeded) {
      chats.forEach { chat ->
        val ts = chat.updatedAt?.toDate()?.time ?: 0L
        if (ts > 0L) {
          editor.putLong(chatTsKey(currentUserId, chat.id), ts)
        }
      }
      editor.putBoolean(seededKey, true).apply()
      return
    }

    var changed = false
    chats.forEach { chat ->
      val ts = chat.updatedAt?.toDate()?.time ?: return@forEach
      val key = chatTsKey(currentUserId, chat.id)
      val lastSeen = prefs.getLong(key, 0L)
      if (ts > lastSeen) {
        editor.putLong(key, ts)
        changed = true
        val isIncomingMessage =
          chat.lastSenderUid.isNotBlank() &&
            chat.lastSenderUid != currentUserId &&
            chat.lastMessagePreview.isNotBlank()
        val isViewingThisChat = isAppInForeground && activeChatId == chat.id
        if (isIncomingMessage && !isViewingThisChat) {
          showMessageNotification(context, chat, currentUserId)
        }
      }
    }
    if (changed) editor.apply()
  }

  private fun showMessageNotification(
    context: Context,
    chat: PrivateChat,
    currentUserId: String,
  ) {
    if (!hasNotificationPermission(context)) return

    val intent =
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra(EXTRA_OPEN_CHAT_ID, chat.id)
      }
    val pendingIntent =
      PendingIntent.getActivity(
        context,
        chat.id.hashCode(),
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val senderAlias = chat.otherPartyAlias(currentUserId)
    val title = if (chat.postTitle.isNotBlank()) "$senderAlias · ${chat.postTitle}" else senderAlias
    val preview = chat.lastMessagePreview.ifBlank { "Tienes un nuevo mensaje privado" }

    val notification =
      NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_notification_paw)
        .setContentTitle(title)
        .setContentText(preview)
        .setStyle(NotificationCompat.BigTextStyle().bigText(preview))
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setCategory(NotificationCompat.CATEGORY_MESSAGE)
        .setAutoCancel(true)
        .setContentIntent(pendingIntent)
        .build()

    try {
      NotificationManagerCompat.from(context).notify(chat.id.hashCode(), notification)
    } catch (_: SecurityException) {
      // Permission revoked concurrently
    }
  }

  private fun chatTsKey(userId: String, chatId: String): String = "ts_${userId}_${chatId}"
}
