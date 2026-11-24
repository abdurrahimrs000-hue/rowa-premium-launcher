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
import android.content.SharedPreferences;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class MainActivity extends Activity {
    private static final int BG = Color.rgb(7, 10, 18);
    private static final int PANEL = Color.rgb(20, 28, 43);
    private static final int PANEL_FOCUS = Color.rgb(45, 69, 105);
    private static final int WHITE = Color.rgb(246, 248, 252);
    private static final int MUTED = Color.rgb(160, 174, 197);
    private final Handler handler = new Handler();
    private TextView clock;
    private LinearLayout root;
    private ScrollView page;
    private SharedPreferences history;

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
        history = getSharedPreferences("recent_apps", MODE_PRIVATE);
        buildHome();
    }

    private int dp(float v) {
        return (int)(v * getResources().getDisplayMetrics().density + 0.5f);
    }

    private GradientDrawable shape(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        return d;
    }

    private TextView label(String s, int size, int color, boolean bold) {
        TextView v = new TextView(this);
        v.setText(s);
        v.setTextSize(size);
        v.setTextColor(color);
        if (bold) v.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        v.setGravity(Gravity.CENTER_VERTICAL);
        return v;
    }

    private LinearLayout column() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    private LinearLayout row() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    private void buildHome() {
        page = new ScrollView(this);
        page.setFillViewport(true);
        page.setBackgroundColor(BG);
        page.setVerticalScrollBarEnabled(false);
        root = column();
        root.setPadding(dp(42), dp(22), dp(42), dp(30));
        page.addView(root);
        setContentView(page);

        LinearLayout top = row();
        LinearLayout brand = row();
        TextView logo = label("ROWA", 25, WHITE, true);
        TextView premium = label("  CINEMA", 12, Color.rgb(137, 184, 255), true);
        brand.addView(logo);
        brand.addView(premium);
        top.addView(brand, new LinearLayout.LayoutParams(0, dp(44), 1));
        clock = label("", 15, WHITE, true);
        top.addView(clock);
        root.addView(top);
        clockTick.run();

        addNavigation();
        addHero();
        addSection("YOUR FAVORITES", "Quick access to your entertainment", getFavoriteApps());
        addSection("RECENTLY OPENED", "Apps launched from ROWA Home", getRecentApps());
        addSection("ALL APPS", "Every compatible app installed on this TV", getAllApps());

        LinearLayout footer = row();
        footer.setGravity(Gravity.CENTER);
        TextView foot = label("ROWA PREMIUM  •  DESIGNED FOR YOUR TV", 10, MUTED, true);
        footer.addView(foot);
        LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(-1, dp(42));
        fp.topMargin = dp(20);
        root.addView(footer, fp);
    }

    private void addNavigation() {
        LinearLayout nav = row();
        nav.setPadding(0, dp(15), 0, dp(2));
        addNavItem(nav, "HOME", true, null);
        addNavItem(nav, "APPS", false, () -> focusSection(2));
        addNavItem(nav, "SETTINGS", false, () -> openSettings());
        root.addView(nav);
    }

    private void addNavItem(LinearLayout nav, String name, boolean selected, Runnable action) {
        TextView item = label(name, 12, selected ? WHITE : MUTED, true);
        item.setGravity(Gravity.CENTER);
        item.setFocusable(true);
        item.setPadding(dp(17), dp(8), dp(17), dp(8));
        item.setBackground(shape(selected ? PANEL_FOCUS : Color.TRANSPARENT, 18));
        item.setOnFocusChangeListener((v, f) -> {
            v.setBackground(shape(f ? PANEL_FOCUS : (selected ? PANEL_FOCUS : Color.TRANSPARENT), 18));
            v.setScaleX(f ? 1.06f : 1f);
            v.setScaleY(f ? 1.06f : 1f);
        });
        if (action != null) item.setOnClickListener(v -> action.run());
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, dp(38));
        p.rightMargin = dp(8);
        nav.addView(item, p);
    }

    private void addHero() {
        LinearLayout hero = column();
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            new int[]{Color.rgb(34, 57, 91), Color.rgb(14, 24, 43), Color.rgb(62, 36, 61)});
        bg.setCornerRadius(dp(24));
        hero.setBackground(bg);
        hero.setPadding(dp(32), dp(24), dp(32), dp(24));
        hero.setFocusable(false);

        TextView eyebrow = label("A BETTER WAY TO WATCH", 11, Color.rgb(173, 204, 255), true);
        hero.addView(eyebrow);
        TextView title = label("Your entertainment.\nOne beautiful home.", 31, WHITE, true);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-1, -2);
        tp.topMargin = dp(9);
        hero.addView(title, tp);
        TextView desc = label("Launch your favorite apps, pick up where you left off, and enjoy a cleaner TV experience.", 14, Color.rgb(205, 215, 231), false);
        LinearLayout.LayoutParams dp1 = new LinearLayout.LayoutParams(-1, -2);
        dp1.topMargin = dp(8);
        hero.addView(desc, dp1);

        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(-1, dp(208));
        hp.topMargin = dp(16);
        root.addView(hero, hp);
    }

    private void addSection(String heading, String subtitle, List<ResolveInfo> apps) {
        LinearLayout header = column();
        TextView h = label(heading, 17, WHITE, true);
        header.addView(h);
        TextView sub = label(subtitle, 11, MUTED, false);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, -2);
        sp.topMargin = dp(2);
        header.addView(sub, sp);
        LinearLayout.LayoutParams sh = new LinearLayout.LayoutParams(-1, -2);
        sh.topMargin = dp(21);
        root.addView(header, sh);

        if (apps.isEmpty()) {
            TextView empty = label("No apps to show yet.", 13, MUTED, false);
            LinearLayout.LayoutParams ep = new LinearLayout.LayoutParams(-1, dp(48));
            root.addView(empty, ep);
            return;
        }

        HorizontalScrollView hsv = new HorizontalScrollView(this);
        hsv.setHorizontalScrollBarEnabled(false);
        LinearLayout cards = row();
        cards.setPadding(dp(4), dp(13), dp(12), dp(14));
        for (ResolveInfo app : apps) cards.addView(appCard(app));
        hsv.addView(cards);
        root.addView(hsv, new LinearLayout.LayoutParams(-1, dp(130)));
    }

    private List<ResolveInfo> queryApps() {
        PackageManager pm = getPackageManager();
        Intent i = new Intent(Intent.ACTION_MAIN);
        i.addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);
        List<ResolveInfo> apps = new ArrayList<>(pm.queryIntentActivities(i, 0));
        if (apps.isEmpty()) {
            Intent fallback = new Intent(Intent.ACTION_MAIN);
            fallback.addCategory(Intent.CATEGORY_LAUNCHER);
            apps = new ArrayList<>(pm.queryIntentActivities(fallback, 0));
        }
        Collections.sort(apps, (a, b) -> a.loadLabel(pm).toString().compareToIgnoreCase(b.loadLabel(pm).toString()));
        return apps;
    }

    private List<ResolveInfo> getAllApps() {
        return queryApps();
    }

    private List<ResolveInfo> getFavoriteApps() {
        List<ResolveInfo> all = queryApps();
        List<ResolveInfo> out = new ArrayList<>();
        String[] preferred = {"youtube", "netflix", "prime", "amazon", "disney", "hotstar", "plex", "tivimate", "iptv", "vlc"};
        for (String key : preferred) {
            for (ResolveInfo app : all) {
                String name = app.loadLabel(getPackageManager()).toString().toLowerCase(Locale.ROOT);
                String pkg = app.activityInfo.packageName.toLowerCase(Locale.ROOT);
                if ((name.contains(key) || pkg.contains(key)) && !contains(out, app.activityInfo.packageName)) out.add(app);
            }
        }
        for (ResolveInfo app : all) {
            if (out.size() >= 10) break;
            if (!contains(out, app.activityInfo.packageName)) out.add(app);
        }
        return out;
    }

    private List<ResolveInfo> getRecentApps() {
        List<ResolveInfo> all = queryApps();
        Set<String> recent = history.getStringSet("packages", new LinkedHashSet<String>());
        List<ResolveInfo> out = new ArrayList<>();
        for (String pkg : recent) {
            for (ResolveInfo app : all) {
                if (app.activityInfo.packageName.equals(pkg) && !contains(out, pkg)) out.add(app);
            }
        }
        return out;
    }

    private boolean contains(List<ResolveInfo> list, String pkg) {
        for (ResolveInfo r : list) if (r.activityInfo.packageName.equals(pkg)) return true;
        return false;
    }

    private View appCard(final ResolveInfo app) {
        LinearLayout card = column();
        card.setGravity(Gravity.CENTER);
        card.setFocusable(true);
        card.setClickable(true);
        card.setBackground(shape(PANEL, 17));
        card.setPadding(dp(10), dp(8), dp(10), dp(8));
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(dp(148), dp(102));
        cp.rightMargin = dp(12);

        ImageView icon = new ImageView(this);
        try { icon.setImageDrawable(app.loadIcon(getPackageManager())); } catch (Exception ignored) {}
        icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        card.addView(icon, new LinearLayout.LayoutParams(dp(43), dp(43)));

        TextView name = label(app.loadLabel(getPackageManager()).toString(), 12, WHITE, true);
        name.setGravity(Gravity.CENTER);
        name.setMaxLines(1);
        LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(-1, -2);
        np.topMargin = dp(7);
        card.addView(name, np);

        card.setOnFocusChangeListener((v, focused) -> {
            v.animate().scaleX(focused ? 1.07f : 1f).scaleY(focused ? 1.07f : 1f).setDuration(120).start();
            v.setBackground(shape(focused ? PANEL_FOCUS : PANEL, 17));
        });
        card.setOnClickListener(v -> launchApp(app));
        card.setContentDescription(app.loadLabel(getPackageManager()).toString());
        card.setLayoutParams(cp);
        return card;
    }

    private void launchApp(ResolveInfo app) {
        String pkg = app.activityInfo.packageName;
        LinkedHashSet<String> updated = new LinkedHashSet<>();
        updated.add(pkg);
        updated.addAll(history.getStringSet("packages", new LinkedHashSet<String>()));
        while (updated.size() > 8) updated.remove(updated.iterator().next());
        history.edit().putStringSet("packages", updated).apply();
        try {
            Intent launch = getPackageManager().getLaunchIntentForPackage(pkg);
            if (launch == null) {
                launch = new Intent(Intent.ACTION_MAIN);
                launch.addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);
                launch.setPackage(pkg);
            }
            if (launch != null) startActivity(launch);
        } catch (Exception ignored) {}
    }

    private void focusSection(int index) {
        if (page != null) page.post(() -> page.smoothScrollTo(0, dp(index == 2 ? 620 : 0)));
    }

    private void openSettings() {
        try {
            startActivity(new Intent(android.provider.Settings.ACTION_SETTINGS));
        } catch (Exception ignored) {
            try { startActivity(new Intent(android.provider.Settings.ACTION_WIRELESS_SETTINGS)); } catch (Exception ignoredAgain) {}
        }
    }

    @Override protected void onResume() {
        super.onResume();
        if (root != null) {
            // Refresh the recent-app row when returning from an app.
            buildHome();
        }
    }

    @Override protected void onDestroy() {
        handler.removeCallbacks(clockTick);
        super.onDestroy();
    }
}
