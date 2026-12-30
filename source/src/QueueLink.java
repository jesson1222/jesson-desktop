package cn.vv5.shanlan;

import android.content.ComponentName;
import android.content.Context;
import android.media.MediaDescription;
import android.media.session.MediaController;
import android.media.session.MediaSession;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.List;

/** Snapshot the actual authorised Android session, never the provider's private database. */
final class QueueLink {
    private final Context context;
    private final ComponentName listener;
    private volatile String summary = "未打开音乐中心";
    QueueLink(Context c) {
        context = c;
        listener = new ComponentName(c, Main.Listener.class);
    }
    private boolean supported(String pkg) {
        if ("com.android.bluetooth".equals(pkg)) return true;
        for (int i : new int[]{0,1,2,5,7,8})
            for (String p : Main.pkgs[i]) if (p.equals(pkg)) return true;
        return false;
    }
    private MediaController find(String pkg) {
        if (!supported(pkg)) return null;
        MediaController first=null;
        for (MediaController c : context.getSystemService(MediaSessionManager.class).getActiveSessions(listener)) {
            if (!pkg.equals(c.getPackageName())) continue;
            PlaybackState s=c.getPlaybackState();
            if(s!=null && s.getState()==PlaybackState.STATE_PLAYING) return c;
            if(first==null || (s!=null && s.getState()==PlaybackState.STATE_PAUSED))first=c;
        }
        return first;
    }
    private static String clean(CharSequence s) {
        if(s==null)return "";
        String t=s.toString().trim();
        return t.substring(0, Math.min(180,t.length()));
    }
    private static boolean has(PlaybackState s,long action){
        return s!=null && (s.getActions()&action)!=0;
    }
    private static boolean usable(MediaDescription d){
        String id=d.getMediaId();
        return id!=null && id.length()>0 && id.length()<=512;
    }
    static String capabilities(MediaController c) {
        try{
            PlaybackState s=c.getPlaybackState();
            List<MediaSession.QueueItem> q=c.getQueue();
            return "队列="+(q==null?0:q.size())+" 切队列="+has(s,PlaybackState.ACTION_SKIP_TO_QUEUE_ITEM)
                +" 按曲目播放="+has(s,PlaybackState.ACTION_PLAY_FROM_MEDIA_ID)
                +" 搜索播放="+has(s,PlaybackState.ACTION_PLAY_FROM_SEARCH);
        }catch(RuntimeException e){return "队列不可读";}
    }
    String summary(){return summary;}
    private static String thumbnail(MediaDescription d) {
        try {
            android.graphics.Bitmap image=d.getIconBitmap();
            if(image==null||image.isRecycled())return null;
            int side=Math.min(224,Math.min(image.getWidth(),image.getHeight()));
            android.graphics.Bitmap small=android.graphics.Bitmap.createScaledBitmap(image,side,side,true);
            java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream();
            if(!small.compress(android.graphics.Bitmap.CompressFormat.JPEG,80,out))return null;
            return android.util.Base64.encodeToString(out.toByteArray(),android.util.Base64.NO_WRAP);
        } catch(RuntimeException ignored){return null;}
    }
    String inspect(String pkg,int request) {
        JSONObject o=new JSONObject();
        try{
            o.put("pkg",pkg).put("request",request);
            MediaController c=find(pkg);
            if(c==null){summary="未找到对应会话";return o.put("state","absent").toString();}
            PlaybackState s=c.getPlaybackState();
            boolean skip=has(s,PlaybackState.ACTION_SKIP_TO_QUEUE_ITEM);
            boolean byId=has(s,PlaybackState.ACTION_PLAY_FROM_MEDIA_ID);
            boolean search=has(s,PlaybackState.ACTION_PLAY_FROM_SEARCH);
            o.put("search",search);
            List<MediaSession.QueueItem> q=c.getQueue();
            JSONArray items=new JSONArray();
            int total=q==null?0:q.size();
            summary=pkg+" 队列="+total+" 可点播="+(skip||byId);
            int active=-1;
            if(s!=null&&s.getActiveQueueItemId()!=MediaSession.QueueItem.UNKNOWN_ID){
                for(int j=0;j<Math.min(300,total);j++){
                    if(q.get(j)!=null&&q.get(j).getQueueId()==s.getActiveQueueItemId()){active=j;break;}
                }
            }
            for(int i=0;i<Math.min(300,total);i++) {
                MediaSession.QueueItem item=q.get(i);
                if(item==null)continue;
                MediaDescription d=item.getDescription();
                String title=clean(d.getTitle());
                if(title.isEmpty())continue;
                items.put(new JSONObject().put("title",title).put("subtitle",clean(d.getSubtitle()))
                    .put("slot",i).put("playable",skip||(byId&&usable(d)))
                    .put("art",active>=0&&Math.abs(i-active)<=2?thumbnail(d):null).put("now",i==active));
            }
            return o.put("state","ready").put("items",items).put("total",total).toString();
        }catch(Exception ex){
            summary=ex instanceof SecurityException?"未获歌曲信息授权":"暂时无法读取队列";
            try{o.put("state","error").put("message",summary);}catch(Exception ignored){}
            return o.toString();
        }
    }
    // Re-read at tap time. Queue IDs and array indices do not survive a playlist change.
    String select(String pkg,int slot,String title,String artist) {
        try{
            MediaController c=find(pkg);
            if(c==null)return "播放器已断开，请重新连接";
            PlaybackState s=c.getPlaybackState();
            List<MediaSession.QueueItem> q=c.getQueue();
            if(q==null||slot<0||slot>=q.size())return "队列已更换，请刷新";
            MediaSession.QueueItem item=q.get(slot);
            MediaDescription d=item.getDescription();
            if(!clean(d.getTitle()).equals(title)||!clean(d.getSubtitle()).equals(artist))return "队列已更换，请刷新";
            if(has(s,PlaybackState.ACTION_SKIP_TO_QUEUE_ITEM))c.getTransportControls().skipToQueueItem(item.getQueueId());
            else if(has(s,PlaybackState.ACTION_PLAY_FROM_MEDIA_ID)&&usable(d))c.getTransportControls().playFromMediaId(d.getMediaId(),null);
            else return "当前播放器未开放队列点播";
            return "已请求切换曲目";
        }catch(Exception e){return "播放器连接已变化，请刷新";}
    }
    String requestSearch(String pkg,String query) {
        try{
            if(query==null||query.trim().isEmpty()||query.length()>100)return "请填写歌名";
            if(!pkg.startsWith("com.netease."))return "当前来源不支持";
            MediaController c=find(pkg);
            if(c==null||!has(c.getPlaybackState(),PlaybackState.ACTION_PLAY_FROM_SEARCH))return "当前网易云未提供搜索播放";
            c.getTransportControls().playFromSearch(query.trim(),null);
            return "已发送搜索播放请求";
        }catch(Exception e){return "播放器暂时没有响应";}
    }
}
