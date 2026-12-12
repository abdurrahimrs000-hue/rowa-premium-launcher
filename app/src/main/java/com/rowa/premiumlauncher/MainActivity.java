package com.rowa.premiumlauncher;

import android.app.Activity;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.TrafficStats;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.view.animation.*;
import android.widget.*;
import org.json.JSONObject;
import java.io.*;
import java.net.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class MainActivity extends Activity {
 private static final int BG=0xFF080D18, PANEL=0xFF151F31, WHITE=0xFFF5F7FB, MUTED=0xFFB3BED0, BLUE=0xFF6FA8FF;
 private LinearLayout root, appGrid, favRow, recentRow, watchlistRow;
 private TextView clock, weather, speed;
 private SharedPreferences prefs;
 private final Handler handler=new Handler();
 private long lastRx=-1,lastAt=0;
 private final String[][] titles={
  {"Dune: Part Two","Sci-fi • 2024","https://image.tmdb.org/t/p/w780/1pdfLvkbY9ohJlCjQH2CZjjYVvJ.jpg","https://image.tmdb.org/t/p/w1280/xOMo8BRK7PfcJv9JCEXK6s5hjvE.jpg"},
  {"Interstellar","Adventure • 2014","https://image.tmdb.org/t/p/w500/gEU2QniE6E77NI6lCU6M9XBn3D.jpg","https://image.tmdb.org/t/p/w1280/rAiYTfKGqDCRIIqo664sY9XYQgB.jpg"},
  {"The Batman","Action • 2022","https://image.tmdb.org/t/p/w500/74xTEgt7R36Fpooo50r9T25onhq.jpg","https://image.tmdb.org/t/p/w1280/b0PlSFdDwbyK0cf5NxwR8NwK8H0.jpg"},
  {"Top Gun: Maverick","Action • 2022","https://image.tmdb.org/t/p/w500/62HCnUTziyWcpDaBO2i1DX17ljH.jpg","https://image.tmdb.org/t/p/w1280/odJ4HX7F1C9wI6iL1w0A3Lk1j6B.jpg"},
  {"Avatar: The Way of Water","Fantasy • 2022","https://image.tmdb.org/t/p/w500/t6HIqrRAclMCA60NsSmeqe9mNVm.jpg","https://image.tmdb.org/t/p/w1280/s16H6tpK2utvwDtzZ8Qy4qm5Emw.jpg"},
  {"Oppenheimer","Drama • 2023","https://image.tmdb.org/t/p/w500/ptpr0kGAckfQkJeJ84f5Oia2g9T.jpg","https://image.tmdb.org/t/p/w1280/fm6KqXpk3M2HVveHwCrBSSBaO0V.jpg"}
 };
 private final Runnable tick=()->{updateStatus();handler.postDelayed(this.tick,1000);};
 @Override public void onCreate(Bundle b){super.onCreate(b);getWindow().setFlags(1024,1024);getWindow().getDecorView().setSystemUiVisibility(5894|1024|512);prefs=getSharedPreferences("rowa_home",0);buildHome();handler.post(tick);fetchWeather();}
 @Override protected void onResume(){super.onResume();if(appGrid!=null)loadApps();}
 @Override protected void onDestroy(){handler.removeCallbacks(tick);super.onDestroy();}
 private GradientDrawable bg(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(radius);return d;}
 private TextView text(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
 private LinearLayout line(){LinearLayout l=new LinearLayout(this);l.setOrientation(0);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
 private void gap(LinearLayout parent,int h){View v=new View(this);parent.addView(v,new LinearLayout.LayoutParams(1,h));}
 private Button action(String label){Button b=new Button(this);b.setText(label);b.setTextColor(WHITE);b.setTextSize(13);b.setAllCaps(false);b.setBackground(bg(0xFF263B5A,28));b.setFocusable(true);b.setPadding(20,4,20,4);return b;}
 private void buildHome(){
  ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(BG);
  root=new LinearLayout(this);root.setOrientation(1);root.setPadding(42,22,42,38);scroll.addView(root);
  LinearLayout header=line();TextView brand=text("TCL",27,WHITE,true);header.addView(brand);TextView sub=text("  GOOGLE TV",17,BLUE,true);header.addView(sub);
  View spacer=new View(this);header.addView(spacer,new LinearLayout.LayoutParams(0,1,1));
  clock=text("",15,WHITE,true);header.addView(clock);root.addView(header);
  LinearLayout status=line();weather=text("Weather loading…",12,MUTED,false);status.addView(weather);speed=text("   •   ↓ -- MB/s",12,MUTED,false);status.addView(speed);root.addView(status);
  LinearLayout nav=line();nav.setPadding(0,18,0,18);
  String[] tabs={"FOR YOU","DISCOVER","MOVIES","SERIES","APPS","LIBRARY"};for(String tab:tabs){TextView t=text(tab,13,tab.equals("FOR YOU")?WHITE:MUTED,true);t.setPadding(0,0,28,0);nav.addView(t);t.setFocusable(true);t.setOnClickListener(v->{if(tab.equals("APPS")&&appGrid.getChildCount()>0)appGrid.getChildAt(0).requestFocus();else if(tab.equals("MOVIES"))findViewById(503).requestFocus();else if(tab.equals("SERIES"))findViewById(504).requestFocus();else if(tab.equals("DISCOVER"))findViewById(502).requestFocus();else if(tab.equals("LIBRARY"))findViewById(505).requestFocus();else findViewById(501).requestFocus();});}
  root.addView(nav);
  buildHero();
  heading("TRENDING NOW");addPosterRail(0,4);
  heading("MOVIES TO DISCOVER");addPosterRail(2,6);
  heading("SERIES TO DISCOVER");addPosterRail(0,6);
  heading("MY WATCHLIST");watchlistRow=line();root.addView(watchlistRow);loadWatchlist();
  heading("YOUR FAVORITE APPS");favRow=line();root.addView(favRow);
  heading("RECENTLY OPENED");recentRow=line();root.addView(recentRow);
  heading("ALL YOUR APPS");appGrid=new LinearLayout(this);appGrid.setOrientation(1);root.addView(appGrid);
  heading("QUICK SETTINGS");LinearLayout tools=line();Button settings=action("ANDROID SETTINGS");settings.setOnClickListener(v->{try{startActivity(new Intent(Settings.ACTION_SETTINGS));}catch(Exception ignored){}});tools.addView(settings);
  Button refresh=action("REFRESH APPS");LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-2,52);rp.leftMargin=12;tools.addView(refresh,rp);refresh.setOnClickListener(v->loadApps());root.addView(tools);
  TextView foot=text("TCL GOOGLE TV  •  Press OK to open apps  •  Hold OK to add or remove Favorites",11,0xFF718099,false);foot.setPadding(0,22,0,0);root.addView(foot);
  setContentView(scroll);loadApps();
 }
 private void heading(String s){TextView h=text(s,15,WHITE,true);h.setPadding(0,22,0,12);if(s.equals("TRENDING NOW")){h.setId(502);h.setFocusable(true);}if(s.equals("MOVIES TO DISCOVER")){h.setId(503);h.setFocusable(true);}if(s.equals("SERIES TO DISCOVER")){h.setId(504);h.setFocusable(true);}if(s.equals("MY WATCHLIST")){h.setId(505);h.setFocusable(true);}root.addView(h);}
 private void buildHero(){
  FrameLayout hero=new FrameLayout(this);hero.setId(501);hero.setFocusable(true);hero.setBackground(bg(0xFF1B2A43,22));
  ImageView backdrop=new ImageView(this);backdrop.setScaleType(ImageView.ScaleType.CENTER_CROP);hero.addView(backdrop,new FrameLayout.LayoutParams(-1,-1));
  View shade=new View(this);GradientDrawable gradient=new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,new int[]{0xEE07101F,0xAA07101F,0x2207101F});shade.setBackground(gradient);hero.addView(shade,new FrameLayout.LayoutParams(-1,-1));
  LinearLayout info=new LinearLayout(this);info.setOrientation(1);info.setPadding(34,28,30,26);FrameLayout.LayoutParams ip=new FrameLayout.LayoutParams(-1,-1);hero.addView(info,ip);
  TextView eyebrow=text("TCL GOOGLE TV  •  FEATURED FOR YOU",12,0xFFBBD5FF,true);info.addView(eyebrow);
  TextView name=text("DUNE: PART TWO",32,WHITE,true);name.setPadding(0,12,0,5);info.addView(name);
  info.addView(text("A journey beyond imagination.",16,0xFFE0E7F1,false));
  TextView details=text("SCI-FI  •  ADVENTURE  •  2024",12,0xFFB6C5DA,true);details.setPadding(0,10,0,15);info.addView(details);
  LinearLayout buttons=line();Button browse=action("EXPLORE YOUR APPS");browse.setOnClickListener(v->{if(appGrid.getChildCount()>0)appGrid.getChildAt(0).requestFocus();});buttons.addView(browse);
  Button more=action("VIEW COLLECTION");LinearLayout.LayoutParams mp=new LinearLayout.LayoutParams(-2,52);mp.leftMargin=12;buttons.addView(more,mp);more.setOnClickListener(v->findViewById(503).requestFocus());info.addView(buttons);
  LinearLayout.LayoutParams hp=new LinearLayout.LayoutParams(-1,310);root.addView(hero,hp);
  loadImage(titles[0][3],backdrop);
 }
 private void addPosterRail(int start,int end){
  HorizontalScrollView hs=new HorizontalScrollView(this);hs.setHorizontalScrollBarEnabled(false);LinearLayout rail=line();hs.addView(rail);
  for(int i=start;i<end;i++){final int index=i;LinearLayout card=new LinearLayout(this);card.setOrientation(1);card.setFocusable(true);card.setPadding(0,0,16,0);
   ImageView poster=new ImageView(this);poster.setScaleType(ImageView.ScaleType.CENTER_CROP);poster.setBackground(bg(0xFF26344A,12));card.addView(poster,new LinearLayout.LayoutParams(154,218));
   TextView title=text(titles[i][0],13,WHITE,true);title.setMaxWidth(154);title.setPadding(0,8,0,2);card.addView(title);card.addView(text(titles[i][1],11,MUTED,false));
   card.setOnClickListener(v->{saveWatchlist(index);Toast.makeText(this,titles[index][0]+" added to Watchlist",Toast.LENGTH_SHORT).show();});
   rail.addView(card);loadImage(titles[i][2],poster);
  }
  root.addView(hs);
 }
 private void saveWatchlist(int index){Set<String>s=new LinkedHashSet<>(prefs.getStringSet("watchlist",new HashSet<>()));String key=String.valueOf(index);if(!s.add(key))s.remove(key);prefs.edit().putStringSet("watchlist",s).apply();loadWatchlist();}
 private void loadWatchlist(){if(watchlistRow==null)return;watchlistRow.removeAllViews();Set<String>s=prefs.getStringSet("watchlist",new HashSet<>());for(String key:s){try{int i=Integer.parseInt(key);if(i>=0&&i<titles.length){Button b=action(titles[i][0]+"  ×");watchlistRow.addView(b);b.setOnClickListener(v->{saveWatchlist(i);});}}catch(Exception ignored){}}if(watchlistRow.getChildCount()==0)watchlistRow.addView(text("Select a movie poster and press OK to add it here.",13,MUTED,false));}\n private void loadImage(String address,ImageView target){new Thread(()->{try{HttpURLConnection c=(HttpURLConnection)new URL(address).openConnection();c.setConnectTimeout(12000);c.setReadTimeout(12000);c.setInstanceFollowRedirects(true);c.setRequestProperty("User-Agent","TCL-Google-TV/1.0");Bitmap b=BitmapFactory.decodeStream(c.getInputStream());c.disconnect();if(b!=null)runOnUiThread(()->target.setImageBitmap(b));}catch(Exception ignored){} }).start();}
 private void loadApps(){
  if(appGrid==null)return;appGrid.removeAllViews();favRow.removeAllViews();recentRow.removeAllViews();PackageManager pm=getPackageManager();Intent q=new Intent(Intent.ACTION_MAIN);q.addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);List<ResolveInfo> apps=pm.queryIntentActivities(q,0);
  if(apps.isEmpty()){q.removeCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);q.addCategory(Intent.CATEGORY_LAUNCHER);apps=pm.queryIntentActivities(q,0);}
  Collections.sort(apps,(a,b)->String.valueOf(a.loadLabel(pm)).compareToIgnoreCase(String.valueOf(b.loadLabel(pm))));
  Set<String> favorites=new HashSet<>(prefs.getStringSet("favorites",new HashSet<>()));String recent=prefs.getString("recent","");
  for(ResolveInfo app:apps){String pkg=app.activityInfo.packageName,name=String.valueOf(app.loadLabel(pm));if(pkg.equals(getPackageName()))continue;
   Button tile=action("  "+name);tile.setGravity(Gravity.CENTER_VERTICAL|Gravity.LEFT);tile.setCompoundDrawablePadding(12);try{tile.setCompoundDrawablesWithIntrinsicBounds(app.loadIcon(pm),null,null,null);}catch(Exception ignored){}
   String cls=app.activityInfo.name;tile.setOnClickListener(v->launch(pkg,cls));tile.setOnLongClickListener(v->{toggle(pkg);loadApps();Toast.makeText(this,"Favorites updated",0).show();return true;});
   if(appGrid.getChildCount()==0||((LinearLayout)appGrid.getChildAt(appGrid.getChildCount()-1)).getChildCount()>=4)appGrid.addView(line());
   LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,62,1);p.setMargins(0,0,12,12);((LinearLayout)appGrid.getChildAt(appGrid.getChildCount()-1)).addView(tile,p);
   if(favorites.contains(pkg))addChip(favRow,name,pkg,cls);if(pkg.equals(recent))addChip(recentRow,name,pkg,cls);
  }
  if(favRow.getChildCount()==0)favRow.addView(text("Hold OK on an app tile to add it to Favorites.",13,MUTED,false));
  if(recentRow.getChildCount()==0)recentRow.addView(text("Apps you open will appear here.",13,MUTED,false));
  if(apps.isEmpty())appGrid.addView(text("No launchable apps found.",14,MUTED,false));
 }
 private void addChip(LinearLayout row,String name,String pkg,String cls){Button b=action(name);row.addView(b);b.setOnClickListener(v->launch(pkg,cls));}
 private void toggle(String pkg){Set<String>s=new HashSet<>(prefs.getStringSet("favorites",new HashSet<>()));if(!s.add(pkg))s.remove(pkg);prefs.edit().putStringSet("favorites",s).apply();}
 private void launch(String pkg,String cls){try{Intent i=new Intent(Intent.ACTION_MAIN);i.setClassName(pkg,cls);i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);startActivity(i);prefs.edit().putString("recent",pkg).apply();}catch(Exception e){Toast.makeText(this,"Unable to open app",0).show();}}
 private void updateStatus(){if(clock!=null)clock.setText(new SimpleDateFormat("EEE, dd MMM  •  hh:mm a",Locale.getDefault()).format(new Date()));long now=System.currentTimeMillis(),rx=TrafficStats.getTotalRxBytes();if(lastRx>=0&&now>lastAt&&speed!=null)speed.setText(String.format(Locale.getDefault(),"   •   ↓ %.2f MB/s",Math.max(0,(rx-lastRx)*1000.0/(now-lastAt)/1048576.0)));lastRx=rx;lastAt=now;}
 private void fetchWeather(){new Thread(()->{try{URL u=new URL("https://api.open-meteo.com/v1/forecast?latitude=23.85&longitude=90.27&current=temperature_2m,weather_code&timezone=Asia%2FDhaka");HttpURLConnection c=(HttpURLConnection)u.openConnection();c.setConnectTimeout(10000);c.setReadTimeout(10000);ByteArrayOutputStream out=new ByteArrayOutputStream();InputStream in=c.getInputStream();byte[] buf=new byte[2048];int n;while((n=in.read(buf))>0)out.write(buf,0,n);in.close();JSONObject j=new JSONObject(out.toString("UTF-8")).getJSONObject("current");double temp=j.getDouble("temperature_2m");int code=j.getInt("weather_code");c.disconnect();String label=code==0?"Clear":code<4?"Partly cloudy":code<50?"Fog":code<68?"Rain":code<83?"Showers":"Thunderstorm";runOnUiThread(()->weather.setText(String.format(Locale.getDefault(),"Savar area  •  %.0f°C  •  %s",temp,label)));}catch(Exception e){runOnUiThread(()->weather.setText("Weather unavailable"));}}).start();}
 @Override public boolean onKeyDown(int key,KeyEvent event){if(key==KeyEvent.KEYCODE_MENU){loadApps();return true;}return super.onKeyDown(key,event);}
}