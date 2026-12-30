package cn.vv5.shanlan;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.pm.ServiceInfo;
import android.media.MediaDescription;
import android.media.browse.MediaBrowser;
import android.media.browse.MediaBrowser.MediaItem;
import android.media.session.MediaController;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.service.media.MediaBrowserService;
import org.json.JSONArray;
import org.json.JSONObject;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Optional client for the installed player's Android media catalogue.
 * Android's MediaBrowser and its callbacks must live on one Looper.
 * Only UI handles and plain display text cross the WebView boundary.
 */
public final class CloudBrowser {
    public interface Sink { void accept(String json); }
    private static final String[] CLIENTS = {"com.netease.cloudmusic.iot", "com.netease.cloudmusic"};
    private static final int PAGE = 24, LIMIT = 240, HISTORY = 960;
    private final Context context;
    private final Sink sink;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final List<ComponentName> candidates = new ArrayList<>();
    private final Map<String,Node> byHandle = new LinkedHashMap<>();
    private final Map<String,Node> byId = new HashMap<>();
    private MediaBrowser browser;
    private ComponentName service;
    private int cursor, connection, handleSequence;
    private String subscribed;
    private Runnable timeout;
    private String folder;
    private List<Node> snapshot = Collections.emptyList();
    private boolean truncated;
    private volatile String status = "未查询网易云目录";

    public CloudBrowser(Context context, Sink sink) {
        this.context = context.getApplicationContext();
        this.sink = sink;
    }

    public String diagnostics() { return status; }
    public void open(String id, int page) {
        ui.post(() -> browse(id == null ? "" : id, Math.max(0, page)));
    }
    public void close() {
        if (Looper.myLooper() == ui.getLooper()) reset();
        else ui.post(this::reset);
    }
    private void reset() {
        ui.removeCallbacksAndMessages(null);
        release();
        candidates.clear();
    }

    private static String clean(CharSequence value) {
        if (value == null) return "";
        String s = value.toString().replaceAll("[\\p{Cntrl}\u202a-\u202e\u2066-\u2069]", " ").trim();
        int n = Math.min(100, s.length());
        if (n > 0 && Character.isHighSurrogate(s.charAt(n-1))) n--;
        return s.substring(0,n);
    }

    // Only match numeric leaf ids after the service has returned the item again.
    // Never persist a raw id, URI, media token or account-specific opaque string.
    private String trackKey(String raw) {
        if (!raw.matches("[1-9][0-9]{0,17}")) return "";
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(
                (service.flattenToString() + "|" + raw).getBytes(StandardCharsets.UTF_8));
            StringBuilder key = new StringBuilder(service.getPackageName()).append(':');
            for (byte b : digest) key.append(Integer.toHexString(256 + (b & 255)).substring(1));
            return key.toString();
        } catch (NoSuchAlgorithmException unavailable) {
            return "";
        }
    }
    private final class Node {
        final String raw, handle, title, subtitle, key;
        final boolean browsable, playable;
        Node(MediaItem item, Node old) {
            raw = item.getMediaId();
            handle = old == null ? "n" + (++handleSequence) : old.handle;
            MediaDescription d = item.getDescription();
            browsable = item.isBrowsable();
            playable = item.isPlayable();
            String name = clean(d.getTitle());
            title = name.isEmpty() ? (browsable ? "未命名目录" : "未命名歌曲") : name;
            subtitle = clean(d.getSubtitle());
            key = playable && !browsable ? trackKey(raw) : "";
        }
        JSONObject json() {
            Map<String,Object> o = new HashMap<>();
            o.put("id",handle); o.put("title",title); o.put("subtitle",subtitle);
            o.put("browsable",browsable); o.put("playable",playable); o.put("key",key);
            return new JSONObject(o);
        }
    }

    private void send(String state, String msg, String id, List<Node> nodes,
                      int page, boolean search, Node requested) {
        int total = nodes.size();
        page = Math.max(0, Math.min(page, Math.max(0, (total-1) / PAGE)));
        int end = Math.min(total, (page+1)*PAGE);
        JSONArray items = new JSONArray();
        for (int i=page*PAGE; i<end; i++) items.put(nodes.get(i).json());
        Map<String,Object> o = new HashMap<>();
        o.put("state",state); o.put("message",msg); o.put("id",id);
        o.put("pkg",service == null ? "" : service.getPackageName());
        o.put("page",page); o.put("pageSize",PAGE); o.put("items",items);
        o.put("total",total); o.put("more",end < total); o.put("search",search);
        o.put("truncated",!search && truncated && "ready".equals(state));
        if (requested != null) o.put("item",requested.json());
        if (!search) status = "ready".equals(state) ? "目录已连接，当前显示 " + total + " 项" : msg;
        sink.accept(new JSONObject(o).toString());
    }
    private void error(String msg) {
        send("error",msg,"",Collections.emptyList(),0,false,null);
    }
    private void cancelWait() {
        if (timeout != null) ui.removeCallbacks(timeout);
        timeout = null;
        pendingSubscription = null;
        if (subscribed != null && browser != null) {
            try { browser.unsubscribe(subscribed); } catch (RuntimeException ignored) {}
        }
        subscribed = null;
    }
    private void release() {
        connection++;
        cancelWait();
        if (browser != null) try { browser.disconnect(); } catch (RuntimeException ignored) {}
        browser = null;
        service = null;
        snapshot = Collections.emptyList();
        folder = null;
        truncated = false;
        byHandle.clear();
        byId.clear();
    }
    private void browse(String id, int page) {
        cancelWait();
        if (browser != null && browser.isConnected()) {
            if (id.equals(folder) && page > 0) {
                send("ready","",id,snapshot,page,false,null);
                return;
            }
            Node parent = byHandle.get(id);
            if (!id.isEmpty() && (parent == null || !parent.browsable)) {
                error("这个目录已失效，请从网易云目录重新进入");
                return;
            }
            send("loading","正在读取目录",id,Collections.emptyList(),0,false,null);
            subscribe(id,page,true);
            return;
        }
        release();
        if (!id.isEmpty()) {
            error("连接已断开，请重新打开网易云目录");
            return;
        }
        candidates.clear();
        cursor = 0;
        PackageManager pm = context.getPackageManager();
        boolean installed = false;
        for (String pkg : CLIENTS) {
            if (candidates.size() >= 4) break;
            try {
                if (!pm.getApplicationInfo(pkg,0).enabled) continue;
                installed = true;
                Intent intent = new Intent(MediaBrowserService.SERVICE_INTERFACE).setPackage(pkg);
                for (ResolveInfo r : pm.queryIntentServices(intent,0)) {
                    ServiceInfo s = r.serviceInfo;
                    if (s == null || !s.enabled || !s.exported || !pkg.equals(s.packageName)) continue;
                    if (s.permission != null && context.checkSelfPermission(s.permission)
                            != PackageManager.PERMISSION_GRANTED) continue;
                    ComponentName component = new ComponentName(pkg,s.name);
                    if (!candidates.contains(component)) candidates.add(component);
                    if (candidates.size() >= 4) break;
                }
            } catch (PackageManager.NameNotFoundException | RuntimeException ignored) {}
        }
        if (candidates.isEmpty()) {
            error(installed ? "此版网易云没有开放音乐目录，可在网易云中选歌"
                            : "未找到已启用的网易云音乐");
            return;
        }
        send("loading","正在连接网易云","",Collections.emptyList(),0,false,null);
        nextService("网易云暂未开放音乐目录，请稍后重试");
    }
    private void nextService(String failure) {
        release();
        if (cursor >= candidates.size()) { error(failure); return; }
        service = candidates.get(cursor++);
        final int generation = connection;
        MediaBrowser.ConnectionCallback callback = new MediaBrowser.ConnectionCallback() {
            @Override public void onConnected() {
                if (generation != connection) return;
                cancelWait();
                subscribe("",0,true);
            }
            @Override public void onConnectionFailed() {
                if (generation == connection) nextService("网易云没有接受目录连接");
            }
            @Override public void onConnectionSuspended() {
                if (generation == connection) {
                    release();
                    error("网易云目录连接已中断，请重新连接");
                }
            }
        };
        try {
            browser = new MediaBrowser(context,service,callback,null);
            timeout = () -> nextService("网易云目录连接超时");
            ui.postDelayed(timeout,3500);
            browser.connect();
        } catch (RuntimeException ex) { nextService("无法连接网易云目录"); }
    }

    private void subscribe(String id, int page, boolean useOptions) {
        final int generation = connection;
        try {
            String raw = id.isEmpty() ? browser.getRoot() : byHandle.get(id).raw;
            subscribed = raw;
            MediaBrowser.SubscriptionCallback callback = new MediaBrowser.SubscriptionCallback() {
                private boolean pending() {
                    return generation == connection && this == pendingSubscription && raw.equals(subscribed);
                }
                @Override public void onChildrenLoaded(String ignored,List<MediaItem> list,Bundle opts) {
                    onChildrenLoaded(ignored,list);
                }
                @Override public void onChildrenLoaded(String ignored,List<MediaItem> list) {
                    if (!pending()) return;
                    cancelWait();
                    List<Node> rows = new ArrayList<>();
                    int count = list == null ? 0 : list.size();
                    for (int i=0; i<Math.min(count,LIMIT); i++) {
                        try {
                            MediaItem item = list.get(i);
                            String mid = item.getMediaId();
                            if (mid == null || mid.isEmpty() || mid.length() > 2048 ||
                                    !(item.isPlayable() || item.isBrowsable())) continue;
                            Node node = new Node(item,byId.get(mid));
                            byId.put(mid,node);
                            byHandle.remove(node.handle);
                            byHandle.put(node.handle,node);
                            rows.add(node);
                        } catch (RuntimeException invalidItem) { /* Ignore only this item. */ }
                    }
                    while (byHandle.size()>HISTORY) {
                        Node oldest = byHandle.values().iterator().next();
                        byHandle.remove(oldest.handle);
                        byId.remove(oldest.raw);
                    }
                    folder = id;
                    snapshot = rows;
                    truncated = count > LIMIT;
                    send("ready",truncated ? "仅显示前 240 项" : rows.isEmpty()
                        ? "此目录暂无内容" : "",id,rows,page,false,null);
                }
                @Override public void onError(String ignored,Bundle opts) { onError(ignored); }
                @Override public void onError(String ignored) {
                    if (!pending()) return;
                    cancelWait();
                    if (useOptions) subscribe(id,page,false);
                    else subscriptionError(id,"网易云未返回此目录");
                }
            };
            pendingSubscription = callback;
            timeout = () -> subscriptionError(id,"读取目录超时");
            ui.postDelayed(timeout,5000);
            if (useOptions) {
                Bundle options = new Bundle();
                options.putInt(MediaBrowser.EXTRA_PAGE,0);
                options.putInt(MediaBrowser.EXTRA_PAGE_SIZE,LIMIT+1);
                browser.subscribe(raw,options,callback);
            } else browser.subscribe(raw,callback);
        } catch (RuntimeException ex) { subscriptionError(id,"无法读取网易云目录"); }
    }
    private MediaBrowser.SubscriptionCallback pendingSubscription;
    private void subscriptionError(String id,String msg) {
        cancelWait();
        if (id.isEmpty()) nextService(msg);
        else error(msg);
    }

    /** Search only metadata already supplied via the public Android catalogue. */
    public void search(String query, int page) {
        ui.post(() -> {
            String q = clean(query).toLowerCase(Locale.ROOT);
            List<Node> result = new ArrayList<>();
            for (Node n : byHandle.values()) {
                if ((n.title+" "+n.subtitle).toLowerCase(Locale.ROOT).contains(q)) result.add(n);
            }
            send("ready",result.isEmpty() ? "已浏览的目录中没有匹配项" : "",
                    "",result,page,true,null);
        });
    }
    public void play(String handle) { ui.post(() -> requestPlay(byHandle.get(handle))); }
    public void replay(String key) {
        ui.post(() -> {
            if (key != null && !key.isEmpty()) {
                for (Node n : byHandle.values()) {
                    if (key.equals(n.key)) { requestPlay(n); return; }
                }
            }
            error("请先在网易云目录中重新打开这首歌所在的歌单");
        });
    }
    private void requestPlay(Node item) {
        if (item == null || !item.playable || browser == null || !browser.isConnected()) {
            error("此播放项已失效，请重新打开网易云目录");
            return;
        }
        try {
            MediaController controller = new MediaController(context,browser.getSessionToken());
            if (!service.getPackageName().equals(controller.getPackageName())) {
                error("当前播放来源不匹配，请重新连接");
                return;
            }
            controller.getTransportControls().playFromMediaId(item.raw,null);
            send("requested","已请求网易云播放",item.handle,Collections.emptyList(),0,false,item);
        } catch (RuntimeException ex) { error("无法向网易云发送播放请求"); }
    }
}
