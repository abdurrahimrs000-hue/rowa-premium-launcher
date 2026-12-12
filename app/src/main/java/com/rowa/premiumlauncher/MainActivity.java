package com.rowa.premiumlauncher;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.TrafficStats;
import android.os.*;
import android.provider.Settings;
import android.speech.RecognizerIntent;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import org.json.JSONObject;
import java.io.*;
import java.net.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class MainActivity extends Activity {
 private static final int BG=0xFF080D18, PANEL=0xFF151F31, WHITE=0xFFF5F7FB, MUTED=0xFFB3BED0, BLUE=0xFF77AEFF;
 private LinearLayout root,appGrid,favRow,recentRow,watchlistRow,searchResults;
 private TextView clock,weather,speed,sectionLabel;
 private EditText searchBox;
 private SharedPreferences prefs;
 private final Handler handler=new Handler();
 private long lastRx=-1,lastAt=0;
 private List<ResolveInfo> installed=new ArrayList<>();
 private final String[][] titles={
  {"Dune: Part Two","Sci-fi • 2024","https://image.tmdb.org/t/p/w500/1pdfLvkbY9ohJlCjQH2CZjjYVvJ.jpg","https://image.tmdb.org/t/p/w1280/xOMo8BRK7PfcJv9JCEXK6s5hjvE.jpg"},
  {"Interstellar","Adventure • 2014","https://image.tmdb.org/t/p/w500/gEU2QniE6E77NI6lCU6M9XBn3D.jpg","https://image.tmdb.org/t/p/w1280/rAiYTfKGqDCRIIqo664sY9XYQgB.jpg"},
  {"The Batman","Action • 2022","https://image.tmdb.org/t/p/w500/74xTEgt7R36Fpooo50r9T25onhq.jpg","https://image.tmdb.org/t/p/w1280/b0PlSFdDwbyK0cf5NxwR8NwK8H0.jpg"},
  {"Top Gun: Maverick","Action • 2022","https://image.tmdb.org/t/p/w500/62HCnUTziyWcpDaBO2i1DX17ljH.jpg","https://image.tmdb.org/t/p/w1280/odJ4HX7F1C9wI6iL1w0A3Lk1j6B.jpg"},
  {"Avatar: The Way of Water","Fantasy • 2022","https://image.tmdb.org/t/p/w500/t6HIqrRAclMCA60NsSmeqe9mNVm.jpg","https://image.tmdb.org/t/p/w1280/s16H6tpK2utvwDtzZ8Qy4qm5Emw.jpg"},
  {"Oppenheimer","Drama • 2023","https://image.tmdb.org/t/p/w500/ptpr0kGAckfQkJeJ84f5Oia2g9T.jpg","https://image.tmdb.org/t/p/w1280/fm6KqXpk3M2HVveHwCrBSSBaO0V.jpg"}
 };
 private final Runnable ticker=new Runnable(){public void run(){updateStatus();handler.postDelayed(this,1000);}};
 @Override public void onCreate(Bundle b){super.onCreate(b);getWindow().setFlags(1024,1024);getWindow().getDecorView().setSystemUiVisibility(5894|1024|512);prefs=getSharedPreferences("tcl_home",0);buildHome();handler.post(ticker);fetchWeather();}
 @Override protected void onResume(){super.onResume();if(appGrid!=null)loadApps();}
 @Override protected void onDestroy(){handler.removeCallbacks(ticker);super.onDestroy();}
 private GradientDrawable shape(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(radius);return d;}
 private TextView label(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
 private LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(0);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
 private Button button(String s){Button b=new Button(this);b.setText(s);b.setTextColor(WHITE);b.setTextSize(13);b.setAllCaps(false);b.setBackground(shape(0xFF263B5A,24));b.setFocusable(true);b.setPadding(18,4,18,4);return b;}
 private void addHeading(String s){TextView h=label(s,16,WHITE,true);h.setPadding(0,22,0,12);root.addView(h);}
 private void buildHome(){
  ScrollView sc=new ScrollView(this);sc.setFillViewport(true);sc.setBackgroundColor(BG);root=new LinearLayout(this);root.setOrientation(1);root.setPadding(42,22,42,38);sc.addView(root);
  LinearLayout top=row();top.addView(label("TCL",28,WHITE,true));top.addView(label("  GOOGLE TV",17,BLUE,true));View fill=new View(this);top.addView(fill,new LinearLayout.LayoutParams(0,1,1));clock=label("",15,WHITE,true);top.addView(clock);root.addView(top);
  LinearLayout status=row();weather=label("Weather loading…",12,MUTED,false);status.addView(weather);speed=label("   •   ↓ -- MB/s",12,MUTED,false);status.addView(speed);root.addView(status);
  LinearLayout controls=row();Button home=button("⌂  HOME"),discover=button("DISCOVER"),apps=button("APPS"),library=button("LIBRARY"),settings=button("⚙");controls.addView(home);controls.addView(discover);controls.addView(apps);controls.addView(library);controls.addView(settings);
  home.setOnClickListener(v->sc.smoothScrollTo(0,0));discover.setOnClickListener(v->focus(501));apps.setOnClickListener(v->focus(601));library.setOnClickListener(v->focus(701));settings.setOnClickListener(v->showSettings());root.addView(controls);
  LinearLayout search=row();searchBox=new EditText(this);searchBox.setSingleLine(true);searchBox.setTextColor(WHITE);searchBox.setHintTextColor(MUTED);searchBox.setHint("Search apps on your TV");searchBox.setTextSize(15);searchBox.setPadding(18,5,18,5);searchBox.setBackground(shape(PANEL,18));search.addView(searchBox,new LinearLayout.LayoutParams(0,52,1));Button voice=button("🎙 VOICE");LinearLayout.LayoutParams vp=new LinearLayout.LayoutParams(-2,52);vp.leftMargin=10;search.addView(voice,vp);root.addView(search);
  searchBox.addTextChangedListener(new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int c,int a){}public void onTextChanged(CharSequence s,int st,int before,int count){filterApps(s.toString());}public void afterTextChanged(android.text.Editable e){}});
  voice.setOnClickListener(v->{try{Intent i=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);startActivityForResult(i,88);}catch(Exception e){Toast.makeText(this,"Voice search is not available on this TV",0).show();}});
  buildHero();
  addHeading("CONTINUE EXPLORING");addPosters(0,4);
  addHeading("MOVIES");addPosters(2,6);
  addHeading("SHOWS & SERIES");addPosters(0,6);
  addHeading("MY WATCHLIST");watchlistRow=row();root.addView(watchlistRow);loadWatchlist();
  addHeading("FAVORITE APPS");favRow=row();root.addView(favRow);
  addHeading("RECENT APPS");recentRow=row();root.addView(recentRow);
  TextView all=label("ALL INSTALLED APPS",16,WHITE,true);all.setId(601);all.setFocusable(true);all.setPadding(0,22,0,12);root.addView(all);
  searchResults=new LinearLayout(this);searchResults.setOrientation(1);root.addView(searchResults);appGrid=searchResults;
  addHeading("QUICK SETTINGS");LinearLayout quick=row();addQuick(quick,"Wi-Fi",()->openSettings(Settings.ACTION_WIFI_SETTINGS));addQuick(quick,"Display",()->openSettings(Settings.ACTION_DISPLAY_SETTINGS));addQuick(quick,"Sound",()->openSettings(Settings.ACTION_SOUND_SETTINGS));addQuick(quick,"Bluetooth",()->openSettings(Settings.ACTION_BLUETOOTH_SETTINGS));addQuick(quick,"System",()->openSettings(Settings.ACTION_SETTINGS));root.addView(quick);
  TextView footer=label("TCL GOOGLE TV  •  OK: open/select  •  Long OK: app favorites  •  MENU: settings",11,0xFF718099,false);footer.setPadding(0,24,0,0);root.addView(footer);
  setContentView(sc);loadApps();
 }
 private void addQuick(LinearLayout p,String name,Runnable r){Button b=button(name);p.addView(b);b.setOnClickListener(v->r.run());}
 private void buildHero(){
  FrameLayout hero=new FrameLayout(this);hero.setId(501);hero.setFocusable(true);hero.setBackground(shape(0xFF1B2A43,22));
  ImageView image=new ImageView(this);image.setScaleType(ImageView.ScaleType.CENTER_CROP);hero.addView(image,new FrameLayout.LayoutParams(-1,-1));
  View shade=new View(this);shade.setBackground(new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,new int[]{0xF007101F,0xAA07101F,0x2207101F}));hero.addView(shade,new FrameLayout.LayoutParams(-1,-1));
  LinearLayout info=new LinearLayout(this);info.setOrientation(1);info.setPadding(34,28,30,26);hero.addView(info,new FrameLayout.LayoutParams(-1,-1));
  info.addView(label("TCL GOOGLE TV  •  FEATURED FOR YOU",12,0xFFBBD5FF,true));TextView name=label("DUNE: PART TWO",34,WHITE,true);name.setPadding(0,12,0,5);info.addView(name);info.addView(label("A journey beyond imagination.",16,0xFFE0E7F1,false));TextView meta=label("SCI-FI  •  ADVENTURE  •  2024",12,0xFFB6C5DA,true);meta.setPadding(0,10,0,15);info.addView(meta);
  LinearLayout actions=row();Button go=button("EXPLORE APPS");actions.addView(go);go.setOnClickListener(v->focus(601));Button watch=button("ADD TO WATCHLIST");LinearLayout.LayoutParams wp=new LinearLayout.LayoutParams(-2,52);wp.leftMargin=12;actions.addView(watch,wp);watch.setOnClickListener(v->{saveWatchlist(0);Toast.makeText(this,"Added to Watchlist",0).show();});info.addView(actions);
  root.addView(hero,new LinearLayout.LayoutParams(-1,310));loadImage(titles[0][3],image);
 }
 private void addPosters(int start,int end){HorizontalScrollView hs=new HorizontalScrollView(this);hs.setHorizontalScrollBarEnabled(false);LinearLayout rail=row();hs.addView(rail);for(int i=start;i<end;i++){final int n=i;LinearLayout card=new LinearLayout(this);card.setOrientation(1);card.setFocusable(true);card.setPadding(0,0,16,0);ImageView poster=new ImageView(this);poster.setScaleType(ImageView.ScaleType.CENTER_CROP);poster.setBackground(shape(0xFF26344A,12));card.addView(poster,new LinearLayout.LayoutParams(154,218));TextView t=label(titles[i][0],13,WHITE,true);t.setMaxWidth(154);t.setPadding(0,8,0,2);card.addView(t);card.addView(label(titles[i][1],11,MUTED,false));card.setOnClickListener(v->{saveWatchlist(n);Toast.makeText(this,titles[n][0]+" watchlist updated",0).show();});rail.addView(card);loadImage(titles[i][2],poster);}root.addView(hs);}
 private void saveWatchlist(int n){Set<String>s=new LinkedHashSet<>(prefs.getStringSet("watchlist",new HashSet<>()));String k=String.valueOf(n);if(!s.add(k))s.remove(k);prefs.edit().putStringSet("watchlist",s).apply();loadWatchlist();}
 private void loadWatchlist(){if(watchlistRow==null)return;watchlistRow.removeAllViews();for(String k:prefs.getStringSet("watchlist",new HashSet<>()))try{int n=Integer.parseInt(k);if(n>=0&&n<titles.length){Button b=button(titles[n][0]+"  ×");watchlistRow.addView(b);b.setOnClickListener(v->saveWatchlist(n));}}catch(Exception ignored){}if(watchlistRow.getChildCount()==0)watchlistRow.addView(label("Choose a movie poster and press OK to add it here.",13,MUTED,false));}
 private void loadImage(String url,ImageView target){new Thread(()->{try{HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();c.setConnectTimeout(10000);c.setReadTimeout(10000);c.setRequestProperty("User-Agent","TCL-Google-TV/1.1");Bitmap b=BitmapFactory.decodeStream(c.getInputStream());c.disconnect();if(b!=null)runOnUiThread(()->target.setImageBitmap(b));}catch(Exception ignored){}}).start();}
 private void loadApps(){if(appGrid==null)return;appGrid.removeAllViews();favRow.removeAllViews();recentRow.removeAllViews();PackageManager pm=getPackageManager();Intent q=new Intent(Intent.ACTION_MAIN);q.addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);installed=pm.queryIntentActivities(q,0);if(installed.isEmpty()){q.removeCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);q.addCategory(Intent.CATEGORY_LAUNCHER);installed=pm.queryIntentActivities(q,0);}Collections.sort(installed,(a,b)->String.valueOf(a.loadLabel(pm)).compareToIgnoreCase(String.valueOf(b.loadLabel(pm))));Set<String> fav=new HashSet<>(prefs.getStringSet("favorites",new HashSet<>()));String recent=prefs.getString("recent","");
  for(ResolveInfo ri:installed){String pkg=ri.activityInfo.packageName,name=String.valueOf(ri.loadLabel(pm)),cls=ri.activityInfo.name;if(pkg.equals(getPackageName()))continue;Button tile=button("  "+name);tile.setGravity(Gravity.CENTER_VERTICAL|Gravity.LEFT);tile.setCompoundDrawablePadding(12);try{tile.setCompoundDrawablesWithIntrinsicBounds(ri.loadIcon(pm),null,null,null);}catch(Exception ignored){}tile.setOnClickListener(v->launch(pkg,cls));tile.setOnLongClickListener(v->{toggleFavorite(pkg);loadApps();Toast.makeText(this,"Favorites updated",0).show();return true;});if(appGrid.getChildCount()==0||((LinearLayout)appGrid.getChildAt(appGrid.getChildCount()-1)).getChildCount()>=4)appGrid.addView(row());LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,64,1);lp.setMargins(0,0,12,12);((LinearLayout)appGrid.getChildAt(appGrid.getChildCount()-1)).addView(tile,lp);if(fav.contains(pkg))addChip(favRow,name,pkg,cls);if(pkg.equals(recent))addChip(recentRow,name,pkg,cls);}
  if(favRow.getChildCount()==0)favRow.addView(label("Hold OK on an app tile to add it to Favorites.",13,MUTED,false));if(recentRow.getChildCount()==0)recentRow.addView(label("Apps opened from this launcher appear here.",13,MUTED,false));if(installed.isEmpty())appGrid.addView(label("No launchable apps found.",14,MUTED,false));
 }
 private void filterApps(String query){if(appGrid==null||installed==null)return;appGrid.removeAllViews();PackageManager pm=getPackageManager();String q=query.trim().toLowerCase(Locale.ROOT);for(ResolveInfo ri:installed){String name=String.valueOf(ri.loadLabel(pm)),pkg=ri.activityInfo.packageName;if(pkg.equals(getPackageName())||!name.toLowerCase(Locale.ROOT).contains(q))continue;Button b=button("  "+name);try{b.setCompoundDrawablesWithIntrinsicBounds(ri.loadIcon(pm),null,null,null);}catch(Exception ignored){}String cls=ri.activityInfo.name;b.setOnClickListener(v->launch(pkg,cls));if(appGrid.getChildCount()==0||((LinearLayout)appGrid.getChildAt(appGrid.getChildCount()-1)).getChildCount()>=4)appGrid.addView(row());LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,62,1);lp.setMargins(0,0,12,12);((LinearLayout)appGrid.getChildAt(appGrid.getChildCount()-1)).addView(b,lp);}if(appGrid.getChildCount()==0)appGrid.addView(label("No matching apps",13,MUTED,false));}
 private void addChip(LinearLayout p,String n,String pkg,String cls){Button b=button(n);p.addView(b);b.setOnClickListener(v->launch(pkg,cls));}
 private void toggleFavorite(String pkg){Set<String>s=new HashSet<>(prefs.getStringSet("favorites",new HashSet<>()));if(!s.add(pkg))s.remove(pkg);prefs.edit().putStringSet("favorites",s).apply();}
 private void launch(String pkg,String cls){try{Intent i=new Intent(Intent.ACTION_MAIN);i.setClassName(pkg,cls);i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);startActivity(i);prefs.edit().putString("recent",pkg).apply();}catch(Exception e){Toast.makeText(this,"Could not open this app",0).show();}}
 private void focus(int id){View v=findViewById(id);if(v!=null){v.requestFocus();v.requestRectangleOnScreen(new android.graphics.Rect(0,0,v.getWidth(),v.getHeight()));}}
 private void openSettings(String action){try{startActivity(new Intent(action));}catch(Exception e){openSettings(Settings.ACTION_SETTINGS);}}
 private void showSettings(){String[] options={"Android Settings","Wi-Fi & Network","Display & Picture","Sound","Bluetooth","Refresh installed apps","Weather & network status","About TCL Google TV"};new AlertDialog.Builder(this).setTitle("TCL Google TV Settings").setItems(options,(d,w)->{switch(w){case 0:openSettings(Settings.ACTION_SETTINGS);break;case 1:openSettings(Settings.ACTION_WIFI_SETTINGS);break;case 2:openSettings(Settings.ACTION_DISPLAY_SETTINGS);break;case 3:openSettings(Settings.ACTION_SOUND_SETTINGS);break;case 4:openSettings(Settings.ACTION_BLUETOOTH_SETTINGS);break;case 5:loadApps();Toast.makeText(this,"App list refreshed",0).show();break;case 6:fetchWeather();break;case 7:new AlertDialog.Builder(this).setTitle("TCL Google TV").setMessage("Custom Android TV home launcher for ROWA Android 11. Not an official Google or TCL product.").setPositiveButton("OK",null).show();break;}}).setNegativeButton("CLOSE",null).show();}
 private void updateStatus(){if(clock!=null)clock.setText(new SimpleDateFormat("EEE, dd MMM  •  hh:mm a",Locale.getDefault()).format(new Date()));long now=System.currentTimeMillis(),rx=TrafficStats.getTotalRxBytes();if(lastRx>=0&&now>lastAt&&speed!=null)speed.setText(String.format(Locale.getDefault(),"   •   ↓ %.2f MB/s",Math.max(0,(rx-lastRx)*1000.0/(now-lastAt)/1048576.0)));lastRx=rx;lastAt=now;}
 private void fetchWeather(){new Thread(()->{try{URL u=new URL("https://api.open-meteo.com/v1/forecast?latitude=23.85&longitude=90.27&current=temperature_2m,weather_code&timezone=Asia%2FDhaka");HttpURLConnection c=(HttpURLConnection)u.openConnection();c.setConnectTimeout(9000);c.setReadTimeout(9000);ByteArrayOutputStream out=new ByteArrayOutputStream();InputStream in=c.getInputStream();byte[] buf=new byte[2048];int n;while((n=in.read(buf))>0)out.write(buf,0,n);in.close();JSONObject j=new JSONObject(out.toString("UTF-8")).getJSONObject("current");double temp=j.getDouble("temperature_2m");int code=j.getInt("weather_code");c.disconnect();String desc=code==0?"Clear":code<4?"Partly cloudy":code<50?"Fog":code<68?"Rain":code<83?"Showers":"Thunderstorm";runOnUiThread(()->weather.setText(String.format(Locale.getDefault(),"Savar area  •  %.0f°C  •  %s",temp,desc)));}catch(Exception e){runOnUiThread(()->weather.setText("Weather unavailable"));}}).start();}
 @Override public boolean onKeyDown(int key,KeyEvent event){if(key==KeyEvent.KEYCODE_MENU){showSettings();return true;}if(key==KeyEvent.KEYCODE_SEARCH){if(searchBox!=null){searchBox.requestFocus();((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).showSoftInput(searchBox,InputMethodManager.SHOW_IMPLICIT);}return true;}return super.onKeyDown(key,event);}
 @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(request==88&&result==RESULT_OK&&data!=null){ArrayList<String> r=data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);if(r!=null&&!r.isEmpty()){searchBox.setText(r.get(0));filterApps(r.get(0));}}}
}