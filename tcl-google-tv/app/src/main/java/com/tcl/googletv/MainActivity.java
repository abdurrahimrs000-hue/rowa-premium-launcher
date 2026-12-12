package com.tcl.googletv;

import android.app.*;
import android.os.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.*;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class MainActivity extends Activity {
  LinearLayout root, content, nav; TextView clock, status, heroTitle, heroSub; String tab="For you";
  int bg=Color.rgb(13,17,27), panel=Color.rgb(27,34,49), blue=Color.rgb(94,139,255), white=Color.WHITE, muted=Color.rgb(174,184,202);
  ArrayList<String> watch=new ArrayList<>(); Handler handler=new Handler();
  int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+.5f);}
  GradientDrawable shape(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
  TextView text(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);t.setGravity(Gravity.CENTER_VERTICAL);return t;}
  LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
  LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
  void pad(View v,int a,int b,int c,int d){v.setPadding(dp(a),dp(b),dp(c),dp(d));}
  Runnable tick = new Runnable(){ @Override public void run(){ if(clock!=null) clock.setText(new SimpleDateFormat("EEE, dd MMM   h:mm a",Locale.getDefault()).format(new Date())); handler.postDelayed(this,30000); } };
  @Override public void onCreate(Bundle b){super.onCreate(b);getWindow().getDecorView().setSystemUiVisibility(5894|1024|512);build();handler.post(tick);}
  void build(){
    root=col();root.setBackgroundColor(bg);setContentView(root);
    LinearLayout top=row();pad(top,34,16,34,12);root.addView(top,new LinearLayout.LayoutParams(-1,dp(66)));
    TextView brand=text("TCL  •  GOOGLE TV",20,white,true);top.addView(brand,new LinearLayout.LayoutParams(0,-1,1));
    clock=text("",15,white,true);top.addView(clock);TextView wifi=text("   ◉  Wi-Fi     ⚙",15,muted,true);wifi.setFocusable(true);wifi.setOnClickListener(v->quickSettings());top.addView(wifi);
    nav=row();pad(nav,28,0,28,8);root.addView(nav,new LinearLayout.LayoutParams(-1,dp(54)));
    for(String s:new String[]{"For you","Movies","Shows","Apps","Library"}){TextView n=text(s,16,muted,true);n.setGravity(Gravity.CENTER);n.setFocusable(true);n.setPadding(dp(18),0,dp(18),0);n.setOnClickListener(v->{tab=s;render();});nav.addView(n,new LinearLayout.LayoutParams(-2,-1));}
    ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));content=col();pad(content,34,8,34,34);scroll.addView(content);
    render();
  }
  void render(){
    content.removeAllViews();
    if(tab.equals("Apps")){appsPage();return;}
    if(tab.equals("Library")){libraryPage();return;}
    if(tab.equals("Movies")||tab.equals("Shows")){sectionHeader(tab+" to explore","Your entertainment, all in one place");posterRow(tab.equals("Movies")?new String[]{"Dune: Part Two","The Batman","Interstellar","Top Gun: Maverick","Oppenheimer"}:new String[]{"Planet Earth","The Last of Us","Sherlock","Wednesday","Our Planet"});appsStrip();return;}
    hero();
    sectionHeader("Your apps","Open an app");appsStrip();
    sectionHeader("Continue exploring","Popular movies & shows");posterRow(new String[]{"Dune: Part Two","The Batman","Interstellar","Wednesday","Our Planet"});
    sectionHeader("Because you watched","More to discover");posterRow(new String[]{"Oppenheimer","Top Gun: Maverick","Planet Earth","Sherlock","The Last of Us"});
  }
  void hero(){
    LinearLayout card=col();GradientDrawable heroBg=new GradientDrawable(GradientDrawable.Orientation.BR_TL,new int[]{Color.rgb(44,67,111),Color.rgb(19,28,47),Color.rgb(38,35,62)});heroBg.setCornerRadius(dp(20));card.setBackground(heroBg);pad(card,30,22,30,22);content.addView(card,new LinearLayout.LayoutParams(-1,dp(236)));
    TextView tag=text("FEATURED  •  ENTERTAINMENT",13,Color.rgb(190,210,255),true);card.addView(tag);
    heroTitle=text("Discover something\namazing tonight",31,white,true);LinearLayout.LayoutParams hp=new LinearLayout.LayoutParams(-1,dp(88));hp.topMargin=dp(10);card.addView(heroTitle,hp);
    heroSub=text("Movies, series and apps gathered in one place.",16,muted,false);card.addView(heroSub);
    LinearLayout actions=row();LinearLayout.LayoutParams ap=new LinearLayout.LayoutParams(-1,dp(48));ap.topMargin=dp(15);card.addView(actions,ap);
    addButton(actions,"Explore",true,()->{tab="Movies";render();});addButton(actions,"＋ My list",false,()->{if(!watch.contains("Featured collection"))watch.add("Featured collection");Toast.makeText(this,"Added to your list",0).show();});
  }
  void addButton(LinearLayout parent,String label,boolean primary,Runnable run){TextView b=text(label,14,primary?Color.BLACK:white,true);b.setGravity(Gravity.CENTER);b.setFocusable(true);b.setBackground(shape(primary?Color.WHITE:Color.rgb(69,82,108),24));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-2,dp(40));p.rightMargin=dp(12);parent.addView(b,p);pad(b,20,0,20,0);b.setOnClickListener(v->run.run());}
  void sectionHeader(String title,String sub){LinearLayout h=col();LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(23);p.bottomMargin=dp(10);content.addView(h,p);h.addView(text(title,21,white,true));h.addView(text(sub,12,muted,false));}
  void appsStrip(){LinearLayout r=row();content.addView(r,new LinearLayout.LayoutParams(-1,dp(96)));PackageManager pm=getPackageManager();Intent q=new Intent(Intent.ACTION_MAIN);q.addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);List<ResolveInfo> list=pm.queryIntentActivities(q,0);if(list.isEmpty()){q.removeCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);q.addCategory(Intent.CATEGORY_LAUNCHER);list=pm.queryIntentActivities(q,0);}int count=0;for(ResolveInfo ri:list){if(count++>=9)break;LinearLayout item=col();item.setGravity(Gravity.CENTER);item.setFocusable(true);item.setBackground(shape(panel,14));LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(dp(116),dp(82));ip.rightMargin=dp(12);r.addView(item,ip);ImageView icon=new ImageView(this);try{icon.setImageDrawable(ri.loadIcon(pm));}catch(Exception e){}item.addView(icon,new LinearLayout.LayoutParams(dp(38),dp(38)));TextView name=text(ri.loadLabel(pm).toString(),12,white,true);name.setGravity(Gravity.CENTER);item.addView(name);item.setOnClickListener(v->{Intent launch=pm.getLaunchIntentForPackage(ri.activityInfo.packageName);if(launch!=null)startActivity(launch);});}TextView more=text("All apps  ›",14,white,true);more.setFocusable(true);more.setGravity(Gravity.CENTER);more.setBackground(shape(panel,14));r.addView(more,new LinearLayout.LayoutParams(dp(100),dp(82)));more.setOnClickListener(v->{tab="Apps";render();});}
  void posterRow(String[] names){HorizontalScrollView hsv=new HorizontalScrollView(this);hsv.setHorizontalScrollBarEnabled(false);LinearLayout r=row();hsv.addView(r);content.addView(hsv,new LinearLayout.LayoutParams(-1,dp(146)));for(String name:names){LinearLayout tile=col();tile.setFocusable(true);tile.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{colorFor(name),Color.rgb(25,31,47)}));tile.setBackground(shape(colorFor(name),12));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(dp(190),dp(124));p.rightMargin=dp(14);r.addView(tile,p);TextView initials=text(name.substring(0,1),36,Color.WHITE,true);initials.setGravity(Gravity.CENTER);tile.addView(initials,new LinearLayout.LayoutParams(-1,0,1));TextView title=text(name,13,white,true);pad(title,10,0,8,8);tile.addView(title);tile.setOnClickListener(v->detail(name));}}
  int colorFor(String s){return Color.rgb(35+(s.hashCode()&63),45+((s.hashCode()>>5)&55),70+((s.hashCode()>>11)&75));}
  void detail(String name){new AlertDialog.Builder(this).setTitle(name).setMessage("Add this title to your personal watchlist?").setPositiveButton("Add to list",(d,w)->{if(!watch.contains(name))watch.add(name);Toast.makeText(this,"Added to Library",0).show();}).setNegativeButton("Close",null).show();}
  void appsPage(){sectionHeader("Your apps","Installed applications on this TV");LinearLayout grid=col();content.addView(grid);PackageManager pm=getPackageManager();Intent q=new Intent(Intent.ACTION_MAIN);q.addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);List<ResolveInfo> list=pm.queryIntentActivities(q,0);if(list.isEmpty()){q.removeCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);q.addCategory(Intent.CATEGORY_LAUNCHER);list=pm.queryIntentActivities(q,0);}LinearLayout line=null;int i=0;for(ResolveInfo ri:list){if(i%5==0){line=row();grid.addView(line,new LinearLayout.LayoutParams(-1,dp(100)));}LinearLayout item=col();item.setGravity(Gravity.CENTER);item.setFocusable(true);item.setBackground(shape(panel,14));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(86),1);p.setMargins(dp(5),dp(5),dp(5),dp(5));line.addView(item,p);ImageView icon=new ImageView(this);try{icon.setImageDrawable(ri.loadIcon(pm));}catch(Exception e){}item.addView(icon,new LinearLayout.LayoutParams(dp(38),dp(38)));TextView nm=text(ri.loadLabel(pm).toString(),12,white,true);nm.setGravity(Gravity.CENTER);item.addView(nm);item.setOnClickListener(v->{Intent launch=pm.getLaunchIntentForPackage(ri.activityInfo.packageName);if(launch!=null)startActivity(launch);});i++;}}
  void libraryPage(){sectionHeader("Your watchlist","Saved titles on this device");if(watch.isEmpty()){content.addView(text("Your list is empty. Select a movie or show and add it to your list.",16,muted,false));}else for(String s:watch){TextView t=text("▶   "+s,18,white,true);pad(t,18,14,18,14);t.setBackground(shape(panel,12));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(54));p.bottomMargin=dp(8);content.addView(t,p);}}
  void quickSettings(){String[] opts={"Wi-Fi settings","Bluetooth settings","Display settings","Sound settings","Android Settings"};new AlertDialog.Builder(this).setTitle("Quick settings").setItems(opts,(d,w)->{Intent i=new Intent(android.provider.Settings.ACTION_SETTINGS);if(w==0)i=new Intent(android.provider.Settings.ACTION_WIFI_SETTINGS);if(w==1)i=new Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS);if(w==2)i=new Intent(android.provider.Settings.ACTION_DISPLAY_SETTINGS);if(w==3)i=new Intent(android.provider.Settings.ACTION_SOUND_SETTINGS);try{startActivity(i);}catch(Exception e){startActivity(new Intent(android.provider.Settings.ACTION_SETTINGS));}}).show();}
  void tick(){if(clock!=null){clock.setText(new SimpleDateFormat("EEE, dd MMM   h:mm a",Locale.getDefault()).format(new Date()));}handler.postDelayed(this::tick,30000);}
  @Override public boolean onKeyDown(int key,KeyEvent e){if(key==KeyEvent.KEYCODE_MENU){quickSettings();return true;}if(key==KeyEvent.KEYCODE_BACK){if(!tab.equals("For you")){tab="For you";render();return true;}}return super.onKeyDown(key,e);}
}
