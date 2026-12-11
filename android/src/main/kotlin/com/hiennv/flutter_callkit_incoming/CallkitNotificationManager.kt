//  Modification by Signify in this file are under the following license:
//
//  Copyright 2024, Signify Holding
//  Permission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation files (the "Software"), to deal in the Software without restriction, including without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is furnished to do so, subject to the following conditions:
//  The above copyright notice and this permission notice shall be included in all copies or substantial portions of the Software.
//  THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.

package com.hiennv.flutter_callkit_incoming

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.DialogInterface
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Color
import android.media.AudioManager
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.TextUtils
import android.text.format.DateFormat
import android.view.View
import android.widget.RemoteViews
import androidx.appcompat.app.AlertDialog
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.Person
import java.util.Date


class CallkitNotificationManager(
    private val context: Context,
    private val callkitSoundPlayerManager: CallkitSoundPlayerManager?
) {

    companion object {
        const val PERMISSION_NOTIFICATION_REQUEST_CODE = 6969

        const val EXTRA_TIME_START_CALL = "EXTRA_TIME_START_CALL"

        const val NOTIFICATION_CHANNEL_ID_INCOMING = "callkit_incoming_channel_id_v2"
        private const val LEGACY_NOTIFICATION_CHANNEL_ID_INCOMING = "callkit_incoming_channel_id"
        const val NOTIFICATION_CHANNEL_ID_ONGOING = "callkit_ongoing_channel_id"
        const val NOTIFICATION_CHANNEL_ID_MISSED = "callkit_missed_channel_id"

        private const val ACTION_VOLUME_CHANGED = "android.media.VOLUME_CHANGED_ACTION"
        private const val EXTRA_VOLUME_STREAM_TYPE = "android.media.EXTRA_VOLUME_STREAM_TYPE"
    }

    private var dataNotificationPermission: Map<String, Any> = HashMap()

    // Start Signify modification
    private var volumeKeyReceiver: VolumeKeyBroadcastReceiver? = null
    // End Signify modification

    private var notificationBuilder: NotificationCompat.Builder? = null
    private var notificationViews: RemoteViews? = null
    private var notificationSmallViews: RemoteViews? = null

    private var notificationMissingBuilder: NotificationCompat.Builder? = null
    private var notificationMissingViews: RemoteViews? = null
    private var notificationMissingSmallViews: RemoteViews? = null

    private var notificationOngoingBuilder: NotificationCompat.Builder? = null
    private var notificationOngoingViews: RemoteViews? = null
    private var notificationOngoingSmallViews: RemoteViews? = null


    private var targetInComingAvatarDefault: SafeTarget? = null
    private var targetInComingAvatarCustom: SafeTarget? = null

    private var targetMissingAvatarDefault: SafeTarget? = null
    private var targetMissingAvatarCustom: SafeTarget? = null

    private var targetOnGoingAvatarDefault: SafeTarget? = null
    private var targetOnGoingAvatarCustom: SafeTarget? = null


    @SuppressLint("MissingPermission")
    private fun createInComingAvatarTargetDefault(notificationId: Int): SafeTarget {
        return object : SafeTarget(notificationId, onLoaded = { bitmap ->
            notificationBuilder?.setLargeIcon(bitmap)
            notificationBuilder?.let { getNotificationManager().notify(notificationId, it.build()) }
        }) {}
    }

    @SuppressLint("MissingPermission")
    private fun createInComingAvatarTargetCustom(
        notificationId: Int,
        isCallStyle: Boolean = false
    ): SafeTarget {
        return object : SafeTarget(notificationId, onLoaded = { bitmap ->
            notificationViews?.setImageViewBitmap(R.id.ivAvatar, bitmap)
            notificationViews?.setViewVisibility(R.id.ivAvatar, View.VISIBLE)
            notificationSmallViews?.setImageViewBitmap(R.id.ivAvatar, bitmap)
            notificationSmallViews?.setViewVisibility(R.id.ivAvatar, View.VISIBLE)
            if (isCallStyle) notificationBuilder?.setLargeIcon(bitmap)
            notificationBuilder?.let { getNotificationManager().notify(notificationId, it.build()) }
        }) {}
    }

    @SuppressLint("MissingPermission")
    private fun createMissingAvatarTargetDefault(notificationId: Int): SafeTarget {
        return object : SafeTarget(notificationId, onLoaded = { bitmap ->
            notificationMissingBuilder?.setLargeIcon(bitmap)
            notificationMissingBuilder?.priority =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    NotificationManager.IMPORTANCE_LOW
                } else {
                    Notification.PRIORITY_LOW
                }
            notificationMissingBuilder?.let {
                getNotificationManager().notify(
                    notificationId, it.build()
                )
            }
        }) {}
    }

    @SuppressLint("MissingPermission")
    private fun createMissingAvatarTargetCustom(notificationId: Int): SafeTarget {
        return object : SafeTarget(notificationId, onLoaded = { bitmap ->
            notificationMissingViews?.setImageViewBitmap(R.id.ivAvatar, bitmap)
            notificationMissingViews?.setViewVisibility(R.id.ivAvatar, View.VISIBLE)
            notificationMissingSmallViews?.setImageViewBitmap(R.id.ivAvatar, bitmap)
            notificationMissingSmallViews?.setViewVisibility(R.id.ivAvatar, View.VISIBLE)
            notificationMissingBuilder?.priority =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    NotificationManager.IMPORTANCE_LOW
                } else {
                    Notification.PRIORITY_LOW
                }
            notificationMissingBuilder?.let {
                getNotificationManager().notify(
                    notificationId, it.build()
                )
            }
        }) {}
    }

    @SuppressLint("MissingPermission")
    private fun createOnGoingAvatarTargetDefault(notificationId: Int): SafeTarget {
        return object : SafeTarget(notificationId, onLoaded = { bitmap ->
            notificationOngoingBuilder?.setLargeIcon(bitmap)
            notificationOngoingBuilder?.let {
                getNotificationManager().notify(
                    notificationId, it.build()
                )
            }
        }) {}
    }

    @SuppressLint("MissingPermission")
    private fun createOnGoingAvatarTargetCustom(
        notificationId: Int,
        isCallStyle: Boolean = false
    ): SafeTarget {
        return object : SafeTarget(notificationId, onLoaded = { bitmap ->
            notificationOngoingViews?.setImageViewBitmap(R.id.ivAvatar, bitmap)
            notificationOngoingViews?.setViewVisibility(R.id.ivAvatar, View.VISIBLE)
            notificationOngoingSmallViews?.setImageViewBitmap(R.id.ivAvatar, bitmap)
            notificationOngoingSmallViews?.setViewVisibility(R.id.ivAvatar, View.VISIBLE)
            if (isCallStyle) notificationOngoingBuilder?.setLargeIcon(bitmap)
            notificationOngoingBuilder?.let {
                getNotificationManager().notify(
                    notificationId, it.build()
                )
            }
        }) {}
    }

    @SuppressLint("MissingPermission")
    fun getIncomingNotification(data: Bundle): CallkitNotification? {
        data.putLong(EXTRA_TIME_START_CALL, System.currentTimeMillis())

        val notificationId =
            data.getString(CallkitConstants.EXTRA_CALLKIT_ID, "callkit_incoming").hashCode()
        createNotificationChanel(data)

        notificationBuilder = NotificationCompat.Builder(context, NOTIFICATION_CHANNEL_ID_INCOMING)
        notificationBuilder?.setChannelId(NOTIFICATION_CHANNEL_ID_INCOMING)
        notificationBuilder?.setDefaults(NotificationCompat.DEFAULT_VIBRATE)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            notificationBuilder?.setCategory(NotificationCompat.CATEGORY_CALL)
            notificationBuilder?.priority = NotificationCompat.PRIORITY_MAX
        }
        notificationBuilder?.setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        notificationBuilder?.setOngoing(true)
        notificationBuilder?.setAutoCancel(false)
        notificationBuilder?.setWhen(System.currentTimeMillis())
        notificationBuilder?.setTimeoutAfter(
            data.getLong(
                CallkitConstants.EXTRA_CALLKIT_DURATION, 0L
            )
        )
        notificationBuilder?.setOnlyAlertOnce(true)
        notificationBuilder?.setSound(null)
        // HEARTSPAGES: full screen intent, pointed at the plugin's activity.
        //
        // Pointed at the app instead, Android cold starts Flutter over the
        // lock screen: twelve seconds of splash on a sleeping phone before
        // anything answerable appeared. This activity is native and draws at
        // once, which is why every other calling app uses one. What made it
        // look wrong was the avatar silently failing, fixed now, and its
        // layout, which the app overrides.
        notificationBuilder?.setFullScreenIntent(
            getActivityPendingIntent(notificationId, data), true
        )

        // HEARTSPAGES: the same screen the full screen intent opens, for the
        // same reason given above, and this was arrived at the long way round.
        //
        // Pointing it at the app instead was tried, so that the tap landed on
        // the app's own answering page. It does, and it works, but Flutter has
        // to be ready: a tap a second or two after the notification appears
        // beats the engine and buys several seconds of black screen in
        // exchange for a nicer screen afterwards. This one draws in 0.3s from
        // nothing at all, every time.
        //
        // Answering from it is no longer the slow half it used to be, because
        // `CallEngineWarmer` has been starting Flutter since the phone began
        // ringing. The user gets the instant screen and the fast answer.
        notificationBuilder?.setContentIntent(getActivityPendingIntent(notificationId, data))
        notificationBuilder?.setDeleteIntent(getTimeOutPendingIntent(notificationId, data))
        val typeCall = data.getInt(CallkitConstants.EXTRA_CALLKIT_TYPE, -1)
        // HEARTSPAGES: a voice call used to fall through to the launcher icon.
        // A status bar icon is drawn from alpha alone and a launcher icon's
        // alpha is a full rounded square, so a voice call showed a white blob
        // while a video call showed a proper glyph. 3.1.5 used ic_accept here
        // and 3.1.6 dropped the branch. Restored.
        val smallIcon = if (typeCall > 0) R.drawable.ic_video else R.drawable.ic_accept
        notificationBuilder?.setSmallIcon(smallIcon)
        val actionColor = data.getString(CallkitConstants.EXTRA_CALLKIT_ACTION_COLOR, "#4CAF50")
        try {
            notificationBuilder?.color = Color.parseColor(actionColor)
        } catch (_: Exception) {
        }
        notificationBuilder?.setChannelId(NOTIFICATION_CHANNEL_ID_INCOMING)
        notificationBuilder?.priority = NotificationCompat.PRIORITY_MAX
        val isCustomNotification =
            data.getBoolean(CallkitConstants.EXTRA_CALLKIT_IS_CUSTOM_NOTIFICATION, false)
        val isCustomSmallExNotification =
            data.getBoolean(CallkitConstants.EXTRA_CALLKIT_IS_CUSTOM_SMALL_EX_NOTIFICATION, false)
        if (isCustomNotification) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {

                val caller = data.getString(CallkitConstants.EXTRA_CALLKIT_NAME_CALLER, "")
                val person = Person.Builder().setName(caller).setImportant(
                    data.getBoolean(CallkitConstants.EXTRA_CALLKIT_IS_IMPORTANT, true)
                ).setBot(data.getBoolean(CallkitConstants.EXTRA_CALLKIT_IS_BOT, false)).build()
                notificationBuilder?.setStyle(
                    NotificationCompat.CallStyle.forIncomingCall(
                        person,
                        getDeclinePendingIntent(notificationId, data),
                        getAcceptPendingIntent(notificationId, data),
                    ).setIsVideo(typeCall > 0)
                )
                val isShowCallID =
                    data.getBoolean(CallkitConstants.EXTRA_CALLKIT_IS_SHOW_CALL_ID, false)
                if (isShowCallID) {
                    notificationBuilder?.setContentText(
                        data.getString(
                            CallkitConstants.EXTRA_CALLKIT_HANDLE, ""
                        )
                    )
                }
                var avatarUrl = data.getString(CallkitConstants.EXTRA_CALLKIT_AVATAR, "")
                if (!avatarUrl.isNullOrEmpty()) {
                    avatarUrl = resolveAvatar(avatarUrl)
                    val headers =
                        data.getSerializable(CallkitConstants.EXTRA_CALLKIT_HEADERS) as HashMap<String, Any?>
                    if (targetInComingAvatarCustom == null) targetInComingAvatarCustom =
                        createInComingAvatarTargetCustom(notificationId, true)

                    ImageLoaderProvider.loadImage(
                        context,
                        avatarUrl,
                        headers,
                        targetInComingAvatarCustom
                    )

                }
            } else {
                notificationViews =
                    RemoteViews(context.packageName, R.layout.layout_custom_notification)
                initInComingNotificationViews(notificationId, notificationViews!!, data)

                if ((Build.MANUFACTURER.equals(
                        "Samsung", ignoreCase = true
                    ) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) || isCustomSmallExNotification
                ) {
                    notificationSmallViews = RemoteViews(
                        context.packageName, R.layout.layout_custom_small_ex_notification
                    )
                    initInComingNotificationViews(notificationId, notificationSmallViews!!, data)
                } else {
                    notificationSmallViews =
                        RemoteViews(context.packageName, R.layout.layout_custom_small_notification)
                    initInComingNotificationViews(notificationId, notificationSmallViews!!, data)
                }

                notificationBuilder?.setStyle(NotificationCompat.DecoratedCustomViewStyle())
                notificationBuilder?.setCustomContentView(notificationSmallViews)
                notificationBuilder?.setCustomBigContentView(notificationViews)
                notificationBuilder?.setCustomHeadsUpContentView(notificationSmallViews)
            }
        } else {
            notificationBuilder?.setContentText(
                data.getString(
                    CallkitConstants.EXTRA_CALLKIT_HANDLE, ""
                )
            )
            var avatarUrl = data.getString(CallkitConstants.EXTRA_CALLKIT_AVATAR, "")
            if (!avatarUrl.isNullOrEmpty()) {
                avatarUrl = resolveAvatar(avatarUrl)
                val headers =
                    data.getSerializable(CallkitConstants.EXTRA_CALLKIT_HEADERS) as HashMap<String, Any?>
                if (targetInComingAvatarDefault == null) targetInComingAvatarDefault =
                    createInComingAvatarTargetDefault(notificationId)
                ImageLoaderProvider.loadImage(
                    context,
                    avatarUrl,
                    headers,
                    targetInComingAvatarDefault
                )
            }
            val caller = data.getString(CallkitConstants.EXTRA_CALLKIT_NAME_CALLER, "")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                val person = Person.Builder().setName(caller).setImportant(
                    data.getBoolean(CallkitConstants.EXTRA_CALLKIT_IS_IMPORTANT, true)
                ).setBot(data.getBoolean(CallkitConstants.EXTRA_CALLKIT_IS_BOT, false)).build()
                notificationBuilder?.setStyle(
                    NotificationCompat.CallStyle.forIncomingCall(
                        person,
                        getDeclinePendingIntent(notificationId, data),
                        getAcceptPendingIntent(notificationId, data),
                    ).setIsVideo(typeCall > 0)
                )
            } else {
                notificationBuilder?.setContentTitle(caller)
                val textDecline = data.getString(CallkitConstants.EXTRA_CALLKIT_TEXT_DECLINE, "")
                val declineAction: NotificationCompat.Action = NotificationCompat.Action.Builder(
                    R.drawable.ic_decline,
                    if (TextUtils.isEmpty(textDecline)) context.getString(R.string.text_decline) else textDecline,
                    getDeclinePendingIntent(notificationId, data)
                ).build()
                notificationBuilder?.addAction(declineAction)
                val textAccept = data.getString(CallkitConstants.EXTRA_CALLKIT_TEXT_ACCEPT, "")
                val acceptAction: NotificationCompat.Action = NotificationCompat.Action.Builder(
                    R.drawable.ic_accept,
                    if (TextUtils.isEmpty(textAccept)) context.getString(R.string.text_accept) else textAccept,
                    getAcceptPendingIntent(notificationId, data)
                ).build()
                notificationBuilder?.addAction(acceptAction)
            }
        }
        notificationBuilder?.setOngoing(true)
        val notification = notificationBuilder?.build()

        return notification?.let { CallkitNotification(notificationId, it) }
    }

    private fun initInComingNotificationViews(
        notificationId: Int, remoteViews: RemoteViews, data: Bundle
    ) {
        remoteViews.setTextViewText(
            R.id.tvNameCaller, data.getString(CallkitConstants.EXTRA_CALLKIT_NAME_CALLER, "")
        )
        val isShowCallID = data.getBoolean(CallkitConstants.EXTRA_CALLKIT_IS_SHOW_CALL_ID, false)
        if (isShowCallID) {
            remoteViews.setTextViewText(
                R.id.tvNumber, data.getString(CallkitConstants.EXTRA_CALLKIT_HANDLE, "")
            )
        }
        remoteViews.setOnClickPendingIntent(
            R.id.llDecline, getDeclinePendingIntent(notificationId, data)
        )
        val textDecline = data.getString(CallkitConstants.EXTRA_CALLKIT_TEXT_DECLINE, "")
        remoteViews.setTextViewText(
            R.id.tvDecline,
            if (TextUtils.isEmpty(textDecline)) context.getString(R.string.text_decline) else textDecline
        )
        remoteViews.setOnClickPendingIntent(
            R.id.llAccept, getAcceptPendingIntent(notificationId, data)
        )
        val textAccept = data.getString(CallkitConstants.EXTRA_CALLKIT_TEXT_ACCEPT, "")
        remoteViews.setTextViewText(
            R.id.tvAccept,
            if (TextUtils.isEmpty(textAccept)) context.getString(R.string.text_accept) else textAccept
        )
        var avatarUrl = data.getString(CallkitConstants.EXTRA_CALLKIT_AVATAR, "")
        if (!avatarUrl.isNullOrEmpty()) {
            avatarUrl = resolveAvatar(avatarUrl)
            val headers =
                data.getSerializable(CallkitConstants.EXTRA_CALLKIT_HEADERS) as HashMap<String, Any?>

            if (targetInComingAvatarCustom == null) targetInComingAvatarCustom =
                createInComingAvatarTargetCustom(notificationId, false)
            ImageLoaderProvider.loadImage(context, avatarUrl, headers, targetInComingAvatarCustom)
        }
    }

    /** HEARTSPAGES: see `resolveHeartsPagesAvatar`, shared with the activity. */
    private fun resolveAvatar(avatarUrl: String): String = resolveHeartsPagesAvatar(avatarUrl)

    private fun getSystemFormattedTime(context: Context): String {
        val currentTimeMillis = System.currentTimeMillis()
        val date = Date(currentTimeMillis)

        val timeFormatter = DateFormat.getTimeFormat(context)
        return timeFormatter.format(date)
    }

    @SuppressLint("MissingPermission")
    fun showMissCallNotification(data: Bundle) {

        val isMissedCallShow =
            data.getBoolean(CallkitConstants.EXTRA_CALLKIT_MISSED_CALL_SHOW, true)
        if (!isMissedCallShow) return


        val missingId = data.getString(
            CallkitConstants.EXTRA_CALLKIT_MISSED_CALL_ID,
            data.getString(CallkitConstants.EXTRA_CALLKIT_ID, "callkit_incoming")
        )
        val missedNotificationId = ("missing_$missingId").hashCode()

        createNotificationChanel(data);
        val missedCallSound: Uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val typeCall = data.getInt(CallkitConstants.EXTRA_CALLKIT_TYPE, -1)
        // A missed call always uses a missed-call glyph; the old `smallIcon >= 0`
        // guard was dead (resource ids are never negative) and only obscured that.
        val smallIcon =
            if (typeCall > 0) R.drawable.ic_video_missed else R.drawable.ic_call_missed
        notificationMissingBuilder =
            NotificationCompat.Builder(context, NOTIFICATION_CHANNEL_ID_MISSED)
        notificationMissingBuilder?.setChannelId(NOTIFICATION_CHANNEL_ID_MISSED)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                notificationMissingBuilder?.setCategory(Notification.CATEGORY_MISSED_CALL)
            }
        }
        notificationMissingBuilder?.setWhen(System.currentTimeMillis())
        // HEARTSPAGES: the line under the name is otherwise the handle, which
        // belongs to the ringing screen and says "Incoming voice call". On a
        // call that was missed that is both wrong and a contradiction of the
        // "Missed call" above it. The app's own words for the kind of call are
        // in the calling subtitle, so they are used here too.
        val missedText = data.getString(CallkitConstants.EXTRA_CALLKIT_CALLING_SUBTITLE, "")
            .ifEmpty { data.getString(CallkitConstants.EXTRA_CALLKIT_HANDLE, "") }
        val textMissedCall = data.getString(CallkitConstants.EXTRA_CALLKIT_MISSED_CALL_SUBTITLE, "")
        notificationMissingBuilder?.setSubText(
            if (TextUtils.isEmpty(textMissedCall)) context.getString(
                R.string.text_missed_call
            ) else textMissedCall
        )
        notificationMissingBuilder?.setSmallIcon(smallIcon)
        notificationMissingBuilder?.setOnlyAlertOnce(true)

        val isCustomNotification =
            data.getBoolean(CallkitConstants.EXTRA_CALLKIT_IS_CUSTOM_NOTIFICATION, false)
        val count = data.getInt(CallkitConstants.EXTRA_CALLKIT_MISSED_CALL_COUNT, 1)
        if (count > 1) {
            notificationMissingBuilder?.setNumber(count)
        }
        if (isCustomNotification) {
            notificationMissingViews =
                RemoteViews(context.packageName, R.layout.layout_custom_miss_notification)
            notificationMissingSmallViews =
                RemoteViews(context.packageName, R.layout.layout_custom_miss_small_notification)
            notificationMissingViews?.setTextViewText(
                R.id.tvNameCaller, data.getString(CallkitConstants.EXTRA_CALLKIT_NAME_CALLER, "")
            )
            notificationMissingSmallViews?.setTextViewText(
                R.id.tvNameCaller, data.getString(CallkitConstants.EXTRA_CALLKIT_NAME_CALLER, "")
            )
            notificationMissingSmallViews?.setTextViewText(
                R.id.tvTime, getSystemFormattedTime(context)
            )
            val isShowCallID =
                data.getBoolean(CallkitConstants.EXTRA_CALLKIT_IS_SHOW_CALL_ID, false)
            if (isShowCallID) {
                // HEARTSPAGES: see missedText above.
                notificationMissingViews?.setTextViewText(R.id.tvNumber, missedText)
                notificationMissingSmallViews?.setTextViewText(R.id.tvNumber, missedText)
            }
            notificationMissingViews?.setOnClickPendingIntent(
                R.id.llCallback, getCallbackPendingIntent(missedNotificationId, data)
            )
            val isShowCallback = data.getBoolean(
                CallkitConstants.EXTRA_CALLKIT_MISSED_CALL_CALLBACK_SHOW, true
            )
            notificationMissingViews?.setViewVisibility(
                R.id.llCallback, if (isShowCallback) View.VISIBLE else View.GONE
            )
            val textCallback =
                data.getString(CallkitConstants.EXTRA_CALLKIT_MISSED_CALL_CALLBACK_TEXT, "")
            notificationMissingViews?.setTextViewText(
                R.id.tvCallback,
                if (TextUtils.isEmpty(textCallback)) context.getString(R.string.text_call_back) else textCallback
            )

            var avatarUrl = data.getString(CallkitConstants.EXTRA_CALLKIT_AVATAR, "")
            if (!avatarUrl.isNullOrEmpty()) {
                avatarUrl = resolveAvatar(avatarUrl)
                val headers =
                    data.getSerializable(CallkitConstants.EXTRA_CALLKIT_HEADERS) as HashMap<String, Any?>

                // One target per missed call, not one for the app.
                //
                // Cached, it kept the notification id of the *first* missed
                // call for the life of the manager, while the views it writes
                // into (notificationMissingViews and the builder beside it)
                // belong to whichever call built last. So a second missed call
                // would load its avatar and re-post under the first call's id
                // with the second call's content, and one of the two
                // notifications was left with no custom view at all: the app
                // icon and the words "missed call", no name and no face.
                //
                // Needs two missed calls to show, and depends on how long the
                // image takes, which is what made it look intermittent.
                targetMissingAvatarCustom =
                    createMissingAvatarTargetCustom(missedNotificationId)
                ImageLoaderProvider.loadImage(
                    context,
                    avatarUrl,
                    headers,
                    targetMissingAvatarCustom
                )
            } else {
                // HEARTSPAGES: no face to show, so the placeholder behind it is
                // what the user sees, and it was drawn in one fixed colour. It
                // is tinted here rather than beside the pill, because this is
                // the one branch that knows no bitmap is coming: tinting it
                // where a picture might still arrive would colour the
                // partner's face instead.
                tintAvatarPlaceholder(actionColorOf(data))
            }
            notificationMissingBuilder?.setStyle(NotificationCompat.DecoratedCustomViewStyle())
            notificationMissingBuilder?.setCustomContentView(notificationMissingSmallViews)
            notificationMissingBuilder?.setCustomBigContentView(notificationMissingViews)
        } else {
            notificationMissingBuilder?.setContentTitle(
                data.getString(
                    CallkitConstants.EXTRA_CALLKIT_NAME_CALLER, ""
                )
            )
            // HEARTSPAGES: see missedText above.
            notificationMissingBuilder?.setContentText(missedText)
            var avatarUrl = data.getString(CallkitConstants.EXTRA_CALLKIT_AVATAR, "")
            if (!avatarUrl.isNullOrEmpty()) {
                avatarUrl = resolveAvatar(avatarUrl)
                val headers =
                    data.getSerializable(CallkitConstants.EXTRA_CALLKIT_HEADERS) as HashMap<String, Any?>

                if (targetMissingAvatarDefault == null) targetMissingAvatarDefault =
                    createMissingAvatarTargetDefault(missedNotificationId)
                ImageLoaderProvider.loadImage(
                    context,
                    avatarUrl,
                    headers,
                    targetMissingAvatarDefault
                )
            }
            val isShowCallback = data.getBoolean(
                CallkitConstants.EXTRA_CALLKIT_MISSED_CALL_CALLBACK_SHOW, true
            )
            if (isShowCallback) {
                val textCallback =
                    data.getString(CallkitConstants.EXTRA_CALLKIT_MISSED_CALL_CALLBACK_TEXT, "")
                val callbackAction: NotificationCompat.Action = NotificationCompat.Action.Builder(
                    R.drawable.ic_accept,
                    if (TextUtils.isEmpty(textCallback)) context.getString(R.string.text_call_back) else textCallback,
                    getCallbackPendingIntent(missedNotificationId, data)
                ).build()
                notificationMissingBuilder?.addAction(callbackAction)
            }
        }
        notificationMissingBuilder?.priority = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            NotificationManager.IMPORTANCE_HIGH
        } else {
            Notification.PRIORITY_HIGH
        }
        notificationMissingBuilder?.setSound(missedCallSound)
        notificationMissingBuilder?.setContentIntent(
            getAppPendingIntent(
                missedNotificationId, data
            )
        )
        val actionColor = data.getString(CallkitConstants.EXTRA_CALLKIT_ACTION_COLOR, "#4CAF50")
        try {
            notificationMissingBuilder?.color = Color.parseColor(actionColor)
        } catch (_: Exception) {
        }
        // HEARTSPAGES: the Call back pill takes the action colour too, not just
        // the notification's accent. Its background, its label and its arrow
        // were each a fixed colour in the layout, so an app with more than one
        // theme had one themed notification with a pill from a different one.
        tintCallback(context, actionColor)
        val notification = notificationMissingBuilder?.build()
        if (notification != null) {
            getNotificationManager().notify(missedNotificationId, notification)
        }
    }


    @SuppressLint("MissingPermission")
    fun getOnGoingCallNotification(
        data: Bundle, isConnected: Boolean? = false
    ): CallkitNotification? {

        val isCallingNotificationShow =
            data.getBoolean(CallkitConstants.EXTRA_CALLKIT_CALLING_SHOW, true)
        if (!isCallingNotificationShow) return null

        val onGoingNotificationId = data.getString(
            CallkitConstants.EXTRA_CALLKIT_CALLING_ID,
            data.getString(CallkitConstants.EXTRA_CALLKIT_ID, "callkit_incoming")
        ).hashCode()

        notificationOngoingBuilder = NotificationCompat.Builder(
            context, NOTIFICATION_CHANNEL_ID_ONGOING
        )
        notificationOngoingBuilder?.setChannelId(NOTIFICATION_CHANNEL_ID_ONGOING)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                notificationOngoingBuilder?.setCategory(Notification.CATEGORY_CALL)
            }
        }
        val textCalling = data.getString(CallkitConstants.EXTRA_CALLKIT_CALLING_SUBTITLE, "")
        // HEARTSPAGES: the app writes this notification's own words here, and
        // they are shown as the line under the name below rather than as a
        // subtext above it as well, which would be the same words twice.
        //
        // The line under the name is otherwise the handle, and the handle
        // belongs to the ringing screen: it says "Incoming voice call", which
        // is wrong twice over here. This notification outlives the ring, so on
        // the phone that was called it kept saying it through a call that had
        // been running for minutes, and on the caller's phone the call was
        // never incoming at all.
        val hasOwnWording = !TextUtils.isEmpty(textCalling)
        if (!hasOwnWording) {
            notificationOngoingBuilder?.setSubText(context.getString(R.string.text_calling))
        }
        notificationOngoingBuilder?.setOngoing(true)
        notificationOngoingBuilder?.setAutoCancel(false)
        notificationOngoingBuilder?.setSound(null)

        val typeCall = data.getInt(CallkitConstants.EXTRA_CALLKIT_TYPE, -1)
        // HEARTSPAGES: as above, for the notification shown during a call.
        val smallIcon = if (typeCall > 0) R.drawable.ic_video else R.drawable.ic_accept
        notificationOngoingBuilder?.setSmallIcon(smallIcon)

        val isCustomNotification =
            data.getBoolean(CallkitConstants.EXTRA_CALLKIT_IS_CUSTOM_NOTIFICATION, false)
        if (isCustomNotification) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {

                val caller = data.getString(CallkitConstants.EXTRA_CALLKIT_NAME_CALLER, "")
                val person = Person.Builder().setName(caller).setImportant(
                    data.getBoolean(CallkitConstants.EXTRA_CALLKIT_IS_IMPORTANT, true)
                ).setBot(data.getBoolean(CallkitConstants.EXTRA_CALLKIT_IS_BOT, false)).build()
                val callStyle = NotificationCompat.CallStyle.forOngoingCall(
                    person, getHangupPendingIntent(onGoingNotificationId, data)
                )
                // HEARTSPAGES: see hasOwnWording above.
                if (!hasOwnWording) {
                    callStyle.setVerificationText(context.getString(R.string.text_calling))
                }
                notificationOngoingBuilder?.setStyle(callStyle)


                val isShowCallID =
                    data.getBoolean(CallkitConstants.EXTRA_CALLKIT_IS_SHOW_CALL_ID, false)
                if (isShowCallID) {
                    // HEARTSPAGES: the app's own words for a call that is
                    // running, falling back to the handle it rang with.
                    notificationOngoingBuilder?.setContentText(
                        if (hasOwnWording) textCalling else data.getString(
                            CallkitConstants.EXTRA_CALLKIT_HANDLE, ""
                        )
                    )
                }
                var avatarUrl = data.getString(CallkitConstants.EXTRA_CALLKIT_AVATAR, "")
                if (!avatarUrl.isNullOrEmpty()) {
                    avatarUrl = resolveAvatar(avatarUrl)
                    val headers =
                        data.getSerializable(CallkitConstants.EXTRA_CALLKIT_HEADERS) as HashMap<String, Any?>
                    if (targetOnGoingAvatarCustom == null) targetOnGoingAvatarCustom =
                        createOnGoingAvatarTargetCustom(onGoingNotificationId, true)

                    ImageLoaderProvider.loadImage(
                        context,
                        avatarUrl,
                        headers,
                        targetOnGoingAvatarCustom
                    )
                }
            } else {
                notificationOngoingViews =
                    RemoteViews(context.packageName, R.layout.layout_custom_ongoing_notification)
                notificationOngoingSmallViews = RemoteViews(
                    context.packageName, R.layout.layout_custom_small_ongoing_notification
                )

                notificationOngoingViews?.setTextViewText(
                    R.id.tvNameCaller,
                    data.getString(CallkitConstants.EXTRA_CALLKIT_NAME_CALLER, "")
                )
                notificationOngoingSmallViews?.setTextViewText(
                    R.id.tvNameCaller,
                    data.getString(CallkitConstants.EXTRA_CALLKIT_NAME_CALLER, "")
                )
                val isShowCallID =
                    data.getBoolean(CallkitConstants.EXTRA_CALLKIT_IS_SHOW_CALL_ID, false)
                if (isShowCallID) {
                    // HEARTSPAGES: as above, for the phones below Android 14
                    // that draw this notification themselves.
                    val ongoingText =
                        if (hasOwnWording) textCalling
                        else data.getString(CallkitConstants.EXTRA_CALLKIT_HANDLE, "")
                    notificationOngoingViews?.setTextViewText(R.id.tvNumber, ongoingText)
                    notificationOngoingSmallViews?.setTextViewText(R.id.tvNumber, ongoingText)
                }
                notificationOngoingViews?.setOnClickPendingIntent(
                    R.id.llHangup, getHangupPendingIntent(onGoingNotificationId, data)
                )
                val isShowHangup = data.getBoolean(
                    CallkitConstants.EXTRA_CALLKIT_CALLING_HANG_UP_SHOW, true
                )
                notificationOngoingViews?.setViewVisibility(
                    R.id.llHangup, if (isShowHangup) View.VISIBLE else View.GONE
                )


                val textHangup =
                    data.getString(CallkitConstants.EXTRA_CALLKIT_CALLING_HANG_UP_TEXT, "")
                notificationOngoingViews?.setTextViewText(
                    R.id.tvHangUp,
                    if (TextUtils.isEmpty(textHangup)) context.getString(R.string.text_hang_up) else textHangup
                )

                var avatarUrl = data.getString(CallkitConstants.EXTRA_CALLKIT_AVATAR, "")
                if (!avatarUrl.isNullOrEmpty()) {
                    avatarUrl = resolveAvatar(avatarUrl)
                    val headers =
                        data.getSerializable(CallkitConstants.EXTRA_CALLKIT_HEADERS) as HashMap<String, Any?>

                    if (targetOnGoingAvatarCustom == null) targetOnGoingAvatarCustom =
                        createOnGoingAvatarTargetCustom(onGoingNotificationId, false)

                    ImageLoaderProvider.loadImage(
                        context,
                        avatarUrl,
                        headers,
                        targetOnGoingAvatarCustom
                    )

                }
                notificationOngoingBuilder?.setStyle(NotificationCompat.DecoratedCustomViewStyle())
                notificationOngoingBuilder?.setCustomContentView(notificationOngoingSmallViews)
                notificationOngoingBuilder?.setCustomBigContentView(notificationOngoingViews)
            }
        } else {
            notificationOngoingBuilder?.setContentTitle(
                data.getString(
                    CallkitConstants.EXTRA_CALLKIT_NAME_CALLER, ""
                )
            )
            notificationOngoingBuilder?.setContentText(
                data.getString(
                    CallkitConstants.EXTRA_CALLKIT_HANDLE, ""
                )
            )
            var avatarUrl = data.getString(CallkitConstants.EXTRA_CALLKIT_AVATAR, "")
            if (!avatarUrl.isNullOrEmpty()) {
                avatarUrl = resolveAvatar(avatarUrl)
                val headers =
                    data.getSerializable(CallkitConstants.EXTRA_CALLKIT_HEADERS) as HashMap<String, Any?>


                if (targetOnGoingAvatarDefault == null) targetOnGoingAvatarDefault =
                    createOnGoingAvatarTargetDefault(onGoingNotificationId)

                ImageLoaderProvider.loadImage(
                    context,
                    avatarUrl,
                    headers,
                    targetOnGoingAvatarDefault
                )
            }
            val isShowHangup = data.getBoolean(
                CallkitConstants.EXTRA_CALLKIT_CALLING_HANG_UP_SHOW, true
            )
            if (isShowHangup) {
                val textHangup =
                    data.getString(CallkitConstants.EXTRA_CALLKIT_CALLING_HANG_UP_TEXT, "")
                val hangUpAction: NotificationCompat.Action = NotificationCompat.Action.Builder(
                    R.drawable.transparent,
                    if (TextUtils.isEmpty(textHangup)) context.getString(R.string.text_hang_up) else textHangup,
                    getHangupPendingIntent(onGoingNotificationId, data)
                ).build()
                notificationOngoingBuilder?.addAction(hangUpAction)
            }
        }
        notificationOngoingBuilder?.priority = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            NotificationManager.IMPORTANCE_HIGH
        } else {
            Notification.PRIORITY_HIGH
        }
        if (isConnected == true) {
            notificationOngoingBuilder?.setWhen(System.currentTimeMillis())
            notificationOngoingBuilder?.setUsesChronometer(true)
        } else {
            notificationOngoingBuilder?.setUsesChronometer(false)
        }
        notificationOngoingBuilder?.setSound(null)
        notificationOngoingBuilder?.setContentIntent(
            getAppPendingIntent(
                onGoingNotificationId, data
            )
        )
        val actionColor = data.getString(CallkitConstants.EXTRA_CALLKIT_ACTION_COLOR, "#4CAF50")
        try {
            notificationOngoingBuilder?.color = Color.parseColor(actionColor)
        } catch (_: Exception) {
        }
        notificationOngoingBuilder?.setOngoing(true)
        val notification = notificationOngoingBuilder?.build()

        return notification?.let { CallkitNotification(onGoingNotificationId, it) }
    }

    fun clearIncomingNotification(data: Bundle, isAccepted: Boolean) {
        // Start Signify modification
        // Unregister volume key receiver
        volumeKeyReceiver?.let {
            try {
                context.unregisterReceiver(it)
            } catch (e: Exception) {
                // Ignore Receiver may not be registered
            }
            volumeKeyReceiver = null
        }
        // End Signify modification

        callkitSoundPlayerManager?.stop()

        context.sendBroadcast(CallkitIncomingActivity.getIntentEnded(context, isAccepted))
        val notificationId =
            data.getString(CallkitConstants.EXTRA_CALLKIT_ID, "callkit_incoming").hashCode()
        getNotificationManager().cancel(notificationId)
        targetInComingAvatarDefault?.let {
            targetInComingAvatarDefault?.isCancelled = true
            targetInComingAvatarDefault = null
        }
        targetInComingAvatarCustom?.let {
            targetInComingAvatarCustom?.isCancelled = true
            targetInComingAvatarCustom = null
        }

        targetOnGoingAvatarDefault?.let {
            targetOnGoingAvatarDefault?.isCancelled = true
            targetOnGoingAvatarDefault = null
        }
        targetOnGoingAvatarCustom?.let {
            targetOnGoingAvatarCustom?.isCancelled = true
            targetOnGoingAvatarCustom = null
        }
    }

    fun clearMissCallNotification(data: Bundle) {
        val missingId = data.getString(
            CallkitConstants.EXTRA_CALLKIT_MISSED_CALL_ID,
            data.getString(CallkitConstants.EXTRA_CALLKIT_ID, "callkit_incoming")
        )
        val missedNotificationId = ("missing_$missingId").hashCode()

        getNotificationManager().cancel(missedNotificationId)
        targetMissingAvatarDefault?.let {
            targetMissingAvatarDefault?.isCancelled = true
            targetMissingAvatarDefault = null
        }
        targetMissingAvatarCustom?.let {
            targetMissingAvatarCustom?.isCancelled = true
            targetMissingAvatarCustom = null
        }
    }

    private fun incomingChannelEnabled(): Boolean = getNotificationManager().run {
        val channel = getNotificationChannel(NOTIFICATION_CHANNEL_ID_INCOMING)

        return areNotificationsEnabled() &&
            ((Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                channel != null &&
                channel.importance > NotificationManagerCompat.IMPORTANCE_NONE) ||
                Build.VERSION.SDK_INT < Build.VERSION_CODES.O)
    }

    fun createNotificationChanel(data: Bundle) {
        val incomingCallChannelName = data.getString(
            CallkitConstants.EXTRA_CALLKIT_INCOMING_CALL_NOTIFICATION_CHANNEL_NAME, "Incoming Call"
        )
        val missedCallChannelName = data.getString(
            CallkitConstants.EXTRA_CALLKIT_MISSED_CALL_NOTIFICATION_CHANNEL_NAME, "Missed Call"
        )
        val ongoingCallChannelName = data.getString(
            CallkitConstants.EXTRA_CALLKIT_ONGOING_CALL_NOTIFICATION_CHANNEL_NAME, "Ongoing Call"
        );

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            getNotificationManager().apply {
                var channelCall = getNotificationChannel(NOTIFICATION_CHANNEL_ID_INCOMING)
                if (channelCall != null) {
                    channelCall.setSound(null, null)
                } else {
                    channelCall = NotificationChannel(
                        NOTIFICATION_CHANNEL_ID_INCOMING,
                        incomingCallChannelName,
                        NotificationManager.IMPORTANCE_HIGH
                    ).apply {
                        description = ""
                        vibrationPattern = longArrayOf(0, 1000, 500, 1000, 500)
                        lightColor = Color.RED
                        enableLights(true)
                        enableVibration(true)
                        setSound(null, null)
                    }
                }
                channelCall.lockscreenVisibility = Notification.VISIBILITY_PUBLIC

                channelCall.importance = NotificationManager.IMPORTANCE_HIGH

                createNotificationChannel(channelCall)

                val channelMissedCall = NotificationChannel(
                    NOTIFICATION_CHANNEL_ID_MISSED,
                    missedCallChannelName,
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = ""
                    vibrationPattern = longArrayOf(0, 1000)
                    lightColor = Color.RED
                    enableLights(true)
                    enableVibration(true)
                }
                channelMissedCall.importance = NotificationManager.IMPORTANCE_HIGH
                createNotificationChannel(channelMissedCall)

                val channelOngoingCall = NotificationChannel(
                    NOTIFICATION_CHANNEL_ID_ONGOING,
                    ongoingCallChannelName,
                    NotificationManager.IMPORTANCE_LOW // disables notification popup for ongoing call
                )
                createNotificationChannel(channelOngoingCall)
            }
        }
    }

    private fun getAcceptPendingIntent(id: Int, data: Bundle): PendingIntent {
        val intentTransparent = TransparentActivity.getIntent(
            context, CallkitConstants.ACTION_CALL_ACCEPT, data
        )
        return PendingIntent.getActivity(context, id, intentTransparent, getFlagPendingIntent())
    }

    private fun getDeclinePendingIntent(id: Int, data: Bundle): PendingIntent {
        val declineIntent = CallkitIncomingBroadcastReceiver.getIntentDecline(context, data)
        return PendingIntent.getBroadcast(context, id, declineIntent, getFlagPendingIntent())
    }

    private fun getTimeOutPendingIntent(id: Int, data: Bundle): PendingIntent {
        val timeOutIntent = CallkitIncomingBroadcastReceiver.getIntentTimeout(context, data)
        return PendingIntent.getBroadcast(context, id, timeOutIntent, getFlagPendingIntent())
    }

    private fun getCallbackPendingIntent(id: Int, data: Bundle): PendingIntent {
        val intentTransparent = TransparentActivity.getIntent(
            context, CallkitConstants.ACTION_CALL_CALLBACK, data
        )
        return PendingIntent.getActivity(context, id, intentTransparent, getFlagPendingIntent())
    }

    private fun getActivityPendingIntent(id: Int, data: Bundle): PendingIntent {
        val intent = CallkitIncomingActivity.getIntent(context, data)
        return PendingIntent.getActivity(context, id, intent, getFlagPendingIntent())
    }

    /**
     * HEARTSPAGES: colours the Call back pill from the action colour.
     *
     * The label and the arrow take a colour chosen against the pill rather than
     * a second value passed in: there is nothing to pass it through, and the
     * only question that matters is whether dark or light reads on top. The
     * threshold is sRGB relative luminance, the same rule a contrast checker
     * uses.
     *
     * The background is a tint over the layout's own rounded shape, which keeps
     * the corners. Tinting a RemoteViews background needs API 31; below that
     * the pill keeps the colour it was drawn in, which is the behaviour this
     * replaces rather than a regression.
     */
    /** HEARTSPAGES: the action colour as posted, or the plugin's own default. */
    private fun actionColorOf(data: Bundle): String =
        data.getString(CallkitConstants.EXTRA_CALLKIT_ACTION_COLOR, "#4CAF50") ?: "#4CAF50"

    /**
     * HEARTSPAGES: colours the stand-in shown when there is no picture.
     *
     * Only ever called where the avatar url is empty, so there is no bitmap on
     * its way that this could tint by mistake. The two share one ImageView.
     */
    private fun tintAvatarPlaceholder(actionColor: String) {
        val accent = try {
            Color.parseColor(actionColor)
        } catch (_: Exception) {
            return
        }

        for (views in listOfNotNull(notificationMissingViews, notificationMissingSmallViews)) {
            views.setInt(R.id.ivAvatar, "setColorFilter", accent)
        }
    }

    private fun tintCallback(context: Context, actionColor: String) {
        val accent = try {
            Color.parseColor(actionColor)
        } catch (_: Exception) {
            return
        }

        val luminance = (0.2126 * Color.red(accent) + 0.7152 * Color.green(accent) +
            0.0722 * Color.blue(accent)) / 255.0
        val onAccent = if (luminance > 0.5) Color.parseColor("#1A1A1A") else Color.WHITE

        for (views in listOfNotNull(notificationMissingViews, notificationMissingSmallViews)) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                views.setColorStateList(
                    R.id.llCallback, "setBackgroundTintList", ColorStateList.valueOf(accent)
                )
            }
            views.setTextColor(R.id.tvCallback, onAccent)

            // Looked up by name: an id the host app added to its own copy of
            // the layout is not in this library's R.
            val arrow = context.resources.getIdentifier("ivCallback", "id", context.packageName)
            if (arrow != 0) views.setInt(arrow, "setColorFilter", onAccent)
        }
    }

    private fun getAppPendingIntent(id: Int, data: Bundle): PendingIntent {
        val intent: Intent? = AppUtils.getAppIntent(context, data = data)
        return PendingIntent.getActivity(context, id, intent, getFlagPendingIntent())
    }


    private fun getHangupPendingIntent(notificationId: Int, data: Bundle): PendingIntent {
        val endedIntent = CallkitIncomingBroadcastReceiver.getIntentEnded(context, data)
        return PendingIntent.getBroadcast(
            context, notificationId, endedIntent, getFlagPendingIntent()
        )
    }


    private fun getFlagPendingIntent(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
    }


    private fun getNotificationManager(): NotificationManagerCompat {
        return NotificationManagerCompat.from(context)
    }

    // Start Signify modification
    inner class VolumeKeyBroadcastReceiver : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == ACTION_VOLUME_CHANGED) {
                val streamType =
                    intent.getIntExtra(EXTRA_VOLUME_STREAM_TYPE, -1)
                if (streamType != AudioManager.STREAM_RING) {
                    return
                }
                if (callkitSoundPlayerManager?.isPlaying == true) {
                    callkitSoundPlayerManager.stop()
                }
            }
        }
    }
    // End Signify modification

    @SuppressLint("MissingPermission")
    fun showIncomingNotification(data: Bundle) {
        val callkitNotification = getIncomingNotification(data)

        // HEARTSPAGES: restored. These three lines were lost when the package
        // was copied in, and nothing else was: the import, the constant, the
        // field, the teardown in `clearIncomingNotification` and the receiver
        // class all survived with no caller, which is what an accidental drop
        // looks like rather than a decision.
        //
        // They are the ringtone. The notification cannot make the sound
        // itself, because both the channel and the builder set it to null, and
        // Telecom will not either: the connection is self-managed, so it puts
        // the phone into MODE_RINGTONE, logs "Ending early", and leaves the
        // ringing to the app. Without this a call arriving with the app closed
        // only buzzed twice, which is the channel's own vibration pattern
        // playing once.
        if (incomingChannelEnabled()) {
            callkitSoundPlayerManager?.play(data)

            volumeKeyReceiver = VolumeKeyBroadcastReceiver()
            context.registerReceiver(
                volumeKeyReceiver,
                IntentFilter(ACTION_VOLUME_CHANGED)
            )
        }

        callkitNotification?.let {
            getNotificationManager().notify(
                it.id, callkitNotification.notification
            )
        }
    }

    @SuppressLint("MissingPermission")
    fun showOngoingCallNotification(data: Bundle, isConnected: Boolean?) {
        val callkitNotification = getOnGoingCallNotification(data, isConnected)
        callkitNotification?.let {
            getNotificationManager().notify(
                callkitNotification.id, it.notification
            )
        }
        callkitSoundPlayerManager?.stop()
    }


    fun requestNotificationPermission(activity: Activity?, map: Map<String, Any>) {
        this.dataNotificationPermission = map
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            activity?.let {
                if (ActivityCompat.checkSelfPermission(
                        it, Manifest.permission.POST_NOTIFICATIONS
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    ActivityCompat.requestPermissions(
                        it,
                        arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                        PERMISSION_NOTIFICATION_REQUEST_CODE
                    )
                }
            }
        }
    }

    fun requestFullIntentPermission(activity: Activity?) {
        val canUseFullScreenIntent = getNotificationManager().canUseFullScreenIntent()
        if (!canUseFullScreenIntent && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val intent = Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT).apply {
                data = Uri.fromParts("package", activity?.packageName, null)
            }
            activity?.startActivity(intent)
        }
    }

    fun canUseFullScreenIntent(): Boolean {
        val canUseFullScreenIntent = getNotificationManager().canUseFullScreenIntent()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            return canUseFullScreenIntent
        }
        return true
    }


    fun onRequestPermissionsResult(activity: Activity?, requestCode: Int, grantResults: IntArray) {
        when (requestCode) {
            PERMISSION_NOTIFICATION_REQUEST_CODE -> {
                if (grantResults.isNotEmpty() && grantResults[0] === PackageManager.PERMISSION_GRANTED) {
                    // allow
                } else {
                    //deny
                    activity?.let {
                        if (ActivityCompat.shouldShowRequestPermissionRationale(
                                it, Manifest.permission.POST_NOTIFICATIONS
                            )
                        ) {
                            //showDialogPermissionRationale()
                            if (this.dataNotificationPermission["title"] != null && this.dataNotificationPermission["rationaleMessagePermission"] != null) {
                                showDialogMessage(
                                    it,
                                    this.dataNotificationPermission["title"] as String,
                                    this.dataNotificationPermission["rationaleMessagePermission"] as String
                                ) { dialog, _ ->
                                    dialog?.dismiss()
                                    requestNotificationPermission(
                                        activity, this.dataNotificationPermission
                                    )
                                }
                            } else {
                                requestNotificationPermission(
                                    activity, this.dataNotificationPermission
                                )
                            }
                        } else {
                            //Open Setting
                            if (this.dataNotificationPermission["title"] != null && this.dataNotificationPermission["postNotificationMessageRequired"] != null) {
                                showDialogMessage(
                                    it,
                                    this.dataNotificationPermission["title"] as String,
                                    this.dataNotificationPermission["postNotificationMessageRequired"] as String
                                ) { dialog, _ ->
                                    dialog?.dismiss()
                                    val intent = Intent(
                                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                        Uri.fromParts("package", it.packageName, null)
                                    )
                                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK)
                                    it.startActivity(intent)
                                }
                            } else {
                                showDialogMessage(
                                    it,
                                    it.resources.getString(R.string.text_title_post_notification),
                                    it.resources.getString(R.string.text_post_notification_message_required)
                                ) { dialog, _ ->
                                    dialog?.dismiss()
                                    val intent = Intent(
                                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                        Uri.fromParts("package", it.packageName, null)
                                    )
                                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK)
                                    it.startActivity(intent)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private fun showDialogMessage(
        activity: Activity?,
        title: String,
        message: String,
        okListener: DialogInterface.OnClickListener
    ) {
        activity?.let {
            AlertDialog.Builder(it, R.style.DialogTheme).setTitle(title).setMessage(message)
                .setPositiveButton(android.R.string.ok, okListener)
                .setNegativeButton(android.R.string.cancel, null).create().show()
        }
    }

    fun destroy() {

        callkitSoundPlayerManager?.destroy()
    }

}

data class CallkitNotification(val id: Int, val notification: Notification)


