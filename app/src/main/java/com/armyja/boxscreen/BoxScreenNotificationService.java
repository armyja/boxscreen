package com.armyja.boxscreen;

import android.app.ActivityOptions;
import android.app.Notification;
import android.app.PendingIntent;
import android.content.ComponentName;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.text.TextUtils;
import android.util.Log;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArraySet;

/**
 * Collects active device notifications for BoxScreen's external pull-down panel so notifications
 * can be viewed, dismissed, or launched directly onto the external display without touching Display 0.
 */
public final class BoxScreenNotificationService extends NotificationListenerService {
    private static final String TAG = "BoxScreenNotif";

    static final class NotificationItem {
        final String key;
        final String packageName;
        final String appName;
        final String title;
        final String text;
        final long postTime;
        final boolean clearable;
        final PendingIntent contentIntent;

        NotificationItem(String key, String packageName, String appName,
                String title, String text, long postTime, boolean clearable,
                PendingIntent contentIntent) {
            this.key = key;
            this.packageName = packageName;
            this.appName = appName;
            this.title = title;
            this.text = text;
            this.postTime = postTime;
            this.clearable = clearable;
            this.contentIntent = contentIntent;
        }
    }

    interface Listener {
        void onNotificationsChanged();
    }

    private static volatile BoxScreenNotificationService instance;
    private static volatile List<NotificationItem> snapshot = Collections.emptyList();
    private static final CopyOnWriteArraySet<Listener> listeners = new CopyOnWriteArraySet<>();
    private static final Handler mainHandler = new Handler(Looper.getMainLooper());

    static String componentString(Context context) {
        return new ComponentName(context, BoxScreenNotificationService.class).flattenToString();
    }

    static boolean isConnected() {
        return instance != null;
    }

    static boolean isPermissionGranted(Context context) {
        if (context == null) return false;
        String enabled = Settings.Secure.getString(
                context.getContentResolver(), "enabled_notification_listeners");
        if (TextUtils.isEmpty(enabled)) return false;
        String flat = componentString(context);
        String shortFlat = context.getPackageName() + "/."
                + BoxScreenNotificationService.class.getSimpleName();
        return enabled.contains(flat) || enabled.contains(shortFlat);
    }

    static void addListener(Listener listener) {
        if (listener != null) listeners.add(listener);
    }

    static void removeListener(Listener listener) {
        if (listener != null) listeners.remove(listener);
    }

    static List<NotificationItem> getSnapshot() {
        return snapshot;
    }

    static void refreshFromConnectedService() {
        BoxScreenNotificationService service = instance;
        if (service != null) service.rebuildSnapshot();
    }

    static void requestRebindIfNeeded(Context context) {
        if (context == null || instance != null || !isPermissionGranted(context)) return;
        try {
            requestRebind(new ComponentName(
                    context.getApplicationContext(), BoxScreenNotificationService.class));
        } catch (RuntimeException e) {
            Log.w(TAG, "requestRebind failed", e);
        }
    }

    static boolean dismiss(String key) {
        BoxScreenNotificationService service = instance;
        if (service == null || TextUtils.isEmpty(key)) return false;
        try {
            service.cancelNotification(key);
            return true;
        } catch (RuntimeException e) {
            Log.w(TAG, "cancelNotification failed for key=" + key, e);
            return false;
        }
    }

    static boolean clearAllClearable() {
        BoxScreenNotificationService service = instance;
        if (service == null) return false;
        try {
            for (NotificationItem item : snapshot) {
                if (item.clearable) service.cancelNotification(item.key);
            }
            return true;
        } catch (RuntimeException e) {
            Log.w(TAG, "clearAllClearable failed", e);
            return false;
        }
    }

    static boolean openOnDisplay(Context context, NotificationItem item, int displayId) {
        if (context == null || item == null) return false;
        if (item.contentIntent != null) {
            try {
                ActivityOptions options = ActivityOptions.makeBasic();
                if (displayId >= 0) options.setLaunchDisplayId(displayId);
                if (Build.VERSION.SDK_INT >= 34) {
                    try {
                        ActivityOptions.class.getMethod("setPendingIntentBackgroundActivityStartMode", int.class)
                                .invoke(options, 1); // MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                    } catch (ReflectiveOperationException ignored) {}
                }
                Bundle bundle = options.toBundle();
                item.contentIntent.send(context, 0, null, null, null, null, bundle);
                if (item.clearable) dismiss(item.key);
                return true;
            } catch (PendingIntent.CanceledException | RuntimeException e) {
                Log.w(TAG, "PendingIntent send failed for " + item.packageName, e);
            }
        }
        return false;
    }

    static Drawable loadPackageIcon(Context context, String packageName) {
        if (context == null || TextUtils.isEmpty(packageName)) return null;
        try {
            return context.getPackageManager().getApplicationIcon(packageName);
        } catch (PackageManager.NameNotFoundException ignored) {
            return null;
        }
    }

    @Override
    public void onListenerConnected() {
        super.onListenerConnected();
        instance = this;
        rebuildSnapshot();
    }

    @Override
    public void onListenerDisconnected() {
        if (instance == this) instance = null;
        snapshot = Collections.emptyList();
        notifyListeners();
        super.onListenerDisconnected();
    }

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        rebuildSnapshot();
    }

    @Override
    public void onNotificationRemoved(StatusBarNotification sbn) {
        rebuildSnapshot();
    }

    private void rebuildSnapshot() {
        StatusBarNotification[] active;
        try {
            active = getActiveNotifications();
        } catch (RuntimeException e) {
            Log.w(TAG, "getActiveNotifications failed", e);
            return;
        }
        if (active == null || active.length == 0) {
            snapshot = Collections.emptyList();
            notifyListeners();
            return;
        }
        String selfPkg = getPackageName();
        Set<String> groupsWithChildren = new HashSet<>();
        for (StatusBarNotification sbn : active) {
            if (sbn == null || selfPkg.equals(sbn.getPackageName())) continue;
            Notification n = sbn.getNotification();
            if (n != null && (n.flags & Notification.FLAG_GROUP_SUMMARY) == 0 && sbn.getGroupKey() != null) {
                groupsWithChildren.add(sbn.getGroupKey());
            }
        }
        PackageManager pm = getPackageManager();
        List<NotificationItem> items = new ArrayList<>();
        for (StatusBarNotification sbn : active) {
            if (sbn == null || selfPkg.equals(sbn.getPackageName())) continue;
            Notification n = sbn.getNotification();
            if (n == null) continue;
            if ((n.flags & Notification.FLAG_GROUP_SUMMARY) != 0
                    && sbn.getGroupKey() != null && groupsWithChildren.contains(sbn.getGroupKey())) {
                continue;
            }
            Bundle extras = n.extras;
            String title = extractText(extras, Notification.EXTRA_TITLE);
            String body = extractText(extras, Notification.EXTRA_BIG_TEXT);
            if (TextUtils.isEmpty(body)) body = extractText(extras, Notification.EXTRA_TEXT);
            if (TextUtils.isEmpty(body)) body = extractText(extras, Notification.EXTRA_SUB_TEXT);
            if (TextUtils.isEmpty(title) && TextUtils.isEmpty(body)) continue;

            String pkg = sbn.getPackageName();
            String appName = resolveAppLabel(pm, pkg);
            if (TextUtils.isEmpty(title)) title = appName;
            items.add(new NotificationItem(
                    sbn.getKey(),
                    pkg,
                    appName,
                    title,
                    body == null ? "" : body,
                    sbn.getPostTime(),
                    sbn.isClearable(),
                    n.contentIntent));
        }
        items.sort((a, b) -> Long.compare(b.postTime, a.postTime));
        snapshot = Collections.unmodifiableList(items);
        notifyListeners();
    }

    private static String extractText(Bundle extras, String key) {
        if (extras == null) return "";
        CharSequence seq = extras.getCharSequence(key);
        return seq == null ? "" : seq.toString().replace('\n', ' ').trim();
    }

    private static String resolveAppLabel(PackageManager pm, String packageName) {
        try {
            ApplicationInfo info = pm.getApplicationInfo(packageName, 0);
            CharSequence label = pm.getApplicationLabel(info);
            return label != null ? label.toString() : packageName;
        } catch (PackageManager.NameNotFoundException ignored) {
            return packageName;
        }
    }

    private static void notifyListeners() {
        mainHandler.post(() -> {
            for (Listener listener : listeners) {
                listener.onNotificationsChanged();
            }
        });
    }
}
