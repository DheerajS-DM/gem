package com.gem.assistant.modes;

import android.app.NotificationManager;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.media.AudioManager;
import android.net.Uri;
import android.provider.Settings;

public final class ModeController {
    private static final String PREFS_NAME = "gem_mode_prefs";
    private static final String KEY_ACTIVE_MODE = "active_mode_id";

    private ModeController() {}

    public static boolean hasRequiredPermissions(Context ctx) {
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        boolean dndOk = nm != null && nm.isNotificationPolicyAccessGranted();
        boolean writeOk = Settings.System.canWrite(ctx);
        return dndOk && writeOk;
    }

    public static void requestDndPermission(Context ctx) {
        Intent intent = new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS);
        ctx.startActivity(intent);
    }

    public static void requestWriteSettingsPermission(Context ctx) {
        Intent intent = new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS,
                Uri.parse("package:" + ctx.getPackageName()));
        ctx.startActivity(intent);
    }

    public static void applyProfile(Context ctx, ModeProfile profile) {
        NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null && nm.isNotificationPolicyAccessGranted()) {
            nm.setInterruptionFilter(profile.dndFilter);
        }

        AudioManager am = (AudioManager) ctx.getSystemService(Context.AUDIO_SERVICE);
        if (am != null) {
            try {
                am.setRingerMode(profile.ringerMode);
            } catch (SecurityException ignored) {
            }
            setScaledVolume(am, AudioManager.STREAM_MUSIC, profile.mediaVolumePercent);
            setScaledVolume(am, AudioManager.STREAM_RING, profile.ringVolumePercent);
        }

        if (Settings.System.canWrite(ctx)) {
            ContentResolver cr = ctx.getContentResolver();
            if (profile.autoBrightness) {
                Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS_MODE,
                        Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC);
            } else {
                Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS_MODE,
                        Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL);
                int value = Math.max(0, Math.min(255, Math.round(profile.brightnessPercent * 255f / 100f)));
                Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS, value);
            }
        }

        SharedPreferences prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit().putString(KEY_ACTIVE_MODE, profile.id).apply();
    }

    public static String getActiveModeId(Context ctx) {
        return ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_ACTIVE_MODE, "NORMAL");
    }

    private static void setScaledVolume(AudioManager am, int stream, int percent) {
        int max = am.getStreamMaxVolume(stream);
        int target = Math.max(0, Math.min(max, Math.round(max * percent / 100f)));
        am.setStreamVolume(stream, target, 0);
    }
}
