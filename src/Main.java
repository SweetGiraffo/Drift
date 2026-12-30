package local.drift.web;

import android.app.*;
import android.content.*;
import android.content.res.Configuration;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.*;
import android.text.*;
import android.view.*;
import android.view.inputmethod.*;
import android.webkit.*;
import android.widget.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.*;

public class Main extends Activity {
    static final int F=-1,W=-2;
    int bg,card,ink,muted,blue;
    boolean hidden;
    int scrollDistance;
    LinearLayout bar;
    FrameLayout root,stage;
    LinearLayout nav,holder;
    View homeButton,menuButton;
    boolean darkPages,adBlock,standalone;
    static final String ADGUARD_URL="https://adguardteam.github.io/AdGuardSDNSFilter/Filters/filter.txt";
    volatile HashSet<String> blocklist;
    volatile boolean blockLoading,blockUpdating;
    ArrayList<Script> scripts;
    final String styleId="drift-"+UUID.randomUUID();
    EditText field;
    View back,forward,refresh;
    TextView count;
    SharedPreferences prefs,settings;
    final ArrayList<Tab> tabs=new ArrayList<>();
    Tab current;
    final Handler uiHandler=new Handler(Looper.getMainLooper());
    final android.view.animation.PathInterpolator ease=new android.view.animation.PathInterpolator(0.2f,0f,0f,1f);
    static class Script {
        String id,name,match,url;
        boolean enabled;
    }
    class Tab {
        WebView web;
        String url="",title="";
        boolean home=true,revealed=true;
        Runnable revealTask;
        int percent=100;
        String name(){return home?"Start page":title.isEmpty()?url:title;}
    }
    int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    GradientDrawable pill(int color,int r){
        GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(r));return g;
    }
    LinearLayout row(boolean vertical){
        LinearLayout l=new LinearLayout(this);l.setOrientation(vertical?1:0);l.setGravity(Gravity.CENTER);return l;
    }
    TextView label(String s,int size,int color){
        TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);
        t.setGravity(Gravity.CENTER);t.setSingleLine();t.setEllipsize(TextUtils.TruncateAt.END);return t;
    }
    void flex(LinearLayout l,View v,int h){l.addView(v,new LinearLayout.LayoutParams(0,dp(h),1));}
    void click(View v,String name,Runnable fn){
        v.setContentDescription(name);v.setOnClickListener(x->fn.run());
        v.setForeground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x253978fb),null,pill(-1,32)));
    }
    View icon(String name,int color,Runnable fn){
        View v=new View(this){
            protected void onDraw(Canvas c){
                Paint p=new Paint(3);p.setColor(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.75f);
                p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);
                c.translate(getWidth()/2f,getHeight()/2f);c.scale(dp(26)/24f,dp(26)/24f);c.translate(-12,-12);
                Path a=new Path();
                switch(name){
                    case "Downloads":a.moveTo(12,3);a.lineTo(12,15);a.moveTo(7,10);a.lineTo(12,15);a.lineTo(17,10);a.moveTo(4,16);a.lineTo(4,20);a.lineTo(20,20);a.lineTo(20,16);break;
                    case "Share":c.drawCircle(5,12,2.5f,p);c.drawCircle(18,5,2.5f,p);c.drawCircle(18,19,2.5f,p);c.drawLine(7,11,16,6,p);c.drawLine(7,13,16,18,p);break;
                    case "Moon":a.moveTo(10,3);a.cubicTo(-1,6,3,24,15,20);a.quadTo(19,19,21,14);a.cubicTo(14,17,7,10,10,3);break;
                    case "Forward":c.scale(-1,1,12,12);
                    case "Back":a.moveTo(15,4);a.lineTo(7,12);a.lineTo(15,20);break;
                    case "Home":a.moveTo(3,10);a.lineTo(12,3);a.lineTo(21,10);a.lineTo(21,19);a.quadTo(21,21,19,21);a.lineTo(15,21);a.lineTo(15,15);a.lineTo(9,15);a.lineTo(9,21);a.lineTo(5,21);a.quadTo(3,21,3,19);a.close();break;
                    case "Menu":for(int i=6;i<=18;i+=6)c.drawLine(4,i,20,i,p);break;
                    case "Reload":c.drawArc(5.5f,5.5f,18.5f,18.5f,30,290,false,p);a.moveTo(17.2f,4.0f);a.lineTo(17.0f,7.8f);a.lineTo(13.2f,7.6f);break;
                    case "Search":c.drawCircle(10,10,6.6f,p);c.drawLine(15,15,21,21,p);break;
                    case "Close":c.rotate(45,12,12);
                    case "Add":c.drawLine(5,12,19,12,p);c.drawLine(12,5,12,19,p);break;
                    case "Bookmarks":a.moveTo(5,21);a.lineTo(5,5);a.quadTo(5,3,7,3);a.lineTo(17,3);a.quadTo(19,3,19,5);a.lineTo(19,21);a.lineTo(12,16);a.close();break;
                    case "Shield":a.moveTo(12,3);a.lineTo(20,6);a.lineTo(20,12);a.cubicTo(20,16.5f,16.5f,19.8f,12,21.5f);a.cubicTo(7.5f,19.8f,4,16.5f,4,12);a.lineTo(4,6);a.close();break;
                    case "Script":a.moveTo(8,6);a.lineTo(3,12);a.lineTo(8,18);a.moveTo(16,6);a.lineTo(21,12);a.lineTo(16,18);c.drawLine(14,4,10,20,p);break;
                    case "App":c.drawRoundRect(4,4,20,20,4,4,p);c.drawLine(12,8,12,16,p);a.moveTo(8.5f,12.5f);a.lineTo(12,16);a.lineTo(15.5f,12.5f);break;
                    case "YouTube":p.setStyle(Paint.Style.FILL);c.drawRoundRect(1,4,23,20,5,5,p);p.setColor(-1);a.moveTo(10,8);a.lineTo(16,12);a.lineTo(10,16);a.close();break;
                }
                c.drawPath(a,p);
            }
        };
        if(fn!=null)click(v,name,fn);return v;
    }
    protected void onCreate(Bundle state){
        super.onCreate(state);prefs=getSharedPreferences("drift",0);
        settings=getSharedPreferences("settings",0);
        current=new Tab();tabs.add(current);
        darkPages=settings.getBoolean("darkPages",true);
        adBlock=settings.getBoolean("adBlock",true);
        downloadMode=settings.getString("downloadMode","ask");
        standalone=getIntent().getBooleanExtra("standalone",false);
        layout();openIntent(getIntent());
    }
    protected void onNewIntent(Intent i){
        super.onNewIntent(i);
        if(i.getData()!=null){
            standalone=i.getBooleanExtra("standalone",false);
            newTab();openIntent(i);
        }
    }
    void openIntent(Intent i){if(valid(i.getDataString()))navigate(i.getDataString());}
    public void onConfigurationChanged(Configuration cfg){super.onConfigurationChanged(cfg);stage.removeAllViews();layout();}
    void layout(){
        bg=Color.BLACK;card=0xff0c0d10;ink=0xffe0e3ea;muted=0xff989da9;blue=0xff89aeff;
        getWindow().setStatusBarColor(bg);getWindow().setNavigationBarColor(bg);
        root=new FrameLayout(this);root.setBackgroundColor(bg);root.setFocusableInTouchMode(true);
        if(Build.VERSION.SDK_INT>=35)root.setOnApplyWindowInsetsListener((v,i)->{
            Insets b=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());
            v.setPadding(b.left,b.top,b.right,b.bottom);return WindowInsets.CONSUMED;});
        stage=new FrameLayout(this);root.addView(stage,F,F);
        nav=row(false);nav.setBackground(rim(0xeb0c0d10,30));nav.setElevation(dp(5));
        nav.setPadding(dp(6),0,dp(4),0);
        FrameLayout.LayoutParams params=new FrameLayout.LayoutParams(F,dp(52),Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);
        params.setMargins(dp(14),0,dp(14),dp(14));root.addView(nav,params);
        nav.addView(forward=icon("Forward",ink,this::next));
        nav.addView(homeButton=icon("Home",blue,()->{current.home=true;show();}));
        bar=new LinearLayout(this){
            final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
            protected void onDraw(Canvas canvas){
                super.onDraw(canvas);
                if(current.percent>=100)return;
                float end=getWidth()*Math.max(5,current.percent)/100f;
                paint.setColor(blue);paint.setAlpha(52);canvas.drawRect(0,0,end,getHeight(),paint);
            }
        };
        bar.setWillNotDraw(false);bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackground(pill(0xcc191b20,22));bar.setClipToOutline(true);
        bar.setPadding(dp(13),0,0,0);flex(nav,bar,40);
        field=input();field.setTextSize(14);field.setPadding(0,0,0,0);flex(bar,field,40);
        refresh=icon("Reload",muted,()->{root.requestFocus();if(current.web!=null)current.web.reload();});
        bar.addView(refresh,dp(38),F);
        holder=row(false);count=label("",13,ink);count.setTypeface(Typeface.DEFAULT_BOLD);
        GradientDrawable outline=pill(0,6);outline.setStroke(Math.round(dp(3)/2f),0xffb5bac5);count.setBackground(outline);
        holder.addView(count,dp(23),dp(23));click(holder,"Tabs",this::switcher);nav.addView(holder);
        nav.addView(menuButton=icon("Menu",ink,this::menu));
        setContentView(root);show();
    }
    GradientDrawable rim(int color,int radius){
        GradientDrawable shape=pill(color,radius);shape.setStroke(Math.max(1,dp(1)-1),0xff202126);return shape;
    }
    void floatBar(boolean hide){
        if(hide==hidden)return;
        hidden=hide;
        nav.animate().cancel();
        nav.animate().translationY(hide?dp(76)+root.getPaddingBottom():0)
            .setDuration(hide?260:290).setInterpolator(new android.view.animation.PathInterpolator(.33f,0,.2f,1)).start();
    }
    void trackScroll(View page,int y,int oldY){
        if(page!=current.web||current.home||field.hasFocus())return;
        if(y<=dp(4)){scrollDistance=0;floatBar(false);return;}
        int delta=y-oldY;
        if(delta==0)return;
        if((delta>0)!=(scrollDistance>0))scrollDistance=0;
        scrollDistance+=delta;
        if(scrollDistance>=dp(24)||scrollDistance<=-dp(10)){
            floatBar(scrollDistance>0);scrollDistance=0;
        }
    }
    void next(){
        if(current.home){current.home=false;show();}else current.web.goForward();
    }
    void edit(EditText e){
        e.requestFocus();e.selectAll();getSystemService(InputMethodManager.class).showSoftInput(e,0);
    }
    EditText input(){
        EditText e=new EditText(this){
            public boolean onKeyPreIme(int key,KeyEvent event){
                if(key==KeyEvent.KEYCODE_BACK&&event.getAction()==KeyEvent.ACTION_UP)root.requestFocus();
                return super.onKeyPreIme(key,event);
            }
        };e.setBackground(null);e.setTextSize(16);e.setTextColor(ink);e.setHintTextColor(muted);
        e.setSingleLine();e.setTextDirection(View.TEXT_DIRECTION_LTR);e.setHint("Search or enter address");
        e.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_URI);
        e.setImeOptions(EditorInfo.IME_ACTION_GO|EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        e.setSelectAllOnFocus(true);e.setOnFocusChangeListener((v,f)->{
            if(v==field){if(f){floatBar(false);field.setText(current.url);field.selectAll();}sync();}
        });
        e.setOnEditorActionListener((v,id,key)->{
            String s=e.getText().toString().trim();if(s.isEmpty())return true;
            if(!valid(s)){
                String url="https://"+s;
                if(!s.matches("(?i)^(?:[a-z0-9-]+\\.)+[a-z]{2,}(?::[0-9]+)?(?:[/?#]\\S*)?$")&&!s.matches("(?:localhost|[0-9.]+)(?::[0-9]+)?(?:/\\S*)?"))
                    url="https://www.google.com/search?q="+Uri.encode(s)+"&udm=14&pws=0";
                s=url;
            }
            navigate(s);return true;
        });return e;
    }
    void home(){
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);
        scroll.setBackgroundColor(bg);scroll.setPadding(0,0,0,dp(80));scroll.setClipToPadding(false);
        LinearLayout page=row(true);page.setPadding(dp(18),dp(24),dp(18),dp(32));scroll.addView(page);
        LinearLayout brand=row(false);ImageView logo=new ImageView(this);logo.setImageResource(R.drawable.icon);
        brand.addView(logo,dp(48),dp(48));TextView title=label(" Drift",44,ink);
        title.setTypeface(Typeface.create("sans-serif-medium",0));title.setLetterSpacing(-.045f);brand.addView(title);
        page.addView(brand,F,dp(92));
        LinearLayout search=row(false);search.setBackground(rim(0xff121317,34));
        EditText e=input();search.addView(icon("Search",blue,()->edit(e)),dp(54),F);flex(search,e,60);
        page.addView(search,F,dp(60));
        LinearLayout quick=row(false);quick.setPadding(0,dp(32),0,dp(32));
        String[] names={"Google","YouTube","Wikipedia","Add"};
        String[] sites={"https://www.google.com/","https://www.youtube.com/","https://www.wikipedia.org/"};
        for(int i=0;i<4;i++){
            final int j=i;LinearLayout item=row(true);
            LinearLayout disc=row(false);disc.setBackground(pill(0xff131419,25));
            if(i==1||i==3)disc.addView(icon(names[i],i==1?0xffff1633:blue,null),F,F);
            else {TextView letter=label(i==0?"G":"W",26,i==0?0xff4285f4:ink);
                letter.setTypeface(i==0?Typeface.DEFAULT_BOLD:Typeface.SERIF);disc.addView(letter);}
            item.addView(disc,dp(50),dp(50));item.addView(label(names[i],12,ink),F,dp(32));
            click(item,names[i],()->{if(j==3)addBookmark();else navigate(sites[j]);});flex(quick,item,90);
        }
        page.addView(quick,F,W);
        LinearLayout saved=row(true);saved.setBackground(rim(card,26));saved.setPadding(dp(18),dp(8),dp(12),dp(10));
        LinearLayout header=row(false);header.addView(icon("Bookmarks",blue,null),dp(26),dp(30));
        TextView heading=label("  Bookmarks",17,ink);heading.setGravity(Gravity.CENTER_VERTICAL);heading.setTypeface(Typeface.DEFAULT_BOLD);
        flex(header,heading,48);header.addView(icon("Add",blue,this::addBookmark),dp(44),dp(44));saved.addView(header,F,W);
        if(prefs.getAll().isEmpty()){
            TextView empty=label("Save a page to find it here",14,muted);empty.setGravity(Gravity.CENTER_VERTICAL);
            saved.addView(empty,F,dp(42));
        }else for(String url:prefs.getAll().keySet())saved.addView(bookmark(url),F,dp(54));
        page.addView(saved,F,W);stage.addView(scroll);
        scroll.setAlpha(0f);scroll.setTranslationY(dp(10));
        scroll.animate().alpha(1f).translationY(0f).setDuration(220).setInterpolator(ease).start();
        root.post(this::warmGoogle);
    }
    View bookmark(String url){
        LinearLayout line=row(false);TextView t=label(prefs.getString(url,url),15,ink);t.setGravity(Gravity.CENTER_VERTICAL);
        click(t,url,()->navigate(url));flex(line,t,52);
        line.addView(icon("Close",muted,()->new AlertDialog.Builder(this).setTitle("Remove bookmark?")
            .setMessage(url).setPositiveButton("Remove",(d,i)->{prefs.edit().remove(url).apply();if(current.home)show();})
            .setNegativeButton("Cancel",null).show()),dp(44),F);return line;
    }
    void addBookmark(){
        EditText url=new EditText(this);url.setSingleLine();url.setHint("Website address");
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Add bookmark").setView(url)
            .setPositiveButton("Save",null).setNegativeButton("Cancel",null).show();
        dialog.getButton(-1).setOnClickListener(v->{
            String s=url.getText().toString().trim();if(!s.contains("://"))s="https://"+s;
            if(!valid(s)){url.setError("Enter a web address");return;}
            prefs.edit().putString(s,Uri.parse(s).getHost()).apply();dialog.dismiss();show();
        });
    }
    void newTab(){current=new Tab();tabs.add(current);show();}
    void switcher(){
        LinearLayout list=row(true);Dialog d=sheet("Tabs",list);
        for(Tab t:tabs){
            LinearLayout line=row(false);TextView name=label(t.name(),16,t==current?blue:ink);
            name.setGravity(Gravity.CENTER_VERTICAL);flex(line,name,54);
            click(name,t.name(),()->{d.dismiss();current=t;show();});
            line.addView(icon("Close",muted,()->{
                d.dismiss();int index=tabs.indexOf(t);tabs.remove(t);
                if(t==current){stage.removeAllViews();if(tabs.isEmpty())tabs.add(new Tab());current=tabs.get(Math.min(index,tabs.size()-1));}
                if(t.web!=null)t.web.destroy();show();
            }),dp(48),dp(48));list.addView(line,F,W);
        }
        option(d,list,"New tab",this::newTab);
    }
    Dialog sheet(String title,LinearLayout list){
        Dialog d=new Dialog(this);d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        ScrollView scroll=new ScrollView(this);scroll.addView(list);list.setPadding(dp(18),dp(10),dp(18),dp(14));
        LinearLayout header=row(false);
        TextView h=label(title,21,ink);h.setTypeface(Typeface.DEFAULT_BOLD);h.setGravity(Gravity.CENTER_VERTICAL);h.setPadding(dp(10),0,0,0);
        flex(header,h,52);header.addView(icon("Close",muted,d::dismiss),dp(46),dp(46));list.addView(header,F,W);
        d.setContentView(scroll);Window w=d.getWindow();w.setGravity(Gravity.BOTTOM);
        w.setBackgroundDrawable(rim(card,28));w.setLayout(getResources().getDisplayMetrics().widthPixels-dp(24),W);
        WindowManager.LayoutParams params=w.getAttributes();params.y=dp(12);w.setAttributes(params);
        scroll.setAlpha(0f);scroll.setTranslationY(dp(36));
        d.show();
        scroll.animate().alpha(1f).translationY(0f).setDuration(220).setInterpolator(ease).start();
        return d;
    }
    void option(Dialog d,LinearLayout list,String s,Runnable fn){
        boolean filter=s.startsWith("AMOLED");
        boolean ad=s.startsWith("Ad blocker");
        boolean dlMode=s.startsWith("Download mode");
        String symbol=filter?"Moon":ad||s.startsWith("AdGuard")?"Shield":s.startsWith("Userscript")||s.startsWith("Discover")||s.startsWith("Install from")||s.startsWith("Add script")?"Script":
            s.equals("Install as app")?"App":s.startsWith("Download")||s.startsWith("Save")?"Downloads":
            s.equals("New tab")||s.equals("Open in new tab")?"Add":s.startsWith("Share")||s.startsWith("Send to external")?"Share":
            s.startsWith("Home")?"Home":s.equals("Forward")?"Forward":s.equals("Browse Greasy Fork")||s.startsWith("Copy")?"Search":"Bookmarks";
        LinearLayout item=row(false);item.addView(icon(symbol,blue,null),dp(44),dp(44));
        TextView t=label(s,16,ink);t.setGravity(Gravity.CENTER_VERTICAL);t.setPadding(dp(6),0,0,0);flex(item,t,52);
        if(filter||ad){
            boolean on=filter?darkPages:adBlock;
            TextView state=label(on?"On":"Off",13,on?blue:muted);
            state.setBackground(pill(on?0xff15223b:0xff202126,16));item.addView(state,dp(48),dp(28));
        }else if(dlMode){
            String badge=downloadModeLabel();
            TextView state=label(badge,12,blue);
            state.setBackground(pill(0xff15223b,16));item.addView(state,dp(72),dp(28));
        }
        click(item,s+((filter||ad)?((filter?darkPages:adBlock)?", on":", off"):""),()->{d.dismiss();fn.run();});list.addView(item,F,dp(52));
    }
    String downloadMode="ask";
    String downloadModeLabel(){
        return "builtin".equals(downloadMode)?"Built-in":"external".equals(downloadMode)?"External":"Ask";
    }
    void setDownloadMode(String mode){
        downloadMode=mode;
        settings.edit().putString("downloadMode",mode).apply();
        Toast.makeText(this,"Downloads: "+downloadModeLabel(),0).show();
    }
    void downloadModeSheet(){
        LinearLayout list=row(true);Dialog d=sheet("Download mode",list);
        TextView hint=label("Choose how Drift handles download links.",13,muted);
        hint.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);hint.setPadding(dp(10),0,dp(10),dp(8));
        list.addView(hint,F,W);
        String[] keys={"ask","builtin","external"};
        String[] labels={"Ask every time","Always use Built-in","Always use External app"};
        for(int i=0;i<keys.length;i++){
            final String k=keys[i];
            LinearLayout item=row(false);
            item.addView(icon(k.equals("external")?"Share":"Downloads",blue,null),dp(44),dp(44));
            TextView t=label(labels[i],16,ink);t.setGravity(Gravity.CENTER_VERTICAL);t.setPadding(dp(6),0,0,0);
            flex(item,t,52);
            if(k.equals(downloadMode)){
                TextView state=label("Active",12,blue);
                state.setBackground(pill(0xff15223b,16));item.addView(state,dp(58),dp(28));
            }
            click(item,labels[i],()->{d.dismiss();setDownloadMode(k);});
            list.addView(item,F,dp(52));
        }
    }
    void menu(){
        LinearLayout list=row(true);Dialog d=sheet("Drift",list);
        option(d,list,"New tab",this::newTab);
        option(d,list,"Downloads",this::downloadsSheet);
        option(d,list,"Download mode",this::downloadModeSheet);
        option(d,list,"AMOLED page filter",()->{
            darkPages=!darkPages;
            settings.edit().putBoolean("darkPages",darkPages).apply();
            for(Tab tab:tabs)if(tab.web!=null){
                setDarkMode(tab.web.getSettings(),darkPages);
                tab.web.setBackgroundColor(darkPages?Color.BLACK:Color.WHITE);
                stylePage(tab.web,tab.url,null);
            }
        });
        option(d,list,"Ad blocker",()->{
            adBlock=!adBlock;
            settings.edit().putBoolean("adBlock",adBlock).apply();
            if(adBlock)ensureBlocklist();
            Toast.makeText(this,adBlock?"Ad blocker on":"Ad blocker off",0).show();
        });
        option(d,list,"AdGuard blocklist",this::adBlockSheet);
        option(d,list,"Userscripts",this::scriptsSheet);
        if(!current.home){
            if(current.web.canGoForward())option(d,list,"Forward",this::next);
            String url=current.url;
            if(valid(url)){
                option(d,list,prefs.contains(url)?"Remove bookmark":"Bookmark page",()->{
                    if(prefs.contains(url))prefs.edit().remove(url).apply();
                    else prefs.edit().putString(url,current.name()).apply();
                    Toast.makeText(this,prefs.contains(url)?"Bookmark saved":"Bookmark removed",0).show();
                });
                option(d,list,"Install as app",()->installPwa(url));
                option(d,list,"Share link",()->startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND)
                    .setType("text/plain").putExtra(Intent.EXTRA_TEXT,url),"Share link")));
            }
            option(d,list,"Home and bookmarks",()->{current.home=true;show();});
        }else option(d,list,"Add bookmark",this::addBookmark);
    }
    // --- Lightweight AdGuard DNS Blocklist (lazy, off-UI-thread) ---
    HashSet<String> seedBlocklist(){
        HashSet<String> s=new HashSet<>();
        Collections.addAll(s,
            "doubleclick.net","googlesyndication.com","googleadservices.com","google-analytics.com",
            "googletagmanager.com","googletagservices.com","pagead2.googlesyndication.com","adservice.google.com",
            "adnxs.com","adsrvr.org","advertising.com","taboola.com","outbrain.com","criteo.com","criteo.net",
            "pubmatic.com","rubiconproject.com","openx.net","casalemedia.com","moatads.com","scorecardresearch.com",
            "quantserve.com","popads.net","popcash.net","propellerads.com","adsterra.com","mgid.com","revcontent.com"
        );
        return s;
    }
    void ensureBlocklist(){
        if(blocklist!=null||blockLoading)return;
        blockLoading=true;
        new Thread(()->{
            HashSet<String> loaded=new HashSet<>();
            File f=new File(getFilesDir(),"adblock.txt");
            if(f.exists()){
                try(BufferedReader r=new BufferedReader(new InputStreamReader(new FileInputStream(f),StandardCharsets.UTF_8))){
                    String line;
                    while((line=r.readLine())!=null){
                        line=line.trim();
                        if(!line.isEmpty())loaded.add(line);
                    }
                }catch(Exception ignored){}
            }
            if(loaded.isEmpty())loaded=seedBlocklist();
            blocklist=loaded;
            blockLoading=false;
        }).start();
    }
    boolean isBlockedHost(String host){
        HashSet<String> set=blocklist;
        if(!adBlock||set==null||host==null||host.isEmpty())return false;
        String h=host.toLowerCase(Locale.ROOT);
        while(true){
            if(set.contains(h))return true;
            int dot=h.indexOf('.');
            if(dot==-1||dot==h.length()-1)return false;
            h=h.substring(dot+1);
        }
    }
    void adBlockSheet(){
        ensureBlocklist();
        LinearLayout list=row(true);Dialog d=sheet("AdGuard Blocklist",list);
        int count=settings.getInt("adBlockCount",blocklist!=null?blocklist.size():0);
        long updated=settings.getLong("adBlockUpdated",0);
        String when=updated==0?"Using built-in seed list":"Updated "+android.text.format.DateFormat.format("MMM d, HH:mm",updated);
        TextView info=label(count+" domains  •  "+when,13,muted);
        info.setGravity(Gravity.CENTER_VERTICAL);info.setPadding(dp(12),0,dp(12),dp(10));
        list.addView(info,F,W);
        LinearLayout btn=row(false);btn.setBackground(pill(0xff15223b,24));
        TextView bt=label(blockUpdating?"Updating from AdGuard…":"Update from AdGuard",15,blue);
        bt.setTypeface(Typeface.DEFAULT_BOLD);btn.addView(bt,F,dp(48));
        click(btn,"Update from AdGuard",()->{
            if(blockUpdating)return;
            d.dismiss();
            updateBlocklist();
        });
        LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(F,dp(48));
        bp.setMargins(dp(8),dp(4),dp(8),dp(8));list.addView(btn,bp);
        option(d,list,"Ad blocker",()->{
            adBlock=!adBlock;
            settings.edit().putBoolean("adBlock",adBlock).apply();
            if(adBlock)ensureBlocklist();
            Toast.makeText(this,adBlock?"Ad blocker on":"Ad blocker off",0).show();
        });
    }
    void updateBlocklist(){
        blockUpdating=true;
        Toast.makeText(this,"Updating AdGuard filter…",0).show();
        new Thread(()->{
            HttpURLConnection conn=null;
            try{
                conn=(HttpURLConnection)new URL(ADGUARD_URL).openConnection();
                conn.setConnectTimeout(15000);conn.setReadTimeout(25000);
                conn.setRequestProperty("User-Agent","Drift-Android/1.3");
                HashSet<String> next=new HashSet<>();
                try(BufferedReader r=new BufferedReader(new InputStreamReader(conn.getInputStream(),StandardCharsets.UTF_8))){
                    String line;
                    while((line=r.readLine())!=null){
                        if(!line.startsWith("||"))continue;
                        int caret=line.indexOf('^',2);
                        if(caret==-1)continue;
                        String mod=line.substring(caret+1);
                        if(!mod.isEmpty()&&!mod.equals("$important")&&!mod.equals("$third-party"))continue;
                        String dom=line.substring(2,caret).trim().toLowerCase(Locale.ROOT);
                        if(dom.isEmpty()||dom.contains("*")||dom.contains("/")||dom.contains(":"))continue;
                        if(dom.indexOf('.')==-1||dom.matches("^[0-9.]+$"))continue;
                        next.add(dom);
                    }
                }
                if(next.isEmpty())throw new IOException("No rules parsed");
                File f=new File(getFilesDir(),"adblock.txt");
                try(BufferedWriter w=new BufferedWriter(new OutputStreamWriter(new FileOutputStream(f),StandardCharsets.UTF_8))){
                    for(String dom:next){w.write(dom);w.newLine();}
                }
                blocklist=next;
                int n=next.size();
                settings.edit().putInt("adBlockCount",n).putLong("adBlockUpdated",System.currentTimeMillis()).apply();
                runOnUiThread(()->Toast.makeText(this,"AdGuard updated: "+n+" domains",1).show());
            }catch(Exception e){
                String msg=e.getMessage()==null?"Update failed":e.getMessage();
                runOnUiThread(()->Toast.makeText(this,"AdGuard update failed: "+msg,1).show());
            }finally{
                if(conn!=null)conn.disconnect();
                blockUpdating=false;
            }
        }).start();
    }
    // --- Lightweight Violentmonkey-style Userscripts + Greasy Fork Discovery ---
    File scriptsDir(){File dir=new File(getFilesDir(),"scripts");if(!dir.exists())dir.mkdirs();return dir;}
    void ensureScripts(){
        if(scripts!=null)return;
        ArrayList<Script> list=new ArrayList<>();
        File f=new File(getFilesDir(),"scripts.json");
        if(f.exists()){
            try{
                JSONArray arr=new JSONArray(readText(f));
                for(int i=0;i<arr.length();i++){
                    JSONObject o=arr.getJSONObject(i);
                    Script sc=new Script();
                    sc.id=o.optString("id");
                    sc.name=o.optString("name","Userscript");
                    sc.match=o.optString("match","*://*/*");
                    sc.url=o.optString("url","");
                    sc.enabled=o.optBoolean("enabled",true);
                    if(!sc.id.isEmpty())list.add(sc);
                }
            }catch(Exception ignored){}
        }
        scripts=list;
    }
    void saveScripts(){
        if(scripts==null)return;
        try{
            JSONArray arr=new JSONArray();
            for(Script sc:scripts){
                JSONObject o=new JSONObject();
                o.put("id",sc.id);o.put("name",sc.name);o.put("match",sc.match);
                o.put("url",sc.url);o.put("enabled",sc.enabled);
                arr.put(o);
            }
            writeText(new File(getFilesDir(),"scripts.json"),arr.toString());
        }catch(Exception ignored){}
    }
    String readText(File f) throws IOException {
        try(FileInputStream in=new FileInputStream(f);ByteArrayOutputStream out=new ByteArrayOutputStream()){
            byte[] buf=new byte[8192];int n;
            while((n=in.read(buf))!=-1)out.write(buf,0,n);
            return out.toString("UTF-8");
        }
    }
    void writeText(File f,String s) throws IOException {
        try(FileOutputStream out=new FileOutputStream(f)){out.write(s.getBytes(StandardCharsets.UTF_8));}
    }
    String httpGet(String url) throws IOException {
        HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();
        c.setConnectTimeout(15000);c.setReadTimeout(20000);
        c.setRequestProperty("User-Agent","Drift-Android/1.3");
        try(InputStream in=c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){
            byte[] buf=new byte[8192];int n;
            while((n=in.read(buf))!=-1)out.write(buf,0,n);
            return out.toString("UTF-8");
        }finally{c.disconnect();}
    }
    String parseMeta(String code,String key){
        int start=code.indexOf("// ==UserScript==");
        int end=code.indexOf("// ==/UserScript==");
        if(start==-1||end<=start)return "";
        StringBuilder sb=new StringBuilder();
        for(String line:code.substring(start,end).split("\\r?\\n")){
            String t=line.trim();
            if(t.startsWith("//")){
                String body=t.substring(2).trim();
                if(body.startsWith("@"+key+" ")||body.startsWith("@"+key+"\t")){
                    String val=body.substring(key.length()+1).trim();
                    if(!val.isEmpty()){if(sb.length()>0)sb.append('\n');sb.append(val);}
                }
            }
        }
        return sb.toString();
    }
    boolean matchesUrl(String patterns,String url){
        if(url==null||patterns==null||patterns.isEmpty())return false;
        for(String raw:patterns.split("[\\r\\n,]+")){
            String p=raw.trim();if(p.isEmpty())continue;
            if(p.equals("<all_urls>")||p.equals("*://*/*")||p.equals("*"))return true;
            StringBuilder rx=new StringBuilder("^");
            for(int i=0;i<p.length();i++){
                char ch=p.charAt(i);
                if(ch=='*')rx.append(".*");
                else if("\\.+?^${}()|[]".indexOf(ch)>=0)rx.append('\\').append(ch);
                else rx.append(ch);
            }
            rx.append('$');
            if(url.matches(rx.toString()))return true;
        }
        return false;
    }
    void runScripts(WebView v,String url){
        if(url==null||!valid(url))return;
        ensureScripts();
        if(scripts.isEmpty())return;
        String shim="const GM_addStyle=c=>{const s=document.createElement('style');s.textContent=c;(document.head||document.documentElement).appendChild(s);return s;};"+
            "const GM_getValue=(k,d)=>{try{const v=localStorage.getItem('__dgm_'+k);return v===null?d:JSON.parse(v);}catch(e){return d;}};"+
            "const GM_setValue=(k,v)=>{try{localStorage.setItem('__dgm_'+k,JSON.stringify(v));}catch(e){}};"+
            "const GM_removeValue=k=>{try{localStorage.removeItem('__dgm_'+k);}catch(e){}};"+
            "const GM_info={scriptHandler:'Drift'};const unsafeWindow=window;";
        for(Script sc:scripts){
            if(!sc.enabled||!matchesUrl(sc.match,url))continue;
            File f=new File(scriptsDir(),sc.id+".js");
            if(!f.exists())continue;
            try{
                String code=readText(f);
                v.evaluateJavascript("(()=>{"+shim+"\n"+code+"\n})()",null);
            }catch(Exception ignored){}
        }
    }
    void installScriptCode(String code,String sourceUrl){
        if(code==null||code.trim().isEmpty()){Toast.makeText(this,"Empty script",0).show();return;}
        ensureScripts();
        String name=parseMeta(code,"name");
        if(name.isEmpty())name=sourceUrl!=null&&!sourceUrl.isEmpty()?Uri.parse(sourceUrl).getLastPathSegment():"Custom script";
        if(name==null||name.isEmpty())name="Custom script";
        if(name.contains("\n"))name=name.substring(0,name.indexOf('\n')).trim();
        String match=parseMeta(code,"match");
        if(match.isEmpty())match=parseMeta(code,"include");
        if(match.isEmpty())match="*://*/*";
        Script sc=new Script();
        sc.id=UUID.randomUUID().toString().substring(0,8);
        sc.name=name;sc.match=match;sc.url=sourceUrl==null?"":sourceUrl;sc.enabled=true;
        try{
            writeText(new File(scriptsDir(),sc.id+".js"),code);
            scripts.add(sc);saveScripts();
            Toast.makeText(this,"Installed: "+sc.name,1).show();
        }catch(Exception e){
            Toast.makeText(this,"Failed to save script",0).show();
        }
    }
    void installScriptUrl(String url){
        if(!valid(url)){Toast.makeText(this,"Invalid URL",0).show();return;}
        Toast.makeText(this,"Downloading script…",0).show();
        new Thread(()->{
            try{
                String code=httpGet(url);
                runOnUiThread(()->installScriptCode(code,url));
            }catch(Exception e){
                runOnUiThread(()->Toast.makeText(this,"Download failed",1).show());
            }
        }).start();
    }
    void scriptsSheet(){
        ensureScripts();
        LinearLayout list=row(true);Dialog d=sheet("Userscripts",list);
        option(d,list,"Discover & search",()->discoverScripts(null));
        option(d,list,"Install from URL",()->{
            EditText input=new EditText(this);input.setSingleLine();input.setHint("https://.../*.user.js");
            new AlertDialog.Builder(this).setTitle("Install userscript").setView(input)
                .setPositiveButton("Install",(x,i)->installScriptUrl(input.getText().toString().trim()))
                .setNegativeButton("Cancel",null).show();
        });
        option(d,list,"Add script",()->{
            EditText code=new EditText(this);code.setHint("// ==UserScript==\n// @name My Script\n// @match *://*/*\n// ==/UserScript==");
            code.setMinLines(6);code.setGravity(Gravity.TOP);
            new AlertDialog.Builder(this).setTitle("New userscript").setView(code)
                .setPositiveButton("Save",(x,i)->installScriptCode(code.getText().toString(),""))
                .setNegativeButton("Cancel",null).show();
        });
        if(scripts.isEmpty()){
            TextView empty=label("No scripts installed yet",14,muted);
            empty.setGravity(Gravity.CENTER_VERTICAL);empty.setPadding(dp(12),dp(6),dp(12),dp(6));
            list.addView(empty,F,dp(42));
        }else{
            for(Script sc:new ArrayList<>(scripts)){
                LinearLayout line=row(false);
                TextView name=label(sc.name,15,sc.enabled?ink:muted);
                name.setGravity(Gravity.CENTER_VERTICAL);name.setPadding(dp(10),0,0,0);
                flex(line,name,50);
                TextView st=label(sc.enabled?"On":"Off",12,sc.enabled?blue:muted);
                st.setBackground(pill(sc.enabled?0xff15223b:0xff202126,14));
                line.addView(st,dp(44),dp(26));
                click(name,sc.name,()->{sc.enabled=!sc.enabled;saveScripts();d.dismiss();scriptsSheet();});
                line.addView(icon("Close",muted,()->{
                    scripts.remove(sc);new File(scriptsDir(),sc.id+".js").delete();saveScripts();
                    d.dismiss();scriptsSheet();
                }),dp(44),dp(44));
                list.addView(line,F,dp(52));
            }
        }
    }
    void discoverScripts(String initialQuery){
        LinearLayout list=row(true);Dialog d=sheet("Discover scripts",list);
        LinearLayout searchBox=row(false);searchBox.setBackground(rim(0xff14161b,22));
        EditText q=new EditText(this);q.setBackground(null);q.setSingleLine();
        q.setTextColor(ink);q.setHintTextColor(muted);q.setTextSize(14);
        q.setHint("Search Greasy Fork…");q.setPadding(dp(14),0,dp(8),0);
        if(initialQuery!=null)q.setText(initialQuery);
        flex(searchBox,q,44);
        LinearLayout results=row(true);
        Runnable[] runSearch=new Runnable[1];
        Runnable searchSite=()->{
            String host=(!current.home&&current.url!=null)?Uri.parse(current.url).getHost():null;
            if(host==null||host.isEmpty()){Toast.makeText(this,"Open a website first",0).show();return;}
            if(host.startsWith("www."))host=host.substring(4);
            fetchGreasyFork("https://api.greasyfork.org/en/scripts.json?site="+Uri.encode(host)+"&sort=total_installs",results,d);
        };
        runSearch[0]=()->{
            String term=q.getText().toString().trim();
            String url=term.isEmpty()
                ?"https://api.greasyfork.org/en/scripts.json?sort=total_installs"
                :"https://api.greasyfork.org/en/scripts.json?q="+Uri.encode(term)+"&sort=total_installs";
            fetchGreasyFork(url,results,d);
        };
        searchBox.addView(icon("Search",blue,()->runSearch[0].run()),dp(44),dp(44));
        LinearLayout.LayoutParams sbp=new LinearLayout.LayoutParams(F,dp(44));
        sbp.setMargins(dp(4),dp(4),dp(4),dp(8));list.addView(searchBox,sbp);
        LinearLayout quick=row(false);
        if(!current.home&&current.url!=null&&valid(current.url)){
            TextView siteBtn=label("This site",13,blue);siteBtn.setBackground(pill(0xff15223b,16));
            click(siteBtn,"This site",searchSite);
            LinearLayout.LayoutParams p1=new LinearLayout.LayoutParams(0,dp(34),1);p1.setMargins(dp(4),0,dp(4),dp(8));
            quick.addView(siteBtn,p1);
        }
        TextView browseBtn=label("Browse Greasy Fork",13,ink);browseBtn.setBackground(pill(0xff202126,16));
        click(browseBtn,"Browse Greasy Fork",()->{d.dismiss();navigate("https://greasyfork.org/en/scripts");});
        LinearLayout.LayoutParams p2=new LinearLayout.LayoutParams(0,dp(34),1);p2.setMargins(dp(4),0,dp(4),dp(8));
        quick.addView(browseBtn,p2);
        list.addView(quick,F,W);
        q.setOnEditorActionListener((v,id,k)->{runSearch[0].run();return true;});
        list.addView(results,F,W);
        runSearch[0].run();
    }
    void fetchGreasyFork(String url,LinearLayout results,Dialog d){
        results.removeAllViews();
        TextView loading=label("Loading from Greasy Fork…",13,muted);
        loading.setPadding(0,dp(12),0,dp(12));results.addView(loading,F,W);
        new Thread(()->{
            try{
                JSONArray arr=new JSONArray(httpGet(url));
                runOnUiThread(()->{
                    results.removeAllViews();
                    int limit=Math.min(arr.length(),15);
                    if(limit==0){
                        TextView empty=label("No matching scripts found",13,muted);
                        empty.setPadding(0,dp(12),0,dp(12));results.addView(empty,F,W);return;
                    }
                    for(int i=0;i<limit;i++){
                        JSONObject o=arr.optJSONObject(i);if(o==null)continue;
                        String name=o.optString("name","Script");
                        String desc=o.optString("description","");
                        String codeUrl=o.optString("code_url","");
                        int installs=o.optInt("total_installs",0);
                        String ver=o.optString("version","");
                        LinearLayout cardRow=row(false);cardRow.setPadding(dp(8),dp(8),dp(6),dp(8));
                        LinearLayout textCol=row(true);textCol.setGravity(Gravity.START);
                        TextView nt=label(name,14,ink);nt.setGravity(Gravity.START);nt.setTypeface(Typeface.DEFAULT_BOLD);
                        TextView dt=label(desc.isEmpty()?(installs+" installs"):(desc+"  •  "+installs+" installs"+(ver.isEmpty()?"":"  •  v"+ver)),12,muted);
                        dt.setGravity(Gravity.START);
                        textCol.addView(nt,F,W);textCol.addView(dt,F,W);
                        cardRow.addView(textCol,new LinearLayout.LayoutParams(0,W,1));
                        if(!codeUrl.isEmpty()){
                            TextView inst=label("Install",12,blue);inst.setBackground(pill(0xff15223b,14));
                            click(inst,"Install "+name,()->{d.dismiss();installScriptUrl(codeUrl);});
                            LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(dp(64),dp(30));
                            ip.leftMargin=dp(8);cardRow.addView(inst,ip);
                        }
                        results.addView(cardRow,F,W);
                    }
                });
            }catch(Exception e){
                runOnUiThread(()->{
                    results.removeAllViews();
                    TextView err=label("Could not reach Greasy Fork",13,muted);
                    err.setPadding(0,dp(12),0,dp(12));results.addView(err,F,W);
                });
            }
        }).start();
    }
    boolean valid(String s){
        if(s==null||s.matches("(?s).*\\s.*"))return false;
        Uri u=Uri.parse(s);return ("https".equalsIgnoreCase(u.getScheme())||"http".equalsIgnoreCase(u.getScheme()))
            &&!TextUtils.isEmpty(u.getHost());
    }
    boolean googleWarmed;
    void warmGoogle(){
        if(googleWarmed)return;
        googleWarmed=true;
        new Thread(()->{
            HttpURLConnection c=null;
            try{
                c=(HttpURLConnection)new URL("https://www.google.com/generate_204").openConnection();
                c.setRequestMethod("HEAD");
                c.setConnectTimeout(4000);c.setReadTimeout(4000);
                c.getResponseCode();
            }catch(Exception ignored){}
            finally{if(c!=null)c.disconnect();}
        }).start();
    }
    String trimGoogleSearchUrl(String url){
        if(!isGoogleHost(url))return url;
        Uri u=Uri.parse(url);
        if(!"/search".equals(u.getPath())||u.getQueryParameter("q")==null)return url;
        if(u.getQueryParameter("udm")!=null||u.getQueryParameter("tbm")!=null)return url;
        Uri.Builder b=u.buildUpon().appendQueryParameter("udm","14");
        if(u.getQueryParameter("pws")==null)b.appendQueryParameter("pws","0");
        return b.build().toString();
    }
    boolean isGoogleTelemetry(Uri u){
        if(u==null||!isGoogleHost(u.toString()))return false;
        String p=u.getPath();
        return p!=null&&(p.startsWith("/gen_204")||p.startsWith("/client_204")||p.startsWith("/log")||p.startsWith("/complete/search"));
    }
    void navigate(String url){
        if(!valid(url))return;
        url=trimGoogleSearchUrl(url);
        getSystemService(InputMethodManager.class).hideSoftInputFromWindow(root.getWindowToken(),0);
        if(current.web==null)current.web=createWeb(current);
        current.url=url;current.title="";current.home=false;show();current.web.loadUrl(url);
    }
    boolean isGoogleHost(String url){
        if(url==null)return false;
        String h=Uri.parse(url).getHost();
        return h!=null&&h.matches("(?i)^(?:(?:www|m|news|images|translate|scholar|books|maps)\\.)?google\\.(?:[a-z]{2,3}|com?\\.[a-z]{2})$");
    }
    void setDarkMode(WebSettings s,boolean on){
        if(Build.VERSION.SDK_INT>=33)s.setAlgorithmicDarkeningAllowed(on);
    }
    void hideForDarkLoad(Tab tab){
        if(!darkPages||tab.web==null)return;
        if(tab.revealTask!=null)uiHandler.removeCallbacks(tab.revealTask);
        tab.revealed=false;
        tab.web.animate().cancel();
        tab.web.setAlpha(0f);
        tab.web.setTranslationY(dp(8));
        tab.revealTask=()->{
            if(tab.web!=null&&!tab.revealed){
                stylePage(tab.web,tab.url,()->revealWeb(tab));
            }
        };
        uiHandler.postDelayed(tab.revealTask,650);
    }
    void revealWeb(Tab tab){
        if(tab.revealTask!=null){uiHandler.removeCallbacks(tab.revealTask);tab.revealTask=null;}
        if(tab.web==null||tab.revealed)return;
        tab.revealed=true;
        tab.web.animate().cancel();
        tab.web.animate().alpha(1f).translationY(0f).setDuration(220).setInterpolator(ease).start();
    }
    // Keep sites' own dark themes; use native algorithmic darkening on API 33+,
    // CSS invert fallback on older WebViews, and a live soft AMOLED black theme only on Google.
    void stylePage(WebView web,String url,Runnable after){
        String target=url!=null?url:web.getUrl();
        boolean google=isGoogleHost(target);
        String remove="if(window.__driftObs){window.__driftObs.disconnect();window.__driftObs=null;}"+
            "const old=document.getElementById('"+styleId+"');if(old)old.remove();"+
            "for(const el of document.querySelectorAll('[data-drift-bg]')){el.style.removeProperty('background-color');if(el.dataset.driftBg)el.style.backgroundColor=el.dataset.driftBg;delete el.dataset.driftBg;}"+
            "for(const el of document.querySelectorAll('[data-drift-bi]')){el.style.removeProperty('background-image');if(el.dataset.driftBi)el.style.backgroundImage=el.dataset.driftBi;delete el.dataset.driftBi;}"+
            "for(const el of document.querySelectorAll('[data-drift-bc]')){el.style.removeProperty('border-color');if(el.dataset.driftBc)el.style.borderColor=el.dataset.driftBc;delete el.dataset.driftBc;}"+
            "for(const el of document.querySelectorAll('[data-drift-fg]')){el.style.removeProperty('color');if(el.dataset.driftFg)el.style.color=el.dataset.driftFg;delete el.dataset.driftFg;}";
        if(!darkPages){
            web.evaluateJavascript("(()=>{"+remove+"})()",v->{if(after!=null)after.run();});
            return;
        }
        if(google){
            String css=
                ":root,html,body{color-scheme:dark!important;background:#000!important;background-color:#000!important;color:#d6dae2!important;transition:background-color 180ms ease;--xhUGwc:#000;--aYn2S:#0e0f13;--YLNNHc:#d6dae2;--IXoxUe:#9aa0ab;--bbQxAb:#b7beca;--gS5jXb:#1c1e24;--mXZkqc:#1c1e24;--jkqx2:#8ab4f8;--TMYS9:#8ab4f8;--COEmY:#d6dae2}"+
                "a,a:link{color:#8ab4f8!important}a:visited{color:#c19bf5!important}"+
                "input,textarea,select{color:#d6dae2!important;caret-color:#8ab4f8!important}"+
                "input::placeholder,textarea::placeholder{color:#787f8c!important}"+
                "hr,[role='separator']{border-color:#1c1e24!important;background-color:#1c1e24!important}";
            // Never tear down and re-apply existing Google styles (prevents flashing).
            // Observe newly added nodes (infinite scroll / hydration) and paint them via rAF.
            String script=
                "if(!document.documentElement)return;"+
                "if(!document.getElementById('"+styleId+"')){"+
                "const s=document.createElement('style');s.id='"+styleId+"';"+
                "s.textContent=\""+css+"\";"+
                "(document.head||document.documentElement).appendChild(s);}"+
                "if(!document.body)return;"+
                "if(!window.__driftPaint){"+
                "const SEL='body,header,footer,main,nav,section,article,aside,div,span,p,h1,h2,h3,a,button,li,table,tr,td,th,form,g-card,g-menu,g-scrolling-carousel';"+
                "const parse=c=>{const m=c&&c.match(/[0-9.]+/g);if(!m||m.length<3)return null;return m.map(Number);};"+
                "const neu=c=>Math.max(c[0],c[1],c[2])-Math.min(c[0],c[1],c[2])<=22;"+
                "const lum=c=>c[0]*.21+c[1]*.72+c[2]*.07;"+
                "const neuGrad=bi=>{if(!bi||!bi.includes('gradient(')||bi.includes('url('))return false;"+
                "const cs=bi.match(/rgba?\\([^)]+\\)/g);return cs&&cs.length>0&&cs.every(x=>{const p=parse(x);return p&&neu(p);});};"+
                "const set=(el,k,prop,val)=>{if(!(k in el.dataset))el.dataset[k]=el.style[prop]||'';el.style.setProperty(prop.replace(/[A-Z]/g,m=>'-'+m.toLowerCase()),val,'important');};"+
                "const paint=el=>{"+
                "if(!el||el.nodeType!==1)return;"+
                "const st=getComputedStyle(el);"+
                "if(neuGrad(st.backgroundImage))set(el,'driftBi','backgroundImage','none');"+
                "const bg=parse(st.backgroundColor);"+
                "if(bg&&(bg.length<4||bg[3]>=0.5)&&neu(bg)){"+
                "const l=lum(bg);"+
                "if(l>220||(l>=4&&l<=80)){"+
                "const vw=window.innerWidth||360,tag=el.tagName;"+
                "const full=tag==='BODY'||tag==='HTML'||tag==='MAIN'||tag==='HEADER'||tag==='FOOTER'||tag==='NAV'||(el.offsetWidth>=vw*0.92&&el.offsetHeight>=36);"+
                "set(el,'driftBg','backgroundColor',full||l>220?'#000':'#0e0f13');}}"+
                "const fg=parse(st.color);"+
                "if(fg&&neu(fg)&&lum(fg)>228)set(el,'driftFg','color','#d6dae2');"+
                "if(parseFloat(st.borderTopWidth)>0){const bc=parse(st.borderTopColor);if(bc&&(bc.length<4||bc[3]>=0.4)&&neu(bc)&&lum(bc)>110)set(el,'driftBc','borderColor','#262932');}};"+
                "window.__driftPaint=root=>{if(!root||root.nodeType!==1)return;paint(root);const list=root.querySelectorAll(SEL);for(let i=0;i<list.length;i++)paint(list[i]);};}"+
                "window.__driftPaint(document.body);"+
                "if(!window.__driftObs){"+
                "const q=new Set();let raf=0;"+
                "window.__driftObs=new MutationObserver(muts=>{"+
                "for(const m of muts)for(const n of m.addedNodes)if(n.nodeType===1)q.add(n);"+
                "if(q.size&&!raf)raf=requestAnimationFrame(()=>{raf=0;const arr=Array.from(q);q.clear();for(const n of arr)if(n.isConnected)window.__driftPaint(n);});});"+
                "window.__driftObs.observe(document.body,{childList:true,subtree:true});}";
            web.evaluateJavascript("(()=>{"+script+"})()",v->{if(after!=null)after.run();});
            return;
        }
        boolean nativeDark=Build.VERSION.SDK_INT>=33;
        String apply="if(!document.body)return;const root=document.documentElement;"+
            "const parse=c=>{const m=c&&c.match(/[0-9.]+/g);if(!m||m.length<3)return null;return m.map(Number);};"+
            "const lum=c=>c[0]*.21+c[1]*.72+c[2]*.07;"+
            "const opaqueBg=el=>{if(!el||el.nodeType!==1)return null;const p=parse(getComputedStyle(el).backgroundColor);return p&&(p.length<4||p[3]>=0.4)?p:null;};"+
            "let dark=null;"+
            "const meta=document.querySelector('meta[name=\"color-scheme\"]');"+
            "if(meta&&/\\bdark\\b/i.test(meta.content||''))dark=true;"+
            "if(dark===null&&/\\bdark\\b/i.test(getComputedStyle(root).colorScheme||''))dark=true;"+
            "if(dark===null){for(const el of [document.body,root,document.querySelector('main,#app,#root,#__next,#content,.app')]){"+
            "const p=opaqueBg(el);if(p){dark=lum(p)<130;break;}}}"+
            "if(dark===null&&document.elementFromPoint){"+
            "let el=document.elementFromPoint((window.innerWidth||360)/2,(window.innerHeight||640)/2);"+
            "while(el&&dark===null){const p=opaqueBg(el);if(p){dark=lum(p)<130;break;}el=el.parentElement;}}"+
            "if(dark===null){const fg=parse(getComputedStyle(document.body).color);if(fg)dark=lum(fg)>140;}"+
            "if(dark===null)return;"+
            "const want=dark?'html,body{background-color:#000!important;transition:background-color 180ms ease}':"+
            (nativeDark?"'';":
            "'html,body{background-color:#fff!important}html{filter:invert(1) hue-rotate(180deg)!important;transition:filter 180ms ease}"+
            "img,video,canvas,embed,object,iframe{filter:invert(1) hue-rotate(180deg)!important}';")+
            "const cur=document.getElementById('"+styleId+"');"+
            "if(cur){if(cur.textContent===want)return;cur.remove();}"+
            "if(!want)return;"+
            "const s=document.createElement('style');s.id='"+styleId+"';s.textContent=want;"+
            "(document.head||root).appendChild(s);";
        web.evaluateJavascript("(()=>{"+apply+"})()",v->{if(after!=null)after.run();});
    }
    static final int DOWNLOAD_PERMISSION=41;
    Runnable pendingDownload;
    Dialog downloadDialog;

    void sendExternalDownload(Uri uri){
        // Only share the link. Session headers stay out of the chooser.
        Intent send=new Intent(Intent.ACTION_SEND).setType("text/plain")
            .putExtra(Intent.EXTRA_TEXT,uri.toString());
        try{startActivity(Intent.createChooser(send,"Send to download manager"));}
        catch(ActivityNotFoundException e){Toast.makeText(this,"No app can receive this link",1).show();}
    }
    void downloadsSheet(){
        LinearLayout list=row(true);Dialog d=sheet("Downloads",list);
        DownloadManager dm=getSystemService(DownloadManager.class);
        int shown=0;
        try(android.database.Cursor c=dm!=null?dm.query(new DownloadManager.Query()):null){
            if(c!=null){
                int idCol=c.getColumnIndex(DownloadManager.COLUMN_ID);
                int titleCol=c.getColumnIndex(DownloadManager.COLUMN_TITLE);
                int statusCol=c.getColumnIndex(DownloadManager.COLUMN_STATUS);
                int totalCol=c.getColumnIndex(DownloadManager.COLUMN_TOTAL_SIZE_BYTES);
                int sofarCol=c.getColumnIndex(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR);
                int mimeCol=c.getColumnIndex(DownloadManager.COLUMN_MEDIA_TYPE);
                int localCol=c.getColumnIndex(DownloadManager.COLUMN_LOCAL_URI);
                int reasonCol=c.getColumnIndex(DownloadManager.COLUMN_REASON);
                while(c.moveToNext()&&shown<40){
                    shown++;
                    final long id=idCol>=0?c.getLong(idCol):-1;
                    String title=titleCol>=0?c.getString(titleCol):"Download";
                    int st=statusCol>=0?c.getInt(statusCol):0;
                    long total=totalCol>=0?c.getLong(totalCol):-1;
                    long sofar=sofarCol>=0?c.getLong(sofarCol):0;
                    String mime=mimeCol>=0?c.getString(mimeCol):null;
                    String local=localCol>=0?c.getString(localCol):null;
                    String badge=st==DownloadManager.STATUS_SUCCESSFUL?"Done":
                        st==DownloadManager.STATUS_RUNNING?(total>0?(sofar*100/total)+"%":"Active"):
                        st==DownloadManager.STATUS_PENDING?"Queued":
                        st==DownloadManager.STATUS_PAUSED?"Paused":"Failed";
                    String size=total>0?android.text.format.Formatter.formatFileSize(this,total):
                        sofar>0?android.text.format.Formatter.formatFileSize(this,sofar):"";
                    String sub=size.isEmpty()?badge:size+" · "+badge;
                    if(st==DownloadManager.STATUS_FAILED&&reasonCol>=0)sub+=" ("+c.getInt(reasonCol)+")";
                    LinearLayout line=row(false);
                    TextView nameView=label(title==null?"Download":title,15,ink);
                    nameView.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
                    nameView.setSingleLine(true);nameView.setEllipsize(TextUtils.TruncateAt.MIDDLE);
                    TextView subView=label(sub,12,st==DownloadManager.STATUS_SUCCESSFUL?blue:muted);
                    subView.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
                    LinearLayout meta=row(true);meta.setPadding(dp(8),0,dp(4),0);
                    meta.addView(nameView,F,W);meta.addView(subView,F,W);
                    flex(line,meta,56);
                    final Uri openUri=local!=null?Uri.parse(local):dm.getUriForDownloadedFile(id);
                    final String openMime=mime!=null?mime:"*/*";
                    if(st==DownloadManager.STATUS_SUCCESSFUL){
                        click(meta,title,()->{
                            d.dismiss();
                            Uri contentUri=dm.getUriForDownloadedFile(id);
                            Intent view=new Intent(Intent.ACTION_VIEW)
                                .setDataAndType(contentUri!=null?contentUri:openUri,openMime)
                                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_ACTIVITY_NEW_TASK);
                            try{startActivity(view);}
                            catch(ActivityNotFoundException e){Toast.makeText(this,"No app can open this file",1).show();}
                        });
                    }
                    line.addView(icon("Close",muted,()->{
                        dm.remove(id);d.dismiss();downloadsSheet();
                    }),dp(44),dp(44));
                    list.addView(line,F,dp(56));
                }
            }
        }catch(RuntimeException e){
            TextView err=label("Couldn’t read downloads.",14,muted);
            err.setPadding(dp(10),dp(12),dp(10),dp(12));list.addView(err,F,W);
        }
        if(shown==0){
            TextView empty=label("No downloads yet.",15,muted);
            empty.setPadding(dp(10),dp(16),dp(10),dp(16));list.addView(empty,F,W);
        }
        option(d,list,"Open in Files app",()->{
            try{startActivity(new Intent(DownloadManager.ACTION_VIEW_DOWNLOADS));}
            catch(ActivityNotFoundException e){Toast.makeText(this,"Open Downloads in your Files app",1).show();}
        });
    }
    void offerDownload(String url,String agent,String disposition,String mime,long bytes){
        offerDownload(url,agent,disposition,mime,bytes,false);
    }
    void offerDownload(String url,String agent,String disposition,String mime,long bytes,boolean isImage){
        if(isFinishing()||isDestroyed())return;
        if(!valid(url)){
            Toast.makeText(this,"This file needs a direct HTTP or HTTPS download link",1).show();
            return;
        }
        Uri uri=Uri.parse(url).normalizeScheme();
        String cleanMime=cleanMimeType(mime);
        if(cleanMime==null)cleanMime=mimeFromQuery(uri);
        String guessed=downloadName(URLUtil.guessFileName(url,disposition,cleanMime));
        boolean needsProbe=guessed.toLowerCase(Locale.ROOT).endsWith(".bin")&&(cleanMime==null||cleanMime.equals("application/octet-stream"));
        if(needsProbe){
            final String knownMime=cleanMime;
            new Thread(()->{
                String probedMime=knownMime;
                String probedDisp=disposition;
                long probedBytes=bytes;
                HttpURLConnection conn=null;
                try{
                    conn=(HttpURLConnection)new URL(uri.toString()).openConnection();
                    conn.setRequestMethod("HEAD");
                    conn.setInstanceFollowRedirects(true);
                    conn.setConnectTimeout(4000);conn.setReadTimeout(4000);
                    if(!TextUtils.isEmpty(agent))conn.setRequestProperty("User-Agent",agent);
                    String cookies=android.webkit.CookieManager.getInstance().getCookie(uri.toString());
                    if(!TextUtils.isEmpty(cookies))conn.setRequestProperty("Cookie",cookies);
                    int code=conn.getResponseCode();
                    if(code>=400){
                        conn.disconnect();
                        conn=(HttpURLConnection)new URL(uri.toString()).openConnection();
                        conn.setRequestProperty("Range","bytes=0-0");
                        conn.setInstanceFollowRedirects(true);
                        conn.setConnectTimeout(4000);conn.setReadTimeout(4000);
                        if(!TextUtils.isEmpty(agent))conn.setRequestProperty("User-Agent",agent);
                        if(!TextUtils.isEmpty(cookies))conn.setRequestProperty("Cookie",cookies);
                    }
                    String ct=cleanMimeType(conn.getContentType());
                    if(ct!=null&&!ct.equals("application/octet-stream"))probedMime=ct;
                    String cd=conn.getHeaderField("Content-Disposition");
                    if(!TextUtils.isEmpty(cd))probedDisp=cd;
                    long cl=conn.getContentLengthLong();
                    if(cl>0&&probedBytes<=0)probedBytes=cl;
                }catch(Exception ignored){
                }finally{if(conn!=null)conn.disconnect();}
                if((probedMime==null||probedMime.equals("application/octet-stream"))&&isImage)probedMime="image/jpeg";
                final String fMime=probedMime,fDisp=probedDisp;
                final long fBytes=probedBytes;
                runOnUiThread(()->showOrRunDownload(uri,agent,fDisp,fMime,fBytes));
            }).start();
            return;
        }
        showOrRunDownload(uri,agent,disposition,cleanMime,bytes);
    }
    void showOrRunDownload(Uri uri,String agent,String disposition,String mime,long bytes){
        if(isFinishing()||isDestroyed())return;
        String name=fixExtension(downloadName(URLUtil.guessFileName(uri.toString(),disposition,mime)),mime);
        if("builtin".equals(downloadMode)){saveDownload(uri,name,mime,agent);return;}
        if("external".equals(downloadMode)){sendExternalDownload(uri);return;}
        if(downloadDialog!=null&&downloadDialog.isShowing())return;
        String size=bytes>0?" · "+android.text.format.Formatter.formatFileSize(this,bytes):"";
        LinearLayout list=row(true);
        Dialog d=sheet("Download file?",list);
        downloadDialog=d;
        TextView info=label(name+"\n"+uri.getHost()+size,13,muted);
        info.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
        info.setPadding(dp(10),0,dp(10),dp(8));
        info.setSingleLine(false);info.setMaxLines(3);
        list.addView(info,F,W);
        option(d,list,"Download (Built-in)",()->saveDownload(uri,name,mime,agent));
        option(d,list,"Send to external app",()->sendExternalDownload(uri));
        option(d,list,"Download mode",this::downloadModeSheet);
    }
    static String cleanMimeType(String raw){
        if(TextUtils.isEmpty(raw))return null;
        String t=raw.split(";",2)[0].trim().toLowerCase(Locale.ROOT);
        return t.isEmpty()?null:t;
    }
    static String mimeFromQuery(Uri uri){
        for(String key:new String[]{"format","fm","fmt","ext","type","mime"}){
            String v=uri.getQueryParameter(key);
            if(TextUtils.isEmpty(v))continue;
            v=v.trim().toLowerCase(Locale.ROOT);
            if(v.contains("/"))return v;
            if(v.equals("jpg")||v.equals("jpeg"))return "image/jpeg";
            if(v.equals("png"))return "image/png";
            if(v.equals("webp"))return "image/webp";
            if(v.equals("gif"))return "image/gif";
            if(v.equals("avif"))return "image/avif";
            if(v.equals("bmp"))return "image/bmp";
            if(v.equals("svg"))return "image/svg+xml";
            String m=MimeTypeMap.getSingleton().getMimeTypeFromExtension(v);
            if(m!=null)return m;
        }
        return null;
    }
    static String fixExtension(String name,String mime){
        if(mime==null)return name;
        String lower=name.toLowerCase(Locale.ROOT);
        if(!lower.endsWith(".bin"))return name;
        String ext=null;
        if(mime.equals("image/jpeg"))ext="jpg";
        else if(mime.equals("image/png"))ext="png";
        else if(mime.equals("image/webp"))ext="webp";
        else if(mime.equals("image/gif"))ext="gif";
        else if(mime.equals("image/avif"))ext="avif";
        else ext=MimeTypeMap.getSingleton().getExtensionFromMimeType(mime);
        if(TextUtils.isEmpty(ext)||ext.equals("bin"))return name;
        return name.substring(0,name.length()-4)+"."+ext;
    }
    void contextMenu(String url,String agent,boolean isLink,boolean isImage){
        if(isFinishing()||isDestroyed()||!valid(url))return;
        Uri uri=Uri.parse(url).normalizeScheme();
        String guessedMime=mimeFromQuery(uri);
        if(guessedMime==null&&isImage)guessedMime="image/jpeg";
        String name=fixExtension(downloadName(URLUtil.guessFileName(url,null,guessedMime)),guessedMime);
        LinearLayout list=row(true);
        Dialog d=sheet(isLink?"Link":"Image",list);
        TextView info=label(uri.getHost()+(name.isEmpty()?"":"\n"+name),13,muted);
        info.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
        info.setPadding(dp(10),0,dp(10),dp(8));
        info.setSingleLine(false);info.setMaxLines(2);
        list.addView(info,F,W);
        if(isLink){
            option(d,list,"Open in new tab",()->{
                Tab next=new Tab();tabs.add(next);current=next;navigate(uri.toString());
            });
        }
        option(d,list,"Download",()->offerDownload(uri.toString(),agent,null,null,-1,isImage));
        option(d,list,"Copy link",()->{
            getSystemService(android.content.ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("URL",uri.toString()));
            Toast.makeText(this,"Link copied",0).show();
        });
        option(d,list,"Share link",()->startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND)
            .setType("text/plain").putExtra(Intent.EXTRA_TEXT,uri.toString()),"Share link")));
        option(d,list,"Download mode",this::downloadModeSheet);
    }
    static String downloadName(String guessed){
        String name=guessed.replaceAll("[\\\\\\p{Cntrl}/:*?\"<>|\\u202A-\\u202E\\u2066-\\u2069]","_")
            .trim().replaceFirst("^[.]+","").replaceFirst("[. ]+$","");
        if(name.isEmpty())return "download";
        if(name.getBytes(StandardCharsets.UTF_8).length<=220)return name;
        int dot=name.lastIndexOf('.');
        String ext=dot>0&&name.length()-dot<=16?name.substring(dot):"";
        return name.substring(0,name.offsetByCodePoints(0,50))+ext;
    }
    void saveDownload(Uri uri,String name,String mime,String agent){
        String permission=android.Manifest.permission.WRITE_EXTERNAL_STORAGE;
        if(Build.VERSION.SDK_INT<29&&checkSelfPermission(permission)!=android.content.pm.PackageManager.PERMISSION_GRANTED){
            pendingDownload=()->saveDownload(uri,name,mime,agent);
            requestPermissions(new String[]{permission},DOWNLOAD_PERMISSION);
            return;
        }
        try{
            DownloadManager.Request request=new DownloadManager.Request(uri);
            if(!TextUtils.isEmpty(agent))request.addRequestHeader("User-Agent",agent);
            String cookies=android.webkit.CookieManager.getInstance().getCookie(uri.toString());
            if(!TextUtils.isEmpty(cookies))request.addRequestHeader("Cookie",cookies);
            if(!TextUtils.isEmpty(mime))request.setMimeType(mime);
            File dir=Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
            String target=name;
            int dot=name.lastIndexOf('.');
            String stem=dot>0?name.substring(0,dot):name;
            String ext=name.substring(stem.length());
            for(int n=1;new File(dir,target).exists();n++){
                target=stem+" ("+n+")"+ext;
            }
            request.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS,target);
            request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            long id=getSystemService(DownloadManager.class).enqueue(request);
            if(id<=0)throw new IllegalStateException();
            Toast.makeText(this,"Downloading "+target,0).show();
        }catch(RuntimeException e){
            Toast.makeText(this,"Couldn’t start download. Check Android Download Manager or try External app.",1).show();
        }
    }
    @Override public void onRequestPermissionsResult(int code,String[] permissions,int[] results){
        super.onRequestPermissionsResult(code,permissions,results);
        if(code!=DOWNLOAD_PERMISSION)return;
        Runnable resume=pendingDownload;
        pendingDownload=null;
        if(resume!=null&&results.length>0&&results[0]==android.content.pm.PackageManager.PERMISSION_GRANTED)resume.run();
        else Toast.makeText(this,"Storage access required. Retry or choose External app.",1).show();
    }
    WebView createWeb(Tab tab){
        if(adBlock)ensureBlocklist();
        ensureScripts();
        WebView web=new WebView(this);WebSettings s=web.getSettings();
        web.setBackgroundColor(darkPages?Color.BLACK:Color.WHITE);
        web.setOnScrollChangeListener((v,x,y,oldX,oldY)->trackScroll(v,y,oldY));
        s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);s.setAllowFileAccess(false);s.setAllowContentAccess(false);
        s.setUseWideViewPort(true);s.setLoadWithOverviewMode(true);s.setBuiltInZoomControls(true);s.setDisplayZoomControls(false);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        setDarkMode(s,darkPages);
        web.setDownloadListener((url,agent,disposition,mime,bytes)->{
            if(tab!=current||tab.home)return;
            revealWeb(tab);
            offerDownload(url,agent,disposition,mime,bytes);
        });
        web.setOnLongClickListener(v->{
            WebView.HitTestResult hit=web.getHitTestResult();
            int kind=hit.getType();
            if(kind!=WebView.HitTestResult.SRC_ANCHOR_TYPE&&kind!=WebView.HitTestResult.IMAGE_TYPE
                    &&kind!=WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE)return false;
            if(!valid(hit.getExtra()))return false;
            boolean isLink=kind==WebView.HitTestResult.SRC_ANCHOR_TYPE||kind==WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE;
            boolean isImage=kind==WebView.HitTestResult.IMAGE_TYPE||kind==WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE;
            contextMenu(hit.getExtra(),s.getUserAgentString(),isLink,isImage);
            return true;
        });
        web.setWebViewClient(new WebViewClient(){
            public WebResourceResponse shouldInterceptRequest(WebView v,WebResourceRequest r){
                if(!r.isForMainFrame()){
                    Uri u=r.getUrl();
                    if((adBlock&&isBlockedHost(u.getHost()))||isGoogleTelemetry(u))
                        return new WebResourceResponse("text/plain","utf-8",new ByteArrayInputStream(new byte[0]));
                }
                return null;
            }
            public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){
                String u=r.getUrl().toString();
                if(r.isForMainFrame()&&!valid(u))return true;
                String path=r.getUrl().getPath();
                if(r.isForMainFrame()&&path!=null&&path.toLowerCase(Locale.ROOT).endsWith(".user.js")){
                    new AlertDialog.Builder(Main.this).setTitle("Install userscript?")
                        .setMessage(u).setPositiveButton("Install",(x,i)->installScriptUrl(u))
                        .setNegativeButton("Cancel",null).show();
                    return true;
                }
                return false;
            }
            public void onPageStarted(WebView v,String url,Bitmap favicon){
                tab.title="";tab.url=url;tab.percent=5;
                if(darkPages)hideForDarkLoad(tab);
                if(tab==current){scrollDistance=0;floatBar(false);sync();}
            }
            public void onPageCommitVisible(WebView v,String url){
                if(darkPages&&isGoogleHost(url))stylePage(v,url,()->revealWeb(tab));
            }
            public void doUpdateVisitedHistory(WebView v,String url,boolean reload){
                tab.url=url;
                if(darkPages)stylePage(v,url,null);
                if(tab==current)sync();
            }
            public void onPageFinished(WebView v,String url){
                if(darkPages)stylePage(v,url,()->revealWeb(tab));
                else revealWeb(tab);
                runScripts(v,url);
                if(tab==current)sync();
            }
            public boolean onRenderProcessGone(WebView v,RenderProcessGoneDetail why){
                tab.web=null;tab.home=true;if(current==tab)show();v.destroy();return true;
            }
        });
        web.setWebChromeClient(new WebChromeClient(){
            public void onReceivedTitle(WebView v,String title){tab.title=title==null?"":title;}
            public void onProgressChanged(WebView v,int value){
                tab.percent=value;
                if(darkPages&&value>=75&&!tab.revealed)stylePage(v,tab.url,()->revealWeb(tab));
                if(tab==current)sync();
            }
        });return web;
    }
    void show(){
        scrollDistance=0;floatBar(false);
        root.requestFocus();stage.removeAllViews();
        for(View v:new View[]{forward,homeButton,holder,menuButton})
            v.setLayoutParams(new LinearLayout.LayoutParams(current.home?0:dp(46),F,current.home?1:0));
        for(Tab t:tabs)if(t.web!=null){if(t==current&&!t.home)t.web.onResume();else t.web.onPause();}
        if(current.home)home();
        else{
            stage.addView(current.web);
            if(current.revealed){
                current.web.setAlpha(0f);current.web.setTranslationY(dp(6));
                current.web.animate().alpha(1f).translationY(0f).setDuration(190).setInterpolator(ease).start();
            }
        }
        sync();
    }
    void installPwa(String url){
        android.content.pm.ShortcutManager sm=getSystemService(android.content.pm.ShortcutManager.class);
        if(sm==null||!sm.isRequestPinShortcutSupported()){
            Toast.makeText(this,"Launcher does not support pinned shortcuts",1).show();
            return;
        }
        String host=Uri.parse(url).getHost();
        if(host!=null&&host.startsWith("www."))host=host.substring(4);
        String def=current.title!=null&&!current.title.trim().isEmpty()?current.title.trim():(host!=null?host:"Web App");
        EditText nameInput=new EditText(this);nameInput.setSingleLine();nameInput.setText(def);nameInput.setSelection(def.length());
        new AlertDialog.Builder(this).setTitle("Install as app").setView(nameInput)
            .setPositiveButton("Install",(x,i)->{
                String label=nameInput.getText().toString().trim();
                if(label.isEmpty())label=def;
                int sz=192;
                Bitmap bmp=Bitmap.createBitmap(sz,sz,Bitmap.Config.ARGB_8888);
                Canvas c=new Canvas(bmp);
                Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
                p.setColor(0xff14161b);
                c.drawRoundRect(0,0,sz,sz,40,40,p);
                Bitmap fav=current.web!=null?current.web.getFavicon():null;
                if(fav!=null){
                    int pad=28;
                    c.drawBitmap(fav,null,new Rect(pad,pad,sz-pad,sz-pad),p);
                }else{
                    p.setColor(blue);p.setTextAlign(Paint.Align.CENTER);p.setTextSize(92);
                    p.setTypeface(Typeface.DEFAULT_BOLD);
                    String ch=label.substring(0,1).toUpperCase(Locale.ROOT);
                    Paint.FontMetrics fm=p.getFontMetrics();
                    c.drawText(ch,sz/2f,sz/2f-(fm.ascent+fm.descent)/2f,p);
                }
                Intent launch=new Intent(this,Main.class);
                launch.setAction(Intent.ACTION_VIEW);
                launch.setData(Uri.parse(url));
                launch.putExtra("standalone",true);
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
                android.content.pm.ShortcutInfo info=new android.content.pm.ShortcutInfo.Builder(this,"pwa-"+url.hashCode())
                    .setShortLabel(label.length()>25?label.substring(0,25):label)
                    .setLongLabel(label)
                    .setIcon(Icon.createWithBitmap(bmp))
                    .setIntent(launch)
                    .build();
                sm.requestPinShortcut(info,null);
                Toast.makeText(this,"Adding "+label+" to home screen",0).show();
            })
            .setNegativeButton("Cancel",null).show();
    }
    void sync(){
        Tab t=current;count.setText(tabs.size()>99?"∞":""+tabs.size());
        nav.setVisibility(standalone?View.GONE:View.VISIBLE);
        bar.setVisibility(t.home?View.GONE:View.VISIBLE);
        bar.invalidate();
        boolean editing=field.hasFocus()&&!t.home;
        if(!editing){
            Uri parsed=Uri.parse(t.url);
            String host=parsed.getHost();
            if(host!=null&&parsed.getPort()!=-1)host+=":"+parsed.getPort();
            String display=host==null?t.url:(t.url.startsWith("http://")?"http://":"")+host;
            if(!field.getText().toString().equals(display)){field.setText(display);field.setSelection(0);}
        }
        forward.setVisibility(t.home?View.VISIBLE:View.GONE);
        homeButton.setVisibility(t.home?View.VISIBLE:View.GONE);
        holder.setVisibility(editing?View.GONE:View.VISIBLE);
        menuButton.setVisibility(editing?View.GONE:View.VISIBLE);
        refresh.setVisibility(editing?View.GONE:View.VISIBLE);
        enabled(forward,t.web!=null&&(t.home||t.web.canGoForward()));
    }
    void enabled(View v,boolean on){v.setEnabled(on);v.setAlpha(on?1:.28f);}
    void previous(){
        if(field.hasFocus()){root.requestFocus();getSystemService(InputMethodManager.class).hideSoftInputFromWindow(root.getWindowToken(),0);return;}
        if(current.home){super.onBackPressed();return;}
        root.requestFocus();
        if(current.web!=null&&current.web.canGoBack())current.web.goBack();
        else if(standalone)finish();
        else{current.home=true;show();}
    }
    public void onBackPressed(){previous();}
    protected void onPause(){if(current.web!=null)current.web.onPause();super.onPause();}
    protected void onResume(){super.onResume();if(!current.home&&current.web!=null)current.web.onResume();}
    protected void onDestroy(){stage.removeAllViews();for(Tab t:tabs)if(t.web!=null)t.web.destroy();super.onDestroy();}
}


