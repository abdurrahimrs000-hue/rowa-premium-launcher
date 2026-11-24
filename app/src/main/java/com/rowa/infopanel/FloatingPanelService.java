package com.rowa.infopanel;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.TrafficStats;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import org.json.JSONObject;
import java.io.*;
import java.net.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class FloatingPanelService extends Service {
    public static final String ACTION_UPDATE="com.rowa.infopanel.UPDATE";
    Handler h=new Handler(); WindowManager wm; View panel; TextView info,icon; SharedPreferences p;
    long lastRx,lastAt; String weather=""; int weatherCode=-1; double temperature=0; boolean fetching=false;
    long todayBytes=0; String usageDay="";
    Runnable ticker=new Runnable(){public void run(){refresh();h.postDelayed(this,1000);}};
    BroadcastReceiver update=new BroadcastReceiver(){public void onReceive(Context c,Intent i){rebuild();}};
    int dp(float n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
    @Override public void onCreate(){super.onCreate();p=getSharedPreferences("panel",0);createChannel();startForeground(7,notification());registerReceiver(update,new IntentFilter(ACTION_UPDATE));wm=(WindowManager)getSystemService(WINDOW_SERVICE);}
    @Override public int onStartCommand(Intent i,int f,int id){if(!Settings.canDrawOverlays(this)){stopSelf();return START_NOT_STICKY;}rebuild();lastRx=TrafficStats.getTotalRxBytes();lastAt=System.currentTimeMillis();resetDailyIfNeeded();h.removeCallbacks(ticker);h.post(ticker);fetchWeather();return START_STICKY;}
    void resetDailyIfNeeded(){String d=new SimpleDateFormat("yyyy-MM-dd",Locale.US).format(new Date());usageDay=p.getString("usage_day","");if(!d.equals(usageDay)){todayBytes=0;usageDay=d;p.edit().putString("usage_day",d).putLong("today_bytes",0).apply();}else todayBytes=p.getLong("today_bytes",0);}
    void createChannel(){if(Build.VERSION.SDK_INT>=26){NotificationChannel c=new NotificationChannel("panel","Floating Info Panel",NotificationManager.IMPORTANCE_MIN);((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(c);}}
    Notification notification(){Notification.Builder b=Build.VERSION.SDK_INT>=26?new Notification.Builder(this,"panel"):new Notification.Builder(this);return b.setSmallIcon(android.R.drawable.ic_menu_info_details).setContentTitle("ROWA Info Panel").setContentText("Floating display is active").build();}
    void rebuild(){
        if(wm==null)return;if(panel!=null){try{wm.removeView(panel);}catch(Exception e){}}
        LinearLayout box=new LinearLayout(this);box.setOrientation(0);box.setGravity(Gravity.CENTER_VERTICAL);box.setPadding(dp(5),dp(2),dp(5),dp(2));box.setBackgroundColor(Color.TRANSPARENT);
        icon=new TextView(this);icon.setTextSize(17);icon.setPadding(dp(2),0,dp(4),0);box.addView(icon,new LinearLayout.LayoutParams(-2,-2));
        info=new TextView(this);info.setTextColor(Color.WHITE);info.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));info.setTextSize(11+p.getInt("size",2));info.setShadowLayer(4,1,1,Color.BLACK);info.setLineSpacing(0,1f);box.addView(info,new LinearLayout.LayoutParams(-2,-2));
        panel=box;int type=Build.VERSION.SDK_INT>=26?WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY:WindowManager.LayoutParams.TYPE_PHONE;
        WindowManager.LayoutParams lp=new WindowManager.LayoutParams(WindowManager.LayoutParams.WRAP_CONTENT,WindowManager.LayoutParams.WRAP_CONTENT,type,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,PixelFormat.TRANSLUCENT);
        int c=p.getInt("corner",2);lp.gravity=(c>=3?Gravity.BOTTOM:Gravity.TOP)|(c%3==0?Gravity.LEFT:c%3==1?Gravity.CENTER_HORIZONTAL:Gravity.RIGHT);lp.x=dp(14);lp.y=dp(12);
        panel.setOnTouchListener(new View.OnTouchListener(){int sx,sy,ox,oy;public boolean onTouch(View v,MotionEvent e){if(e.getAction()==MotionEvent.ACTION_DOWN){sx=(int)e.getRawX();sy=(int)e.getRawY();ox=lp.x;oy=lp.y;return true;}if(e.getAction()==MotionEvent.ACTION_MOVE){lp.x=ox+(int)e.getRawX()-sx;lp.y=oy+(int)e.getRawY()-sy;try{wm.updateViewLayout(panel,lp);}catch(Exception ex){}return true;}return e.getAction()==MotionEvent.ACTION_UP;}});
        try{wm.addView(panel,lp);}catch(Exception e){stopSelf();}refresh();
    }
    void refresh(){
        if(info==null)return;StringBuilder s=new StringBuilder();
        if(p.getBoolean("clock",true))s.append(new SimpleDateFormat("hh:mm a",Locale.getDefault()).format(new Date())).append("   ");
        s.append(new SimpleDateFormat("EEE",Locale.US).format(new Date()));
        if(p.getBoolean("weather",true)&&!weather.isEmpty())s.append("   ").append(String.format(Locale.US,"%.0f°C",temperature));
        if(p.getBoolean("speed",true)){long rx=TrafficStats.getTotalRxBytes(),now=System.currentTimeMillis();double sec=Math.max(.25,(now-lastAt)/1000.0);double down=Math.max(0,rx-lastRx)/sec/1048576.0;s.append(String.format(Locale.US,"   ↓ %.2f MB/s",down));todayBytes+=Math.max(0,rx-lastRx);lastRx=rx;lastAt=now;p.edit().putLong("today_bytes",todayBytes).putString("usage_day",usageDay).apply();}
        info.setText(s.toString());
        if(icon!=null&&p.getBoolean("weather",true)){if(weatherCode>=51&&weatherCode<=82){icon.setText("🌧");icon.setTextColor(0xff91c9ff);icon.animate().translationY(dp(2)).alpha(.65f).setDuration(650).withEndAction(()->{if(icon!=null)icon.animate().translationY(0).alpha(1f).setDuration(650).start();}).start();}else if(weatherCode>=1&&weatherCode<=3){icon.setText("☁");icon.setTextColor(0xffc8d4e5);}else if(temperature>=32){icon.setText("☀");icon.setTextColor(0xffffbd70);}else{icon.setText("◦");icon.setTextColor(Color.WHITE);}}
        else if(icon!=null)icon.setText("");
    }
    void fetchWeather(){if(fetching)return;fetching=true;new Thread(()->{try{String q=URLEncoder.encode(p.getString("location","Savar"),"UTF-8");JSONObject geo=getJson("https://geocoding-api.open-meteo.com/v1/search?name="+q+"&count=1&language=en&format=json");if(geo.has("results")){JSONObject place=geo.getJSONArray("results").getJSONObject(0);JSONObject data=getJson("https://api.open-meteo.com/v1/forecast?latitude="+place.getDouble("latitude")+"&longitude="+place.getDouble("longitude")+"&current=temperature_2m,weather_code&timezone=auto");JSONObject cur=data.getJSONObject("current");temperature=cur.getDouble("temperature_2m");weatherCode=cur.getInt("weather_code");weather="ok";}}catch(Exception e){}h.post(()->{fetching=false;refresh();});}).start();h.postDelayed(()->{if(fetching)fetching=false;},20000);h.postDelayed(new Runnable(){public void run(){fetchWeather();h.postDelayed(this,30*60*1000);}},30*60*1000);}
    JSONObject getJson(String u)throws Exception{HttpURLConnection c=(HttpURLConnection)new URL(u).openConnection();c.setConnectTimeout(8000);c.setReadTimeout(8000);try(InputStream in=c.getInputStream();ByteArrayOutputStream b=new ByteArrayOutputStream()){byte[] buf=new byte[2048];int n;while((n=in.read(buf))>0)b.write(buf,0,n);return new JSONObject(b.toString("UTF-8"));}finally{c.disconnect();}}
    @Override public void onDestroy(){h.removeCallbacks(ticker);try{unregisterReceiver(update);}catch(Exception e){}if(panel!=null)try{wm.removeView(panel);}catch(Exception e){}super.onDestroy();}
    @Override public IBinder onBind(Intent i){return null;}
}