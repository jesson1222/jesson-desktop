package cn.vv5.shanlan;

import android.app.Activity;
import android.appwidget.AppWidgetHost;
import android.appwidget.AppWidgetHostView;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProviderInfo;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Rect;
import android.os.Bundle;
import android.os.Process;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebView;
import android.widget.FrameLayout;
import java.util.Locale;
import java.util.function.Consumer;
import org.json.JSONObject;

/** A single opt-in, same-window music widget. All entry points run on the UI thread. */
public final class PlayerWidget {
    private static final int HOST = 1417, BIND = 14670, CONFIG = 14671;
    private static final String[] APPS = {"com.netease.cloudmusic.iot","com.netease.cloudmusic"};
    private final Activity activity;
    private final WebView web;
    private final Consumer<String> sink;
    private final SharedPreferences prefs;
    private final Rect box = new Rect();
    private AppWidgetManager manager;
    private Host host;
    private FrameLayout clip;
    private AppWidgetHostView child;
    private boolean listening, visible, destroyed, waiting;
    private volatile String status = "未查看";
    private String deferred;

    private static final class Host extends AppWidgetHost {
        Host(Context context) { super(context, HOST); }
        void clear() { clearViews(); }
    }

    public PlayerWidget(Activity activity, WebView view, Consumer<String> sink) {
        this.activity = activity;
        this.web = view;
        this.sink = sink;
        prefs = activity.getSharedPreferences("neteaseWidget",Context.MODE_PRIVATE);
    }

    public String diagnostics() { return status; }

    private void send(String state, String message) {
        status = state+" "+message;
        if (visible && !destroyed) sink.accept("{\"state\":"+JSONObject.quote(state)
                +",\"message\":"+JSONObject.quote(message)+"}");
    }

    private void init() {
        if (manager == null) manager = AppWidgetManager.getInstance(activity);
        if (host == null) host = new Host(activity);
    }

    private static boolean allowed(ComponentName c) {
        if (c == null || !(APPS[0].equals(c.getPackageName()) || APPS[1].equals(c.getPackageName()))) return false;
        String name = c.getClassName().toLowerCase(Locale.ROOT);
        return !name.contains("byd") && name.contains("widget")
                && (name.contains("playerwidget") || name.contains("musicwidget"));
    }

    private boolean fits(AppWidgetProviderInfo p) {
        if (p == null || !allowed(p.provider) || !Process.myUserHandle().equals(p.getProfile())) return false;
        // The car client advertises 110dp for FourTwo but its root layout is 146dp high.
        float density = activity.getResources().getDisplayMetrics().density;
        String name = p.provider.getClassName();
        int minHeight = name.endsWith("FourTwo") ? 146 : name.endsWith("FourFour") ? 300 : 0;
        return p.minWidth <= box.width() && Math.max(p.minHeight, Math.round(minHeight*density)) <= box.height();
    }

    private AppWidgetProviderInfo choose() {
        AppWidgetProviderInfo best = null;
        int score = -1;
        for (AppWidgetProviderInfo p : manager.getInstalledProviders()) {
            if (!fits(p)) continue;
            String name = p.provider.getClassName().toLowerCase(Locale.ROOT);
            int rank = (name.endsWith("fourtwo") ? 30 : name.endsWith("playerwidget") ? 20
                    : name.endsWith("fourfour") ? 10 : 1) + (APPS[0].equals(p.provider.getPackageName()) ? 1 : 0);
            if (rank > score) { score = rank; best = p; }
        }
        return best;
    }

    private int bound() { return prefs.getInt("bound",0); }
    private int pending() { return prefs.getInt("pending",0); }
    private void discard(int id) {
        if (id > 0 && host != null) try { host.deleteAppWidgetId(id); } catch (RuntimeException ignored) {}
    }
    private void clearPending() {
        int id = pending();
        prefs.edit().remove("pending").remove("component").remove("phase").apply();
        if (id != bound()) discard(id);
        waiting = false;
    }
    private void fail(String msg) {
        clearPending();
        if (visible) send("error",msg);
        else deferred = msg;
    }
    private Bundle options() {
        Bundle b = new Bundle();
        float density = activity.getResources().getDisplayMetrics().density;
        int width = Math.round(box.width()/density), height = Math.round(box.height()/density);
        b.putInt(AppWidgetManager.OPTION_APPWIDGET_HOST_CATEGORY,AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN);
        b.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,width);
        b.putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH,width);
        b.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT,height);
        b.putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT,height);
        return b;
    }

    /** Only called by the explicit user action. Never invoked from show or lifecycle events. */
    public void bind() {
        if (!visible || destroyed || waiting || activity.isFinishing()) return;
        try {
            init();
            if (bound() > 0) { render(); return; }
            clearPending();
            AppWidgetProviderInfo p = choose();
            if (p == null) { send("absent","没有可用的网易云播放组件"); return; }
            int id = host.allocateAppWidgetId();
            if (id <= 0) { send("error","车机未分配组件位置"); return; }
            prefs.edit().putInt("pending",id).putInt("phase",BIND)
                    .putString("component",p.provider.flattenToString()).apply();
            Bundle opts = options();
            boolean granted = false;
            try { granted = manager.bindAppWidgetIdIfAllowed(id,p.provider,opts); }
            catch (SecurityException denied) { /* Let the system request user consent. */ }
            if (granted) { complete(BIND); return; }
            Intent i = new Intent(AppWidgetManager.ACTION_APPWIDGET_BIND);
            i.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id);
            i.putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER,p.provider);
            i.putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER_PROFILE,p.getProfile());
            i.putExtra(AppWidgetManager.EXTRA_APPWIDGET_OPTIONS,opts);
            waiting = true;
            activity.startActivityForResult(i,BIND);
        } catch (RuntimeException unavailable) { fail("车机未开放组件授权，请使用播放卡片"); }
    }

    public boolean result(int request, int result, Intent data) {
        if (request != BIND && request != CONFIG) return false;
        if (destroyed || request != prefs.getInt("phase",0) || pending() <= 0) return true;
        waiting = false;
        try {
            init();
            int returned = data == null ? pending() : data.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,pending());
            if (result != Activity.RESULT_OK || returned != pending()) {
                clearPending();
                if (visible) send("unbound","已取消添加");
            } else complete(request);
        } catch (RuntimeException ex) { fail("组件配置未完成，请重新添加"); }
        return true;
    }

    private void complete(int phase) {
        int id = pending();
        AppWidgetProviderInfo p = manager.getAppWidgetInfo(id);
        if (p == null || !allowed(p.provider) || !Process.myUserHandle().equals(p.getProfile())
                || !p.provider.flattenToString().equals(prefs.getString("component",""))) {
            fail("没有获得网易云组件授权"); return;
        }
        if (phase == BIND && p.configure != null) {
            if (!p.provider.getPackageName().equals(p.configure.getPackageName())) {
                fail("组件配置入口不匹配"); return;
            }
            waiting = true;
            prefs.edit().putInt("phase",CONFIG).apply();
            host.startAppWidgetConfigureActivityForResult(activity,id,0,CONFIG,null);
            return;
        }
        waiting = false;
        prefs.edit().putInt("bound",id).remove("pending").remove("phase").remove("component").apply();
        status = "已绑定";
        if (visible) render();
    }

    public void show(int left,int top,int width,int height) {
        if (destroyed || activity.isFinishing()) return;
        if (width <= 0 || height <= 0 || !web.isShown() || !web.isAttachedToWindow()) { hide(); return; }
        Rect visibleArea = new Rect();
        if (!web.getLocalVisibleRect(visibleArea)
                || !visibleArea.intersect(Math.max(0,left), Math.max(0,top),
                        (int)Math.min(web.getWidth(),(long)left+width),
                        (int)Math.min(web.getHeight(),(long)top+height))
                || (long)visibleArea.width()*visibleArea.height()*4 >= (long)web.getWidth()*web.getHeight()*3) {
            hide(); return;
        }
        box.set(visibleArea);
        visible = true;
        if (deferred != null) {
            String msg = deferred; deferred = null;
            send("error",msg); return;
        }
        render();
    }

    private void render() {
        try {
            init();
            int id = bound();
            AppWidgetProviderInfo p = id > 0 ? manager.getAppWidgetInfo(id) : null;
            if (p == null || !allowed(p.provider)) {
                detach();
                if (id > 0) { prefs.edit().remove("bound").apply(); discard(id); }
                if (choose() == null) send("absent","未发现适合此处的网易云播放组件");
                else send("unbound","可添加网易云播放组件");
                return;
            }
            if (!fits(p)) { detach(); send("error","当前显示区域太小"); return; }
            FrameLayout parent = activity.findViewById(android.R.id.content);
            int[] origin = new int[2], root = new int[2];
            web.getLocationInWindow(origin);
            parent.getLocationInWindow(root);
            FrameLayout.LayoutParams layout = new FrameLayout.LayoutParams(box.width(),box.height(),Gravity.TOP|Gravity.LEFT);
            layout.leftMargin = origin[0]+box.left-root[0]-parent.getPaddingLeft();
            layout.topMargin = origin[1]+box.top-root[1]-parent.getPaddingTop();
            if (clip == null) {
                clip = new FrameLayout(activity);
                clip.setClipChildren(true);
                clip.setClipToPadding(true);
                clip.setClickable(true);
                child = host.createView(activity,id,p);
                child.setPadding(0,0,0,0);
                clip.addView(child,new FrameLayout.LayoutParams(-1,-1));
                parent.addView(clip,layout);
                listening = true;
                host.startListening();
                manager.updateAppWidgetOptions(id,options());
            } else {
                FrameLayout.LayoutParams before = (FrameLayout.LayoutParams)clip.getLayoutParams();
                boolean resized = before.width != box.width() || before.height != box.height();
                if (resized || before.leftMargin != layout.leftMargin || before.topMargin != layout.topMargin)
                    clip.setLayoutParams(layout);
                if (resized) manager.updateAppWidgetOptions(id,options());
            }
            final FrameLayout mounted=clip;
            mounted.post(()->{
                if (!visible || destroyed || mounted!=clip) return;
                if (!mounted.isShown() || mounted.getWidth()<=0 || mounted.getHeight()<=0) {
                    detach();
                    send("error","组件已绑定，但显示区域尚未就绪，请重新检测");
                } else send("ready","网易云组件已绑定，显示区已就绪");
            });
        } catch (RuntimeException e) {
            detach(); send("error","当前车机无法显示网易云组件");
        }
    }

    private void detach() {
        if (clip != null) {
            clip.setVisibility(View.GONE);
            if (clip.getParent() instanceof ViewGroup) ((ViewGroup)clip.getParent()).removeView(clip);
            clip = null;
            child = null;
        }
        if (host != null) {
            if (listening) try { host.stopListening(); } catch (RuntimeException ignored) {}
            listening = false;
            host.clear();
        }
    }
    public void hide() { visible = false; detach(); }
    public void stop() { hide(); }
    public void destroy() { destroyed = true; hide(); }
    public void remove() {
        if (destroyed) return;
        detach();
        try {
            init();
            clearPending();
            int id = bound();
            if (id > 0) host.deleteAppWidgetId(id);
            prefs.edit().remove("bound").apply();
            deferred = null;
            send("unbound","已移除网易云组件");
        } catch (RuntimeException unavailable) { send("error","移除未完成，请稍后重试"); }
    }
}
