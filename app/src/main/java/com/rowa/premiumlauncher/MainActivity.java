package com.rowa.premiumlauncher;

import android.app.Activity;
import android.app.role.RoleManager;
import android.os.Bundle;
import android.os.Handler;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import android.content.SharedPreferences;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private static final int BG = Color.rgb(10, 12, 19);
    private static final int WHITE = Color.rgb(250, 250, 252);
    private static final int MUTED = Color.rgb(190, 195, 207);
    private final Handler handler = new Handler();
    private final ExecutorService images = Executors.newFixedThreadPool(4);
    private SharedPreferences prefs;
    private LinearLayout root, heroContent, tabRow;
    private ScrollView page;
    private TextView dateClock, heroTitle, heroDescription;
    private ImageView heroImage;
    private int heroIndex = 0;
    private boolean destroyed = false;
    private static final int REQUEST_HOME_ROLE = 4102;

    private static class Feature {
        String title, subtitle, overview, image, year, genre;
        Feature(String t,String s,String o,String i,String y,String g) {
            title=t; subtitle=s; overview=o; image=i; year=y; genre=g;
        }
    }

    private final Feature[] features = new Feature[] {
        new Feature("DUNE: PART TWO","THE DESERT IS CALLING","Paul Atreides unites with Chani and the Fremen while seeking revenge against the conspirators who destroyed his family.","https://image.tmdb.org/t/p/original/xOMo8BRK7PfcJv9JCnx7s5hj0PX.jpg","2024","SCI-FI  •  ADVENTURE"),
        new Feature("INTERSTELLAR","GO BEYOND THE UNKNOWN","A team of explorers travels beyond this galaxy to discover whether mankind has a future among the stars.","https://image.tmdb.org/t/p/original/gEU2QniE6E77NI6lCU6MxlNBvIx.jpg","2014","SCI-FI  •  DRAMA"),
        new Feature("SPIDER-MAN: ACROSS THE SPIDER-VERSE","ENTER THE MULTIVERSE","Miles Morales swings into a multiverse of possibilities in an extraordinary animated adventure.","https://image.tmdb.org/t/p/original/8Vt6mWEReuy4Of61Lnj5Xjrg8c.jpg","2023","ANIMATION  •  ACTION")
    };

    private static class Movie {
        String title, year, tag, image;
        Movie(String t,String y,String g,String i){title=t;year=y;tag=g;image=i;}
    }

    private final Movie[] trending = {
        new Movie("Oppenheimer","2023","DRAMA","https://image.tmdb.org/t/p/w500/ptpr0kGAckfQkJeJIt8st5dglvd.jpg"),
        new Movie("The Batman","2022","ACTION","https://image.tmdb.org/t/p/w500/74xTEgt7R36Fpooo50r9T25onhq.jpg"),
        new Movie("Dune: Part Two","2024","SCI-FI","https://image.tmdb.org/t/p/w500/1pdfLvkbY9ohJh7WWvS7rwR5z8.jpg"),
        new Movie("Spider-Verse","2023","ANIMATION","https://image.tmdb.org/t/p/w500/8Vt6mWEReuy4Of61Lnj5Xjrg8c.jpg"),
        new Movie("Barbie","2023","COMEDY","https://image.tmdb.org/t/p/w500/iuFNMS8U5cb6xfzi51Dbkovj7vM.jpg"),
        new Movie("Top Gun: Maverick","2022","ACTION","https://image.tmdb.org/t/p/w500/62HCnUTziyWcpDaBO2i1DX17lj.jpg")
    };

    private final Movie[] series = {
        new Movie("Stranger Things","2016","SCI-FI SERIES","https://image.tmdb.org/t/p/w500/49WJfeN0moxb9IPfA5X9bFz3X5B.jpg"),
        new Movie("The Last of Us","2023","DRAMA SERIES","https://image.tmdb.org/t/p/w500/1E5baTxTLv5d4D7f9aQ8k2R4Q0L.jpg"),
        new Movie("Wednesday","2022","MYSTERY SERIES","https://image.tmdb.org/t/p/w500/9PFonBhy4cQy7Jz20NpMygczOkv.jpg"),
        new Movie("The Mandalorian","2019","SCI-FI SERIES","https://image.tmdb.org/t/p/w500/eU1i6e4B7NFbVW7wn5j3x8G8s0D.jpg"),
        new Movie("House of the Dragon","2022","FANTASY SERIES","https://image.tmdb.org/t/p/w500/z2yahl2uefxDCl0nogcRBstwruJ.jpg")
    };

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN |
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY |
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
        prefs = getSharedPreferences("rowa_home", MODE_PRIVATE);
        buildHome();
        handler.postDelayed(()->requestDefaultHome(),1200);
    }

    private int dp(float n){return (int)(n*getResources().getDisplayMetrics().density+0.5f);}
    private GradientDrawable rounded(int color,int radius){
        GradientDrawable d=new GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(radius)); return d;
    }
    private TextView text(String s,int size,int color,boolean bold){
        TextView t=new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color);
        if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        t.setGravity(Gravity.CENTER_VERTICAL); return t;
    }
    private LinearLayout vertical(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);return l;}
    private LinearLayout horizontal(){LinearLayout l=new LinearLayout(this);l.setOrientation(0);l.setGravity(Gravity.CENTER_VERTICAL);return l;}

    private void buildHome(){
        destroyed=false;
        page=new ScrollView(this); page.setFillViewport(true); page.setVerticalScrollBarEnabled(false);
        page.setBackgroundColor(BG);
        root=vertical(); root.setPadding(dp(38),dp(16),dp(38),dp(38)); page.addView(root); setContentView(page);
        buildTopBar();
        buildHero();
        addMovieRow("TRENDING MOVIES","Popular picks for your big screen",trending);
        addMovieRow("TOP TV SHOWS & SERIES","Binge-worthy stories",series);
        addMovieRow("FREE TO WATCH","Free entertainment picks",new Movie[]{
            new Movie("The Martian","2015","SCI-FI","https://image.tmdb.org/t/p/w500/5aGhaIH3.jpg"),
            new Movie("The Pursuit of Happyness","2006","DRAMA","https://image.tmdb.org/t/p/w500/lBYOKAMykEB0hV8l3XCM8u6g1kM.jpg"),
            new Movie("Paddington","2014","FAMILY","https://image.tmdb.org/t/p/w500/sd6pR7s4f9T9jY7s7M7Xk6Q7p0x.jpg")
        });
        addMovieRow("MOVIES TO RENT OR BUY","Explore popular movie picks",trending);
        addAppRow();
        addMovieRow("YOUR WATCHLIST","Titles to come back to",new Movie[]{
            new Movie("Interstellar","2014","SCI-FI","https://image.tmdb.org/t/p/w500/gEU2QniE6E77NI6lCU6MxlNBvIx.jpg"),
            new Movie("Dune: Part Two","2024","ADVENTURE","https://image.tmdb.org/t/p/w500/1pdfLvkbY9ohJh7WWvS7rwR5z8.jpg"),
            new Movie("The Batman","2022","ACTION","https://image.tmdb.org/t/p/w500/74xTEgt7R36Fpooo50r9T25onhq.jpg")
        });
        TextView footer=text("ROWA CINEMA HOME     •     CONTENT ARTWORK REQUIRES INTERNET",10,Color.GRAY,true);
        footer.setGravity(Gravity.CENTER); LinearLayout.LayoutParams f=new LinearLayout.LayoutParams(-1,dp(40)); f.topMargin=dp(18); root.addView(footer,f);
    }

    private void buildTopBar(){
        LinearLayout top=horizontal();
        TextView logo=text("Google TV",25,WHITE,true);
        top.addView(logo,new LinearLayout.LayoutParams(-2,dp(48)));
        View gap=new View(this);top.addView(gap,new LinearLayout.LayoutParams(0,1,1));
        LinearLayout nav=horizontal();nav.setPadding(dp(5),dp(4),dp(5),dp(4));
        nav.setBackground(rounded(Color.rgb(34,39,51),28));
        String[] tabs={"HOME","LIVE","FREE","SHOP","APPS"};
        for(String tab:tabs){
            TextView item=text(tab,12,WHITE,true);item.setGravity(Gravity.CENTER);
            item.setPadding(dp(15),dp(9),dp(15),dp(9));item.setFocusable(true);
            item.setBackground(rounded(tab.equals("HOME")?Color.rgb(78,91,116):Color.TRANSPARENT,22));
            item.setOnFocusChangeListener((v,focus)->v.setBackground(rounded(focus?Color.rgb(78,91,116):(tab.equals("HOME")?Color.rgb(78,91,116):Color.TRANSPARENT),22)));
            item.setOnClickListener(v->selectTab(tab));
            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-2,dp(40));p.leftMargin=dp(2);p.rightMargin=dp(2);nav.addView(item,p);
        }
        top.addView(nav);
        TextView search=topIcon("⌕","Search");search.setOnClickListener(v->showSearch());top.addView(search);
        TextView ambient=topIcon("◉","Ambient mode");ambient.setOnClickListener(v->showScreensaver());top.addView(ambient);
        TextView settings=topIcon("⚙","Quick settings");settings.setOnClickListener(v->showQuickSettings());top.addView(settings);
        TextView profile=topIcon("●","Profile and library");profile.setOnClickListener(v->showProfileMenu());top.addView(profile);
        dateClock=text("",11,MUTED,false);dateClock.setGravity(Gravity.RIGHT|Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(dp(135),dp(42));cp.leftMargin=dp(5);top.addView(dateClock,cp);
        root.addView(top);updateClock();
    }

    private TextView topIcon(String glyph,String label){
        TextView t=text(glyph,22,WHITE,true);t.setGravity(Gravity.CENTER);t.setContentDescription(label);t.setFocusable(true);
        t.setBackground(rounded(Color.TRANSPARENT,24));
        t.setOnFocusChangeListener((v,f)->{v.setBackground(rounded(f?Color.rgb(67,78,99):Color.TRANSPARENT,24));v.setScaleX(f?1.08f:1f);v.setScaleY(f?1.08f:1f);});
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(dp(40),dp(42));p.leftMargin=dp(2);t.setLayoutParams(p);return t;
    }

    private void showSearch(){
        android.widget.EditText input=new android.widget.EditText(this);input.setSingleLine(true);input.setHint("Search movies, shows and apps");
        new android.app.AlertDialog.Builder(this).setTitle("Search Google TV").setView(input)
            .setPositiveButton("SEARCH",(d,w)->{String q=input.getText().toString().trim();if(!q.isEmpty())openTrailer(q);})
            .setNegativeButton("CANCEL",null).show();
    }

    private void showProfileMenu(){
        String[] options={"Switch profile","Watchlist","Library","Your services","Content preferences"};
        new android.app.AlertDialog.Builder(this).setTitle("Profile").setItems(options,(d,which)->{
            if(which==1||which==2)page.smoothScrollTo(0,dp(1050));
            else if(which==3)showInfo("Your services","Streaming services installed on this TV appear in Your Apps.");
            else if(which==4)showInfo("Content preferences","This ROWA edition uses a curated sample catalogue.");
            else showInfo("Profiles","This launcher currently uses one local TV profile.");
        }).show();
    }

    private void showQuickSettings(){
        String[] options={"Set ROWA as default Home app","Display and sound","Network","Apps","About ROWA launcher"};
        new android.app.AlertDialog.Builder(this).setTitle("Quick settings").setItems(options,(d,which)->{
            if(which==0)requestDefaultHome();
            else if(which==3)page.smoothScrollTo(0,dp(900));
            else showInfo(options[which],"Open system Settings for this control.");
        }).show();
    }


    private void requestDefaultHome(){
        if(android.os.Build.VERSION.SDK_INT < 29){
            showInfo("Default Home app","Open TV Settings → Apps → Default apps → Home app, then choose ROWA Premium Launcher.");
            return;
        }
        try{
            RoleManager roles=(RoleManager)getSystemService(ROLE_SERVICE);
            if(roles==null || !roles.isRoleAvailable(RoleManager.ROLE_HOME)){
                showInfo("Default Home app","This TV firmware does not expose the Android Home-app role. Open TV Settings → Apps → Default apps → Home app and select ROWA Premium Launcher if it is listed.");
                return;
            }
            if(roles.isRoleHeld(RoleManager.ROLE_HOME)){
                showInfo("Default Home app","ROWA Premium Launcher is already the default Home app.");
                return;
            }
            startActivityForResult(roles.createRequestRoleIntent(RoleManager.ROLE_HOME),REQUEST_HOME_ROLE);
        }catch(Exception e){
            showInfo("Default Home app","Open TV Settings → Apps → Default apps → Home app and select ROWA Premium Launcher. Some TV firmware blocks third-party Home apps.");
        }
    }

    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data){
        super.onActivityResult(requestCode,resultCode,data);
        if(requestCode==REQUEST_HOME_ROLE){
            if(android.os.Build.VERSION.SDK_INT>=29){
                RoleManager roles=(RoleManager)getSystemService(ROLE_SERVICE);
                if(roles!=null && roles.isRoleHeld(RoleManager.ROLE_HOME))
                    Toast.makeText(this,"ROWA is now your Home app",Toast.LENGTH_LONG).show();
                else
                    showInfo("Not selected","The TV did not make ROWA the default Home app. Check Settings → Apps → Default apps → Home app.");
            }
        }
    }

    private void showScreensaver(){
        showInfo("Ambient mode","Cinematic artwork preview. Use your TV's system screensaver settings for the full device screensaver.");
    }

    private void showInfo(String title,String message){
        new android.app.AlertDialog.Builder(this).setTitle(title).setMessage(message).setPositiveButton("OK",null).show();
    }

    private void updateClock(){
        if(dateClock==null)return;
        dateClock.setText(new SimpleDateFormat("EEE, dd MMM  •  hh:mm a",Locale.getDefault()).format(new Date()));
        handler.postDelayed(()->{if(!destroyed)updateClock();},30000);
    }

    private void buildHero(){
        FrameLayout hero=new FrameLayout(this);
        hero.setClipToOutline(true); hero.setBackground(rounded(Color.rgb(24,31,45),22));
        heroImage=new ImageView(this); heroImage.setScaleType(ImageView.ScaleType.CENTER_CROP);
        hero.addView(heroImage,new FrameLayout.LayoutParams(-1,-1));
        heroContent=vertical(); heroContent.setPadding(dp(34),dp(18),dp(30),dp(24));
        heroContent.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{0x00101420,0xC90A0D16,0xF20A0D16}));
        TextView featured=text("✦  FEATURED FOR YOU",11,Color.rgb(190,210,255),true);heroContent.addView(featured);
        heroTitle=text(features[0].title,34,WHITE,true);
        LinearLayout.LayoutParams ht=new LinearLayout.LayoutParams(-1,-2);ht.topMargin=dp(8);heroContent.addView(heroTitle,ht);
        heroDescription=text(features[0].overview,13,Color.rgb(225,228,235),false);heroDescription.setMaxLines(2);
        LinearLayout.LayoutParams hd=new LinearLayout.LayoutParams(dp(590),-2);hd.topMargin=dp(5);heroContent.addView(heroDescription,hd);
        TextView meta=text(features[0].year+"   •   "+features[0].genre,11,Color.rgb(195,205,220),true);
        LinearLayout.LayoutParams mp=new LinearLayout.LayoutParams(-1,dp(25));mp.topMargin=dp(5);heroContent.addView(meta,mp);
        LinearLayout actions=horizontal();
        TextView watch=actionButton("▶  WATCH TRAILER",true);watch.setOnClickListener(v->openTrailer(features[heroIndex].title));
        TextView details=actionButton("MORE INFO",false);details.setOnClickListener(v->showDetails(features[heroIndex]));
        actions.addView(watch);LinearLayout.LayoutParams ap=new LinearLayout.LayoutParams(-2,dp(40));ap.leftMargin=dp(10);actions.addView(details,ap);
        LinearLayout.LayoutParams act=new LinearLayout.LayoutParams(-1,dp(44));act.topMargin=dp(12);heroContent.addView(actions,act);
        FrameLayout.LayoutParams overlay=new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM);
        hero.addView(heroContent,overlay);
        LinearLayout.LayoutParams hp=new LinearLayout.LayoutParams(-1,dp(365));hp.topMargin=dp(12);root.addView(hero,hp);
        loadImage(heroImage,features[0].image);
        handler.postDelayed(new Runnable(){public void run(){if(destroyed)return;heroIndex=(heroIndex+1)%features.length;showFeature();handler.postDelayed(this,9000);}},9000);
    }

    private void showFeature(){
        Feature f=features[heroIndex];heroTitle.setText(f.title);heroDescription.setText(f.overview);
        loadImage(heroImage,f.image);
        if(heroContent.getChildCount()>3 && heroContent.getChildAt(3) instanceof TextView)
            ((TextView)heroContent.getChildAt(3)).setText(f.year+"   •   "+f.genre);
    }

    private TextView actionButton(String title,boolean primary){
        TextView t=text(title,11,primary?Color.BLACK:WHITE,true);t.setGravity(Gravity.CENTER);
        t.setPadding(dp(18),0,dp(18),0);t.setFocusable(true);
        t.setBackground(rounded(primary?WHITE:0x55333B4D,22));
        t.setOnFocusChangeListener((v,f)->{v.setScaleX(f?1.05f:1f);v.setScaleY(f?1.05f:1f);});
        return t;
    }

    private void addMovieRow(String heading,String sub,Movie[] movies){
        LinearLayout header=vertical();TextView h=text(heading,18,WHITE,true);header.addView(h);
        TextView s=text(sub,11,MUTED,false);LinearLayout.LayoutParams sl=new LinearLayout.LayoutParams(-1,-2);sl.topMargin=dp(2);header.addView(s,sl);
        LinearLayout.LayoutParams hl=new LinearLayout.LayoutParams(-1,-2);hl.topMargin=dp(24);root.addView(header,hl);
        HorizontalScrollView scroll=new HorizontalScrollView(this);scroll.setHorizontalScrollBarEnabled(false);
        LinearLayout cards=horizontal();cards.setPadding(dp(4),dp(13),dp(10),dp(13));
        for(Movie movie:movies)cards.addView(movieCard(movie));
        scroll.addView(cards);root.addView(scroll,new LinearLayout.LayoutParams(-1,dp(220)));
    }

    private View movieCard(Movie m){
        LinearLayout card=vertical();card.setFocusable(true);card.setClickable(true);card.setBackground(rounded(Color.rgb(23,27,38),13));
        card.setClipToOutline(true);
        ImageView poster=new ImageView(this);poster.setScaleType(ImageView.ScaleType.CENTER_CROP);
        card.addView(poster,new LinearLayout.LayoutParams(dp(142),dp(158)));loadImage(poster,m.image);
        TextView title=text(m.title,12,WHITE,true);title.setPadding(dp(8),dp(5),dp(8),0);title.setMaxLines(1);
        card.addView(title,new LinearLayout.LayoutParams(dp(142),dp(23)));
        TextView meta=text(m.year+"  •  "+m.tag,9,MUTED,false);meta.setPadding(dp(8),0,dp(8),dp(4));
        card.addView(meta,new LinearLayout.LayoutParams(dp(142),dp(20)));
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(dp(142),dp(205));p.rightMargin=dp(13);card.setLayoutParams(p);
        card.setOnFocusChangeListener((v,f)->{v.animate().scaleX(f?1.07f:1f).scaleY(f?1.07f:1f).setDuration(130).start();v.setBackground(rounded(f?Color.rgb(54,70,99):Color.rgb(23,27,38),13));});
        card.setOnClickListener(v->showDetails(new Feature(m.title,"",m.title+" • "+m.tag,m.image,m.year,m.tag)));
        return card;
    }

    private void addAppRow(){
        LinearLayout header=vertical();header.addView(text("YOUR APPS",18,WHITE,true));
        header.addView(text("Jump straight into your streaming services",11,MUTED,false));
        LinearLayout.LayoutParams hp=new LinearLayout.LayoutParams(-1,-2);hp.topMargin=dp(22);root.addView(header,hp);
        HorizontalScrollView hsv=new HorizontalScrollView(this);hsv.setHorizontalScrollBarEnabled(false);
        LinearLayout row=horizontal();row.setPadding(dp(4),dp(12),dp(10),dp(12));
        List<ResolveInfo> apps=getApps();
        for(ResolveInfo app:apps)row.addView(appCard(app));
        hsv.addView(row);root.addView(hsv,new LinearLayout.LayoutParams(-1,dp(118)));
    }

    private List<ResolveInfo> getApps(){
        PackageManager pm=getPackageManager();Intent i=new Intent(Intent.ACTION_MAIN);i.addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);
        List<ResolveInfo> a=new ArrayList<>(pm.queryIntentActivities(i,0));
        if(a.isEmpty()){i=new Intent(Intent.ACTION_MAIN);i.addCategory(Intent.CATEGORY_LAUNCHER);a=new ArrayList<>(pm.queryIntentActivities(i,0));}
        Collections.sort(a,(x,y)->x.loadLabel(pm).toString().compareToIgnoreCase(y.loadLabel(pm).toString()));return a;
    }

    private View appCard(ResolveInfo app){
        LinearLayout c=vertical();c.setGravity(Gravity.CENTER);c.setFocusable(true);c.setBackground(rounded(Color.rgb(28,34,47),13));
        ImageView icon=new ImageView(this);try{icon.setImageDrawable(app.loadIcon(getPackageManager()));}catch(Exception e){}
        c.addView(icon,new LinearLayout.LayoutParams(dp(42),dp(42)));
        TextView n=text(app.loadLabel(getPackageManager()).toString(),11,WHITE,true);n.setGravity(Gravity.CENTER);n.setMaxLines(1);
        c.addView(n,new LinearLayout.LayoutParams(dp(130),dp(26)));
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(dp(130),dp(88));p.rightMargin=dp(12);c.setLayoutParams(p);
        c.setOnFocusChangeListener((v,f)->{v.setScaleX(f?1.07f:1f);v.setScaleY(f?1.07f:1f);v.setBackground(rounded(f?Color.rgb(55,72,104):Color.rgb(28,34,47),13));});
        c.setOnClickListener(v->{try{Intent launch=getPackageManager().getLaunchIntentForPackage(app.activityInfo.packageName);if(launch!=null)startActivity(launch);}catch(Exception ignored){}});
        return c;
    }

    private void selectTab(String tab){
        if(tab.equals("APPS")||tab.equals("LIVE"))page.smoothScrollTo(0,dp(900));
        else if(tab.equals("FREE"))page.smoothScrollTo(0,dp(650));
        else if(tab.equals("SHOP"))page.smoothScrollTo(0,dp(410));
        else page.smoothScrollTo(0,0);
    }

    private void openTrailer(String title){
        try{Intent i=new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/results?search_query="+Uri.encode(title+" official trailer")));startActivity(i);}
        catch(Exception e){Toast.makeText(this,"YouTube is not available",Toast.LENGTH_SHORT).show();}
    }

    private void showDetails(Feature f){
        new android.app.AlertDialog.Builder(this).setTitle(f.title)
            .setMessage(f.year+"  •  "+f.genre+"\n\n"+f.overview)
            .setPositiveButton("WATCH TRAILER",(d,w)->openTrailer(f.title))
            .setNegativeButton("CLOSE",null).show();
    }

    private void loadImage(ImageView target,String address){
        images.execute(()->{
            Bitmap bitmap=null;HttpURLConnection connection=null;
            try{URL url=new URL(address);connection=(HttpURLConnection)url.openConnection();connection.setConnectTimeout(10000);connection.setReadTimeout(15000);connection.setInstanceFollowRedirects(true);connection.connect();
                try(InputStream in=connection.getInputStream()){bitmap=BitmapFactory.decodeStream(in);}
            }catch(Exception ignored){}finally{if(connection!=null)connection.disconnect();}
            final Bitmap result=bitmap;
            if(result!=null&&!destroyed)runOnUiThread(()->{if(!destroyed)target.setImageBitmap(result);});
        });
    }

    @Override protected void onResume(){super.onResume();if(root!=null){/* keep the current page and hero state */}}
    @Override protected void onDestroy(){destroyed=true;handler.removeCallbacksAndMessages(null);images.shutdownNow();super.onDestroy();}
}
