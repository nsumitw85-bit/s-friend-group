package com.example.core.firebase

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.repository.SFriendRepository
import com.example.domain.ChatSecurityHelper
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

/**
 * Privacy-first Firebase Cloud Messaging service for S Friend Group.
 * Never displays mobile numbers or sensitive content in lock-screen notifications
 * and respects user notification & preview-hiding preferences.
 */
class SFriendMessagingService : FirebaseMessagingService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        serviceScope.launch {
            FcmTokenHelper.saveTokenToFirestore(applicationContext, token)
        }
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        val rawTitle = remoteMessage.data["title"]
            ?: remoteMessage.notification?.title
            ?: "S Friend Group"
        val rawBody = remoteMessage.data["body"]
            ?: remoteMessage.notification?.body
            ?: "You have a new private message."
        val conversationId = remoteMessage.data["conversationId"].orEmpty()
        val hidePreview = remoteMessage.data["hidePreview"] == "true"

        serviceScope.launch {
            val prefs = fetchUserNotificationPrefs()
            if (!prefs.notificationsEnabled) return@launch
            val shouldHidePreview = hidePreview || prefs.hideNotificationPreviews
            val safeTitle = ChatSecurityHelper.redactMobileNumbers(rawTitle).take(80)
            val safeBody = if (shouldHidePreview) {
                "New private message received"
            } else {
                ChatSecurityHelper.redactMobileNumbers(rawBody).take(160)
            }
            LocalChatNotifier.showPrivacySafeChatNotification(
                context = applicationContext,
                title = safeTitle,
                body = safeBody,
                conversationId = conversationId
            )
        }
    }

    private data class NotificationPrefs(
        val notificationsEnabled: Boolean = true,
        val hideNotificationPreviews: Boolean = false
    )

    private suspend fun fetchUserNotificationPrefs(): NotificationPrefs {
        val uid = Firebase.auth.currentUser?.uid ?: return NotificationPrefs()
        return try {
            val db = FirebaseFirestore.getInstance(
                applicationContext.getString(R.string.firestore_database_id)
            )
            val snap = db.collection(SFriendRepository.COLLECTION_PRIVATE_DATA)
                .document(uid)
                .get()
                .await()
            NotificationPrefs(
                notificationsEnabled = snap.getBoolean("notificationsEnabled") ?: true,
                hideNotificationPreviews = snap.getBoolean("hideNotificationPreviews") ?: false
            )
        } catch (e: Exception) {
            Log.w(TAG, "Unable to read notification preferences; using safe defaults", e)
            NotificationPrefs(notificationsEnabled = true, hideNotificationPreviews = true)
        }
    }

    companion object {
        private const val TAG = "SFriendMessagingSvc"
    }
}

object FcmTokenHelper {
    private const val TAG = "FcmTokenHelper"

    suspend fun syncCurrentFcmToken(context: Context) {
        val uid = Firebase.auth.currentUser?.uid ?: return
        try {
            val token = FirebaseMessaging.getInstance().token.await()
            if (token.isNotBlank()) {
                saveTokenToFirestore(context.applicationContext, token, uid)
            }
        } catch (e: Exception) {
            Log.w(TAG, "FCM token sync skipped (expected on emulators without Play Services): ${e.message}")
        }
    }

    suspend fun saveTokenToFirestore(
        context: Context,
        token: String,
        explicitUid: String? = null
    ) {
        val uid = explicitUid ?: Firebase.auth.currentUser?.uid ?: return
        val cleanToken = token.trim().take(300)
        if (cleanToken.isEmpty()) return
        try {
            val db = FirebaseFirestore.getInstance(
                context.applicationContext.getString(R.string.firestore_database_id)
            )
            val ref = db.collection(SFriendRepository.COLLECTION_PRIVATE_DATA).document(uid)
            val exists = ref.get().await().exists()
            if (exists) {
                ref.update(
                    mapOf(
                        "fcmToken" to cleanToken,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Could not persist FCM token: ${e.message}")
        }
    }
}

object LocalChatNotifier {
    const val CHANNEL_ID_CHAT = "sfg_chat_alerts"
    private const val CHANNEL_NAME_CHAT = "Private Messages & Friend Requests"

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID_CHAT,
                CHANNEL_NAME_CHAT,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Privacy-safe private chat and friend request notifications for S Friend Group"
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun showPrivacySafeChatNotification(
        context: Context,
        title: String,
        body: String,
        conversationId: String = ""
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        ensureNotificationChannel(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (conversationId.isNotBlank()) {
                putExtra("open_conversation_id", conversationId)
            }
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            conversationId.hashCode(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val safeTitle = ChatSecurityHelper.redactMobileNumbers(title)
        val safeBody = ChatSecurityHelper.redactMobileNumbers(body)

        val notification = NotificationCompat.Builder(context, CHANNEL_ID_CHAT)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(safeTitle)
            .setContentText(safeBody)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context)
                .notify((conversationId.ifBlank { safeTitle }).hashCode(), notification)
        }
    }
}
