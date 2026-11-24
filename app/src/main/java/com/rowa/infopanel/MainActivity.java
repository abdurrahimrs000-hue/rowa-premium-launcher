package com.rowa.infopanel;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import android.content.SharedPreferences;

public class MainActivity extends Activity {
    SharedPreferences p;
    EditText location;
    SeekBar size,alpha;
    Spinner corner;
    TextView sizeValue,alphaValue,status;
    String[] corners={"Top left","Top center","Top right","Bottom left","Bottom center","Bottom right"};
    @Override public void onCreate(Bundle b){super.onCreate(b);p=getSharedPreferences("panel",0);build();}
    int dp(float n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
    TextView label(String s,int z){TextView t=new TextView(this);t.setText(s);t.setTextColor(Color.WHITE);t.setTextSize(z);return t;}
    void build(){
        ScrollView sc=new ScrollView(this);sc.setBackgroundColor(Color.rgb(13,18,29));sc.setFocusable(false);sc.setDescendantFocusability(ViewGroup.FOCUS_AFTER_DESCENDANTS);
        LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(28),dp(20),dp(28),dp(30));root.setFocusable(false);sc.addView(root);
        TextView title=label("ROWA FLOATING INFO PANEL",25);title.setTypeface(null,1);root.addView(title);
        TextView sub=label("Clock • Date • Weather • Live network speed",15);sub.setTextColor(0xffaab6ca);root.addView(sub);
        status=label("",14);status.setPadding(0,dp(12),0,dp(8));root.addView(status);
        addLabel(root,"Weather location");
        location=new EditText(this);location.setSingleLine(true);location.setText(p.getString("location","Savar"));location.setTextColor(Color.WHITE);location.setHintTextColor(0xff8895aa);location.setHint("e.g. Savar");location.setTextSize(17);location.setFocusable(true);location.setFocusableInTouchMode(true);root.addView(location,new LinearLayout.LayoutParams(-1,dp(52)));
        addLabel(root,"Panel position");
        corner=new Spinner(this);ArrayAdapter<String> ad=new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,corners);corner.setAdapter(ad);corner.setSelection(p.getInt("corner",2));corner.setFocusable(true);corner.setFocusableInTouchMode(true);root.addView(corner,new LinearLayout.LayoutParams(-1,dp(48)));
        addLabel(root,"Font size");
        size=new SeekBar(this);size.setMax(24);size.setProgress(p.getInt("size",8));size.setFocusable(true);size.setFocusableInTouchMode(true);root.addView(size);sizeValue=label("",14);root.addView(sizeValue);size.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar s,int v,boolean u){sizeValue.setText((12+v)+" sp");}public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){}});
        addLabel(root,"Transparency");
        alpha=new SeekBar(this);alpha.setMax(90);alpha.setProgress(p.getInt("alpha",25));alpha.setFocusable(true);alpha.setFocusableInTouchMode(true);root.addView(alpha);alphaValue=label("",14);root.addView(alphaValue);alpha.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar s,int v,boolean u){alphaValue.setText((100-v)+"% opacity");}public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){}});
        sizeValue.setText((12+size.getProgress())+" sp");alphaValue.setText((100-alpha.getProgress())+"% opacity");
        CheckBox showWeather=check(root,"Show weather",p.getBoolean("weather",true));
        CheckBox showSpeed=check(root,"Show network speed",p.getBoolean("speed",true));
        CheckBox showDate=check(root,"Show date and weekday",p.getBoolean("date",true));
        CheckBox showSeconds=check(root,"Show seconds",p.getBoolean("seconds",true));
        Button save=button("SAVE SETTINGS");root.addView(save);save.setOnClickListener(v->{p.edit().putString("location",location.getText().toString().trim()).putInt("corner",corner.getSelectedItemPosition()).putInt("size",size.getProgress()).putInt("alpha",alpha.getProgress()).putBoolean("weather",showWeather.isChecked()).putBoolean("speed",showSpeed.isChecked()).putBoolean("date",showDate.isChecked()).putBoolean("seconds",showSeconds.isChecked()).apply();sendUpdate();Toast.makeText(this,"Settings saved",0).show();});
        Button start=button("START FLOATING PANEL");root.addView(start);start.setOnClickListener(v->startPanel());
        Button stop=button("STOP FLOATING PANEL");root.addView(stop);stop.setOnClickListener(v->{stopService(new Intent(this,FloatingPanelService.class));status.setText("Panel stopped.");});
        TextView note=label("Tip: allow “Display over other apps” once. Drag the panel with a mouse/touch to move it. Weather uses the entered city name. Network speed shows total TV traffic.",13);note.setTextColor(0xffaab6ca);note.setPadding(0,dp(18),0,0);root.addView(note);
        setContentView(sc);status.setText(Settings.canDrawOverlays(this)?"Overlay permission: allowed":"Overlay permission: required");sc.post(()->location.requestFocus());
        root.setFocusable(true);
    }
    void addLabel(LinearLayout r,String s){TextView t=label(s,16);t.setTypeface(null,1);t.setPadding(0,dp(18),0,dp(5));r.addView(t);}
    CheckBox check(LinearLayout r,String s,boolean val){CheckBox c=new CheckBox(this);c.setText(s);c.setTextColor(Color.WHITE);c.setTextSize(16);c.setChecked(val);c.setFocusable(true);c.setFocusableInTouchMode(true);c.setMinHeight(dp(48));r.addView(c);return c;}
    android.graphics.drawable.GradientDrawable makeButtonBg(int color){android.graphics.drawable.GradientDrawable d=new android.graphics.drawable.GradientDrawable();d.setColor(color);d.setCornerRadius(dp(10));return d;}
    Button button(String s){Button b=new Button(this);b.setText(s);b.setTextSize(15);b.setAllCaps(false);b.setFocusable(true);b.setFocusableInTouchMode(true);b.setBackground(makeButtonBg(Color.rgb(38,52,72)));b.setOnFocusChangeListener((v,f)->v.setBackground(makeButtonBg(f?Color.rgb(65,105,153):Color.rgb(38,52,72))));return b;}
    void startPanel(){
        if(!Settings.canDrawOverlays(this)){Intent i=new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:"+getPackageName()));startActivityForResult(i,50);return;}
        saveAndStart();
    }
    void saveAndStart(){p.edit().putString("location",location.getText().toString().trim()).putInt("corner",corner.getSelectedItemPosition()).putInt("size",size.getProgress()).putInt("alpha",alpha.getProgress()).apply();Intent i=new Intent(this,FloatingPanelService.class);if(Build.VERSION.SDK_INT>=26)startForegroundService(i);else startService(i);status.setText("Floating panel is running.");}
    void sendUpdate(){sendBroadcast(new Intent(FloatingPanelService.ACTION_UPDATE).setPackage(getPackageName()));}
    @Override protected void onActivityResult(int r,int c,Intent d){super.onActivityResult(r,c,d);if(r==50){if(Settings.canDrawOverlays(this))saveAndStart();else status.setText("Overlay permission was not granted.");}}
}
