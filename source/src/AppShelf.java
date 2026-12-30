package cn.vv5.shanlan;

import android.app.Activity;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.AsyncTask;
import android.provider.Settings;
import android.util.Base64;
import android.util.LruCache;
import android.webkit.JavascriptInterface;
import java.io.*;
import java.text.Collator;
import java.util.*;
import org.json.*;

/** Local catalog of launchable apps. No Internet access, installs or package mutations. */
public final class AppShelf {
    private final Activity owner;
    private final PackageManager pm;
    private final LruCache<String,String> cache=new LruCache<>(48);
    private int generation;
    private volatile Catalog current;

    private static final class Catalog {
        final int generation;
        final boolean guest;
        final List<Entry> rows=new ArrayList<>();
        String json="";
        Entry store;
        Catalog(int id,boolean guest){generation=id;this.guest=guest;}
    }
    private static final class Entry {
        final String pkg;
        final String caption;
        final ComponentName component;
        final String category;
        final long updated;
        Entry(ActivityInfo info,String title,String mode,long date){
            pkg=info.packageName;caption=title;category=mode;updated=date;
            component=new ComponentName(pkg,info.name);
        }
    }

    public AppShelf(Activity activity){owner=activity;pm=owner.getPackageManager();}

    private static boolean guestEntry(String p){
        return p.equals("com.autonavi.amapauto")||p.equals("com.autonavi.minimap")||
                p.equals("com.hgtv.star")||p.equals("com.dragon.read.shortvideo")||
                p.equals("com.netease.cloudmusic.iot")||p.equals("com.netease.cloudmusic")||
                p.equals("com.ckx.media")||p.equals("com.carocean.bluetooth");
    }
    private synchronized boolean valid(int token){return generation==token;}
    @JavascriptInterface public synchronized int scan(boolean guest){
        final int token=++generation;
        current=null;
        AsyncTask.THREAD_POOL_EXECUTOR.execute(()->{
            Catalog c=new Catalog(token,guest);
            try{collect(c);}
            catch(Exception ignored){c.json="{\"error\":true}";}
            synchronized(AppShelf.this){if(valid(token))current=c;}
        });
        return token;
    }
    private static Intent app(String category){return new Intent(Intent.ACTION_MAIN).addCategory(category);}
    private void collect(Catalog c) throws JSONException{
        HashSet<String> seen=new HashSet<>();
        Set<String> markets=new HashSet<>();
        if(!c.guest)for(ResolveInfo r:pm.queryIntentActivities(app(Intent.CATEGORY_APP_MARKET),0)){
            if(r.activityInfo!=null&&r.activityInfo.exported)markets.add(r.activityInfo.packageName);
        }
        Map<String,JSONObject> metadata=new HashMap<>();
        for(String category:new String[]{Intent.CATEGORY_LAUNCHER,Intent.CATEGORY_LEANBACK_LAUNCHER,Intent.CATEGORY_APP_MARKET}){
            for(ResolveInfo r:pm.queryIntentActivities(app(category),0)){
                if(!valid(c.generation))return;
                ActivityInfo info=r.activityInfo;
                if(info==null||!info.enabled||!info.exported||!info.applicationInfo.enabled)continue;
                String pkg=info.packageName;
                if(pkg.equals(owner.getPackageName())||seen.contains(pkg)||(c.guest&&!guestEntry(pkg)))continue;
                try{
                    PackageInfo p=pm.getPackageInfo(pkg,0);
                    String caption=r.loadLabel(pm).toString().trim().replace('\n',' ').replace('\r',' ');
                    if(caption.length()==0)caption=pkg;
                    Entry item=new Entry(info,caption,category,p.lastUpdateTime);
                    boolean system=(info.applicationInfo.flags&ApplicationInfo.FLAG_SYSTEM)!=0;
                    int kind=info.applicationInfo.category;
                    boolean media=kind==ApplicationInfo.CATEGORY_AUDIO||kind==ApplicationInfo.CATEGORY_VIDEO||pkg.equals("com.carocean.bluetooth")||
                            caption.matches(".*(音乐|视频|短剧|媒体|播放器|爱趣听|爱奇艺).*")||pkg.equals("com.hgtv.star");
                    String group=(kind==ApplicationInfo.CATEGORY_MAPS||caption.matches(".*(地图|导航).*")||pkg.startsWith("com.autonavi."))?"nav":media?"media":"other";
                    long bytes=0;
                    try{
                        ApplicationInfo a=info.applicationInfo;
                        if(a.sourceDir!=null)bytes=new File(a.sourceDir).length();
                        if(a.splitSourceDirs!=null)for(String f:a.splitSourceDirs)bytes+=new File(f).length();
                    }catch(RuntimeException ignored){}
                    metadata.put(pkg,new JSONObject().put("title",caption).put("pkg",pkg).put("group",group)
                        .put("system",system).put("version",p.versionName==null?"":p.versionName)
                        .put("installed",p.firstInstallTime).put("size",bytes));
                    if(!c.guest&&(markets.contains(pkg)||caption.matches("飞鱼应用市场|应用市场|应用商店|软件商店|飞鱼应用商店"))){
                        if(c.store==null||caption.startsWith("飞鱼"))c.store=item;
                    }
                    seen.add(pkg);c.rows.add(item);
                }catch(PackageManager.NameNotFoundException|RuntimeException ignored){}
            }
        }
        Collator col=Collator.getInstance(Locale.CHINA);
        Collections.sort(c.rows,(a,b)->col.compare(a.caption,b.caption));
        JSONArray items=new JSONArray();
        for(Entry item:c.rows)items.put(metadata.get(item.pkg));
        c.json=new JSONObject().put("items",items).put("store",c.store==null?"":c.store.caption).toString();
    }
    @JavascriptInterface public String read(int token){
        Catalog c=current;
        return c!=null&&c.generation==token?c.json:"";
    }
    private static Entry row(Catalog c,int token,int i){
        return c!=null&&c.generation==token&&i>=0&&i<c.rows.size()?c.rows.get(i):null;
    }
    private final java.util.Set<String> pendingIcons=new java.util.HashSet<>();
    @JavascriptInterface public synchronized String icon(int token,int i){
        Entry item=row(current,token,i);if(item==null)return "";
        String key=item.pkg+"@"+item.updated;
        String ready=cache.get(key);
        if(ready!=null)return ready;
        String job=token+":"+i;
        if(pendingIcons.add(job)){
            try{
                AsyncTask.SERIAL_EXECUTOR.execute(()->{
                    try{
                        if(valid(token)&&renderIcon(token,i).isEmpty()&&valid(token))cache.put(key,"");
                    }finally{
                        synchronized(AppShelf.this){pendingIcons.remove(job);}
                    }
                });
            }catch(RuntimeException e){pendingIcons.remove(job);return "";}
        }
        return "pending";
    }
    private String renderIcon(int token,int i){
        Entry item=row(current,token,i);if(item==null)return "";
        String key=item.pkg+"@"+item.updated;
        String found=cache.get(key);if(found!=null)return found;
        Bitmap raw=null;
        try{
            Drawable art=pm.getActivityIcon(item.component).mutate();
            raw=Bitmap.createBitmap(92,92,Bitmap.Config.ARGB_8888);
            Canvas cv=new Canvas(raw);
            int width=art.getIntrinsicWidth(),height=art.getIntrinsicHeight();
            float scale=width<=0||height<=0?0:92f/Math.max(width,height);
            int x=scale==0?0:(92-Math.round(width*scale))/2,y=scale==0?0:(92-Math.round(height*scale))/2;
            art.setBounds(x,y,92-x,92-y);art.draw(cv);
            ByteArrayOutputStream os=new ByteArrayOutputStream();
            if(!raw.compress(Bitmap.CompressFormat.PNG,100,os))return "";
            String png=Base64.encodeToString(os.toByteArray(),Base64.NO_WRAP);
            cache.put(key,png);return png;
        }catch(Exception ignored){return "";}
        finally{if(raw!=null)raw.recycle();}
    }
    private boolean open(Entry e,boolean info){
        if(e==null||owner.isFinishing()||owner.isDestroyed())return false;
        try{
            Intent i=info?new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+e.pkg)):
                    app(e.category).setComponent(e.component).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
            owner.startActivity(i);return true;
        }catch(RuntimeException ignored){return false;}
    }
    @JavascriptInterface public boolean launch(int token,int index,boolean info){
        Catalog c=current;
        return c!=null&&(!info||!c.guest)&&open(row(c,token,index),info);
    }
    @JavascriptInterface public boolean market(int token){
        Catalog c=current;
        return c!=null&&!c.guest&&c.generation==token&&open(c.store,false);
    }
}
