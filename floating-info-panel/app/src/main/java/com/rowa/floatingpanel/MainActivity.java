package com.rowa.floatingpanel;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.*;

public class MainActivity extends Activity {
    private android.content.SharedPreferences prefs;
    private int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+.5f);}
    private LinearLayout page;
    private TextView label(String s){TextView t=new TextView(this);t.setText(s);t.setTextColor(0xffe8eef8);t.setTextSize(16);t.setPadding(0,dp(10),0,dp(4));return t;}
    private void line(){View v=new View(this);v.setBackgroundColor(0xff26364c);page.addView(v,new LinearLayout.LayoutParams(-1,dp(1)));}
    private void toggle(String title,String key,boolean def){Switch s=new Switch(this);s.setText(title);s.setTextColor(Color.WHITE);s.setTextSize(16);s.setPadding(0,dp(8),0,dp(8));s.setChecked(prefs.getBoolean(key,def));s.setOnCheckedChangeListener((b,on)->prefs.edit().putBoolean(key,on).apply());page.addView(s);}
    private void save(String k,Object v){prefs.edit().putString(k,String.valueOf(v)).apply(); if(k.equals("autostart"))return; }
    private void choice(String title,String key,String[] values,String def){page.addView(label(title));Spinner sp=new Spinner(this);ArrayAdapter<String>a=new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,values);sp.setAdapter(a);String cur=prefs.getString(key,def);int ix=0;for(int i=0;i<values.length;i++)if(values[i].equals(cur))ix=i;sp.setSelection(ix);sp.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onNothingSelected(android.widget.AdapterView<?>p){}public void onItemSelected(android.widget.AdapterView<?>p,View v,int pos,long id){save(key,values[pos]);}});page.addView(sp);}
    private void slider(String title,String key,int min,int max,int def){page.addView(label(title));SeekBar b=new SeekBar(this);b.setMax(max-min);b.setProgress(prefs.getInt(key,def)-min);TextView val=label(String.valueOf(b.getProgress()+min));page.addView(b);page.addView(val);b.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){}public void onProgressChanged(SeekBar s,int p,boolean u){val.setText(String.valueOf(p+min));if(u)prefs.edit().putInt(key,p+min).apply();}});}
    private TextView button(String text,Runnable r){TextView t=new TextView(this);t.setText(text);t.setTextColor(Color.WHITE);t.setTextSize(17);t.setGravity(Gravity.CENTER);t.setPadding(dp(14),dp(13),dp(14),dp(13));GradientDrawable d=new GradientDrawable();d.setColor(0xff174a80);d.setCornerRadius(dp(10));t.setBackground(d);t.setFocusable(true);t.setOnClickListener(v->r.run());return t;}
    @Override public void onCreate(Bundle b){super.onCreate(b);prefs=getSharedPreferences("panel",MODE_PRIVATE);getWindow().getDecorView().setBackgroundColor(0xff08111f);page=new LinearLayout(this);page.setOrientation(1);page.setPadding(dp(24),dp(18),dp(24),dp(24));ScrollView sc=new ScrollView(this);sc.addView(page);
        TextView h=label("ROWA  •  FLOATING INFO PANEL");h.setTextSize(22);page.addView(h);page.addView(label("Compact single-line overlay settings"));
        toggle("Clock দেখাবে","clock",true);toggle("Date দেখাবে","date",true);toggle("Weather দেখাবে","weather",true);toggle("Internet speed দেখাবে","speed",true);line();
        slider("Font size (10–24 sp)","fontsize",10,24,13);
        choice("Font style","font",new String[]{"Default","Sans","Serif","Monospace"},"Default");
        choice("Text color","textcolor",new String[]{"White","Warm White","Cyan","Green","Yellow"},"White");
        toggle("Bold text","bold",false);
        slider("Text opacity (20–100%)","textalpha",20,100,90);
        slider("Background opacity (0 = transparent)","bgalpha",0,35,0);
        choice("Speed unit","unit",new String[]{"Mbps","MB/s"},"Mbps");
        choice("Bar position","position",new String[]{"Top right","Top left","Bottom right","Bottom left"},"Top right");
        page.addView(label("নেট স্পিড: Upload + Download traffic-এর সম্মিলিত live rate।"));
        page.addView(button("START / APPLY PANEL",()->startPanel()));
        page.addView(space());
        page.addView(button("STOP PANEL",()->stopService(new Intent(this,OverlayService.class))));
        page.addView(space());
        page.addView(button("OVERLAY PERMISSION",()->{if(Build.VERSION.SDK_INT>=23)startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:"+getPackageName())));}));
        TextView note=label("টিভি চালু হলে auto-start চেষ্টা করবে। ROWA firmware-এর battery/background restriction থাকলে সেটিংস থেকে অনুমতি দিতে হতে পারে।");note.setTextSize(13);page.addView(note);setContentView(sc);
    }
    private View space(){View v=new View(this);v.setLayoutParams(new LinearLayout.LayoutParams(1,dp(12)));return v;}
    private void startPanel(){if(Build.VERSION.SDK_INT>=23&&!Settings.canDrawOverlays(this)){startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())));return;}Intent i=new Intent(this,OverlayService.class);if(Build.VERSION.SDK_INT>=26)startForegroundService(i);else startService(i);}
}