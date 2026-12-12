package com.rowa.premiumlauncher;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    private static final int PICK_IMAGE = 701;
    private ImageView background;
    private SharedPreferences prefs;

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN);
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);

        prefs = getSharedPreferences("wallpaper_test", MODE_PRIVATE);

        FrameLayout screen = new FrameLayout(this);
        screen.setBackgroundColor(Color.BLACK);

        // The image itself fills the entire TV display. CENTER_CROP removes
        // letterboxing; on a 16:9 screen, a 16:9 image remains fully visible.
        background = new ImageView(this);
        background.setScaleType(ImageView.ScaleType.CENTER_CROP);
        background.setAdjustViewBounds(false);
        background.setImageResource(R.drawable.wallpaper_test);
        FrameLayout.LayoutParams imageParams = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT);
        screen.addView(background, imageParams);

        String saved = prefs.getString("wallpaper_uri", null);
        if (saved != null) {
            try {
                background.setImageURI(Uri.parse(saved));
            } catch (Exception ignored) {
                prefs.edit().remove("wallpaper_uri").apply();
            }
        }

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(28, 18, 28, 18);
        panel.setBackgroundColor(0xAA080D18);
        TextView heading = new TextView(this);
        heading.setText("ROWA  •  FULLSCREEN BACKGROUND TEST");
        heading.setTextColor(Color.WHITE);
        heading.setTextSize(18);
        heading.setTypeface(null, 1);
        panel.addView(heading);

        TextView detail = new TextView(this);
        detail.setText("The wallpaper view is MATCH_PARENT × MATCH_PARENT with CENTER_CROP.");
        detail.setTextColor(0xFFE0E7F2);
        detail.setTextSize(13);
        detail.setPadding(0, 6, 0, 10);
        panel.addView(detail);

        Button choose = new Button(this);
        choose.setText("CHOOSE PHOTO FROM GALLERY / USB");
        choose.setFocusable(true);
        choose.setOnClickListener(v -> choosePhoto());
        panel.addView(choose);

        FrameLayout.LayoutParams panelParams = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM | Gravity.START);
        panelParams.setMargins(28, 0, 28, 28);
        screen.addView(panel, panelParams);

        setContentView(screen);
        choose.requestFocus();
    }

    private void choosePhoto() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("image/*");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        try {
            startActivityForResult(intent, PICK_IMAGE);
        } catch (Exception e) {
            Toast.makeText(this, "No file picker is available on this TV.", Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_IMAGE && resultCode == RESULT_OK && data != null
                && data.getData() != null) {
            Uri uri = data.getData();
            try {
                getContentResolver().takePersistableUriPermission(
                        uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } catch (Exception ignored) { }
            prefs.edit().putString("wallpaper_uri", uri.toString()).apply();
            background.setImageURI(uri);
        }
    }
}