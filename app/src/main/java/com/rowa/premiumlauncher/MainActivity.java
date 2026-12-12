package com.rowa.premiumlauncher;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.TrafficStats;
import android.os.Bundle;
import android.os.Handler;
import android.provider.Settings;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.*;
import org.json.JSONObject;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.*;

public class MainActivity extends Activity {
 private static final int BG=0xFF080D18, TEXT=0xFFF4F7FC, MUTED=0xFF9EACC2;
 private LinearLayout root, appGrid, favoriteRow, recentRow, posterRow;
 private SharedPreferences prefs; private final Handler handler=new Handler();
 private TextView clock, weather, speedView; private long lastRx=-1,lastTime=0;
 private final Runnable ticker= new Runnable(){ public void run(){ updateStatus(); handler.postDelayed(this,1000); }};
 private final String[][] films={
  {"Dune: Part Two","https://image.tmdb.org/t/p/w500/1pdfLvkbY9ohJlCjQH2CZjjYVvJ.jpg"},
  {"Interstellar","https://image.tmdb.org/t/p/w500/gEU2QniE6E77NI6lCU6M9XBn3D.jpg"},
  {"The Batman","https://image.tmdb.org/t/p/w500/74xTEgt7R36Fpooo50r9T25onhq.jpg"},
  {"Top Gun: Maverick","https://image.tmdb.org/t/p/w500/62HCnUTziyWcpDaBO2i1DX17ljH.jpg"},
  {"Avatar: The Way of Water","https://image.tmdb.org/t/p/w500/t6HIqrRAclMCA60NsSmeqe9mNVm.jpg"}
 };
 @Override public void onCreate(Bundle b){ super.onCreate(b); getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN,WindowManager.LayoutParams.FLAG_FULLSCREEN); getWindow().getDecorView().setSystemUiVisibility(5894|1024|512); prefs=getSharedPreferences("rowa_home",MODE_PRIVATE); buildUi(); handler.post(ticker); fetchWeather(); }
 @Override protected void onResume(){ super.onResume(); if(appGrid!=null) loadApps(); }
 @Override protected void onDestroy(){ handler.removeCallbacks(ticker); super.onDestroy(); }
 private GradientDrawable shape(int c,int r){ GradientDrawable d=new GradientDrawable(); d.setColor(c); d.setCornerRadius(r); return d; }
 private TextView txt(String s,int z,int c,boolean b){ TextView t=new TextView(this); t.setText(s); t.setTextSize(z); t.setTextColor(c); if(b)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD); return t; }
 private LinearLayout row(){ LinearLayout l=new LinearLayout(this); l.setOrientation(0); l.setGravity(Gravity.CENTER_VERTICAL); return l; }
 private Button button(String s){ Button b=new Button(this); b.setText(s); b.setTextColor(TEXT); b.setTextSize(13); b.setAllCaps(false); b.setBackground(shape(0xFF263B5C,14)); b.setFocusable(true); b.setFocusableInTouchMode(true); b.setPadding(14,4,14,4); return b; }
 private void buildUi(){
  ScrollView sc=new ScrollView(this); sc.setFillViewport(true); sc.setBackgroundColor(BG);
  root=new LinearLayout(this); root.setOrientation(1); root.setPadding(42,24,42,34); sc.addView(root);
  LinearLayout top=row(); TextView logo=txt("ROWA  /  CINEMA HOME",22,TEXT,true); top.addView(logo,new LinearLayout.LayoutParams(0,-2,1));
  clock=txt("",16,TEXT,true); top.addView(clock); root.addView(top);
  LinearLayout info=row(); weather=txt("Weather loading…",13,MUTED,false); info.addView(weather); speedView=txt("   •   ↓ -- MB/s",13,MUTED,false); info.addView(speedView); root.addView(info);
  TextView tagline=txt("YOUR ENTERTAINMENT, ONE PLACE",11,MUTED,true); tagline.setPadding(0,8,0,16); root.addView(tagline);
  LinearLayout hero=new LinearLayout(this); hero.setOrientation(1); hero.setPadding(26,20,26,20); hero.setBackground(shape(0xFF1A2942,20));
  hero.addView(txt("WELCOME HOME",12,0xFF9CC5FF,true));
  TextView headline=txt("A better way to watch.",30,TEXT,true); headline.setPadding(0,8,0,3); hero.addView(headline);
  hero.addView(txt("Your apps, favorites and entertainment in one place.",14,0xFFD3DDED,false));
  Button go=button("BROWSE YOUR APPS"); go.setOnClickListener(v->{ if(appGrid.getChildCount()>0) appGrid.getChildAt(0).requestFocus(); }); LinearLayout.LayoutParams gp=new LinearLayout.LayoutParams(-2,48); gp.topMargin=12; hero.addView(go,gp); root.addView(hero);
  section("FEATURED MOVIES & SHOWS"); posterRow=row(); HorizontalScrollView hsv=new HorizontalScrollView(this); hsv.setHorizontalScrollBarEnabled(false); hsv.addView(posterRow); root.addView(hsv); addPosters();
  section("FAVORITES"); favoriteRow=row(); root.addView(favoriteRow);
  section("RECENTLY USED"); recentRow=row(); root.addView(recentRow);
  section("YOUR APPS"); appGrid=new LinearLayout(this); appGrid.setOrientation(1); root.addView(appGrid);
  section("TV & LAUNCHER SETTINGS"); LinearLayout actions=row();
  Button settings=button("ANDROID SETTINGS"); settings.setOnClickListener(v->{ try{startActivity(new Intent(Settings.ACTION_SETTINGS));}catch(Exception e){}}); actions.addView(settings,new LinearLayout.LayoutParams(0,52,1));
  Button refresh=button("REFRESH APPS"); refresh.setOnClickListener(v->loadApps()); LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(0,52,1); rp.leftMargin=12; actions.addView(refresh,rp); root.addView(actions);
  TextView hint=txt("Hold OK on an app tile to add or remove it from Favorites. Press MENU to refresh.",11,MUTED,false); hint.setPadding(0,18,0,0); root.addView(hint);
  setContentView(sc); loadApps();
 }
 private void section(String s){ TextView t=txt(s,14,TEXT,true); t.setPadding(0,22,0,10); root.addView(t); }
 private void addPosters(){
  for(String[] f:films){ LinearLayout card=new LinearLayout(this); card.setOrientation(1); card.setFocusable(true); card.setPadding(0,0,14,0);
   ImageView image=new ImageView(this); image.setLayoutParams(new LinearLayout.LayoutParams(142,202)); image.setScaleType(ImageView.ScaleType.CENTER_CROP); image.setBackground(shape(0xFF202A3B,10)); card.addView(image);
   TextView name=txt(f[0],12,TEXT,true); name.setMaxWidth(142); name.setPadding(0,7,0,0); card.addView(name); posterRow.addView(card);
   final String url=f[1]; new Thread(()->{ try{ HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection(); c.setConnectTimeout(8000); c.setReadTimeout(8000); c.setInstanceFollowRedirects(true); InputStream in=c.getInputStream(); Bitmap bm=BitmapFactory.decodeStream(in); in.close(); c.disconnect(); if(bm!=null) runOnUiThread(()->image.setImageBitmap(bm)); }catch(Exception ignored){} }).start();
  }
 }
 private void loadApps(){
  if(appGrid==null)return; appGrid.removeAllViews(); favoriteRow.removeAllViews(); recentRow.removeAllViews();
  PackageManager pm=getPackageManager(); Intent q=new Intent(Intent.ACTION_MAIN); q.addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);
  List<ResolveInfo> list=pm.queryIntentActivities(q,0);
  if(list.isEmpty()){ q.removeCategory(Intent.CATEGORY_LEANBACK_LAUNCHER); q.addCategory(Intent.CATEGORY_LAUNCHER); list=pm.queryIntentActivities(q,0); }
  Collections.sort(list,(a,b)->String.valueOf(a.loadLabel(pm)).compareToIgnoreCase(String.valueOf(b.loadLabel(pm))));
  Set<String> fav=new HashSet<>(prefs.getStringSet("favorites",new HashSet<>())); String recent=prefs.getString("recent","");
  for(ResolveInfo ri:list){ String pkg=ri.activityInfo.packageName, name=String.valueOf(ri.loadLabel(pm)); if(pkg.equals(getPackageName()))continue;
   Button tile=button("   "+name); tile.setGravity(Gravity.CENTER_VERTICAL|Gravity.LEFT); tile.setCompoundDrawablePadding(12);
   try{tile.setCompoundDrawablesWithIntrinsicBounds(ri.loadIcon(pm),null,null,null);}catch(Exception ignored){}
   tile.setOnClickListener(v->launch(pkg,ri.activityInfo.name));
   tile.setOnLongClickListener(v->{toggleFavorite(pkg); Toast.makeText(this,"Favorites updated",Toast.LENGTH_SHORT).show(); loadApps(); return true;});
   tile.setOnKeyListener((v,key,e)->{if((key==KeyEvent.KEYCODE_DPAD_CENTER||key==KeyEvent.KEYCODE_ENTER)&&e.getAction()==KeyEvent.ACTION_UP&&e.isLongPress()){toggleFavorite(pkg);loadApps();return true;}return false;});
   LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,60,1); p.setMargins(0,0,10,10);
   if(appGrid.getChildCount()==0||((LinearLayout)appGrid.getChildAt(appGrid.getChildCount()-1)).getChildCount()>=4)appGrid.addView(row());
   ((LinearLayout)appGrid.getChildAt(appGrid.getChildCount()-1)).addView(tile,p);
   if(fav.contains(pkg)) addSmall(favoriteRow,name,pkg,ri.activityInfo.name);
   if(pkg.equals(recent)) addSmall(recentRow,name,pkg,ri.activityInfo.name);
  }
  if(favoriteRow.getChildCount()==0)favoriteRow.addView(txt("Hold an app tile to add it here.",13,MUTED,false));
  if(recentRow.getChildCount()==0)recentRow.addView(txt("Recently opened apps will appear here.",13,MUTED,false));
  if(list.isEmpty())appGrid.addView(txt("No launchable apps detected on this TV.",14,MUTED,false));
 }
 private void addSmall(LinearLayout parent,String name,String pkg,String cls){ Button b=button(name); parent.addView(b,new LinearLayout.LayoutParams(-2,48)); b.setOnClickListener(v->launch(pkg,cls)); }
 private void toggleFavorite(String pkg){Set<String>s=new HashSet<>(prefs.getStringSet("favorites",new HashSet<>()));if(s.contains(pkg))s.remove(pkg);else s.add(pkg);prefs.edit().putStringSet("favorites",s).apply();}
 private void launch(String pkg,String cls){try{Intent i=new Intent(Intent.ACTION_MAIN);i.setClassName(pkg,cls);i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);startActivity(i);prefs.edit().putString("recent",pkg).apply();}catch(Exception e){Toast.makeText(this,"Could not open this app",Toast.LENGTH_SHORT).show();}}
 private void updateStatus(){
  if(clock!=null)clock.setText(new SimpleDateFormat("EEE, dd MMM  •  hh:mm a",Locale.getDefault()).format(new Date()));
  long now=System.currentTimeMillis(),rx=TrafficStats.getTotalRxBytes();
  if(lastRx>=0&&now>lastTime&&speedView!=null){double mb=(rx-lastRx)*1000.0/(now-lastTime)/1024/1024; speedView.setText(String.format(Locale.getDefault(),"   •   ↓ %.2f MB/s",Math.max(0,mb)));}
  lastRx=rx;lastTime=now;
 }
 private void fetchWeather(){new Thread(()->{try{
  URL u=new URL("https://api.open-meteo.com/v1/forecast?latitude=23.85&longitude=90.27&current=temperature_2m,weather_code&timezone=Asia%2FDhaka");
  HttpURLConnection c=(HttpURLConnection)u.openConnection();c.setConnectTimeout(8000);c.setReadTimeout(8000);
  InputStream stream=c.getInputStream(); java.io.ByteArrayOutputStream buffer=new java.io.ByteArrayOutputStream(); byte[] chunk=new byte[4096]; int count; while((count=stream.read(chunk))!=-1)buffer.write(chunk,0,count); stream.close(); JSONObject j=new JSONObject(buffer.toString("UTF-8")).getJSONObject("current"); double temp=j.getDouble("temperature_2m"); int code=j.getInt("weather_code"); String desc=weatherName(code);
  c.disconnect(); runOnUiThread(()->{if(weather!=null)weather.setText(String.format(Locale.getDefault(),"Savar area  •  %.0f°C  •  %s",temp,desc));});
 }catch(Exception e){runOnUiThread(()->{if(weather!=null)weather.setText("Weather unavailable");});}}).start();}
 private String weatherName(int c){if(c==0)return "Clear";if(c<=3)return "Cloudy";if(c<=48)return "Fog";if(c<=67)return "Rain";if(c<=77)return "Snow";if(c<=82)return "Showers";if(c<=99)return "Thunderstorm";return "Weather";}
 @Override public boolean onKeyDown(int key,KeyEvent event){if(key==KeyEvent.KEYCODE_MENU){loadApps();return true;}return super.onKeyDown(key,event);}
}