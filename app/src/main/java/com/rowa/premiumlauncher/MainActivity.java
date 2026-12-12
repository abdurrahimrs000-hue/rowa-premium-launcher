package com.rowa.premiumlauncher;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.TrafficStats;
import android.os.Bundle;
import android.os.Handler;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.*;

import java.text.SimpleDateFormat;
import java.util.*;

public class MainActivity extends Activity {
    private final int BG=0xFF080D18, PANEL=0xFF151E30, TEXT=0xFFF4F7FC, MUTED=0xFF9EACC2, ACCENT=0xFF6EA8FF;
    private LinearLayout root, appGrid, favoriteRow, recentRow;
    private SharedPreferences prefs;
    private final Handler handler=new Handler();
    private long lastRx=-1, lastTime=0;
    private TextView clock, network;
    private final Runnable ticker=new Runnable(){ public void run(){ updateStatus(); handler.postDelayed(this,1000); }};

    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN,WindowManager.LayoutParams.FLAG_FULLSCREEN);
        getWindow().getDecorView().setSystemUiVisibility(5894|1024|512);
        prefs=getSharedPreferences("rowa_home",MODE_PRIVATE);
        buildUi();
        handler.post(ticker);
    }
    @Override protected void onDestroy(){ handler.removeCallbacks(ticker); super.onDestroy(); }

    private GradientDrawable shape(int color,int radius){
        GradientDrawable d=new GradientDrawable(); d.setColor(color); d.setCornerRadius(radius); return d;
    }
    private TextView text(String s,int size,int color,boolean bold){
        TextView t=new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color);
        if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD); return t;
    }
    private LinearLayout row(){ LinearLayout l=new LinearLayout(this); l.setOrientation(LinearLayout.HORIZONTAL); l.setGravity(Gravity.CENTER_VERTICAL); return l; }
    private void buildUi(){
        ScrollView scroll=new ScrollView(this); scroll.setFillViewport(true); scroll.setBackgroundColor(BG);
        root=new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setPadding(48,28,48,38); scroll.addView(root);
        LinearLayout top=row();
        TextView brand=text("ROWA  /  CINEMA HOME",22,TEXT,true); top.addView(brand,new LinearLayout.LayoutParams(0,-2,1));
        clock=text("",16,TEXT,true); top.addView(clock); root.addView(top);
        TextView sub=text("YOUR ENTERTAINMENT, ONE PLACE",11,MUTED,true); sub.setPadding(0,5,0,22); root.addView(sub);

        LinearLayout hero=new LinearLayout(this); hero.setOrientation(LinearLayout.VERTICAL); hero.setPadding(30,24,30,24);
        hero.setBackground(shape(0xFF1A2942,22));
        TextView tag=text("FEATURED  •  CINEMA COLLECTION",12,0xFF9CC5FF,true); hero.addView(tag);
        TextView title=text("A better way to watch.",32,TEXT,true); title.setPadding(0,12,0,4); hero.addView(title);
        TextView desc=text("Open your apps, jump back in, and enjoy your TV.",15,0xFFD3DDED,false); hero.addView(desc);
        Button all=button("OPEN ALL APPS"); all.setOnClickListener(v->{ if(appGrid.getChildCount()>0) appGrid.getChildAt(0).requestFocus(); }); 
        LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-2,54); bp.topMargin=18; hero.addView(all,bp);
        root.addView(hero);

        section("FAVORITES"); favoriteRow=row(); root.addView(favoriteRow);
        section("RECENTLY USED"); recentRow=row(); root.addView(recentRow);
        section("YOUR APPS"); appGrid=new LinearLayout(this); appGrid.setOrientation(LinearLayout.VERTICAL); root.addView(appGrid);
        TextView footer=text("SETTINGS & TV CONTROLS",12,MUTED,true); footer.setPadding(0,24,0,8); root.addView(footer);
        Button refresh=button("REFRESH APPS"); refresh.setOnClickListener(v->loadApps()); root.addView(refresh,new LinearLayout.LayoutParams(-2,50));
        setContentView(scroll); loadApps();
    }
    private void section(String s){ TextView t=text(s,14,TEXT,true); t.setPadding(0,25,0,12); root.addView(t); }
    private Button button(String s){
        Button b=new Button(this); b.setText(s); b.setTextColor(TEXT); b.setTextSize(13); b.setAllCaps(false);
        b.setBackground(shape(0xFF263B5C,14)); b.setFocusable(true); b.setFocusableInTouchMode(true);
        b.setPadding(18,4,18,4); return b;
    }
    private void loadApps(){
        appGrid.removeAllViews(); favoriteRow.removeAllViews(); recentRow.removeAllViews();
        PackageManager pm=getPackageManager(); Intent query=new Intent(Intent.ACTION_MAIN); query.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> list=pm.queryIntentActivities(query,0);
        Collections.sort(list,(a,b)->String.valueOf(a.loadLabel(pm)).compareToIgnoreCase(String.valueOf(b.loadLabel(pm))));
        Set<String> fav=prefs.getStringSet("favorites",new HashSet<>());
        String recent=prefs.getString("recent","");
        for(ResolveInfo ri:list){
            String pkg=ri.activityInfo.packageName, name=String.valueOf(ri.loadLabel(pm));
            if(pkg.equals(getPackageName())) continue;
            Button tile=button("▣   "+name); tile.setGravity(Gravity.CENTER_VERTICAL|Gravity.LEFT);
            tile.setCompoundDrawablePadding(12);
            try{ tile.setCompoundDrawablesWithIntrinsicBounds(ri.loadIcon(pm),null,null,null); }catch(Exception ignored){}
            tile.setOnClickListener(v->launch(pkg,ri.activityInfo.name));
            tile.setOnLongClickListener(v->{ toggleFavorite(pkg); Toast.makeText(this,"Favorite updated",Toast.LENGTH_SHORT).show(); loadApps(); return true; });
            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,62,1); p.setMargins(0,0,12,10);
            if(appGrid.getChildCount()==0 || ((LinearLayout)appGrid.getChildAt(appGrid.getChildCount()-1)).getChildCount()>=4){
                LinearLayout line=row(); appGrid.addView(line);
            }
            ((LinearLayout)appGrid.getChildAt(appGrid.getChildCount()-1)).addView(tile,p);
            if(fav.contains(pkg)) addSmall(favoriteRow,name,pkg,ri.activityInfo.name);
            if(pkg.equals(recent)) addSmall(recentRow,name,pkg,ri.activityInfo.name);
        }
        if(favoriteRow.getChildCount()==0) favoriteRow.addView(text("Hold an app tile to add it here.",13,MUTED,false));
        if(recentRow.getChildCount()==0) recentRow.addView(text("Your recently opened app will appear here.",13,MUTED,false));
        if(list.isEmpty()) appGrid.addView(text("No launchable apps found.",14,MUTED,false));
    }
    private void addSmall(LinearLayout parent,String name,String pkg,String cls){
        Button b=button(name); LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-2,52); p.setMargins(0,0,10,0);
        parent.addView(b,p); b.setOnClickListener(v->launch(pkg,cls));
    }
    private void toggleFavorite(String pkg){
        Set<String> s=new HashSet<>(prefs.getStringSet("favorites",new HashSet<>()));
        if(s.contains(pkg))s.remove(pkg);else s.add(pkg); prefs.edit().putStringSet("favorites",s).apply();
    }
    private void launch(String pkg,String cls){
        try{ Intent i=new Intent(Intent.ACTION_MAIN); i.setClassName(pkg,cls); i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); startActivity(i); prefs.edit().putString("recent",pkg).apply(); }
        catch(Exception e){ Toast.makeText(this,"Could not open this app",Toast.LENGTH_SHORT).show(); }
    }
    private void updateStatus(){
        if(clock!=null) clock.setText(new SimpleDateFormat("EEE, dd MMM  •  hh:mm a",Locale.getDefault()).format(new Date()));
        long now=System.currentTimeMillis(), rx=TrafficStats.getTotalRxBytes();
        if(network==null){ network=text("",12,MUTED,false); }
        if(lastRx>=0 && now>lastTime){ long speed=Math.max(0,(rx-lastRx)*1000/(now-lastTime)); }
        lastRx=rx; lastTime=now;
    }
    @Override public boolean onKeyDown(int key,KeyEvent event){
        if(key==KeyEvent.KEYCODE_MENU){ loadApps(); return true; }
        return super.onKeyDown(key,event);
    }
}