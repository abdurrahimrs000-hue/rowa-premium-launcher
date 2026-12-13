package com.rowa.floatingpanel;

import android.app.Service;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.provider.Settings;
import android.view.Gravity;
import android.view.WindowManager;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import org.json.JSONObject;
import java.net.URL;
import java.net.HttpURLConnection;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class OverlayService extends Service {
    private WindowManager wm; private View panel; private TextView clock, date, weather;
    private final Handler handler = new Handler(); private final ExecutorService io = Executors.newSingleThreadExecutor();
    private final Runnable ticker = new Runnable() { public void run() { updateClock(); handler.postDelayed(this,1000); } };
    private String condition = "Loading weather"; private String symbol = "⌛"; private String temp = "--°";
    private boolean fetching = false;

    @Override public void onCreate() {
        super.onCreate(); startForeground(17, notification());
        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) { stopSelf(); return; }
        wm = (WindowManager)getSystemService(WINDOW_SERVICE); buildPanel(); updateClock(); handler.post(ticker); fetchWeather();
        handler.postDelayed(new Runnable(){ public void run(){ fetchWeather(); handler.postDelayed(this,30*60*1000L); }},30*60*1000L);
    }
    private Notification notification() {
        String channel="rowa_float_panel";
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel c=new NotificationChannel(channel,"Floating Info Panel",NotificationManager.IMPORTANCE_LOW);
            ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(c);
        }
        if (Build.VERSION.SDK_INT >= 26) return new Notification.Builder(this,channel).setContentTitle("ROWA Floating Info Panel").setContentText("Clock and weather overlay is running").setSmallIcon(android.R.drawable.ic_menu_today).build();
        return new Notification.Builder(this).setContentTitle("ROWA Floating Info Panel").setContentText("Clock and weather overlay is running").setSmallIcon(android.R.drawable.ic_menu_today).build();
    }
    private GradientDrawable rounded() { GradientDrawable d=new GradientDrawable(); d.setColor(0xd91a2638); d.setCornerRadius(24); d.setStroke(2,0x665e8fbe); return d; }
    private void buildPanel() {
        LinearLayout box=new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL); box.setPadding(22,14,22,14); box.setBackground(rounded());
        clock=new TextView(this); clock.setTextColor(Color.WHITE); clock.setTextSize(25); clock.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        date=new TextView(this); date.setTextColor(0xffd4deeb); date.setTextSize(13);
        weather=new TextView(this); weather.setTextColor(Color.WHITE); weather.setTextSize(16);
        box.addView(clock); box.addView(date); box.addView(weather); panel=box;
        WindowManager.LayoutParams p=new WindowManager.LayoutParams(WindowManager.LayoutParams.WRAP_CONTENT,WindowManager.LayoutParams.WRAP_CONTENT,
            Build.VERSION.SDK_INT>=26?WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY:WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE|WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN, PixelFormat.TRANSLUCENT);
        p.gravity=Gravity.TOP|Gravity.RIGHT; p.x=28; p.y=34;
        try { wm.addView(panel,p); } catch(Exception ignored) {}
        animateWeather();
    }
    private void animateWeather() {
        if(weather==null) return;
        ObjectAnimator a=ObjectAnimator.ofPropertyValuesHolder(weather,
            PropertyValuesHolder.ofFloat(View.ALPHA,0.78f,1f,0.78f),
            PropertyValuesHolder.ofFloat(View.SCALE_X,0.97f,1.03f,0.97f));
        a.setDuration(2600); a.setRepeatCount(ObjectAnimator.INFINITE); a.start();
    }
    private void updateClock() {
        if(clock==null) return;
        Date now=new Date();
        clock.setText(new SimpleDateFormat("hh:mm:ss a",Locale.getDefault()).format(now));
        date.setText(new SimpleDateFormat("EEEE, dd MMMM yyyy",Locale.getDefault()).format(now));
        weather.setText(symbol+"  "+temp+"   "+condition);
    }
    private void fetchWeather() {
        if(fetching) return; fetching=true;
        io.execute(() -> {
            HttpURLConnection c=null;
            try {
                URL u=new URL("https://api.open-meteo.com/v1/forecast?latitude=23.88266&longitude=90.26645&current=temperature_2m,weather_code,is_day&timezone=Asia%2FDhaka");
                c=(HttpURLConnection)u.openConnection(); c.setConnectTimeout(10000); c.setReadTimeout(10000); c.setRequestMethod("GET");
                StringBuilder s=new StringBuilder(); java.io.BufferedReader r=new java.io.BufferedReader(new java.io.InputStreamReader(c.getInputStream()));
                String line; while((line=r.readLine())!=null)s.append(line); r.close();
                JSONObject current=new JSONObject(s.toString()).getJSONObject("current");
                double t=current.getDouble("temperature_2m"); int code=current.getInt("weather_code"); boolean day=current.optInt("is_day",1)==1;
                String[] w=mapWeather(code,day);
                temp=Math.round(t)+"°C"; condition=w[0]; symbol=w[1];
            } catch(Exception e) { condition="Weather unavailable"; symbol="🌐"; }
            finally { if(c!=null)c.disconnect(); fetching=false; handler.post(this::updateClock); }
        });
    }
    private String[] mapWeather(int c, boolean day) {
        if(c==0) return new String[]{day?"Sunny":"Clear night",day?"☀️":"🌙"};
        if(c==1) return new String[]{day?"Mostly clear":"Mostly clear night",day?"🌤️":"🌙"};
        if(c==2) return new String[]{"Partly cloudy","⛅"};
        if(c==3) return new String[]{"Overcast","☁️"};
        if(c==45||c==48) return new String[]{"Fog / Mist","🌫️"};
        if(c>=51&&c<=57) return new String[]{"Drizzle","🌦️"};
        if(c>=61&&c<=67) return new String[]{"Rain","🌧️"};
        if(c>=71&&c<=77) return new String[]{"Snow","❄️"};
        if(c>=80&&c<=82) return new String[]{"Rain showers","🌦️"};
        if(c==85||c==86) return new String[]{"Snow showers","🌨️"};
        if(c>=95) return new String[]{"Thunderstorm","⛈️"};
        return new String[]{"Cloudy","☁️"};
    }
    @Override public int onStartCommand(Intent i,int flags,int id){ return START_STICKY; }
    @Override public void onDestroy(){ handler.removeCallbacksAndMessages(null); if(panel!=null&&wm!=null)try{wm.removeView(panel);}catch(Exception ignored){}; io.shutdownNow(); super.onDestroy(); }
    @Override public IBinder onBind(Intent i){ return null; }
}
