package com.rowa.premiumlauncher;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {
    private final int BG = Color.rgb(9, 13, 22);
    private final int PANEL = Color.rgb(23, 31, 47);
    private final int TEXT = Color.rgb(244, 247, 255);
    private final int MUTED = Color.rgb(164, 177, 199);
    private final Handler handler = new Handler();
    private TextView clock;
    private final Runnable clockTick = new Runnable() {
        @Override public void run() {
            if (clock != null) {
                String d = new SimpleDateFormat("EEE, dd MMM", Locale.getDefault()).format(new Date());
                String t = new SimpleDateFormat("hh:mm a", Locale.getDefault()).format(new Date());
                clock.setText(d + "   •   " + t);
                handler.postDelayed(this, 30000);
            }
        }
    };

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION |
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
        buildHome();
    }

    private int dp(float v) { return (int)(v * getResources().getDisplayMetrics().density + 0.5f); }
    private GradientDrawable shape(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color); d.setCornerRadius(dp(radius)); return d;
    }
    private TextView text(String s, int size, int color, boolean bold) {
        TextView v = new TextView(this); v.setText(s); v.setTextSize(size); v.setTextColor(color);
        if (bold) v.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        v.setGravity(Gravity.CENTER_VERTICAL); return v;
    }
    private LinearLayout column() {
        LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); return l;
    }
    private LinearLayout row() {
        LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL); return l;
    }
    private void buildHome() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true); scroll.setBackgroundColor(BG);
        LinearLayout root = column(); root.setPadding(dp(34), dp(20), dp(34), dp(28));
        scroll.addView(root); setContentView(scroll);

        LinearLayout top = row();
        TextView brand = text("ROWA", 23, TEXT, true);
        TextView sub = text("  PREMIUM", 12, MUTED, true);
        LinearLayout brandWrap = row(); brandWrap.addView(brand); brandWrap.addView(sub);
        top.addView(brandWrap, new LinearLayout.LayoutParams(0, dp(42), 1));
        clock = text("", 15, TEXT, true); top.addView(clock);
        root.addView(top); clockTick.run();

        LinearLayout hero = column();
        GradientDrawable heroBg = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            new int[]{Color.rgb(35,54,83), Color.rgb(18,28,47), Color.rgb(65,38,66)});
        heroBg.setCornerRadius(dp(22)); hero.setBackground(heroBg);
        hero.setPadding(dp(30), dp(24), dp(30), dp(24));
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(-1, dp(205));
        hp.topMargin = dp(22); root.addView(hero, hp);
        TextView tag = text("YOUR ENTERTAINMENT HUB", 11, Color.rgb(174,205,255), true);
        hero.addView(tag);
        TextView title = text("Everything you love.\nAll in one place.", 29, TEXT, true);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-1, -2); tp.topMargin = dp(10); hero.addView(title,tp);
        TextView desc = text("Open your favorite streaming apps from one simple home screen.", 14, MUTED, false);
        LinearLayout.LayoutParams dp1 = new LinearLayout.LayoutParams(-1,-2); dp1.topMargin=dp(8); hero.addView(desc,dp1);

        addSection(root, "Quick launch", "Your streaming apps", getApps(true));
        addSection(root, "All apps", "Installed on this TV", getApps(false));

        TextView footer = text("ROWA PREMIUM LAUNCHER  •  Made for TV remote", 11, MUTED, false);
        footer.setGravity(Gravity.CENTER); LinearLayout.LayoutParams fp=new LinearLayout.LayoutParams(-1,dp(40)); fp.topMargin=dp(18); root.addView(footer,fp);
    }

    private List<ResolveInfo> getApps(boolean favorites) {
        PackageManager pm = getPackageManager();
        Intent leanback = new Intent(Intent.ACTION_MAIN); leanback.addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);
        List<ResolveInfo> apps = new ArrayList<>(pm.queryIntentActivities(leanback,0));
        if (apps.isEmpty()) {
            Intent launch = new Intent(Intent.ACTION_MAIN); launch.addCategory(Intent.CATEGORY_LAUNCHER);
            apps = new ArrayList<>(pm.queryIntentActivities(launch,0));
        }
        final List<ResolveInfo> source = apps;
        Collections.sort(source, new Comparator<ResolveInfo>() {
            @Override public int compare(ResolveInfo a, ResolveInfo b) {
                return a.loadLabel(pm).toString().compareToIgnoreCase(b.loadLabel(pm).toString());
            }
        });
        if (!favorites) return source;
        String[] priority = {"netflix","youtube","prime","amazon","disney","hotstar","plex","tivimate","iptv","vlc"};
        List<ResolveInfo> result = new ArrayList<>();
        for (String p : priority) for (ResolveInfo a : source) {
            String label = a.loadLabel(pm).toString().toLowerCase(Locale.ROOT);
            String pkg = a.activityInfo.packageName.toLowerCase(Locale.ROOT);
            if ((label.contains(p) || pkg.contains(p)) && !containsPackage(result,a.activityInfo.packageName)) result.add(a);
        }
        for (ResolveInfo a : source) if (result.size()<8 && !containsPackage(result,a.activityInfo.packageName)) result.add(a);
        return result;
    }
    private boolean containsPackage(List<ResolveInfo> list, String pkg) {
        for (ResolveInfo r:list) if (r.activityInfo.packageName.equals(pkg)) return true;
        return false;
    }
    private void addSection(LinearLayout root, String heading, String subtitle, List<ResolveInfo> apps) {
        LinearLayout header = row();
        LinearLayout labels = column();
        labels.addView(text(heading,20,TEXT,true));
        labels.addView(text(subtitle,11,MUTED,false));
        header.addView(labels);
        LinearLayout.LayoutParams sh = new LinearLayout.LayoutParams(-1,-2); sh.topMargin=dp(22); root.addView(header,sh);
        HorizontalScrollView hsv = new HorizontalScrollView(this); hsv.setHorizontalScrollBarEnabled(false);
        LinearLayout cards = row(); cards.setPadding(dp(3),dp(12),dp(8),dp(12));
        for (ResolveInfo app : apps) cards.addView(appCard(app));
        hsv.addView(cards); root.addView(hsv,new LinearLayout.LayoutParams(-1,dp(112)));
        if (apps.isEmpty()) {
            TextView empty=text("No compatible TV apps found.",13,MUTED,false);
            root.addView(empty);
        }
    }
    private View appCard(final ResolveInfo app) {
        LinearLayout card = column(); card.setGravity(Gravity.CENTER);
        card.setFocusable(true); card.setClickable(true); card.setBackground(shape(PANEL,16));
        card.setPadding(dp(10),dp(8),dp(10),dp(8));
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(dp(142),dp(88)); cp.rightMargin=dp(12);
        ImageView icon = new ImageView(this);
        try { icon.setImageDrawable(app.loadIcon(getPackageManager())); } catch(Exception ignored) {}
        card.addView(icon,new LinearLayout.LayoutParams(dp(38),dp(38)));
        TextView label=text(app.loadLabel(getPackageManager()).toString(),12,TEXT,true);
        label.setGravity(Gravity.CENTER); label.setMaxLines(1);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2); lp.topMargin=dp(5); card.addView(label,lp);
        card.setOnFocusChangeListener((v,focused)->{
            v.setScaleX(focused?1.08f:1f); v.setScaleY(focused?1.08f:1f);
            v.setBackground(shape(focused?Color.rgb(49,76,116):PANEL,16));
        });
        card.setOnClickListener(v->{
            try {
                Intent launch=getPackageManager().getLaunchIntentForPackage(app.activityInfo.packageName);
                if(launch==null) { launch=new Intent(Intent.ACTION_MAIN); launch.addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER); launch.setPackage(app.activityInfo.packageName); }
                if(launch!=null) startActivity(launch);
            } catch(Exception ignored) {}
        });
        card.setContentDescription(app.loadLabel(getPackageManager()).toString());
        card.setLayoutParams(cp);
        return card;
    }
    @Override protected void onDestroy() { handler.removeCallbacks(clockTick); super.onDestroy(); }
}
