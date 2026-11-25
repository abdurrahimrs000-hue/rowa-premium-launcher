package com.rahim.cinemawall;
import android.service.dreams.DreamService;
public class WallpaperDreamService extends DreamService {
    @Override public void onAttachedToWindow() {
        super.onAttachedToWindow();
        setInteractive(false); setFullscreen(true); setScreenBright(false);
        setContentView(new WallpaperView(this, false));
    }
}
