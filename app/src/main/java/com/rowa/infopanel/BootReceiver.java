package com.rowa.infopanel;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.provider.Settings;

public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) return;
        String action = intent.getAction();
        boolean startupEvent = Intent.ACTION_BOOT_COMPLETED.equals(action)
                || "android.intent.action.QUICKBOOT_POWERON".equals(action)
                || Intent.ACTION_MY_PACKAGE_REPLACED.equals(action);

        if (!startupEvent) return;

        Context app = context.getApplicationContext();
        if (!app.getSharedPreferences("panel", Context.MODE_PRIVATE)
                .getBoolean("autostart", true)) return;
        if (!Settings.canDrawOverlays(app)) return;

        Intent service = new Intent(app, FloatingPanelService.class);
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                app.startForegroundService(service);
            } else {
                app.startService(service);
            }
        } catch (Exception ignored) {
            // Some TV firmware may restrict background service starts.
        }
    }
}
