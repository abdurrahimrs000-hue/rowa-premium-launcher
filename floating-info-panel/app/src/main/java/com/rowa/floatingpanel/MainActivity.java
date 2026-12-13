package com.rowa.floatingpanel;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {
    private int dp(float v) { return (int)(v * getResources().getDisplayMetrics().density + 0.5f); }
    private GradientDrawable bg(int color, int stroke) {
        GradientDrawable d = new GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(12));
        if (stroke != 0) d.setStroke(dp(2), stroke); return d;
    }
    private TextView item(String text, Runnable action) {
        TextView v = new TextView(this); v.setText(text); v.setTextColor(Color.WHITE); v.setTextSize(18);
        v.setPadding(dp(18), dp(14), dp(18), dp(14)); v.setFocusable(true); v.setClickable(true);
        v.setBackground(bg(0xff17243a, 0xff34445f));
        v.setOnFocusChangeListener((view, focused) -> {
            view.setBackground(bg(focused ? 0xff174a80 : 0xff17243a, focused ? 0xff55b7ff : 0xff34445f));
            ((TextView)view).setTextColor(focused ? 0xffffffff : 0xffe7edf7);
        });
        v.setOnClickListener(view -> action.run()); return v;
    }
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().getDecorView().setBackgroundColor(0xff08111f);
        LinearLayout page = new LinearLayout(this); page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(30),dp(24),dp(30),dp(24));
        TextView title = new TextView(this); title.setText("ROWA  /  FLOATING INFO PANEL"); title.setTextColor(Color.WHITE); title.setTextSize(23); title.setPadding(0,0,0,dp(8)); page.addView(title);
        TextView sub = new TextView(this); sub.setText("Version 2.0  •  Android TV"); sub.setTextColor(0xff9fb1c9); sub.setTextSize(14); sub.setPadding(0,0,0,dp(20)); page.addView(sub);
        page.addView(item("Start floating clock & weather", () -> startPanel()));
        page.addView(space());
        page.addView(item("Open overlay permission", () -> {
            if (android.os.Build.VERSION.SDK_INT >= 23) startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName())));
        }));
        page.addView(space());
        page.addView(item("Stop floating panel", () -> stopService(new Intent(this, OverlayService.class))));
        page.addView(space());
        TextView note = new TextView(this); note.setText("Weather source: Open-Meteo  •  Weather location: Jahangirnagar University, Savar\nAfter allowing display-over-other-apps, select Start. Boot auto-start works after permission is granted."); note.setTextColor(0xffa8b6c9); note.setTextSize(14); note.setPadding(0,dp(10),0,0); page.addView(note);
        setContentView(page);
        if (android.os.Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
            // Permission is requested only after the user selects the permission row.
        }
    }
    private View space() { View v=new View(this); v.setLayoutParams(new LinearLayout.LayoutParams(1,dp(10))); return v; }
    private void startPanel() {
        if (android.os.Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
            startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName())));
            return;
        }
        Intent i = new Intent(this, OverlayService.class);
        if (android.os.Build.VERSION.SDK_INT >= 26) startForegroundService(i); else startService(i);
    }
}
