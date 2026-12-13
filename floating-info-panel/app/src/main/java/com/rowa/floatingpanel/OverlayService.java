package com.rowa.floatingpanel;

import android.app.Service;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.TrafficStats;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.provider.Settings;
import android.view.Gravity;
import android.view.WindowManager;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import org.json.JSONObject;
import java.net.URL;
import java.net.HttpURLConnection;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class OverlayService extends Service {
    private WindowManager wm; private View panel; private TextView info;
    private final Handler handler=new Handler(); private final ExecutorService io=Executors.newSingleThreadExecutor();
    private SharedPreferences prefs; private String symbol="☀",temp="--°C"; private boolean fetching=false;
    private long lastRx,lastTx,lastTime; private double rate=0;
    private final Runnable ticker=new Runnable(){public void run(){refresh();handler.postDelayed(this,1000);}};
    @Override public void onCreate(){super.onCreate();prefs=getSharedPreferences("panel",MODE_PRIVATE);startForeground(17,notification());if(Build.VERSION.SDK_INT>=23&&!Settings.canDrawOverlays(this)){stopSelf();return;}wm=(WindowManager)getSystemService(WINDOW_SERVICE);buildPanel();lastRx=TrafficStats.getTotalRxBytes();lastTx=TrafficStats.getTotalTxBytes();lastTime=System.currentTimeMillis();handler.post(ticker);fetchWeather();handler.postDelayed(new Runnable(){public void run(){fetchWeather();handler.postDelayed(this,30*60*1000L);}},30*60*1000L);}
    private Notification notification(){String ch="rowa_float_panel";if(Build.VERSION.SDK_INT>=26){NotificationChannel c=new NotificationChannel(ch,"Floating Info Panel",NotificationManager.IMPORTANCE_LOW);((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(c);return new Notification.Builder(this,ch).setContentTitle("ROWA Floating Info Panel").setContentText("Compact information bar is running").setSmallIcon(android.R.drawable.ic_menu_info_details).build();}return new Notification.Builder(this).setContentTitle("ROWA Floating Info Panel").setContentText("Compact information bar is running").setSmallIcon(android.R.drawable.ic_menu_info_details).build();}
    private int color(){String c=prefs.getString("textcolor","White");if(c.equals("Cyan"))return 0xff42d9ff;if(c.equals("Green"))return 0xff8cff9b;if(c.equals("Yellow"))return 0xffffdf70;if(c.equals("Warm White"))return 0xfffff1dc;return Color.WHITE;}
    private void buildPanel(){LinearLayout box=new LinearLayout(this);box.setOrientation(0);box.setGravity(Gravity.CENTER_VERTICAL);box.setPadding(5,2,5,2);int a=prefs.getInt("bgalpha",0)*255/100;GradientDrawable bg=new GradientDrawable();bg.setColor(Color.argb(a,10,16,26));bg.setCornerRadius(5);box.setBackground(bg);info=new TextView(this);info.setSingleLine(true);info.setTextSize(prefs.getInt("fontsize",13));info.setTextColor(color());info.setAlpha(prefs.getInt("textalpha",90)/100f);String f=prefs.getString("font","Default");Typeface face=f.equals("Serif")?Typeface.SERIF:f.equals("Monospace")?Typeface.MONOSPACE:f.equals("Sans")?Typeface.SANS_SERIF:Typeface.DEFAULT;info.setTypeface(face,prefs.getBoolean("bold",false)?Typeface.BOLD:Typeface.NORMAL);box.addView(info);panel=box;WindowManager.LayoutParams p=new WindowManager.LayoutParams(-2,-2,Build.VERSION.SDK_INT>=26?WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY:WindowManager.LayoutParams.TYPE_PHONE,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE|WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,PixelFormat.TRANSLUCENT);String pos=prefs.getString("position","Top right");p.gravity=(pos.startsWith("Bottom")?Gravity.BOTTOM:Gravity.TOP)|(pos.endsWith("left")?Gravity.LEFT:Gravity.RIGHT);p.x=16;p.y=18;try{wm.addView(panel,p);}catch(Exception ignored){}}
    private void refresh(){if(info==null)return;long now=System.currentTimeMillis(),rx=TrafficStats.getTotalRxBytes(),tx=TrafficStats.getTotalTxBytes();if(rx>=0&&tx>=0&&lastRx>=0&&lastTx>=0&&now>lastTime){rate=((rx-lastRx)+(tx-lastTx))*1000.0/(now-lastTime);}lastRx=rx;lastTx=tx;lastTime=now;StringBuilder s=new StringBuilder();if(prefs.getBoolean("clock",true))s.append(new SimpleDateFormat("hh:mm a",Locale.getDefault()).format(new Date()));if(prefs.getBoolean("date",true))add(s,new SimpleDateFormat("EEE, dd MMM",Locale.getDefault()).format(new Date()));if(prefs.getBoolean("weather",true))add(s,symbol+" "+temp);if(prefs.getBoolean("speed",true)){double v=rate/(prefs.getString("unit","Mbps").equals("MB/s")?1024.0*1024.0:125000.0);add(s,String.format(Locale.US,"%.1f %s",v,prefs.getString("unit","Mbps")));}info.setText(s.toString());}
    private void add(StringBuilder s,String v){if(s.length()>0)s.append("   |   ");s.append(v);}
    private void fetchWeather(){if(fetching)return;fetching=true;io.execute(()->{HttpURLConnection c=null;try{URL u=new URL("https://api.open-meteo.com/v1/forecast?latitude=23.88266&longitude=90.26645&current=temperature_2m,weather_code&timezone=Asia%2FDhaka");c=(HttpURLConnection)u.openConnection();c.setConnectTimeout(8000);c.setReadTimeout(8000);java.io.BufferedReader br=new java.io.BufferedReader(new java.io.InputStreamReader(c.getInputStream(),"UTF-8"));StringBuilder body=new StringBuilder();String ln;while((ln=br.readLine())!=null)body.append(ln);br.close();JSONObject j=new JSONObject(body.toString()).getJSONObject("current");temp=Math.round(j.getDouble("temperature_2m"))+"°C";int code=j.getInt("weather_code");symbol=code==0?"☀":code<3?"⛅":code<50?"☁":code<70?"🌦":"🌧";}catch(Exception ignored){}finally{if(c!=null)c.disconnect();fetching=false;handler.post(this::refresh);}});}
    @Override public int onStartCommand(Intent i,int f,int id){if(panel!=null){try{wm.removeView(panel);}catch(Exception ignored){}buildPanel();refresh();}return START_STICKY;}
    @Override public void onDestroy(){handler.removeCallbacksAndMessages(null);if(panel!=null&&wm!=null)try{wm.removeView(panel);}catch(Exception ignored){}io.shutdownNow();super.onDestroy();}
    @Override public IBinder onBind(Intent i){return null;}
}