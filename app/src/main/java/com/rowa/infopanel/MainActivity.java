package com.rowa.infopanel;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.graphics.Color;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import android.content.SharedPreferences;

public class MainActivity extends Activity {
    SharedPreferences p;
    EditText location;
    SeekBar size;
    Spinner corner;
    TextView status;
    String[] corners={"Top left","Top center","Top right","Bottom left","Bottom center","Bottom right"};
    int dp(float n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
    TextView label(String s,int z){TextView t=new TextView(this);t.setText(s);t.setTextColor(Color.WHITE);t.setTextSize(z);return t;}
    @Override public void onCreate(Bundle b){super.onCreate(b);p=getSharedPreferences("panel",0);build();}
    void build(){
        ScrollView sc=new ScrollView(this);sc.setBackgroundColor(Color.rgb(10,14,22));
        LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(24),dp(18),dp(24),dp(24));sc.addView(root);
        TextView title=label("ROWA  •  INFO PANEL",23);title.setTypeface(null,1);root.addView(title);
        TextView sub=label("A minimal floating display for your TV",13);sub.setTextColor(0xffaab6ca);root.addView(sub);
        status=label("",13);status.setPadding(0,dp(12),0,dp(4));root.addView(status);
        addLabel(root,"Weather location");location=new EditText(this);location.setSingleLine(true);location.setText(p.getString("location","Savar"));location.setTextColor(Color.WHITE);location.setTextSize(16);location.setHint("City, e.g. Savar");location.setFocusable(true);root.addView(location,new LinearLayout.LayoutParams(-1,dp(48)));
        addLabel(root,"Panel position");corner=new Spinner(this);corner.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,corners));corner.setSelection(p.getInt("corner",2));corner.setFocusable(true);root.addView(corner,new LinearLayout.LayoutParams(-1,dp(44)));
        addLabel(root,"Text size");size=new SeekBar(this);size.setMax(12);size.setProgress(p.getInt("size",2));size.setFocusable(true);root.addView(size);
        CheckBox weather=check(root,"Show weather and animated icon",p.getBoolean("weather",true));
        CheckBox speed=check(root,"Show download speed",p.getBoolean("speed",true));
        CheckBox clock=check(root,"Show clock",p.getBoolean("clock",true));
        Button save=button("SAVE SETTINGS");root.addView(save);save.setOnClickListener(v->{p.edit().putString("location",location.getText().toString().trim()).putInt("corner",corner.getSelectedItemPosition()).putInt("size",size.getProgress()).putBoolean("weather",weather.isChecked()).putBoolean("speed",speed.isChecked()).putBoolean("clock",clock.isChecked()).apply();sendUpdate();status.setText("Settings saved.");});
        Button start=button("START FLOATING PANEL");root.addView(start);start.setOnClickListener(v->startPanel());
        Button stop=button("STOP FLOATING PANEL");root.addView(stop);stop.setOnClickListener(v->{stopService(new Intent(this,FloatingPanelService.class));status.setText("Panel stopped.");});
        Button usage=button("TODAY'S DATA USAGE");root.addView(usage);usage.setOnClickListener(v->{long bytes=p.getLong("today_bytes",0);String day=p.getString("usage_day","");String today=new java.text.SimpleDateFormat("yyyy-MM-dd",java.util.Locale.US).format(new java.util.Date());if(!today.equals(day))bytes=0;new AlertDialog.Builder(this).setTitle("Today's data usage").setMessage(String.format(java.util.Locale.US,"%.2f MB\\n\\nThis is an estimate counted while the panel service is running. Android TV does not expose complete device-wide daily usage to ordinary apps without special system access.",bytes/1048576.0)).setPositiveButton("OK",null).show();});
        TextView note=label("Allow Display over other apps when asked. Weather updates over the internet. The panel has no solid colour block, so it won't cover your TV content.",12);note.setTextColor(0xffaab6ca);note.setPadding(0,dp(14),0,0);root.addView(note);
        setContentView(sc);status.setText(Settings.canDrawOverlays(this)?"Overlay permission: allowed":"Overlay permission: required");
    }
    void addLabel(LinearLayout r,String s){TextView t=label(s,14);t.setTypeface(null,1);t.setPadding(0,dp(14),0,dp(4));r.addView(t);}
    CheckBox check(LinearLayout r,String s,boolean val){CheckBox c=new CheckBox(this);c.setText(s);c.setTextColor(Color.WHITE);c.setTextSize(14);c.setChecked(val);c.setFocusable(true);r.addView(c);return c;}
    Button button(String s){Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setFocusable(true);return b;}
    void startPanel(){if(!Settings.canDrawOverlays(this)){startActivityForResult(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())),50);return;}saveAndStart();}
    void saveAndStart(){p.edit().putString("location",location.getText().toString().trim()).putInt("corner",corner.getSelectedItemPosition()).putInt("size",size.getProgress()).apply();Intent i=new Intent(this,FloatingPanelService.class);if(Build.VERSION.SDK_INT>=26)startForegroundService(i);else startService(i);status.setText("Floating panel is running.");}
    void sendUpdate(){sendBroadcast(new Intent(FloatingPanelService.ACTION_UPDATE).setPackage(getPackageName()));}
    @Override protected void onActivityResult(int r,int c,Intent d){super.onActivityResult(r,c,d);if(r==50){if(Settings.canDrawOverlays(this))saveAndStart();else status.setText("Overlay permission was not granted.");}}
}