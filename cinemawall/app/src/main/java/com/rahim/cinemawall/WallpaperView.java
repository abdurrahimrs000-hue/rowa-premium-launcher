package com.rahim.cinemawall;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
public class WallpaperView extends FrameLayout {
    private final ImageView image; private final TextView info;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private int index=0; private boolean paused=false; private int intervalMs=60000;
    private final Runnable rotate = new Runnable(){ public void run(){ if(!paused) next(); handler.postDelayed(this,intervalMs); }};
    public WallpaperView(Context context, boolean controls) {
        super(context); setBackgroundColor(Color.BLACK);
        image=new ImageView(context); image.setScaleType(ImageView.ScaleType.CENTER_CROP);
        image.setImageResource(R.drawable.wallpaper_default); addView(image,new FrameLayout.LayoutParams(-1,-1));
        info=new TextView(context); info.setTextColor(Color.WHITE); info.setTextSize(16); info.setPadding(24,14,24,14);
        info.setText("CINEMAWALL  •  "+Wallpapers.TITLES[0]+"     OK: Pause  •  ← →: Change artwork");
        GradientDrawable bg=new GradientDrawable(); bg.setColor(0x99081120); bg.setCornerRadius(18); info.setBackground(bg);
        FrameLayout.LayoutParams p=new FrameLayout.LayoutParams(-2,-2,Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL); p.bottomMargin=28;
        if(controls) addView(info,p); setFocusable(true); setFocusableInTouchMode(true); handler.postDelayed(rotate,intervalMs); load();
    }
    public void next(){ index=(index+1)%Wallpapers.URLS.length; load(); updateInfo(); }
    public void previous(){ index=(index-1+Wallpapers.URLS.length)%Wallpapers.URLS.length; load(); updateInfo(); }
    public void togglePause(){ paused=!paused; updateInfo(); }
    private void updateInfo(){ info.setText("CINEMAWALL  •  "+Wallpapers.TITLES[index]+"  •  "+String.format(java.util.Locale.US,"%02d / %02d",index+1,Wallpapers.URLS.length)+(paused?"  •  PAUSED":"  •  PLAYING")); }
    private void load(){ final int requested=index; worker.execute(()->{ Bitmap bmp=null; try{
        HttpURLConnection c=(HttpURLConnection)new URL(Wallpapers.URLS[requested]).openConnection(); c.setConnectTimeout(10000); c.setReadTimeout(15000); c.setInstanceFollowRedirects(true); c.connect();
        if(c.getResponseCode()==200) bmp=BitmapFactory.decodeStream(c.getInputStream()); c.disconnect();
    }catch(Exception ignored){} final Bitmap result=bmp; if(result!=null) post(()->{if(requested==index) image.setImageBitmap(result);}); }); }
    @Override protected void onDetachedFromWindow(){ super.onDetachedFromWindow(); handler.removeCallbacks(rotate); worker.shutdownNow(); }
}
