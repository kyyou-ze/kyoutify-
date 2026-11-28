package com.example.playback

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

class KyoutifyWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val title = prefs.getString(KEY_TITLE, "Kyoutify") ?: "Kyoutify"
        val artist = prefs.getString(KEY_ARTIST, "Ketuk untuk memutar musik") ?: "Ketuk untuk memutar musik"
        val isPlaying = prefs.getBoolean(KEY_IS_PLAYING, false)
        val artUri = prefs.getString(KEY_ART_URI, null)

        appWidgetIds.forEach { appWidgetId ->
            val views = buildRemoteViews(context, title, artist, isPlaying, artUri)
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_PLAY_PAUSE, ACTION_NEXT, ACTION_PREV -> {
                val serviceIntent = Intent(context, KyoutifyPlaybackService::class.java).apply {
                    action = intent.action
                }
                runCatching {
                    ContextCompat.startForegroundService(context, serviceIntent)
                }.onFailure {
                    runCatching { context.startService(serviceIntent) }
                }
            }
        }
    }

    companion object {
        const val ACTION_PLAY_PAUSE = "com.example.kyoutify.WIDGET_PLAY_PAUSE"
        const val ACTION_NEXT = "com.example.kyoutify.WIDGET_NEXT"
        const val ACTION_PREV = "com.example.kyoutify.WIDGET_PREV"

        private const val PREFS_NAME = "kyoutify_widget_state"
        private const val KEY_TITLE = "title"
        private const val KEY_ARTIST = "artist"
        private const val KEY_IS_PLAYING = "is_playing"
        private const val KEY_ART_URI = "art_uri"

        fun updateWidgetState(
            context: Context,
            title: String,
            artist: String,
            isPlaying: Boolean,
            artworkUri: String?
        ) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
                .putString(KEY_TITLE, title)
                .putString(KEY_ARTIST, artist)
                .putBoolean(KEY_IS_PLAYING, isPlaying)
                .putString(KEY_ART_URI, artworkUri)
                .apply()

            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, KyoutifyWidgetProvider::class.java))
            if (ids.isNotEmpty()) {
                ids.forEach { id ->
                    manager.updateAppWidget(id, buildRemoteViews(context, title, artist, isPlaying, artworkUri))
                }
            }
        }

        private fun buildRemoteViews(
            context: Context,
            title: String,
            artist: String,
            isPlaying: Boolean,
            artworkUri: String?
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.kyoutify_widget)
            views.setTextViewText(R.id.widget_title, title)
            views.setTextViewText(R.id.widget_artist, artist)
            views.setImageViewResource(
                R.id.widget_play_pause,
                if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play
            )

            if (!artworkUri.isNullOrBlank()) {
                runCatching {
                    views.setImageViewUri(R.id.widget_artwork, Uri.parse(artworkUri))
                }.onFailure {
                    views.setImageViewResource(R.id.widget_artwork, R.drawable.img_default_album_art)
                }
            } else {
                views.setImageViewResource(R.id.widget_artwork, R.drawable.img_default_album_art)
            }

            val openAppIntent = PendingIntent.getActivity(
                context,
                10,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                },
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            views.setOnClickPendingIntent(R.id.widget_root, openAppIntent)

            views.setOnClickPendingIntent(
                R.id.widget_play_pause,
                actionPendingIntent(context, ACTION_PLAY_PAUSE, 11)
            )
            views.setOnClickPendingIntent(
                R.id.widget_next,
                actionPendingIntent(context, ACTION_NEXT, 12)
            )
            views.setOnClickPendingIntent(
                R.id.widget_prev,
                actionPendingIntent(context, ACTION_PREV, 13)
            )

            return views
        }

        private fun actionPendingIntent(context: Context, action: String, reqCode: Int): PendingIntent {
            val intent = Intent(context, KyoutifyWidgetProvider::class.java).apply {
                this.action = action
            }
            return PendingIntent.getBroadcast(
                context,
                reqCode,
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
        }
    }
}
