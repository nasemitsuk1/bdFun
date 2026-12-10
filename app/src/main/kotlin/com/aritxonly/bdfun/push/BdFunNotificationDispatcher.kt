package com.aritxonly.bdfun.push

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.aritxonly.bdfun.MainActivity
import com.aritxonly.bdfun.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL

object BdFunNotificationDispatcher {
    internal const val EXTRA_PUSH_TYPE = "com.aritxonly.bdfun.EXTRA_PUSH_TYPE"
    internal const val EXTRA_PUSH_ID = "com.aritxonly.bdfun.EXTRA_PUSH_ID"

    private const val IMAGE_FETCH_TIMEOUT_MS = 3_000L
    private const val MAX_IMAGE_BYTES = 1_500_000
    private const val COVER_MAX_DIMENSION_PX = 640
    private const val AVATAR_MAX_DIMENSION_PX = 192

    private val imageEnrichScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        for (spec in customPushChannelSpecs()) {
            manager.createNotificationChannel(
                NotificationChannel(spec.id, spec.name, spec.importance).apply {
                    description = spec.description
                    setShowBadge(true)
                },
            )
        }
    }

    fun canPost(context: Context, channelId: String? = null): Boolean {
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return false
        if (channelId == null) return true
        val channel = context.getSystemService(NotificationManager::class.java)?.getNotificationChannel(channelId)
        return channel == null || channel.importance != NotificationManager.IMPORTANCE_NONE
    }

    suspend fun dispatch(context: Context, payload: PushPayload, fetchImages: Boolean = true): Boolean {
        val appContext = context.applicationContext
        ensureChannels(appContext)
        if (!canPost(appContext, payload.type.channelId)) return false

        val coverBitmap = payload.cover?.takeIf { fetchImages }?.let { fetchBoundedBitmap(it, COVER_MAX_DIMENSION_PX) }
        val avatarBitmap = payload.avatar?.takeIf { fetchImages }?.let { fetchBoundedBitmap(it, AVATAR_MAX_DIMENSION_PX) }
        val notificationId = 71000 + (payload.id.hashCode() and 0x7FFF)
        val notification = buildNotification(appContext, notificationId, payload, coverBitmap, avatarBitmap)

        return try {
            NotificationManagerCompat.from(appContext).notify(notificationTag(payload.id), notificationId, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    internal fun enqueueImageEnrichment(context: Context, payload: PushPayload) {
        if (payload.cover.isNullOrBlank() && payload.avatar.isNullOrBlank()) return
        val appContext = context.applicationContext
        imageEnrichScope.launch {
            enrichPostedNotification(appContext, notificationTag(payload.id), payload.cover, payload.avatar)
        }
    }

    private fun notificationTag(id: String): String = "custom_push:$id"

    private fun buildNotification(
        context: Context,
        notificationId: Int,
        payload: PushPayload,
        coverBitmap: Bitmap?,
        avatarBitmap: Bitmap?,
    ): Notification {
        val priority = when (payload.type) {
            PushNotificationType.LIVE, PushNotificationType.MESSAGE -> NotificationCompat.PRIORITY_HIGH
            else -> NotificationCompat.PRIORITY_DEFAULT
        }
        val category = if (payload.type == PushNotificationType.MESSAGE) {
            NotificationCompat.CATEGORY_MESSAGE
        } else {
            NotificationCompat.CATEGORY_SOCIAL
        }
        val builder = NotificationCompat.Builder(context, payload.type.channelId)
            .setSmallIcon(R.drawable.ic_push_notification)
            .setContentTitle(payload.title)
            .setContentText(payload.body)
            .setAutoCancel(true)
            .setPriority(priority)
            .setCategory(category)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setWhen(payload.timestampSeconds * 1000L)
            .setShowWhen(true)
            .setGroup("custom_push:${payload.group ?: payload.type.wireValue}")
            .setContentIntent(buildContentPendingIntent(context, notificationId, payload))

        if (avatarBitmap != null) builder.setLargeIcon(avatarBitmap)
        if (coverBitmap != null) {
            val style = NotificationCompat.BigPictureStyle()
                .bigPicture(coverBitmap)
                .setBigContentTitle(payload.title)
                .setSummaryText(payload.body)
            if (avatarBitmap == null) style.bigLargeIcon(null as Bitmap?)
            builder.setStyle(style)
        } else if (payload.body.isNotEmpty()) {
            builder.setStyle(NotificationCompat.BigTextStyle().bigText(payload.body))
        }
        return builder.build()
    }

    @SuppressLint("MissingPermission")
    private suspend fun enrichPostedNotification(context: Context, tag: String, cover: String?, avatar: String?) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val original = manager.activeNotifications.firstOrNull { it.tag == tag } ?: return
        val coverBitmap = cover?.let { fetchBoundedBitmap(it, COVER_MAX_DIMENSION_PX) }
        val avatarBitmap = avatar?.let { fetchBoundedBitmap(it, AVATAR_MAX_DIMENSION_PX) }
        if (coverBitmap == null && avatarBitmap == null) return

        val active = manager.activeNotifications.firstOrNull {
            it.tag == tag && it.id == original.id && it.postTime == original.postTime
        } ?: return
        if (!canPost(context, active.notification.channelId)) return
        val builder = Notification.Builder.recoverBuilder(context, active.notification).setOnlyAlertOnce(true)
        if (avatarBitmap != null) builder.setLargeIcon(avatarBitmap)
        if (coverBitmap != null) {
            builder.setStyle(
                Notification.BigPictureStyle()
                    .bigPicture(coverBitmap)
                    .setBigContentTitle(active.notification.extras.getCharSequence(Notification.EXTRA_TITLE))
                    .setSummaryText(active.notification.extras.getCharSequence(Notification.EXTRA_TEXT)),
            )
        }
        runCatching { manager.notify(tag, active.id, builder.build()) }
    }

    private fun buildContentPendingIntent(context: Context, requestCode: Int, payload: PushPayload): PendingIntent {
        val targetUri = payload.url?.takeIf { it.isNotBlank() }?.let(Uri::parse) ?: Uri.Builder()
            .scheme("bdfun")
            .authority(payload.type.wireValue)
            .appendPath(payload.id)
            .build()
        val intent = Intent(Intent.ACTION_VIEW, targetUri).apply {
            setClass(context, MainActivity::class.java)
            setPackage(context.packageName)
            putExtra(EXTRA_PUSH_TYPE, payload.type.wireValue)
            putExtra(EXTRA_PUSH_ID, payload.id)
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private suspend fun fetchBoundedBitmap(url: String, maxDimensionPx: Int): Bitmap? {
        return withTimeoutOrNull(IMAGE_FETCH_TIMEOUT_MS) {
            withContext(Dispatchers.IO) {
                var connection: HttpURLConnection? = null
                try {
                    connection = (URL(url).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 2_000
                        readTimeout = 2_500
                        instanceFollowRedirects = true
                        setRequestProperty("User-Agent", "bdFun-Push/1.0")
                    }
                    if (connection.responseCode !in 200..299) return@withContext null
                    val bytes = connection.inputStream.use { input -> readBoundedBytes(input) } ?: return@withContext null
                    decodeSampledBitmap(bytes, maxDimensionPx)
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (_: Exception) {
                    null
                } finally {
                    connection?.disconnect()
                }
            }
        }
    }

    private fun readBoundedBytes(input: java.io.InputStream): ByteArray? {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(8 * 1024)
        var total = 0
        while (true) {
            val read = input.read(buffer)
            if (read <= 0) break
            total += read
            if (total > MAX_IMAGE_BYTES) return null
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }

    private fun decodeSampledBitmap(bytes: ByteArray, maxDimensionPx: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sampleSize = 1
        while (bounds.outWidth / sampleSize > maxDimensionPx || bounds.outHeight / sampleSize > maxDimensionPx) {
            sampleSize *= 2
        }
        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOptions)
    }
}
