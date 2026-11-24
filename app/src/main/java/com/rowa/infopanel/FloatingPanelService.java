package com.rowa.infopanel;

import android.app.*;
import android.content.*;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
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
    Handler h=new Handler(); WindowManager wm; View panel; TextView info; SharedPreferences p;
    long lastRx,lastTx; long lastAt; String weather="Weather loading…"; boolean fetching=false;
    Runnable ticker=new Runnable(){public void run(){refresh();h.postDelayed(this,1000);}};
    BroadcastReceiver update=new BroadcastReceiver(){public void onReceive(Context c,Intent i){rebuild();}};
    @Override public void onCreate(){super.onCreate();p=getSharedPreferences("panel",0);createChannel();startForeground(7,notification());registerReceiver(update,new IntentFilter(ACTION_UPDATE));wm=(WindowManager)getSystemService(WINDOW_SERVICE);}
    @Override public int onStartCommand(Intent i,int f,int id){if(!Settings.canDrawOverlays(this)){stopSelf();return START_NOT_STICKY;}rebuild();h.removeCallbacks(ticker);lastRx=TrafficStats.getTotalRxBytes();lastTx=TrafficStats.getTotalTxBytes();lastAt=System.currentTimeMillis();h.post(ticker);fetchWeather();return START_STICKY;}
    void createChannel(){if(Build.VERSION.SDK_INT>=26){NotificationChannel c=new NotificationChannel("panel","Floating Info Panel",NotificationManager.IMPORTANCE_MIN);((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(c);}}
    Notification notification(){Notification.Builder b=Build.VERSION.SDK_INT>=26?new Notification.Builder(this,"panel"):new Notification.Builder(this);return b.setSmallIcon(android.R.drawable.ic_menu_info_details).setContentTitle("ROWA Floating Info Panel").setContentText("Your TV information overlay is active").build();}
    GradientDrawable bg(){GradientDrawable d=new GradientDrawable();d.setColor(Color.argb(205,12,18,30));d.setCornerRadius(18*getResources().getDisplayMetrics().density);d.setStroke(1,0x667d91ad);return d;}
    int dp(int n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
    void rebuild(){
        if(wm==null)return;
        if(panel!=null){try{wm.removeView(panel);}catch(Exception e){}panel=null;}
        LinearLayout box=new LinearLayout(this);box.setOrientation(1);box.setPadding(dp(13),dp(9),dp(13),dp(9));box.setBackground(bg());box.setFocusable(true);
        info=new TextView(this);info.setTextColor(Color.WHITE);info.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));info.setTextSize(12+p.getInt("size",8));info.setLineSpacing(dp(2),1f);box.addView(info);
        TextView hint=new TextView(this);hint.setText("⋮  drag to move  •  open app for settings");hint.setTextColor(0xffaabbd0);hint.setTextSize(9);box.addView(hint);
        panel=box;
        int type=Build.VERSION.SDK_INT>=26?WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY:WindowManager.LayoutParams.TYPE_PHONE;
        WindowManager.LayoutParams lp=new WindowManager.LayoutParams(WindowManager.LayoutParams.WRAP_CONTENT,WindowManager.LayoutParams.WRAP_CONTENT,type,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,PixelFormat.TRANSLUCENT);
        lp.gravity=Gravity.TOP|Gravity.LEFT;int c=p.getInt("corner",2);int w=getResources().getDisplayMetrics().widthPixels;int ht=getResources().getDisplayMetrics().heightPixels;
        if(c==0||c==3){lp.x=dp(14);}else if(c==1||c==4){lp.x=w/2;}else{lp.x=-dp(14);}
        if(c>=3){lp.y=ht-dp(130);}else{lp.y=dp(18);}
        if(c==1||c==4)lp.gravity=Gravity.TOP|Gravity.CENTER_HORIZONTAL;
        if(c==2||c==5)lp.gravity=Gravity.TOP|Gravity.RIGHT;
        if(c==3)lp.gravity=Gravity.BOTTOM|Gravity.LEFT;
        if(c==4)lp.gravity=Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL;
        if(c==5)lp.gravity=Gravity.BOTTOM|Gravity.RIGHT;
        lp.alpha=1f-p.getInt("alpha",25)/100f;
        panel.setOnTouchListener(new View.OnTouchListener(){int sx,sy,ox,oy;public boolean onTouch(View v,MotionEvent e){if(e.getAction()==MotionEvent.ACTION_DOWN){sx=(int)e.getRawX();sy=(int)e.getRawY();ox=lp.x;oy=lp.y;return true;}if(e.getAction()==MotionEvent.ACTION_MOVE){lp.x=ox+(int)e.getRawX()-sx;lp.y=oy+(int)e.getRawY()-sy;try{wm.updateViewLayout(panel,lp);}catch(Exception ex){}return true;}return e.getAction()==MotionEvent.ACTION_UP;}});
        try{wm.addView(panel,lp);}catch(Exception e){stopSelf();}
        refresh();
    }
    void refresh(){
        if(info==null)return;
        String time=new SimpleDateFormat(p.getBoolean("seconds",true)?"hh:mm:ss a":"hh:mm a",Locale.getDefault()).format(new Date());
        String date=new SimpleDateFormat("EEEE, dd MMM yyyy",Locale.getDefault()).format(new Date());
        StringBuilder s=new StringBuilder("◷  ").append(time);
        if(p.getBoolean("date",true))s.append("\n").append(date);
        if(p.getBoolean("weather",true))s.append("\n").append("☁  ").append(weather);
        if(p.getBoolean("speed",true)){
            long rx=TrafficStats.getTotalRxBytes(),tx=TrafficStats.getTotalTxBytes(),now=System.currentTimeMillis();double sec=Math.max(.25,(now-lastAt)/1000.0);
            double down=Math.max(0,rx-lastRx)/sec/1048576.0,up=Math.max(0,tx-lastTx)/sec/1048576.0;
            s.append(String.format(Locale.US,"\n↓ %.2f MB/s    ↑ %.2f MB/s",down,up));lastRx=rx;lastTx=tx;lastAt=now;
        }
        info.setText(s.toString());
    }
    void fetchWeather(){
        if(fetching)return;fetching=true;
        new Thread(()->{String result="Weather unavailable";try{
            String city=p.getString("location","Savar");String q=URLEncoder.encode(city,"UTF-8");
            JSONObject geo=getJson("https://geocoding-api.open-meteo.com/v1/search?name="+q+"&count=1&language=en&format=json");
            if(geo.has("results")){JSONObject place=geo.getJSONArray("results").getJSONObject(0);double lat=place.getDouble("latitude"),lon=place.getDouble("longitude");
                JSONObject data=getJson("https://api.open-meteo.com/v1/forecast?latitude="+lat+"&longitude="+lon+"&current=temperature_2m,relative_humidity_2m,apparent_temperature,weather_code&timezone=auto");
                JSONObject cur=data.getJSONObject("current");int code=cur.getInt("weather_code");result=String.format(Locale.US,"%s  %.0f°C  Feels %.0f°  Humidity %.0f%%",weatherName(code),cur.getDouble("temperature_2m"),cur.getDouble("apparent_temperature"),cur.getDouble("relative_humidity_2m"));
            }
        }catch(Exception e){}final String out=result;h.post(()->{weather=out;fetching=false;refresh();});}).start();
        h.postDelayed(()->{if(!fetching)return;fetching=false;},20000);
        h.postDelayed(new Runnable(){public void run(){fetchWeather();h.postDelayed(this,30*60*1000);}},30*60*1000);
    }
    JSONObject getJson(String u)throws Exception{HttpURLConnection c=(HttpURLConnection)new URL(u).openConnection();c.setConnectTimeout(8000);c.setReadTimeout(8000);c.setRequestProperty("User-Agent","ROWA-InfoPanel/1.0");InputStream in=c.getInputStream();ByteArrayOutputStream b=new ByteArrayOutputStream();byte[] buf=new byte[2048];int n;while((n=in.read(buf))>0)b.write(buf,0,n);in.close();c.disconnect();return new JSONObject(b.toString("UTF-8"));}
    String weatherName(int c){if(c==0)return "Clear";if(c<=3)return "Cloudy";if(c<=48)return "Fog";if(c<=67)return "Rain";if(c<=77)return "Snow";if(c<=82)return "Showers";if(c<=86)return "Snow showers";return "Thunderstorm";}
    @Override public void onDestroy(){h.removeCallbacks(ticker);try{unregisterReceiver(update);}catch(Exception e){}if(panel!=null)try{wm.removeView(panel);}catch(Exception e){}super.onDestroy();}
    @Override public IBinder onBind(Intent i){return null;}
}
