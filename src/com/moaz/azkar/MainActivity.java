package com.moaz.azkar;

import android.Manifest;
import android.app.Activity;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;

public class MainActivity extends Activity {
    static final int GREEN=0xFF0B3D2E, GREEN2=0xFF14604A, GOLD=0xFFE0B84F;
    static int CREAM,INK,MUTED,CARD,TINT,TINT2,ACC,GOLDTXT,GOLDTXT2; static int pendingTab=-1; boolean dark;
    void applyTheme(){
        dark=p.getBoolean("dark",false);
        if(dark){CREAM=0xFF0E1512;CARD=0xFF18231E;INK=0xFFE8EFEB;MUTED=0xFF9AAAA2;TINT=0xFF23382F;TINT2=0xFF3A3217;ACC=0xFF6FD1A8;GOLDTXT=0xFFE0B84F;GOLDTXT2=0xFFE9CB7A;}
        else{CREAM=0xFFF7F3E8;CARD=0xFFFFFFFF;INK=0xFF1E2B26;MUTED=0xFF6B7A73;TINT=0xFFE9F3EE;TINT2=0xFFFFF6DC;ACC=GREEN;GOLDTXT=GOLDTXT;GOLDTXT2=GOLDTXT2;}
        getWindow().setNavigationBarColor(CARD);
    }
    class Ad extends ArrayAdapter<String>{ Ad(String[] a){super(MainActivity.this,android.R.layout.simple_spinner_dropdown_item,a);}
        View st(View v,boolean dd){TextView t=(TextView)v; t.setTextColor(INK); t.setTextSize(16); if(dd) t.setBackgroundColor(CARD); return v;}
        @Override public View getView(int i,View c,ViewGroup p){return st(super.getView(i,c,p),false);}
        @Override public View getDropDownView(int i,View c,ViewGroup p){return st(super.getDropDownView(i,c,p),true);} }
    FrameLayout content; LinearLayout bar; TextView[] tabs=new TextView[5];
    Handler h=new Handler(Looper.getMainLooper());
    Runnable ticker; Runnable backAction; int curTab=0;
    SharedPreferences p; Typeface amiri;
    String[] qNames=new String[115]; String[][] qAyahs=new String[115][];

    int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+0.5f);}

    @Override protected void onCreate(Bundle b){
        super.onCreate(b);
        p=Notifier.prefs(this); applyTheme();
        try{amiri=Typeface.createFromAsset(getAssets(),"Amiri.ttf");}catch(Exception e){amiri=Typeface.SERIF;}
        loadQuran();
        if(Build.VERSION.SDK_INT>=33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},1);
        Notifier.scheduleAll(this);

        LinearLayout root=new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL); root.setBackgroundColor(CREAM);
        content=new FrameLayout(this);
        root.addView(content,new LinearLayout.LayoutParams(-1,0,1));
        bar=new LinearLayout(this); bar.setOrientation(LinearLayout.HORIZONTAL); bar.setBackgroundColor(CARD);
        bar.setElevation(dp(8));
        String[] ic={"🏠","📿","📖","🔢","⚙️"}, nm={"الرئيسية","الأذكار","القرآن","المسبحة","الإعدادات"};
        for(int i=0;i<5;i++){
            final int k=i; TextView t=new TextView(this); t.setGravity(Gravity.CENTER);
            t.setText(ic[i]+"\n"+nm[i]); t.setTextSize(11); t.setPadding(0,dp(8),0,dp(8));
            t.setOnClickListener(v->{backAction=null;showTab(k);});
            tabs[i]=t; bar.addView(t,new LinearLayout.LayoutParams(0,-2,1));
        }
        root.addView(bar,new LinearLayout.LayoutParams(-1,-2));
        setContentView(root);
        showTab(pendingTab>=0?pendingTab:0); pendingTab=-1;
    }

    @Override public void onBackPressed(){
        if(backAction!=null){Runnable r=backAction;backAction=null;r.run();} else super.onBackPressed();
    }
    @Override protected void onPause(){super.onPause(); h.removeCallbacksAndMessages(null);}
    @Override protected void onResume(){super.onResume(); if(curTab==0&&backAction==null) showTab(0);}

    // ---------- helpers ----------
    TextView tv(String s,float size,int color,boolean bold){
        TextView t=new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color);
        if(bold) t.setTypeface(Typeface.DEFAULT_BOLD); t.setLayoutDirection(View.LAYOUT_DIRECTION_RTL); return t;
    }
    GradientDrawable box(int color,float radius){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(radius));return g;}
    LinearLayout card(){
        LinearLayout l=new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL);
        l.setBackground(box(CARD,16)); l.setPadding(dp(16),dp(14),dp(16),dp(14)); l.setElevation(dp(2));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2); lp.setMargins(dp(14),dp(8),dp(14),dp(4)); l.setLayoutParams(lp);
        return l;
    }
    LinearLayout page(String title){
        LinearLayout col=new LinearLayout(this); col.setOrientation(LinearLayout.VERTICAL);
        TextView hd=tv(title,20,Color.WHITE,true); hd.setBackgroundColor(GREEN); hd.setPadding(dp(18),dp(16),dp(18),dp(16));
        col.addView(hd,new LinearLayout.LayoutParams(-1,-2));
        return col;
    }
    void setPage(View v){content.removeAllViews(); content.addView(v,new FrameLayout.LayoutParams(-1,-1));}
    ScrollView scroll(View inner){ScrollView s=new ScrollView(this); s.addView(inner); s.setFillViewport(false); return s;}
    View pageScroll(LinearLayout col,LinearLayout body){
        LinearLayout wrap=new LinearLayout(this); wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        wrap.addView(col,new LinearLayout.LayoutParams(-1,-2));
        ScrollView s=scroll(body); wrap.addView(s,new LinearLayout.LayoutParams(-1,0,1)); return wrap;
    }

    void showTab(int i){
        curTab=i; h.removeCallbacksAndMessages(null);
        for(int k=0;k<5;k++){tabs[k].setTextColor(k==i?ACC:MUTED); tabs[k].setTypeface(k==i?Typeface.DEFAULT_BOLD:Typeface.DEFAULT);}
        switch(i){case 0:home();break;case 1:adhkar();break;case 2:quranTab();break;case 3:tasbih();break;default:settings();}
    }

    // ---------- Home ----------
    void home(){
        final Data.City city=Notifier.city(this);
        LinearLayout body=new LinearLayout(this); body.setOrientation(LinearLayout.VERTICAL); body.setPadding(0,0,0,dp(16));
        LinearLayout top=new LinearLayout(this); top.setOrientation(LinearLayout.VERTICAL); top.setGravity(Gravity.CENTER_HORIZONTAL);
        GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{GREEN,GREEN2});
        g.setCornerRadii(new float[]{0,0,0,0,dp(28),dp(28),dp(28),dp(28)}); top.setBackground(g);
        top.setPadding(dp(20),dp(26),dp(20),dp(26));
        TextView dm=tv(dark?"☀️ فاتح":"🌙 داكن",13,Color.WHITE,true); dm.setPadding(dp(14),dp(7),dp(14),dp(7)); dm.setBackground(box(0x33FFFFFF,18));
        dm.setOnClickListener(v->toggleDark());
        LinearLayout.LayoutParams dlp=new LinearLayout.LayoutParams(-2,-2); dlp.gravity=Gravity.START; top.addView(dm,dlp);
        top.addView(tv("أذكار السامي",20,GOLD,true));
        top.addView(tv("بسم الله الرحمن الرحيم",14,0xFFCFE3DA,false));
        final TextView nextName=tv("",30,Color.WHITE,true); nextName.setPadding(0,dp(10),0,0);
        final TextView nextTime=tv("",18,GOLD,false);
        final TextView cd=tv("",26,Color.WHITE,true); cd.setPadding(0,dp(6),0,dp(6));
        top.addView(tv("الصلاة القادمة",14,0xFFCFE3DA,false)); top.addView(nextName); top.addView(nextTime); top.addView(cd);
        top.addView(tv("📍 "+city.name,13,0xFFCFE3DA,false));
        body.addView(top,new LinearLayout.LayoutParams(-1,-2));

        // dhikr card
        LinearLayout dc=card(); dc.addView(tv("ذكر الآن",13,MUTED,false));
        final TextView dz=tv(Data.REMINDERS[new Random().nextInt(Data.REMINDERS.length)],20,ACC,false);
        dz.setTypeface(amiri); dz.setLineSpacing(0,1.3f); dz.setPadding(0,dp(8),0,dp(8)); dc.addView(dz);
        TextView more=tv("ذكر آخر ↻",14,GOLDTXT,true);
        more.setOnClickListener(v->dz.setText(Data.REMINDERS[new Random().nextInt(Data.REMINDERS.length)])); dc.addView(more);
        body.addView(dc);

        // prayer list
        final long[] tm=Prayer.dayMillis(Calendar.getInstance(),city);
        LinearLayout pc=card(); pc.addView(tv("مواقيت اليوم",13,MUTED,false));
        final long now=System.currentTimeMillis(); final long[] nx=Prayer.next(now,city);
        boolean todayNext=false; for(int k=0;k<6;k++) if(tm[k]==nx[1]) todayNext=true;
        for(int k=0;k<6;k++){
            LinearLayout row=new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL); row.setPadding(dp(8),dp(9),dp(8),dp(9));
            boolean isNext=todayNext&&k==(int)nx[0];
            if(isNext) row.setBackground(box(TINT,10));
            TextView a=tv(Prayer.NAMES[k],17,isNext?ACC:INK,isNext); TextView t=tv(Prayer.fmt(tm[k]),17,isNext?ACC:INK,isNext);
            row.addView(a,new LinearLayout.LayoutParams(0,-2,1)); row.addView(t); pc.addView(row);
        }
        body.addView(pc);
        LinearLayout sal=card(); sal.setGravity(Gravity.CENTER);
        sal.setBackground(box(TINT2,16));
        TextView s=tv("اللهم صلِّ وسلم على نبينا محمد ﷺ",20,GOLDTXT2,false); s.setTypeface(amiri); s.setGravity(Gravity.CENTER); sal.addView(s);
        body.addView(sal);

        LinearLayout wrap=new LinearLayout(this); wrap.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        wrap.addView(scroll(body),new LinearLayout.LayoutParams(-1,-1));
        setPage(wrap);

        final long target=nx[1]; final String nn=Prayer.NAMES[(int)nx[0]];
        nextName.setText(nn); nextTime.setText(Prayer.fmt(target));
        ticker=new Runnable(){public void run(){
            long left=target-System.currentTimeMillis();
            if(left<=0){showTab(0);return;}
            long sec=left/1000; cd.setText(Prayer.ar(String.format(Locale.US,"%02d:%02d:%02d",sec/3600,(sec%3600)/60,sec%60)));
            h.postDelayed(this,1000);}};
        ticker.run();
    }

    // ---------- Adhkar ----------
    List<String> hisnNames=new ArrayList<>(); List<List<Data.Z>> hisn=new ArrayList<>();
    void loadHisn(){
        if(!hisn.isEmpty()) return;
        try{
            InputStream in=getAssets().open("hisn.json"); ByteArrayOutputStream bo=new ByteArrayOutputStream(); byte[] buf=new byte[8192]; int n;
            while((n=in.read(buf))>0) bo.write(buf,0,n); in.close();
            org.json.JSONArray arr=new org.json.JSONArray(bo.toString("UTF-8"));
            for(int i=0;i<arr.length();i++){
                org.json.JSONObject o=arr.getJSONObject(i); hisnNames.add(o.getString("c"));
                org.json.JSONArray it=o.getJSONArray("a"); List<Data.Z> l=new ArrayList<>();
                for(int j=0;j<it.length();j++){ org.json.JSONArray x=it.getJSONArray(j); l.add(Data.mk(x.getString(0),x.getInt(1),null)); }
                hisn.add(l);
            }
        }catch(Exception e){}
    }

    void adhkar(){
        loadHisn();
        LinearLayout col=page("الأذكار والأدعية");
        final LinearLayout body=new LinearLayout(this); body.setOrientation(LinearLayout.VERTICAL); body.setPadding(0,dp(2),0,dp(16));
        final EditText q=new EditText(this); q.setHint("🔍 ابحث في الأذكار (مثال: السفر، الطعام، الكرب)"); q.setTextSize(15); q.setTextColor(INK); q.setHintTextColor(MUTED);
        q.setSingleLine(true); q.setLayoutDirection(View.LAYOUT_DIRECTION_RTL); q.setBackground(box(CARD,14)); q.setPadding(dp(14),dp(10),dp(14),dp(10));
        LinearLayout.LayoutParams ql=new LinearLayout.LayoutParams(-1,-2); ql.setMargins(dp(14),dp(10),dp(14),dp(4));
        final LinearLayout list=new LinearLayout(this); list.setOrientation(LinearLayout.VERTICAL);
        body.addView(q,ql); body.addView(list);
        final Runnable fill=()->{
            list.removeAllViews(); String key=norm(q.getText().toString());
            boolean any=false;
            if(key.isEmpty()) list.addView(sectionLabel("مختارات"));
            for(int i=0;i<Data.CAT_NAMES.length;i++){
                if(!key.isEmpty()&&!norm(Data.CAT_NAMES[i]).contains(key)) continue; any=true;
                final int k=i; list.addView(row(Data.CAT_ICONS[i],Data.CAT_NAMES[i],()->showList(Data.CAT_NAMES[k],Data.category(k),()->showTab(1))));
            }
            if(key.isEmpty()) list.addView(sectionLabel("حصن المسلم"));
            for(int i=0;i<hisnNames.size();i++){
                if(!key.isEmpty()&&!norm(hisnNames.get(i)).contains(key)) continue; any=true;
                final int k=i; list.addView(row("📖",hisnNames.get(i)+"  ("+Prayer.ar(""+hisn.get(i).size())+")",()->showList(hisnNames.get(k),hisn.get(k),()->showTab(1))));
            }
            if(!any){ TextView t=tv("مفيش نتائج",15,MUTED,false); t.setPadding(dp(20),dp(20),dp(20),dp(20)); list.addView(t); }
        };
        q.addTextChangedListener(new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence a,int b,int c,int d){} public void onTextChanged(CharSequence a,int b,int c,int d){}
            public void afterTextChanged(android.text.Editable e){fill.run();}});
        fill.run();
        setPage(pageScroll(col,body));
    }
    String norm(String t){ return t.replaceAll("[\\u064B-\\u065F\\u0670\\u0640]","").replace("أ","ا").replace("إ","ا").replace("آ","ا").replace("ة","ه").replace("ى","ي").trim(); }
    TextView sectionLabel(String t){ TextView v=tv(t,13,GOLDTXT,true); v.setPadding(dp(20),dp(14),dp(20),dp(2)); return v; }
    View row(String icon,String name,final Runnable r){
        LinearLayout c=card(); c.setOrientation(LinearLayout.HORIZONTAL); c.setGravity(Gravity.CENTER_VERTICAL);
        TextView ic=tv(icon,24,INK,false); ic.setPadding(0,0,dp(14),0);
        c.addView(ic); c.addView(tv(name,16,INK,true),new LinearLayout.LayoutParams(0,-2,1)); c.addView(tv("‹",24,MUTED,false));
        c.setOnClickListener(v->r.run()); return c;
    }

    String resolve(String t){
        if(!t.startsWith("@")) return t;
        String r=t.substring(1); int s; int a1=-1,a2=-1;
        if(r.contains(":")){ String[] x=r.split(":"); s=Integer.parseInt(x[0]); String[] y=x[1].split("-"); a1=Integer.parseInt(y[0]); a2=y.length>1?Integer.parseInt(y[1]):a1; }
        else s=Integer.parseInt(r);
        String[] ay=qAyahs[s]; if(ay==null) return "";
        StringBuilder b=new StringBuilder();
        int from=a1<0?1:a1, to=a1<0?ay.length:a2;
        for(int i=from;i<=to;i++){ b.append(ay[i-1]).append(" ﴿").append(Prayer.ar(""+i)).append("﴾ "); }
        return b.toString().trim();
    }

    void showList(String title,List<Data.Z> items,final Runnable back){
        backAction=back;
        LinearLayout col=page(title); LinearLayout body=new LinearLayout(this); body.setOrientation(LinearLayout.VERTICAL); body.setPadding(0,dp(6),0,dp(16));
        for(final Data.Z z:items){
            final LinearLayout c=card(); String txt=resolve(z.t);
            if(z.note!=null){TextView n=tv(z.note,13,GOLDTXT,true); c.addView(n);}
            TextView t=tv(txt,txt.length()>500?17:(txt.length()>180?19:22),INK,false); t.setTypeface(amiri); t.setLineSpacing(0,1.4f); t.setPadding(0,dp(6),0,dp(10)); c.addView(t);
            final TextView cnt=tv("",15,Color.WHITE,true); cnt.setGravity(Gravity.CENTER); cnt.setPadding(dp(14),dp(8),dp(14),dp(8));
            final int[] left={z.n};
            final Runnable upd=()->{ if(left[0]>0){cnt.setText(z.n==1?"تم ✓":("اضغط للعد  "+Prayer.ar(""+left[0])+" / "+Prayer.ar(""+z.n))); cnt.setBackground(box(GREEN,22)); c.setAlpha(1f);} else {cnt.setText("تم ✓"); cnt.setBackground(box(0xFF8FA89D,22)); c.setAlpha(0.6f);} };
            upd.run();
            cnt.setOnClickListener(v->{ if(left[0]>0){left[0]--; vibrate(15);} else left[0]=z.n; upd.run(); });
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,-2); lp.gravity=Gravity.START; c.addView(cnt,lp);
            body.addView(c);
        }
        setPage(pageScroll(col,body));
    }

    // ---------- Quran (mushaf pages) ----------
    String[] pgJuz=new String[605], pgSurah=new String[605], pgBody=new String[605]; int[] startPage=new int[115];
    void loadQuran(){
        try{
            BufferedReader r=new BufferedReader(new InputStreamReader(getAssets().open("quran.txt"),"UTF-8"));
            String ln; while((ln=r.readLine())!=null){
                String[] f=ln.split("\t",3); int n=Integer.parseInt(f[0]); qNames[n]=f[1]; qAyahs[n]=f[2].split("\\|");
            } r.close();
            r=new BufferedReader(new InputStreamReader(getAssets().open("pages.txt"),"UTF-8")); int pg=1;
            while((ln=r.readLine())!=null){
                String[] f=ln.split("\t",3); pgJuz[pg]=f[0]; pgSurah[pg]=f[1]; pgBody[pg]=f[2];
                for(String tk:f[2].split("\\|")) if(tk.startsWith("#")){ int sn=Integer.parseInt(tk.substring(1)); if(startPage[sn]==0) startPage[sn]=pg; }
                pg++;
            } r.close();
        }catch(Exception e){}
    }

    int curPage=1; FrameLayout pageHost; TextView mHead;
    class Swipe extends FrameLayout{
        GestureDetector gd;
        Swipe(Context c){ super(c);
            gd=new GestureDetector(c,new GestureDetector.SimpleOnGestureListener(){
                @Override public boolean onFling(MotionEvent e1,MotionEvent e2,float vx,float vy){
                    if(e1==null||e2==null) return false;
                    float dx=e2.getX()-e1.getX(), dy=e2.getY()-e1.getY();
                    if(Math.abs(dx)>dp(70)&&Math.abs(dx)>Math.abs(dy)*1.5f){ goPage(dx>0?curPage+1:curPage-1); return true; }
                    return false; } }); }
        @Override public boolean dispatchTouchEvent(MotionEvent ev){ gd.onTouchEvent(ev); return super.dispatchTouchEvent(ev); }
    }

    void quranTab(){ mushaf(p.getInt("lastPage",1),0); }

    void mushaf(int page,int dir){
        backAction=null; curTab=2;
        LinearLayout root=new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        LinearLayout hd=new LinearLayout(this); hd.setBackgroundColor(GREEN); hd.setGravity(Gravity.CENTER_VERTICAL); hd.setPadding(dp(10),dp(8),dp(10),dp(8));
        TextView idx=tv("☰ الفهرس",14,Color.WHITE,true); idx.setPadding(dp(10),dp(8),dp(10),dp(8)); idx.setOnClickListener(v->quranIndex());
        mHead=tv("",15,GOLD,true); mHead.setGravity(Gravity.CENTER);
        TextView minus=tv("أ-",16,Color.WHITE,true), plus=tv("أ+",20,Color.WHITE,true); minus.setPadding(dp(10),dp(6),dp(10),dp(6)); plus.setPadding(dp(10),dp(6),dp(10),dp(6));
        minus.setOnClickListener(v->{p.edit().putFloat("qsize",Math.max(18,p.getFloat("qsize",26f)-2)).apply();goPage(curPage);});
        plus.setOnClickListener(v->{p.edit().putFloat("qsize",Math.min(44,p.getFloat("qsize",26f)+2)).apply();goPage(curPage);});
        hd.addView(idx); hd.addView(mHead,new LinearLayout.LayoutParams(0,-2,1)); hd.addView(minus); hd.addView(plus);
        root.addView(hd,new LinearLayout.LayoutParams(-1,-2));
        Swipe sw=new Swipe(this); pageHost=sw; root.addView(sw,new LinearLayout.LayoutParams(-1,0,1));
        TextView hint=tv("← اسحب يمين أو شمال لتقليب الصفحات →",11,MUTED,false); hint.setGravity(Gravity.CENTER); hint.setPadding(0,dp(3),0,dp(3)); root.addView(hint,new LinearLayout.LayoutParams(-1,-2));
        setPage(root);
        curPage=Math.max(1,Math.min(604,page)); showPage(curPage,0);
    }

    void goPage(int pg){
        if(pg<1||pg>604){ if(pg==curPage) return; vibrate(10); return; }
        int dir=pg>curPage?1:(pg<curPage?-1:0); curPage=pg; showPage(pg,dir);
    }

    void showPage(int pg,int dir){
        p.edit().putInt("lastPage",pg).putInt("lastSurah",Integer.parseInt(pgSurah[pg])).apply();
        mHead.setText("سورة "+qNames[Integer.parseInt(pgSurah[pg])]+"  •  الجزء "+Prayer.ar(pgJuz[pg])+"  •  صفحة "+Prayer.ar(""+pg));
        final View nv=buildPage(pg);
        final View old=pageHost.getChildCount()>0?pageHost.getChildAt(0):null;
        pageHost.addView(nv,new FrameLayout.LayoutParams(-1,-1));
        if(old!=null&&dir!=0){
            final int w=Math.max(pageHost.getWidth(),dp(300)); float sign=dir>0?1:-1; // next page slides in from the left (right-to-left book)
            nv.setTranslationX(-sign*w); nv.animate().translationX(0).setDuration(220).start();
            old.animate().translationX(sign*w).setDuration(220).withEndAction(()->pageHost.removeView(old)).start();
        } else if(old!=null) pageHost.removeView(old);
    }

    View buildPage(int pg){
        float size=p.getFloat("qsize",26f);
        ScrollView sv=new ScrollView(this); sv.setBackgroundColor(CREAM);
        LinearLayout col=new LinearLayout(this); col.setOrientation(LinearLayout.VERTICAL); col.setPadding(dp(16),dp(10),dp(16),dp(24)); col.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        col.setBackground(box(CARD,0));
        android.text.SpannableStringBuilder sb=new android.text.SpannableStringBuilder();
        for(String tk:pgBody[pg].split("\\|")){
            if(tk.startsWith("#")){
                flush(col,sb,size); sb=new android.text.SpannableStringBuilder();
                int sn=Integer.parseInt(tk.substring(1));
                TextView bn=tv("سورة "+qNames[sn],22,Color.WHITE,true); bn.setTypeface(amiri,Typeface.BOLD); bn.setGravity(Gravity.CENTER); bn.setPadding(dp(8),dp(8),dp(8),dp(8)); bn.setBackground(box(GREEN2,10));
                LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2); lp.setMargins(0,dp(10),0,dp(6)); col.addView(bn,lp);
                if(sn!=1&&sn!=9){ TextView bs=tv("بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",size+2,ACC,false); bs.setTypeface(amiri); bs.setGravity(Gravity.CENTER); bs.setPadding(0,dp(4),0,dp(8)); col.addView(bs); }
            } else {
                int sp=tk.indexOf(' '); String num=tk.substring(0,sp), tx=tk.substring(sp+1);
                sb.append(tx).append(" ");
                int st=sb.length(); sb.append("\uFD3F").append(Prayer.ar(num)).append("\uFD3E ");
                sb.setSpan(new android.text.style.ForegroundColorSpan(GOLDTXT),st,sb.length(),android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
        }
        flush(col,sb,size);
        sv.addView(col); return sv;
    }
    void flush(LinearLayout col,android.text.SpannableStringBuilder sb,float size){
        if(sb.length()==0) return;
        TextView t=new TextView(this); t.setText(sb); t.setTypeface(amiri); t.setTextSize(size); t.setTextColor(INK); t.setLineSpacing(0,1.7f);
        t.setLayoutDirection(View.LAYOUT_DIRECTION_RTL); t.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
        if(Build.VERSION.SDK_INT>=26) t.setJustificationMode(android.text.Layout.JUSTIFICATION_MODE_INTER_WORD);
        col.addView(t);
    }

    void quranIndex(){
        backAction=()->mushaf(curPage,0);
        LinearLayout col=page("فهرس القرآن"); LinearLayout body=new LinearLayout(this); body.setOrientation(LinearLayout.VERTICAL); body.setPadding(0,dp(4),0,dp(16));
        // go to page
        LinearLayout g=card(); g.setOrientation(LinearLayout.HORIZONTAL); g.setGravity(Gravity.CENTER_VERTICAL);
        final EditText pe=new EditText(this); pe.setHint("رقم الصفحة (١-٦٠٤)"); pe.setInputType(android.text.InputType.TYPE_CLASS_NUMBER); pe.setTextColor(INK); pe.setHintTextColor(MUTED); pe.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        TextView go=tv("  اذهب  ",15,Color.WHITE,true); go.setBackground(box(GREEN,18)); go.setPadding(dp(14),dp(8),dp(14),dp(8));
        go.setOnClickListener(v->{ try{ int n=Integer.parseInt(pe.getText().toString().trim()); if(n>=1&&n<=604) mushaf(n,0);}catch(Exception e){} });
        g.addView(pe,new LinearLayout.LayoutParams(0,-2,1)); g.addView(go); body.addView(g);
        for(int i=1;i<=114;i++){
            final int k=i; LinearLayout c=card(); c.setOrientation(LinearLayout.HORIZONTAL); c.setGravity(Gravity.CENTER_VERTICAL); c.setPadding(dp(14),dp(10),dp(14),dp(10));
            TextView n=tv(Prayer.ar(""+i),15,Color.WHITE,true); n.setGravity(Gravity.CENTER); n.setBackground(box(GREEN,20));
            c.addView(n,new LinearLayout.LayoutParams(dp(40),dp(40)));
            TextView nm=tv("سورة "+qNames[i],18,INK,true); nm.setPadding(dp(12),0,0,0); c.addView(nm,new LinearLayout.LayoutParams(0,-2,1));
            c.addView(tv("ص "+Prayer.ar(""+startPage[i]),12,MUTED,false));
            c.setOnClickListener(v->mushaf(startPage[k],0)); body.addView(c);
        }
        setPage(pageScroll(col,body));
    }

    // ---------- Tasbih ----------
    void tasbih(){
        LinearLayout col=page("المسبحة");
        LinearLayout body=new LinearLayout(this); body.setOrientation(LinearLayout.VERTICAL); body.setGravity(Gravity.CENTER_HORIZONTAL); body.setPadding(dp(16),dp(14),dp(16),dp(20));
        final int[] sel={p.getInt("tsel",0)};
        final TextView title=tv(Data.TASBIH_TEXT[sel[0]],26,ACC,true); title.setTypeface(amiri); title.setGravity(Gravity.CENTER);
        final TextView total=tv("",14,MUTED,false); total.setGravity(Gravity.CENTER);
        final TextView big=tv("",64,Color.WHITE,true); big.setGravity(Gravity.CENTER);
        final Runnable upd=()->{ big.setText(Prayer.ar(""+p.getInt("tc"+sel[0],0))); total.setText("الإجمالي: "+Prayer.ar(""+p.getInt("tt"+sel[0],0))); title.setText(Data.TASBIH_TEXT[sel[0]]); };
        body.addView(title);
        HorizontalScrollView hs=new HorizontalScrollView(this); hs.setLayoutDirection(View.LAYOUT_DIRECTION_RTL); hs.setHorizontalScrollBarEnabled(false);
        LinearLayout chips=new LinearLayout(this);
        for(int i=0;i<Data.TASBIH_NAMES.length;i++){
            final int k=i; TextView c=tv(Data.TASBIH_NAMES[i],13,ACC,true); c.setPadding(dp(14),dp(8),dp(14),dp(8)); c.setBackground(box(TINT,18));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,-2); lp.setMargins(dp(4),dp(10),dp(4),dp(10)); chips.addView(c,lp);
            c.setOnClickListener(v->{sel[0]=k;p.edit().putInt("tsel",k).apply();upd.run();});
        }
        hs.addView(chips); body.addView(hs);
        big.setBackground(box(GREEN,200)); 
        LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(dp(230),dp(230)); bp.setMargins(0,dp(14),0,dp(14));
        big.setOnClickListener(v->{
            int c=p.getInt("tc"+sel[0],0)+1, t=p.getInt("tt"+sel[0],0)+1;
            p.edit().putInt("tc"+sel[0],c).putInt("tt"+sel[0],t).apply();
            vibrate((c%33==0||c%100==0)?120:12); upd.run(); });
        body.addView(big,bp); body.addView(total);
        TextView reset=tv("تصفير العداد",15,GOLDTXT,true); reset.setPadding(0,dp(16),0,0);
        reset.setOnClickListener(v->{p.edit().putInt("tc"+sel[0],0).apply();upd.run();});
        body.addView(reset);
        upd.run();
        setPage(pageScroll(col,body));
    }

    void vibrate(int ms){ try{ Vibrator v=(Vibrator)getSystemService(VIBRATOR_SERVICE); if(v!=null) v.vibrate(ms);}catch(Exception e){} }

    // ---------- Settings ----------
    void settings(){
        LinearLayout col=page("الإعدادات"); LinearLayout body=new LinearLayout(this); body.setOrientation(LinearLayout.VERTICAL); body.setPadding(0,dp(6),0,dp(24));
        LinearLayout c1=card(); c1.addView(tv("المدينة (لحساب مواقيت الصلاة)",14,MUTED,false));
        final Spinner sp=new Spinner(this); String[] names=new String[Data.CITIES.length]; for(int i=0;i<names.length;i++)names[i]=Data.CITIES[i].name;
        sp.setAdapter(new Ad(names)); sp.setSelection(p.getInt("city",0)); sp.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        final boolean[] init={true};
        sp.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
            public void onItemSelected(AdapterView<?> a,View v,int pos,long id){ if(init[0]){init[0]=false;return;} p.edit().putInt("city",pos).apply(); stopService(new Intent(MainActivity.this,PinService.class)); Notifier.scheduleAll(MainActivity.this);}
            public void onNothingSelected(AdapterView<?> a){}});
        c1.addView(sp); body.addView(c1);

        LinearLayout c2=card(); c2.addView(tv("التذكير بالذكر والصلاة على النبي ﷺ",14,MUTED,false));
        final int[] opts={15,30,60,120,0}; String[] on={"كل ربع ساعة","كل نصف ساعة","كل ساعة","كل ساعتين","إيقاف التذكير"};
        final Spinner s2=new Spinner(this); s2.setAdapter(new Ad(on)); s2.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        int cur=p.getInt("every",30), ci=1; for(int i=0;i<opts.length;i++) if(opts[i]==cur) ci=i; s2.setSelection(ci);
        final boolean[] init2={true};
        s2.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
            public void onItemSelected(AdapterView<?> a,View v,int pos,long id){ if(init2[0]){init2[0]=false;return;} p.edit().putInt("every",opts[pos]).apply(); Notifier.scheduleAll(MainActivity.this);}
            public void onNothingSelected(AdapterView<?> a){}});
        c2.addView(s2); body.addView(c2);

        body.addView(darkSw());
        body.addView(sw("عدم الإزعاج بالليل (من ١٢ ص إلى ٦ ص)","quiet",true));
        body.addView(sw("تنبيه عند دخول وقت كل صلاة","prayerOn",true));
        body.addView(sw("إشعار ثابت بالعد التنازلي للصلاة والتاريخ الهجري","pinOn",true));
        LinearLayout ch=card(); ch.addView(tv("تعديل التاريخ الهجري (لو مختلف عن رؤية دار الإفتاء)",14,MUTED,false));
        final Spinner sh=new Spinner(this); sh.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        sh.setAdapter(new Ad(new String[]{"بدون تعديل","يوم أقل (-١)","يوم أكثر (+١)"}));
        int ha=p.getInt("hijriAdj",0); sh.setSelection(ha==0?0:(ha<0?1:2));
        final boolean[] init3={true};
        sh.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
            public void onItemSelected(AdapterView<?> a,View v,int pos,long id){ if(init3[0]){init3[0]=false;return;} p.edit().putInt("hijriAdj",pos==0?0:(pos==1?-1:1)).apply(); PinService.sync(MainActivity.this); stopService(new Intent(MainActivity.this,PinService.class)); PinService.sync(MainActivity.this);}
            public void onNothingSelected(AdapterView<?> a){}});
        ch.addView(sh); body.addView(ch);

        LinearLayout c3=card();
        c3.addView(btn("🔔 جرّب إشعار تجريبي",()->{ Notifier.post(this,Notifier.CH_REM,101,"ذكّرني ✨","اللهم صلِّ وسلم على نبينا محمد ﷺ"); }));
        c3.addView(btn("🔋 السماح بالعمل في الخلفية (مهم لأجهزة شاومي)",()->{ try{startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));}catch(Exception e){openAppSettings();} }));
        c3.addView(btn("⚙️ إعدادات التطبيق (فعّل التشغيل التلقائي والإشعارات)",()->openAppSettings()));
        body.addView(c3);
        LinearLayout c4=card(); TextView n=tv("لو الإشعارات مش بتيجي في الوقت: افتح إعدادات التطبيق وفعّل «التشغيل التلقائي» (Autostart) واختر «بدون قيود» في توفير الطاقة.\n\nأذكار السامي ♥ صدقة جارية عن والدي ووالدتي 🤍",13,MUTED,false); n.setLineSpacing(0,1.3f); c4.addView(n); body.addView(c4);
        setPage(pageScroll(col,body));
    }
    void toggleDark(){ p.edit().putBoolean("dark",!dark).apply(); pendingTab=curTab; recreate(); }
    void openAppSettings(){ startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName()))); }
    TextView btn(String s,final Runnable r){ TextView t=tv(s,15,ACC,true); t.setPadding(0,dp(12),0,dp(12)); t.setOnClickListener(v->r.run()); return t; }
    View darkSw(){
        LinearLayout c=card(); c.setOrientation(LinearLayout.HORIZONTAL); c.setGravity(Gravity.CENTER_VERTICAL);
        c.addView(tv("🌙 الوضع الداكن",15,INK,false),new LinearLayout.LayoutParams(0,-2,1));
        Switch s=new Switch(this); s.setChecked(dark); s.setOnCheckedChangeListener((b,on)->{ if(on!=dark) toggleDark(); }); c.addView(s); return c;
    }
    View sw(String label,final String key,boolean def){
        LinearLayout c=card(); c.setOrientation(LinearLayout.HORIZONTAL); c.setGravity(Gravity.CENTER_VERTICAL);
        TextView t=tv(label,15,INK,false); c.addView(t,new LinearLayout.LayoutParams(0,-2,1));
        Switch s=new Switch(this); s.setChecked(p.getBoolean(key,def));
        s.setOnCheckedChangeListener((b,on)->{p.edit().putBoolean(key,on).apply(); Notifier.scheduleAll(this);});
        c.addView(s); return c;
    }
}
