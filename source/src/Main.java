package cn.vv5.shanlan;
import android.app.*;import android.media.MediaMetadata;import android.media.session.*;
import android.os.*;
import android.content.*;
import android.media.AudioManager;
import android.view.*;
import android.webkit.*;
import org.json.*;
public class Main extends Activity {
 WebView w;
 private final java.util.concurrent.atomic.AtomicReferenceArray<String> linkResults=new java.util.concurrent.atomic.AtomicReferenceArray<>(5);
 private String linkReport(){
  StringBuilder out=new StringBuilder("连接操作（本次进程，发起不代表成功）");
  String[] titles={"Wi-Fi","蓝牙配对","网络设置","安卓设置","蓝牙音乐"};
  for(int i=0;i<titles.length;i++){
   String result=linkResults.get(i);
   if(result!=null)out.append(" ").append(titles[i]).append("=").append(result);
  }
  return out.append('\n').toString();
 }
 private long released19=-10000;
 private boolean single19;
 @Override public boolean dispatchTouchEvent(MotionEvent e){
  int a=e.getActionMasked();
  if(a==MotionEvent.ACTION_DOWN){released19=-10000;single19=true;}
  if(e.getPointerCount()!=1||a==MotionEvent.ACTION_CANCEL||(e.getFlags()&MotionEvent.FLAG_WINDOW_IS_OBSCURED)!=0)single19=false;
  if(a==MotionEvent.ACTION_UP&&single19){released19=SystemClock.elapsedRealtime();single19=false;}
  return super.dispatchTouchEvent(e);
 }
 private boolean takeTouch19(){
  long age=SystemClock.elapsedRealtime()-released19;released19=-10000;
  return active&&hasWindowFocus()&&age>=0&&age<900;
 }
 boolean ready, active;
 static final String[][] pkgs={{"com.netease.cloudmusic.iot","com.netease.cloudmusic"},{"com.tencent.qqmusiccar","com.tencent.qqmusic"},{"com.luna.music"},{"com.autonavi.amapauto","com.autonavi.minimap"},{"com.quark.clouddrive","com.quark.tv","com.quark.pan.tv","com.quark.yun.tv"},{"com.beibei.music"},{"com.hgtv.star","com.dragon.read.shortvideo"},{"com.ckx.media"},{"com.carocean.bluetooth"},{"com.quark.yun.tv"}};
 public static class Listener extends android.service.notification.NotificationListenerService {
  static volatile Listener instance;
  static volatile java.lang.ref.WeakReference<Main> host;
  public void onListenerConnected(){instance=this;}
  public void onListenerDisconnected(){if(instance==this)instance=null;}
  public void onNotificationPosted(android.service.notification.StatusBarNotification sbn){
   if(sbn==null)return;
   java.lang.ref.WeakReference<Main> ref=host;
   Main m=ref==null?null:ref.get();
   if(m==null||!m.active||!m.ready)return;
   MediaController cur=m.current;
   if(cur==null||!sbn.getPackageName().equals(cur.getPackageName()))return;
   CharSequence ticker=sbn.getNotification()==null?null:sbn.getNotification().tickerText;
   if(ticker!=null&&ticker.length()>0)m.queueNotifyLyric();
  }
  public void onDestroy(){if(instance==this)instance=null;super.onDestroy();}
 }
 final Runnable pushNotifyLyric=this::pushNotifyLyricNow;
 void pushNotifyLyricNow(){if(active&&ready&&metaReady&&current!=null)sendState("");}
 void queueNotifyLyric(){
  ui.removeCallbacks(pushNotifyLyric);
  ui.postDelayed(pushNotifyLyric,80);
 }
 String notifyLyric(String pkg){
  Listener l=Listener.instance;
  if(l==null||pkg==null||pkg.isEmpty())return "";
  try{
   for(android.service.notification.StatusBarNotification n:l.getActiveNotifications()){
    if(n==null||!pkg.equals(n.getPackageName()))continue;
    Notification notif=n.getNotification();
    if(notif==null||notif.tickerText==null)continue;
    String s=notif.tickerText.toString().trim();
    if(s.isEmpty()||s.length()>160||s.contains("://"))continue;
    return s;
   }
  }catch(RuntimeException ignored){}
  return "";
 }
 MediaController current;
 final Handler ui=new Handler(Looper.getMainLooper());
 final java.util.concurrent.ExecutorService worker=java.util.concurrent.Executors.newSingleThreadExecutor();
 // Session selection and transport run on the UI thread. Only metadata changes
 // should trigger cover decoding, never the player's position callbacks.
 volatile int serial;
 boolean needMetadata=true;
 final Runnable refreshSession=this::refresh;
 void queueRefresh(boolean metadata){
  if(!active||!ready)return;
  if(metadata)needMetadata=true;
  if(!refreshQueued){refreshQueued=true;ui.postDelayed(refreshSession,70);}
 }
 boolean refreshQueued;
 final MediaController.Callback changes=new MediaController.Callback(){
 public void onMetadataChanged(MediaMetadata m){queueRefresh(true);}
 public void onPlaybackStateChanged(PlaybackState p){queueRefresh(false);}
 public void onExtrasChanged(Bundle ignored){
  ui.removeCallbacks(updateSessionLyrics);ui.postDelayed(updateSessionLyrics,90);
 }
 public void onQueueChanged(java.util.List<MediaSession.QueueItem> q){
  if(active&&ready)w.evaluateJavascript("if(mc.opened)queueRead()",null);
 }
 public void onSessionDestroyed(){queueRefresh(true);}
 };
 final MediaSessionManager.OnActiveSessionsChangedListener sessions=list->queueRefresh(true);
 MediaSessionManager mgr;ComponentName listener;
 boolean listening,available;
 final java.util.Map<MediaSession.Token,MediaController> watched=new java.util.HashMap<>();
 final Runnable reconnect=this::connect;
 int attempts;
 void connect(){
 if(!active||!ready)return;
 ui.removeCallbacks(reconnect);
 try{
 mgr=getSystemService(MediaSessionManager.class);listener=new ComponentName(this,Listener.class);
 if(!listening){mgr.addOnActiveSessionsChangedListener(sessions,listener,ui);listening=true;}
 }catch(RuntimeException ignored){}
 refresh();
 if((!available||!listening||current==null)&&attempts<5)
 ui.postDelayed(reconnect,new int[]{800,1600,3200,5000,8000}[attempts++]);
 else if(!listening||!available)ui.postDelayed(reconnect,30000);
 }
 void unwatch(){
 for(MediaController c:watched.values())try{c.unregisterCallback(changes);}catch(RuntimeException ignored){}
 watched.clear();
 }
 String customMusicPkg(){
  String p=getPreferences(0).getString("musicPkg","");
  if(p.isEmpty()&&getPreferences(0).getInt("music",0)==10)return "__bluetooth__";
  return p;
 }
 String customMusicLabel(){
  String l=getPreferences(0).getString("musicLabel","");
  if(l.isEmpty()&&"__bluetooth__".equals(customMusicPkg()))return "蓝牙音乐";
  return l;
 }
 boolean isCustomMusic(String pkg){
  if(pkg==null||pkg.isEmpty())return false;
  String c=customMusicPkg();
  return !c.isEmpty()&&!"__bluetooth__".equals(c)&&c.equals(pkg);
 }
 boolean isAudioApp(String pkg){
  if(pkg==null||pkg.isEmpty())return false;
  try{
   android.content.pm.ApplicationInfo info=getPackageManager().getApplicationInfo(pkg,0);
   if(info.category==android.content.pm.ApplicationInfo.CATEGORY_AUDIO)return true;
   String label=String.valueOf(info.loadLabel(getPackageManager())).toLowerCase(java.util.Locale.ROOT);
   return (pkg+" "+label).toLowerCase(java.util.Locale.ROOT).matches(".*(music|audio|fm|media|spotify|kugou|kuwo|ximalaya|netease|qqmusic|luna|beibei|音乐|电台|听书|喜马拉雅|酷狗|酷我|蓝牙).*");
  }catch(Exception ignored){return false;}
 }
 void refresh(){
 ui.removeCallbacks(refreshSession);refreshQueued=false;
 if(!active||!ready)return;
 MediaController best=null;
 PlaybackState selected=null;
 int score=-1, pref=getPreferences(0).getInt("music",0);
 java.util.Set<MediaSession.Token> found=new java.util.HashSet<>();
 try{
 for(MediaController c:mgr.getActiveSessions(listener)){
 try{
 String pkg=c.getPackageName();int idx=musicIndex(pkg);
 boolean custom=isCustomMusic(pkg);
 if(idx<0&&!custom&&!pkg.equals("com.android.bluetooth")&&!pkg.equals("com.carocean.bluetooth")&&!isAudioApp(pkg))continue;
 MediaSession.Token token=c.getSessionToken();
 found.add(token);
 if(!watched.containsKey(token)){c.registerCallback(changes,ui);watched.put(token,c);}
 PlaybackState p=c.getPlaybackState();int state=p==null?0:p.getState();
 int rank;
 switch(state){
 case PlaybackState.STATE_PLAYING: rank=100;break;
 case PlaybackState.STATE_BUFFERING:
 case PlaybackState.STATE_CONNECTING:
 case PlaybackState.STATE_SKIPPING_TO_NEXT:
 case PlaybackState.STATE_SKIPPING_TO_PREVIOUS:
 case PlaybackState.STATE_SKIPPING_TO_QUEUE_ITEM: rank=50;break;
 case PlaybackState.STATE_PAUSED: rank=10;break;
 default: continue;
 }
 // Respect system ordering for simultaneous playback. A paused Bluetooth
 // track should keep its controls even with a paused default app present.
 if(state==PlaybackState.STATE_PAUSED)
  rank+=watched.get(token)==current?4:(custom?3:(idx==pref?2:0));
 if(rank>score){score=rank;best=watched.get(token);selected=p;}
 }catch(RuntimeException stale){ /* Session disappeared while switching source. */ }
 }
 available=true;
 }catch(RuntimeException e){
  available=false;best=null;found.clear();
  if(listening)try{mgr.removeOnActiveSessionsChangedListener(sessions);}catch(RuntimeException ignored){}
  listening=false;
 }
 for(MediaSession.Token key:new java.util.HashSet<>(watched.keySet()))if(!found.contains(key)){
 try{watched.remove(key).unregisterCallback(changes);}catch(RuntimeException ignored){}}
 if(current!=best)needMetadata=true;
 current=best;publish(selected);
 }
 String val(MediaMetadata m,String k){
  try{String v=m==null?null:m.getString(k);return v==null?"":v.substring(0,Math.min(200,v.length()));}
  catch(RuntimeException malformed){return "";}
 }
 android.graphics.Bitmap artwork(MediaMetadata m){
 android.graphics.Bitmap b=m.getDescription().getIconBitmap();
 if(b!=null&&!b.isRecycled())return b;
 for(String key:new String[]{MediaMetadata.METADATA_KEY_ALBUM_ART_URI,MediaMetadata.METADATA_KEY_ART_URI,MediaMetadata.METADATA_KEY_DISPLAY_ICON_URI}){
 String value=m.getString(key);if(value==null||!value.startsWith("content://"))continue;
 android.net.Uri uri=android.net.Uri.parse(value);
 try{
 android.graphics.BitmapFactory.Options o=new android.graphics.BitmapFactory.Options();o.inJustDecodeBounds=true;
 try(java.io.InputStream in=getContentResolver().openInputStream(uri)){android.graphics.BitmapFactory.decodeStream(in,null,o);}
 if(o.outWidth<=0||o.outHeight<=0||o.outWidth>16384||o.outHeight>16384)continue;
 o.inJustDecodeBounds=false;o.inSampleSize=1;
 while(Math.max(o.outWidth,o.outHeight)/o.inSampleSize>640)o.inSampleSize*=2;
 try(java.io.InputStream in=getContentResolver().openInputStream(uri)){b=android.graphics.BitmapFactory.decodeStream(in,null,o);}
 if(b!=null)return b;
 }catch(Exception ignored){}
 }
 return null;}
 int playRequest;
 long lastTransport=-1000;
 int lastCommand;
 boolean acceptCommand(int command){
  if(!active||!hasWindowFocus())return false;
  long now=SystemClock.elapsedRealtime();
  if(lastCommand==command&&now-lastTransport<210)return false;
  lastTransport=now;lastCommand=command;
  playRequest++;startupPending=false;
  return true;
 }
 void control(int n){
  if(n < -1||n>1||current==null||!acceptCommand(n))return;
  try{
   MediaController.TransportControls target=current.getTransportControls();
   PlaybackState state=current.getPlaybackState();
   if(n==1)target.skipToNext();
   else if(n==-1)target.skipToPrevious();
   else if(state!=null&&(state.getState()==PlaybackState.STATE_PLAYING||
                         state.getState()==PlaybackState.STATE_BUFFERING))target.pause();
   else target.play();
   queueRefresh(false);
  }catch(RuntimeException stale){queueRefresh(true);}
 }
 void startDefault(int request,int idx,int step){
 if(!active||!hasWindowFocus()||request!=playRequest)return;
 try{
 MediaController match=null;
 for(MediaController c:mgr.getActiveSessions(listener)){
 PlaybackState state=c.getPlaybackState();
 if(state!=null&&state.getState()==PlaybackState.STATE_PLAYING){if(idx!=musicIndex(c.getPackageName()))dispatchLibrary("musicNotice",JSONObject.quote("其他音源正在播放，请先暂停"));refresh();return;}
 if(idx==musicIndex(c.getPackageName()))match=c;}
 if(step==0){
 if(match!=null)match.getTransportControls().play();
 else{
 Intent target=new Bridge().target(idx);
 if(target==null)throw new Exception();
 Intent button=new Intent(Intent.ACTION_MEDIA_BUTTON).setPackage(target.getComponent().getPackageName());
 boolean sent=false;
 for(android.content.pm.ResolveInfo r:getPackageManager().queryBroadcastReceivers(button,0)){
 if(!r.activityInfo.exported)continue;
 button.setClassName(r.activityInfo.packageName,r.activityInfo.name);
 for(int action=0;action<=1;action++)sendBroadcast(new Intent(button).putExtra(Intent.EXTRA_KEY_EVENT,new KeyEvent(action,KeyEvent.KEYCODE_MEDIA_PLAY)));
 sent=true;break;}
 if(!sent)throw new Exception();
 }}
 // Some receivers start a session asynchronously, still paused.
 if(step==2&&match!=null&&match.getPlaybackState()!=null&&match.getPlaybackState().getState()==PlaybackState.STATE_PAUSED
    &&!((AudioManager)getSystemService(AUDIO_SERVICE)).isMusicActive())match.getTransportControls().play();
 if(step<6){ui.postDelayed(()->startDefault(request,idx,step+1),1000);return;}
 }catch(Exception ignored){}
 new AlertDialog.Builder(this).setTitle("播放器还没开始播放").setMessage("可打开音乐应用选歌，或继续留在 Jesson 桌面。").setNegativeButton("留在桌面",null).setPositiveButton("打开音乐应用",(d,n)->new Bridge().open(idx)).show();}
 void startDefaultPkg(int request,String pkg,int step){
 if(!active||!hasWindowFocus()||request!=playRequest||pkg==null||pkg.isEmpty())return;
 try{
 MediaController match=null;
 for(MediaController c:mgr.getActiveSessions(listener)){
 PlaybackState state=c.getPlaybackState();
 if(state!=null&&state.getState()==PlaybackState.STATE_PLAYING){
  if(!pkg.equals(c.getPackageName()))dispatchLibrary("musicNotice",JSONObject.quote("其他音源正在播放，请先暂停"));
  refresh();return;
 }
 if(pkg.equals(c.getPackageName()))match=c;
 }
 if(step==0){
  if(match!=null)match.getTransportControls().play();
  else{
   Intent button=new Intent(Intent.ACTION_MEDIA_BUTTON).setPackage(pkg);
   boolean sent=false;
   for(android.content.pm.ResolveInfo r:getPackageManager().queryBroadcastReceivers(button,0)){
    if(!r.activityInfo.exported)continue;
    button.setClassName(r.activityInfo.packageName,r.activityInfo.name);
    for(int action=0;action<=1;action++)sendBroadcast(new Intent(button).putExtra(Intent.EXTRA_KEY_EVENT,new KeyEvent(action,KeyEvent.KEYCODE_MEDIA_PLAY)));
    sent=true;break;
   }
   if(!sent)throw new Exception();
  }
 }
 if(step==2&&match!=null&&match.getPlaybackState()!=null&&match.getPlaybackState().getState()==PlaybackState.STATE_PAUSED
    &&!((AudioManager)getSystemService(AUDIO_SERVICE)).isMusicActive())match.getTransportControls().play();
 if(step<6){ui.postDelayed(()->startDefaultPkg(request,pkg,step+1),1000);return;}
 }catch(Exception ignored){}
 new AlertDialog.Builder(this).setTitle("播放器还没开始播放").setMessage("可打开已选音乐应用选歌，或继续留在 Jesson 桌面。").setNegativeButton("留在桌面",null).setPositiveButton("打开音乐应用",(d,n)->new Bridge().openPkg24(pkg)).show();}

 // One bridge payload per metadata change; state-only updates reuse it in
 // this WebView. Only the UI saves bounded local listening history when enabled. "serial" rejects late art from
 // another track, even when two sources report identical titles.
 boolean metaReady;
 final Runnable updateSessionLyrics=()->{
  final int version=serial;
  final MediaController c=current;
  if(!active||!ready||c==null||!metaReady)return;
  worker.execute(()->{
   final String lyric=SharedLyrics.session(c);
   ui.post(()->{
    if(version==serial && c==current && active && metaReady)
     sendState("window.__slMeta.sessionLrc="+JSONObject.quote(lyric)+";");
   });
  });
 };
 PlaybackState latestState;
 long latestDuration;
 
 void sendState(String before){
  if(!active||!ready||!metaReady)return;
  PlaybackState p=latestState;
  try{
   JSONObject state=new JSONObject().put("access",available);
   if(p!=null){
    boolean playing=p.getState()==PlaybackState.STATE_PLAYING;
    long pos=p.getPosition(),stamp=p.getLastPositionUpdateTime();
    float speed=p.getPlaybackSpeed();
    if(!Float.isFinite(speed)||speed<=0||speed>16)speed=1;
    if(playing&&pos>=0&&stamp>0)pos+=Math.max(0,SystemClock.elapsedRealtime()-stamp)*speed;
    if(latestDuration>0)pos=Math.min(pos,latestDuration);
    long actions=p.getActions();
    String stateLyrics=SharedLyrics.state(p);if(!stateLyrics.isEmpty())state.put("stateLrc",stateLyrics);
    if(current!=null){
     String nLrc=notifyLyric(current.getPackageName());
     if(!nLrc.isEmpty())state.put("notifyLrc",nLrc);
    }
    state.put("playing",playing).put("speed",speed).put("posKnown",pos>=0)
         .put("pos",Math.max(0,pos)).put("buffering",!playing&&p.getState()!=PlaybackState.STATE_PAUSED)
         .put("seek",(actions&PlaybackState.ACTION_SEEK_TO)!=0)
         .put("canNext",(actions&PlaybackState.ACTION_SKIP_TO_NEXT)!=0)
         .put("canPrev",(actions&PlaybackState.ACTION_SKIP_TO_PREVIOUS)!=0);
   }
   w.evaluateJavascript(before+"syncMusic(Object.assign({},window.__slMeta,"+state+"))",null);
  }catch(JSONException ignored){}
 }

 void publish(PlaybackState state){
  if(!ready||!active)return;
  latestState=state;
  final MediaController c=current;
  if(!needMetadata){sendState("");return;}
  needMetadata=false;
  final int seq=++serial;
  if(c==null){
   metaReady=true;latestDuration=0;sendState("window.__slMeta={};");
   return;
  }
  metaReady=false;
  worker.execute(()->{
   if(seq!=serial)return;
   JSONObject j=new JSONObject();
   MediaMetadata m=null;
   try{
    j.put("pkg",c.getPackageName());
    m=c.getMetadata();
    String shared=SharedLyrics.session(c);if(!shared.isEmpty())j.put("sessionLrc",shared);
    if(m!=null){
     String title=val(m,MediaMetadata.METADATA_KEY_TITLE);
     String artist=val(m,MediaMetadata.METADATA_KEY_ARTIST);
     if(artist.isEmpty())artist=val(m,MediaMetadata.METADATA_KEY_ALBUM_ARTIST);
     j.put("title",title.isEmpty()?val(m,MediaMetadata.METADATA_KEY_DISPLAY_TITLE):title);
     j.put("artist",artist.isEmpty()?val(m,MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE):artist);
     j.put("album",val(m,MediaMetadata.METADATA_KEY_ALBUM));
     j.put("duration",Math.max(0,m.getLong(MediaMetadata.METADATA_KEY_DURATION)));
     String lyric=SharedLyrics.metadata(m);if(!lyric.isEmpty())j.put("lrc",lyric);
    }
   }catch(Exception ignored){}
   final String data=JSONObject.quote(j.toString());
   ui.post(()->{
    if(seq!=serial||c!=current||!active)return;
    latestDuration=j.optLong("duration",0);metaReady=true;
    sendState("window.__slMeta=JSON.parse("+data+");");
   });
   if(seq!=serial||m==null)return;
   try{
    android.graphics.Bitmap img=artwork(m);
    if(img==null||seq!=serial)return;
    int side=Math.min(320,Math.min(img.getWidth(),img.getHeight()));
    android.graphics.Bitmap scaled=android.graphics.Bitmap.createScaledBitmap(img,side,side,true);
    java.io.ByteArrayOutputStream buf=new java.io.ByteArrayOutputStream();
    if(!scaled.compress(android.graphics.Bitmap.CompressFormat.JPEG,84,buf))return;
    String art=android.util.Base64.encodeToString(buf.toByteArray(),android.util.Base64.NO_WRAP);
    ui.post(()->{
     if(seq==serial&&active&&c==current)sendState("window.__slMeta.art='"+art+"';");
    });
   }catch(RuntimeException ignored){ /* A protected or missing image must not hide metadata. */ }
  });
 }
 long started=SystemClock.elapsedRealtime();
 long firstDraw;

 long startupUntil;
 static String stamp(){return new java.text.SimpleDateFormat("MM-dd HH:mm:ss",java.util.Locale.US).format(new java.util.Date());}
 static int cycle(Context c){return android.provider.Settings.Global.getInt(c.getContentResolver(),"boot_count",-1);}
 static SharedPreferences timings(Context c){return c.createDeviceProtectedStorageContext().getSharedPreferences("rc11Events",0);}
 static void event(Context c,String name){
 long now=SystemClock.elapsedRealtime();
 SharedPreferences p=timings(c);
 int id=cycle(c);
 String prev=p.getInt("id",-2)==id?p.getString("events",""):"";
 if(prev.length()<1800)p.edit().putInt("id",id).putString("events",prev+now+" ms  "+name+"\n").apply();
 }
 public static class Boot extends BroadcastReceiver {
 public void onReceive(Context c,Intent i){
 String act=i==null?null:i.getAction();
 boolean early=Intent.ACTION_LOCKED_BOOT_COMPLETED.equals(act);
 boolean quick="android.intent.action.QUICKBOOT_POWERON".equals(act);
 if(!early&&!quick&&!Intent.ACTION_BOOT_COMPLETED.equals(act))return;
 if(!early)VehicleDataStore.requestFull(c);
 event(c,early?"早期开机通知":"完整开机通知");
 if(early&&!c.getSystemService(UserManager.class).isUserUnlocked()){
 Context app=c.getApplicationContext();
 BroadcastReceiver unlock=new BroadcastReceiver(){public void onReceive(Context ctx,Intent x){
 app.unregisterReceiver(this);request(app,true);}};
 try{app.registerReceiver(unlock,new IntentFilter(Intent.ACTION_USER_UNLOCKED));
 if(app.getSystemService(UserManager.class).isUserUnlocked())request(app,true);
 }catch(RuntimeException ignored){}
 return;}
 request(c,early);}
 static void request(Context c,boolean early){
 if(!c.getSystemService(UserManager.class).isUserUnlocked())return;
 int id=cycle(c);
 if(early&&id<0)return;
 SharedPreferences p=c.getSharedPreferences("startup",0);
 if(early&&!p.getBoolean("independent",true))return;
 if(id>=0&&(p.getInt("entered",-2)==id||(early&&p.getInt("requested",-2)==id)))return;
 String result="未识别为默认桌面";
 try{
 Intent home=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
 ComponentName chosen=home.resolveActivity(c.getPackageManager());
 if(p.getBoolean("independent",true)){
 c.startActivity(home.setClass(c,Main.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
 result=early?"已提前请求 Jesson 桌面":"已独立请求 Jesson 桌面";
 p.edit().putInt("requested",id).apply();
 }else if(chosen!=null&&c.getPackageName().equals(chosen.getPackageName())){
 c.startActivity(home.setComponent(chosen).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
 result="已请求主页";}
 }catch(RuntimeException e){result="请求失败";}
 event(c,result);p.edit().putString("boot",stamp()+" "+result).apply();
 }}
 void markEntry(Intent i){if(i.hasCategory(Intent.CATEGORY_HOME)||SystemClock.elapsedRealtime()<180000)getSharedPreferences("startup",0).edit().putInt("entered",cycle(this)).apply();event(this,i.hasCategory(Intent.CATEGORY_HOME)?"主页入口":"普通入口");
 getSharedPreferences("startup",0).edit().putString(i.hasCategory(Intent.CATEGORY_HOME)?"home":"other",stamp()).apply();}
 boolean startupPending, sentPause;
 void autoMusic(){
 if(!active||!hasWindowFocus()||startupPending||(!getIntent().hasCategory(Intent.CATEGORY_HOME)&&(!getPreferences(0).getBoolean("quiet",false)||SystemClock.elapsedRealtime()>90000)))return;
 SharedPreferences prefs=getPreferences(0);
 if(!prefs.getBoolean("auto",false)&&!prefs.getBoolean("quiet",false))return;
 int boot=android.provider.Settings.Global.getInt(getContentResolver(),"boot_count",-1);
 if(boot<0||prefs.getInt("lastBoot",-1)==boot||SystemClock.elapsedRealtime()>180000)return;
 prefs.edit().putInt("lastBoot",boot).apply();
 startupUntil=SystemClock.elapsedRealtime()+20000;
 startupPending=true;sentPause=false;
 logMusic("等待媒体");
 ui.postDelayed(this::startupCheck,1200);
 }
 void logMusic(String msg){getSharedPreferences("startup",0).edit().putString("audio",stamp()+" "+msg).apply();}
 void startupCheck(){
 if(!startupPending)return;
 if(SystemClock.elapsedRealtime()>startupUntil){startupPending=false;logMusic(available?"未找到可续播的默认会话":"未连接媒体服务，请检查歌曲信息授权");return;}
 if(!available&&active&&hasWindowFocus()&&SystemClock.elapsedRealtime()<startupUntil){ui.postDelayed(this::startupCheck,1200);return;}
 if(!active||!hasWindowFocus()||SystemClock.elapsedRealtime()>startupUntil){startupPending=false;return;}
 SharedPreferences prefs=getPreferences(0);
 boolean quiet=prefs.getBoolean("quiet",false),play=prefs.getBoolean("auto",false)&&getIntent().hasCategory(Intent.CATEGORY_HOME);
 if(!quiet&&!play){startupPending=false;return;}
 int idx=prefs.getInt("music",0)==10?10:0;
 String customPkg=customMusicPkg();
 MediaController desired=null, unwanted=null;
 boolean other=false;
 try{
 for(MediaController c:mgr.getActiveSessions(listener)){
 boolean hit=(!customPkg.isEmpty()&&!"__bluetooth__".equals(customPkg))?customPkg.equals(c.getPackageName()):(idx==musicIndex(c.getPackageName()));
 if(hit&&c.getPlaybackState()!=null&&c.getPlaybackState().getState()==PlaybackState.STATE_PAUSED)desired=c;
 PlaybackState state=c.getPlaybackState();
 if(state==null||state.getState()!=PlaybackState.STATE_PLAYING)continue;
 if("com.tencent.wecarflow".equals(c.getPackageName()))unwanted=c;else other=true;
 }
 if(other&&unwanted==null&&!quiet){startupPending=false;logMusic("已有媒体播放");return;}
 if(unwanted!=null&&quiet&&!sentPause){
 unwanted.getTransportControls().pause();sentPause=true;
 if(!play){startupPending=false;logMusic("已向爱趣听发送暂停请求");return;}
 logMusic("已向爱趣听发送暂停请求");
 }else if(play&&!other&&unwanted==null&&desired!=null&&SystemClock.elapsedRealtime()+15500<=startupUntil&&!((AudioManager)getSystemService(AUDIO_SERVICE)).isMusicActive()){
 desired.getTransportControls().play();
 logMusic("已请求默认音乐继续播放");
 startupPending=false;return;
 }
 }catch(SecurityException e){logMusic("请检查歌曲信息授权");}
 catch(Exception e){logMusic("媒体暂不可用");}
 ui.postDelayed(this::startupCheck,1500);
 }

 int musicIndex(String p){if("com.android.bluetooth".equals(p)||"com.carocean.bluetooth".equals(p))return 10;for(int i:new int[]{0,1,2,5,7})for(String a:pkgs[i])if(a.equals(p))return i;return -1;}
 String songKey;
 static final int SAVE_REPORT=909;
 byte[] report;
 final Survey survey=new Survey();
 final SeatSurvey seat235=new SeatSurvey();
 boolean surveying;
 String rootResult="未测";
 void centerSurvey(){
  if(!active||diagnosing||!hasWindowFocus())return;
  new AlertDialog.Builder(this).setTitle("综合诊断中心")
   .setMessage((surveying?"正在记录 · 测试后点导出":"停车后开始。直接打开原车空调，依次测试主驾加热、主驾通风、副驾加热，每档停留 5 秒。座椅专项最多记录 5 分钟。")+"\n仅本机记录。ZIP 含可见应用列表、车辆与媒体状态、窗口及按键记录。ROOT 验证可选，仅执行身份查询。\n"+rootResult)
   .setPositiveButton(surveying?"导出 ZIP":"开始记录",(d,n)->{
    if(!surveying){surveying=true;seat235.start(this);survey.screen(this,w,"开始");survey.add("开始记录");w.evaluateJavascript("window.vvSurvey && vvSurvey('start')",null);android.widget.Toast.makeText(this,"已开始，请打开原车空调测试",1).show();}
    else {surveying=false;seat235.stop("导出");w.evaluateJavascript("window.vvSurvey && vvSurvey('report')",v->{
     String x="网页采样不可用";try{Object a=new org.json.JSONTokener(v).nextValue();if(a instanceof String)x=(String)a;}catch(Exception ignored){}
     diagnose(x);
    });}
   }).setNeutralButton("验证 ROOT",(d,n)->{
    diagnosing=true;worker.execute(()->{String r=survey.root(true);runOnUiThread(()->{diagnosing=false;rootResult=r;notice(r);});});
   }).setNegativeButton("返回",null).show();
 }
 String snapshotReport(){
 return ReportParts.section("车辆数据",()->carFeed.report())
     + linkReport()
     + ReportParts.section("空调请求",()->airTest.report())
     + ReportParts.section("原车面板",()->cabinPanel.report())
     + ReportParts.section("按键",()->cabinKeys.report());
 }
 String collectReport(){
 android.content.pm.PackageManager pm=getPackageManager();
 StringBuilder s=new StringBuilder("Jesson桌面 1.0  "+stamp()+"  Android "+Build.VERSION.RELEASE+"\n");
 s.append("本次系统运行分钟："+SystemClock.elapsedRealtime()/60000+"  重启计数："+android.provider.Settings.Global.getInt(getContentResolver(),"boot_count",-1)+"\n");
 s.append("本次开机时间线（从系统启动算起）\n"+timings(this).getString("events","")+"当前 "+SystemClock.elapsedRealtime()+" ms\n");
 s.append("音乐中心："+cloud.diagnostics()+" / "+link.summary()+" / "+playerWidget.diagnostics()+"\n");
 
 s.append(new Bridge().startupInfo().replace("　","\n")).append("\n");

 s.append("开机优先音乐："+getPreferences(0).getBoolean("auto",false)+"\n");
 Intent home=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
 s.append("当前主页："+home.resolveActivity(pm)+"\n");
 java.util.Set<String> homes=new java.util.TreeSet<>();
 for(android.content.pm.ResolveInfo r:pm.queryIntentActivities(home,0))homes.add(r.activityInfo.packageName);
 s.append("主页候选："+homes+"\n");
 try{
 s.append("媒体会话（3 为播放中）：\n");
 for(MediaController c:mgr.getActiveSessions(listener)){
 PlaybackState state=c.getPlaybackState();
 MediaMetadata meta=c.getMetadata();
 android.graphics.Bitmap cover=meta==null?null:meta.getDescription().getIconBitmap();
 if(cover!=null)s.append("封面尺寸="+cover.getWidth()+"x"+cover.getHeight()+" ");
 s.append(c.getPackageName()+" "+(state==null?"未知":state.getState())+" 歌名="+!val(meta,MediaMetadata.METADATA_KEY_TITLE).isEmpty()+" 封面="+(meta!=null&&meta.getDescription().getIconBitmap()!=null)+" 封面地址类型="+(meta!=null&&meta.getDescription().getIconUri()!=null?meta.getDescription().getIconUri().getScheme():"无")+" 歌词="+SharedLyrics.report(c,meta,state)+" "+QueueLink.capabilities(c)+"\n");}
 }catch(Exception e){s.append("媒体会话不可读\n");}
 s.append("Jesson 进程 UID："+android.os.Process.myUid()+"  可见 su：");
 boolean seen=false;
 for(String path:new String[]{"/system/bin/su","/system/xbin/su","/sbin/su","/su/bin/su"})if(new java.io.File(path).canExecute()){seen=true;s.append(path+" ");}
 if(!seen)s.append("未在常用位置发现");
 s.append("\n开机接收声明仅表示可能启动，不能证明实际启动顺序。\n");
 java.util.Set<String> boot=new java.util.TreeSet<>();
 for(android.content.pm.ApplicationInfo a:pm.getInstalledApplications(android.content.pm.PackageManager.MATCH_DISABLED_COMPONENTS)){
 String p=a.packageName;
 try{
 String label=pm.getApplicationLabel(a).toString().replaceAll("[\\r\\n]"," ");
 boolean receives=pm.checkPermission("android.permission.RECEIVE_BOOT_COMPLETED",p)==0;
 if(receives&&a.enabled)boot.add(p);
 if(!homes.contains(p)&&!(p+" "+label).toLowerCase(java.util.Locale.ROOT).matches(".*(magisk|netease|爱趣听|趣听|wecar|tencent|飞鱼|feiyu|flyaudio|launcher|media|radio|bluetooth|蓝牙|电台|收音|音乐|快启动|shanlan|beantechs|carocean|ckx|usb).*"))continue;
 android.content.pm.PackageInfo info=pm.getPackageInfo(p,0);
 Intent launch=pm.getLaunchIntentForPackage(p);
 s.append(label+" | "+p+" "+info.versionName+" | "+(a.enabled?"启用":"停用")+((a.flags&1)!=0?" 系统":" 用户")+" | 开机权限="+receives+" | 入口="+(launch==null?"未发现":launch.getComponent())+"\n");
 for(android.content.pm.ResolveInfo r:pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(p),android.content.pm.PackageManager.MATCH_DISABLED_COMPONENTS)){
 s.append("  "+r.loadLabel(pm)+" "+r.activityInfo.name+" 声明启用="+r.activityInfo.enabled+" 状态码="+pm.getComponentEnabledSetting(new ComponentName(p,r.activityInfo.name))+"\n");}
 }catch(Exception e){s.append(p+" 信息不完整\n");}}
 s.append("\n持有开机权限的已启用包名：\n"+android.text.TextUtils.join("\n",boot)+"\n");
 return s.toString();}
 void notice(String msg){runOnUiThread(()->{if(!isFinishing()&&!isDestroyed())new AlertDialog.Builder(this).setTitle("Jesson桌面").setMessage(msg).setPositiveButton("知道了",null).show();});}
 private boolean diagnosing;
 private void diagnose(String web){
  if(!active||diagnosing)return;
  final String snapshot=ReportParts.section("车辆联测",this::snapshotReport)
    +ReportParts.section("当前播放",()->current==null?"当前没有连接播放器":
     "当前音乐来源="+current.getPackageName()+" 歌词="+SharedLyrics.report(current,current.getMetadata(),current.getPlaybackState()));
  diagnosing=true;
  android.widget.Toast.makeText(this,"正在生成诊断报告",android.widget.Toast.LENGTH_SHORT).show();
  worker.execute(()->{
   final byte[] body;
   try{body=Survey.pack("01-device.txt",ReportParts.section("系统",()->survey.device(this))+"\nROOT "+rootResult+"\n"+ReportParts.section("启动信息",this::collectReport),"02-vehicle-media.txt",snapshot,"06-seat.txt",seat235.report(),"07-seat-interfaces.txt",survey.seatInterfaces(this),"03-events.txt",survey.timeline(),"04-web.txt",web,"05-apps.txt",ReportParts.section("应用",()->survey.apps(this)));}
   catch(Exception failure){runOnUiThread(()->{diagnosing=false;notice("生成失败，请重试");});return;}
   runOnUiThread(()->{
    diagnosing=false;
    if(!active||isFinishing()||isDestroyed())return;
    report=body;
    new AlertDialog.Builder(this).setTitle("保存诊断报告")
      .setMessage("包含开机记录、相关应用、网络与蓝牙操作、音乐状态、车辆读数、空调和按键。仅保存在本地。")
      .setPositiveButton("选择 U 盘",(d,n)->{
       try{startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
          .setType("application/zip").putExtra(Intent.EXTRA_TITLE,"VV5-诊断-"+System.currentTimeMillis()+".zip"),SAVE_REPORT);}
       catch(RuntimeException missing){backupReport(body);}
      }).setNeutralButton("存到车机",(d,n)->backupReport(body)).setNegativeButton("取消",null).show();
   });
  });
 }
 void backupReport(byte[] report){
 if(report==null){notice("请重新检测");return;}
 try{
 java.io.File dir=getExternalFilesDir(null);if(dir==null)throw new java.io.IOException();
 java.io.File file=java.io.File.createTempFile("VV5-诊断-",".zip",dir);
 try(java.io.FileOutputStream stream=new java.io.FileOutputStream(file)){stream.write(report);}
 notice("已保存。用 MT 管理器复制到 U 盘：\n"+file);
 }catch(Exception e){notice("保存失败，请重新检测并拍照记录。");}}

 protected void onActivityResult(int code,int result,Intent data){
 super.onActivityResult(code,result,data);
 if(code==1281){
  if(result==RESULT_OK&&data!=null){
   final android.net.Uri uri=data.getData();
   final int selected=wallProfile;
   worker.execute(()->{
    try{
     String picture=Wallpaper.read(getContentResolver(),uri);
     dispatchLibrary("previewPhoto",new JSONObject().put("profile",selected).put("src",picture).toString());
    }catch(Exception|OutOfMemoryError ex){runOnUiThread(()->{if(!isDestroyed())notice("图片无法读取，请换一张 JPG 或 PNG 图片");});}
   });
  }
  return;
 }
 if(playerWidget!=null&&playerWidget.result(code,result,data))return;
 if(code==SAVE_REPORT){
 if(result!=RESULT_OK||data==null||data.getData()==null){notice("已取消保存");return;}
 if(report==null){notice("请重新检测");return;}
 final byte[] body=report;
 worker.execute(()->{
 try(java.io.OutputStream out=getContentResolver().openOutputStream(data.getData(),"wt")){out.write(body);}
 catch(Exception e){runOnUiThread(()->backupReport(body));return;}
 try(java.io.InputStream in=new java.io.BufferedInputStream(getContentResolver().openInputStream(data.getData()))){
 for(byte x:body)if(in.read()!=(x&255))throw new java.io.IOException();
 if(in.read()!=-1)throw new java.io.IOException();
 }catch(Exception e){runOnUiThread(()->backupReport(body));return;}
 notice("报告已保存并校验");});return;}
 if(code!=77||result!=RESULT_OK||data==null||data.getData()==null)return;
 final String key=songKey;
 worker.execute(()->{
 try(java.io.InputStream in=getContentResolver().openInputStream(data.getData())){
 java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream();byte[] bytes=new byte[4096];int len;
 while((len=in.read(bytes))!=-1){if(out.size()+len>131072)throw new Exception();out.write(bytes,0,len);}
 String js="importLocal21("+JSONObject.quote(key)+","+JSONObject.quote(out.toString("UTF-8"))+")";
 ui.post(()->w.evaluateJavascript(js,null));
 }catch(Exception e){ui.post(()->w.evaluateJavascript("toast('请选用小于 128 KB 的 UTF-8 歌词文件')",null));}
 });}
 volatile String details20="{}"; volatile int weatherId;volatile String weather="设置城市";
 final java.util.concurrent.ExecutorService net=java.util.concurrent.Executors.newSingleThreadExecutor();
 JSONObject fetch(String path)throws Exception{
 javax.net.ssl.HttpsURLConnection h=(javax.net.ssl.HttpsURLConnection)new java.net.URL(path).openConnection();
 h.setInstanceFollowRedirects(false);h.setConnectTimeout(7000);h.setReadTimeout(7000);
 try(java.io.BufferedReader r=new java.io.BufferedReader(new java.io.InputStreamReader(h.getInputStream(),"UTF-8"))){
 StringBuilder b=new StringBuilder();String x;while((x=r.readLine())!=null)b.append(x);return new JSONObject(b.toString());
 }finally{h.disconnect();}}
 volatile long nextWeather;
 void updateWeather(String city){
 if(city.isEmpty())return;
 final int id=++weatherId;nextWeather=System.currentTimeMillis()+1800000;details20="{}";weather="查询中…";
 net.execute(()->{
 try{
 JSONObject loc=city.replace(" ","").matches("(湖南省?)?长沙市?")?new JSONObject().put("name","长沙市").put("latitude",28.2282).put("longitude",112.9388):fetch("https://geocoding-api.open-meteo.com/v1/search?language=zh&count=1&name="+java.net.URLEncoder.encode(city,"UTF-8")).getJSONArray("results").getJSONObject(0);
 JSONObject forecast=fetch("https://api.open-meteo.com/v1/forecast?latitude="+loc.getDouble("latitude")+"&longitude="+loc.getDouble("longitude")+"&timezone=Asia%2FShanghai&forecast_days=5&hourly=temperature_2m,weather_code,precipitation_probability&daily=weather_code,temperature_2m_max,temperature_2m_min&current=temperature_2m,weather_code,relative_humidity_2m,apparent_temperature,wind_speed_10m");
 JSONObject data=forecast.getJSONObject("current"),daily=forecast.getJSONObject("daily");
 JSONArray hours=new JSONArray(),days=new JSONArray();
 try{
  JSONObject h=forecast.getJSONObject("hourly");
  int now=Integer.parseInt(data.getString("time").substring(11,13));
  for(int n=now+1;n<=now+6;n++)hours.put(new JSONArray().put(h.getJSONArray("time").getString(n).substring(11,16)).put(Math.round(h.getJSONArray("temperature_2m").getDouble(n))).put(h.getJSONArray("weather_code").getInt(n)).put(h.getJSONArray("precipitation_probability").optInt(n,-1)));
  for(int n=0;n<5;n++)days.put(new JSONArray().put(daily.getJSONArray("time").getString(n).substring(5)).put(Math.round(daily.getJSONArray("temperature_2m_min").getDouble(n))).put(Math.round(daily.getJSONArray("temperature_2m_max").getDouble(n))).put(daily.getJSONArray("weather_code").getInt(n)));
 }catch(Exception noTrend){}
 String more=new JSONObject().put("town",loc.getString("name")).put("hours",hours).put("days",days).put("at",System.currentTimeMillis()).put("code",data.getInt("weather_code")).put("temp",Math.round(data.getDouble("temperature_2m"))).put("hi",Math.round(daily.getJSONArray("temperature_2m_max").getDouble(0)))
 .put("lo",Math.round(daily.getJSONArray("temperature_2m_min").getDouble(0)))
 .put("feel",Math.round(data.getDouble("apparent_temperature"))).put("humidity",data.getInt("relative_humidity_2m"))
 .put("wind",Math.round(data.getDouble("wind_speed_10m"))).toString();
 int c=data.getInt("weather_code");
 if(weatherId!=id)return;details20=more;weather=loc.getString("name")+"  "+Math.round(data.getDouble("temperature_2m"))+"°  "+(c==0?"晴":c==3?"阴":c<4?"多云":c<=48?"雾":c>=95?"雷雨":c>=71&&c<=77||c>=85?"雪":"雨");
 }catch(Exception e){if(weatherId!=id)return;weather="天气暂不可用";nextWeather=System.currentTimeMillis()+180000;}
 ui.post(()->{if(active&&ready)w.evaluateJavascript("cityCheck16=0;if(!page)paintOutside16();else if(page==='天气')draw()",null);});
 });}
 boolean launchFiles(Intent intent){
 if(intent==null)return false;
 try{startActivity(intent);return true;}catch(RuntimeException ex){return false;}
 }
 private QueueLink link;
 private CloudBrowser cloud;
 private PlayerWidget playerWidget;
 private void dispatchLibrary(String callback,String value){
  runOnUiThread(()->{
   if(active&&ready&&!isDestroyed())
    w.evaluateJavascript(callback+"(JSON.parse("+JSONObject.quote(value)+"))",null);
  });
 }
 private void libraryCommand(Runnable command){
  ui.post(()->{if(acceptCommand(14))command.run();});
 }
 private CarFeed carFeed;
 private Updater updater;
 String airReading(String k){return carFeed.reading(k);}
 void observeAir(String k,String v){airTest.observe(k,v);}
 private final AirTest airTest=new AirTest(this);
 private CabinKeys cabinKeys;
 private CabinPanel cabinPanel;
 private void linkVehicle(){
  if(!ready||!active||isDestroyed())return;
  carFeed.start();
  cabinKeys.command("read",-1);
 }
 @Override public boolean dispatchKeyEvent(KeyEvent e){if(surveying&&e.getAction()==0&&e.getRepeatCount()==0&&e.getUnicodeChar()==0)survey.add("非文字键 "+e.getKeyCode()+" scan="+e.getScanCode());
  if(active&&ready&&hasWindowFocus()&&cabinKeys!=null&&cabinKeys.key(e))return true;
  return super.dispatchKeyEvent(e);
 }
 @Override public boolean dispatchGenericMotionEvent(MotionEvent e){
  if(active&&ready&&hasWindowFocus()&&cabinKeys!=null&&cabinKeys.motion(e))return true;
  return super.dispatchGenericMotionEvent(e);
 }
 int wallProfile;
 String cityName(){return getPreferences(0).getString("city","长沙市");}
 public class Bridge {
 @JavascriptInterface public void wallpaper21(int owner){
  ui.post(()->{
   if(!active||!hasWindowFocus()||owner!=0)return;
   wallProfile=owner;
   for(String action:new String[]{Intent.ACTION_OPEN_DOCUMENT,Intent.ACTION_GET_CONTENT}){
    try{startActivityForResult(new Intent(action).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"),1281);return;}
    catch(RuntimeException ignored){}
   }
   notice("未找到支持选图的文件管理器");
  });
 }
 @JavascriptInterface public void refreshWeather21(){ui.post(()->{if(active){updateWeather(cityName());w.evaluateJavascript("draw()",null);}});}
 @JavascriptInterface public String town21(){return cityName();}
 @JavascriptInterface public void area21(int index){ui.post(()->{
  String town="长沙市";
  getPreferences(0).edit().putString("city",town).apply();updateWeather(town);w.evaluateJavascript("draw()",null);
 });}
 @JavascriptInterface public void bars21(boolean hide){ui.post(()->{
  if(!active)return;
  getPreferences(0).edit().putBoolean("immersive",hide).apply();barMode();
 });}
 @JavascriptInterface public String weatherDetails20(){return details20;}
 @JavascriptInterface public String route20(){
  Listener l=Listener.instance;
  if(l==null||!active)return "";
  try{
   for(android.service.notification.StatusBarNotification n:l.getActiveNotifications()){
    if(!n.isOngoing()||!java.util.Arrays.asList(pkgs[3]).contains(n.getPackageName()))continue;
    Bundle e=n.getNotification().extras;
    String line=(e.getCharSequence(Notification.EXTRA_TITLE,"")+" "+e.getCharSequence(Notification.EXTRA_TEXT,"")).trim();
    if(line.contains("米")||line.contains("转弯")||line.contains("到达时间"))return line.substring(0,Math.min(72,line.length()));
   }
  }catch(RuntimeException ignored){}
  return "";
 }
 @JavascriptInterface public void vehicleRefresh(){ui.post(()->{if(active)carFeed.refresh();});}
 @JavascriptInterface public void learnCabin(String action,int slot){
  ui.post(()->{if(active&&(hasWindowFocus()||"cancel".equals(action)||"read".equals(action)))cabinKeys.command(action,slot);});
 }
 @JavascriptInterface public void adjust19(int zone,int delta,int base){ui.post(()->{if(takeTouch19())airTest.adjust(zone,delta,base);});}
 @JavascriptInterface public void climate21(String changes){ui.post(()->{if(takeTouch19())airTest.apply(changes);});}
 @JavascriptInterface public void air18(int button){ui.post(()->airTest.ask(button));}
 @JavascriptInterface public void seatTest239(String type,int level){ui.post(()->{if(!active||!hasWindowFocus()||level<0||level>3||!(type.equals("driverHeat")||type.equals("driverVent")||type.equals("passengerHeat")))return;String action=type.equals("driverVent")?"action.carocean.tx.can_seat_ventilation_msg":"action.carocean.tx.can_seat_heating_msg";String pos=type.equals("passengerHeat")?"右":"左";android.content.Intent req=new android.content.Intent(action).setPackage("com.carocean.can").putExtra("cmd",6).putExtra("seat_pos",pos).putExtra("seat_area","").putExtra("seat_level",level);try{sendBroadcast(req);survey.add("座椅控制 已发送 "+type+" 档位="+level+"，等待回传核对");}catch(Exception e){survey.add("座椅控制 发送失败 "+e.getClass().getSimpleName());android.widget.Toast.makeText(Main.this,"座椅控制未发出",android.widget.Toast.LENGTH_SHORT).show();}});}
 @JavascriptInterface public void openClimate(){ui.post(()->{if(active&&hasWindowFocus())cabinPanel.open();});}
 @JavascriptInterface public void diagnose20(){ui.post(Main.this::centerSurvey);}

 // Relative coordinates are converted here, independent of WebView density.
 @JavascriptInterface public void widgetRect(int x,int y,int width,int height){
  ui.post(()->{
   if(!active||!ready||isDestroyed())return;
   int ww=w.getWidth(),wh=w.getHeight();
   if(x<3000||y<900||width<900||height<600||width>6400||height>5900||x>10000-width||y>8900-height){
    playerWidget.hide(); return;
   }
   playerWidget.show(Math.round(ww*x/10000f),Math.round(wh*y/10000f),
     Math.round(ww*width/10000f),Math.round(wh*height/10000f));
  });
 }
 @JavascriptInterface public void widgetHide(){ui.post(()->playerWidget.hide());}
 @JavascriptInterface public void widgetBind(){ui.post(()->{if(active&&hasWindowFocus())playerWidget.bind();});}
 @JavascriptInterface public void widgetRemove(){ui.post(()->{if(active&&hasWindowFocus())playerWidget.remove();});}
 @JavascriptInterface public void cloudOpen(String id,int page){
  ui.post(()->{if(active)cloud.open(id,page);});
 }
 @JavascriptInterface public void cloudClose(){cloud.close();}
 @JavascriptInterface public void cloudPlay(String id){libraryCommand(()->cloud.play(id));}
 @JavascriptInterface public void cloudReplay(String key){libraryCommand(()->cloud.replay(key));}
 @JavascriptInterface public void queueRead(String pkg,int request){
  worker.execute(()->dispatchLibrary("queueReceive",link.inspect(pkg,request)));
 }
 @JavascriptInterface public void queuePlay(String pkg,int slot,String title,String subtitle){
  libraryCommand(()->worker.execute(()->dispatchLibrary("musicNotice",JSONObject.quote(link.select(pkg,slot,title,subtitle)))));
 }
 @JavascriptInterface public void cloudQuery(String pkg,String q){
  libraryCommand(()->worker.execute(()->dispatchLibrary("musicNotice",JSONObject.quote(link.requestSearch(pkg,q)))));
 }
 @JavascriptInterface public void playNetEase(){
  ui.post(()->{if(acceptCommand(0))startDefault(playRequest,0,0);});
 }

 @JavascriptInterface public void feiyu(){ui.post(()->{
 if(!launchFiles(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setClassName("com.yu.ota","com.yu.ota.qd")))notice("未能打开飞鱼启动集成版");});}
 @JavascriptInterface public void files(){ui.post(()->{
 android.content.pm.PackageManager pm=getPackageManager();
 String pkg="com.android.documentsui";
 if(launchFiles(pm.getLaunchIntentForPackage(pkg)))return;
 if(launchFiles(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setClassName(pkg,pkg+".files.FilesActivity")))return;
 if(launchFiles(new Intent("android.provider.action.BROWSE").setPackage(pkg).setData(android.net.Uri.parse("content://com.android.externalstorage.documents/root/primary"))))return;
 Intent mt=pm.getLaunchIntentForPackage("bin.mt.plus");
 AlertDialog.Builder dialog=new AlertDialog.Builder(Main.this).setTitle("文件").setMessage("系统文件入口暂时打不开。可用文件管理器选择 U 盘。").setNegativeButton("关闭",null);
 if(mt!=null)dialog.setPositiveButton("打开 MT 管理器",(d,n)->{if(!launchFiles(mt))android.widget.Toast.makeText(Main.this,"无法打开 MT 管理器",android.widget.Toast.LENGTH_SHORT).show();});
 dialog.show();
 });}

 @JavascriptInterface public boolean bootOption(boolean home){
 return home?getSharedPreferences("startup",0).getBoolean("independent",true):getPreferences(0).getBoolean("quiet",false);}
 @JavascriptInterface public void aiSettings(){ui.post(()->{
 try{startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,android.net.Uri.parse("package:com.tencent.wecarflow")));}
 catch(Exception e){notice("车机没有开放这个应用详情页");}});}


 @JavascriptInterface public String startupInfo(){
 SharedPreferences p=getSharedPreferences("startup",0);
 return "独立启动："+bootOption(true)+"　暂停爱趣听："+bootOption(false)+"　音乐记录："+p.getString("audio","暂无")+"　开机通知："+p.getString("boot","暂无")+"　主页入口："+p.getString("home","暂无")+"　普通入口："+p.getString("other","暂无");}
 @JavascriptInterface public void guangling(){ui.post(()->{
 getPreferences(0).edit().putString("city","长沙市").apply();updateWeather("长沙市");w.evaluateJavascript("draw()",null);});}
 @JavascriptInterface public String weatherNow(){if(ready&&System.currentTimeMillis()>nextWeather)updateWeather(cityName());return weather;}
 @JavascriptInterface public void city(){ui.post(()->{
 android.widget.EditText e=new android.widget.EditText(Main.this);e.setHint("例如：长沙市");e.setText(getPreferences(0).getString("city",""));
 new AlertDialog.Builder(Main.this).setTitle("城市天气 · Open-Meteo").setView(e).setPositiveButton("查询",(d,n)->{
 String name=e.getText().toString().trim();if(name.length()<2||name.length()>40)return;
 getPreferences(0).edit().putString("city",name).apply();updateWeather(name);w.evaluateJavascript("draw()",null);
 }).setNegativeButton("取消",null).setNeutralButton("恢复长沙市",(d,n)->{getPreferences(0).edit().remove("city").apply();updateWeather("长沙市");w.evaluateJavascript("draw()",null);}).show();
 });}

 @JavascriptInterface public boolean pickLrc(String key){
 try{songKey=key;startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE),77);return true;}catch(Exception e){return false;}}
 @JavascriptInterface public boolean autoEnabled(){return getPreferences(0).getBoolean("auto",false);}
 @JavascriptInterface public void prefs(boolean auto,int i){if(i==0||i==10)getPreferences(0).edit().putBoolean("auto",auto).putInt("music",i).apply();}
 @JavascriptInterface public void startMusic(){ui.post(()->{
  String custom=customMusicPkg();
  if("__bluetooth__".equals(custom)||getPreferences(0).getInt("music",0)==10){bluetoothMusic();return;}
  if(!custom.isEmpty()){
   if(acceptCommand(0))startDefaultPkg(playRequest,custom,0);
   return;
  }
  if(acceptCommand(0))startDefault(playRequest,0,0);
 });}
 @JavascriptInterface public String musicApp24(){
  try{
   return new JSONObject().put("pkg",customMusicPkg()).put("label",customMusicLabel()).toString();
  }catch(Exception ignored){return "{}";}
 }
 @JavascriptInterface public void setMusicApp24(String pkg,String label){
  final String cleanPkg=pkg==null?"":pkg.trim();
  if(!cleanPkg.isEmpty()&&!"__bluetooth__".equals(cleanPkg)&&!cleanPkg.matches("[a-zA-Z0-9._]{2,120}"))return;
  final String cleanLabel=label==null?"":label.trim().substring(0,Math.min(48,label.trim().length()));
  ui.post(()->{
   SharedPreferences.Editor ed=getPreferences(0).edit();
   ed.putString("musicPkg",cleanPkg).putString("musicLabel",cleanLabel)
     .putInt("music","__bluetooth__".equals(cleanPkg)?10:0).apply();
   refresh();
   if(ready&&active)w.evaluateJavascript("draw()",null);
  });
 }
 @JavascriptInterface public boolean openPkg24(String pkg){
  if(pkg==null||!pkg.matches("[a-zA-Z0-9._]{2,120}"))return false;
  try{
   android.content.pm.PackageManager pm=getPackageManager();
   Intent intent=pm.getLaunchIntentForPackage(pkg);
   if(intent==null)intent=pm.getLeanbackLaunchIntentForPackage(pkg);
   if(intent!=null){startActivity(intent);return true;}
  }catch(Exception ignored){}
  return false;
 }
 @JavascriptInterface public String listMusicApps24(){
  try{
   android.content.pm.PackageManager pm=getPackageManager();
   java.util.Set<String> seen=new java.util.HashSet<>();
   java.util.List<JSONObject> mediaList=new java.util.ArrayList<>();
   java.util.List<JSONObject> otherList=new java.util.ArrayList<>();
   for(String cat:new String[]{Intent.CATEGORY_LAUNCHER,Intent.CATEGORY_LEANBACK_LAUNCHER}){
    Intent q=new Intent(Intent.ACTION_MAIN).addCategory(cat);
    for(android.content.pm.ResolveInfo r:pm.queryIntentActivities(q,0)){
     android.content.pm.ActivityInfo a=r.activityInfo;
     if(a==null||!a.enabled||!a.exported||!a.applicationInfo.enabled)continue;
     String p=a.packageName;
     if(p.equals(getPackageName())||!seen.add(p))continue;
     String label=String.valueOf(r.loadLabel(pm)).trim().replace('\n',' ').replace('\r',' ');
     if(label.isEmpty())label=p;
     boolean media=isAudioApp(p);
     JSONObject row=new JSONObject().put("pkg",p).put("label",label).put("media",media);
     if(media)mediaList.add(row);else otherList.add(row);
    }
   }
   java.text.Collator col=java.text.Collator.getInstance(java.util.Locale.CHINA);
   java.util.Comparator<JSONObject> cmp=(x,y)->col.compare(x.optString("label"),y.optString("label"));
   java.util.Collections.sort(mediaList,cmp);
   java.util.Collections.sort(otherList,cmp);
   JSONArray out=new JSONArray();
   for(JSONObject o:mediaList)out.put(o);
   for(JSONObject o:otherList)out.put(o);
   return out.toString();
  }catch(Exception e){return "[]";}
 }
 @JavascriptInterface public String vehicleSnapshot24(){
  return VehicleDataStore.allEntriesJson(Main.this);
 }
 @JavascriptInterface public String appVersion24(){
  return updater==null?"{}":updater.versionInfoJson();
 }
 @JavascriptInterface public void checkUpdate24(boolean manual){
  ui.post(()->{if(updater!=null)updater.check(manual);});
 }
 @JavascriptInterface public void downloadUpdate24(){
  ui.post(()->{if(updater!=null)updater.download();});
 }
 @JavascriptInterface public void installUpdate24(){
  ui.post(()->{if(updater!=null)updater.install();});
 }
 @JavascriptInterface public boolean hasCarGo24(){
  try{return getPackageManager().getApplicationInfo("com.cargo.app",0).enabled;}
  catch(Exception ignored){return false;}
 }
 @JavascriptInterface public boolean openCarGo24(){
  try{
   android.content.pm.PackageManager pm=getPackageManager();
   Intent intent=pm.getLaunchIntentForPackage("com.cargo.app");
   if(intent==null)intent=pm.getLeanbackLaunchIntentForPackage("com.cargo.app");
   if(intent==null)intent=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setClassName("com.cargo.app","com.baidu.carlifevehicle.CarlifeActivity");
   startActivity(intent);
   return true;
  }catch(Exception ignored){return false;}
 }
 @JavascriptInterface public void syncCarGoTheme24(boolean night){
  try{
   String act=night?"com.baidu.carlifevehicle.broadcast.THEME_NIGHT":"com.baidu.carlifevehicle.broadcast.THEME_DAY";
   sendBroadcast(new Intent(act).setPackage("com.cargo.app"));
  }catch(RuntimeException ignored){}
 }
 @JavascriptInterface public void play(int n){ui.post(()->control(n));}
 @JavascriptInterface public void seek(long pos){ui.post(()->{
  if(!active||current==null||pos<0||latestDuration<=0||!metaReady)return;
  try{
   PlaybackState state=current.getPlaybackState();
   if(state==null||(state.getActions()&PlaybackState.ACTION_SEEK_TO)==0)return;
   playRequest++;startupPending=false;
   current.getTransportControls().seekTo(Math.min(latestDuration,pos));
   ui.postDelayed(()->queueRefresh(false),350);
  }catch(RuntimeException stale){queueRefresh(true);}
 });}
 @JavascriptInterface public void windowBrightness20(int value){
  ui.post(()->{
   if(!active||isFinishing())return;
   WindowManager.LayoutParams lp=getWindow().getAttributes();
   float brightness=value==-1?WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE:Math.max(15,Math.min(100,value))/100f;
   if(lp.screenBrightness!=brightness){lp.screenBrightness=brightness;getWindow().setAttributes(lp);}
  });
 }
 @JavascriptInterface public void cleanIdle20(){
  ui.post(()->{
   if(!takeTouch19()){dispatchLibrary("cleanResult20",JSONObject.quote("请直接点击清理后台"));return;}
   String message;
   try{
    java.util.Set<String> keep=new java.util.HashSet<>();
    for(MediaController c:getSystemService(MediaSessionManager.class).getActiveSessions(new ComponentName(Main.this,Listener.class)))
     keep.add(c.getPackageName());
    ActivityManager am=getSystemService(ActivityManager.class);
    int count=0;
    // Only optional third-party entertainment apps. Never include system services, navigation or file transfers.
    for(int i:new int[]{1,2,5,6})for(String pkg:pkgs[i]){
     if(keep.contains(pkg))continue;
     try{
      android.content.pm.ApplicationInfo info=getPackageManager().getApplicationInfo(pkg,0);
      if((info.flags&(android.content.pm.ApplicationInfo.FLAG_SYSTEM|android.content.pm.ApplicationInfo.FLAG_UPDATED_SYSTEM_APP))!=0)continue;
      am.killBackgroundProcesses(pkg);count++;
     }catch(android.content.pm.PackageManager.NameNotFoundException ignored){}
    }
    message=count==0?"没有符合条件的应用":"已向系统请求清理 "+count+" 个应用，未统计释放量";
   }catch(SecurityException denied){message="权限不足，无法核对播放器或清理后台";}
   catch(RuntimeException unavailable){message="系统暂时无法清理后台";}
   dispatchLibrary("cleanResult20",JSONObject.quote(message));
  });
 }
 @JavascriptInterface public void connectionSettings(int n){
  ui.post(()->{
   if(!active||!hasWindowFocus()||n<0||n>3)return;
   String[] pages={android.provider.Settings.ACTION_WIFI_SETTINGS,
    android.provider.Settings.ACTION_BLUETOOTH_SETTINGS,android.provider.Settings.ACTION_WIRELESS_SETTINGS,
    android.provider.Settings.ACTION_SETTINGS};
   try{startActivity(new Intent(pages[n]));linkResults.set(n,"已发起");}
   catch(RuntimeException missing){
    if(n==0){
     for(int fallback:new int[]{2,3})try{
      startActivity(new Intent(pages[fallback]));
      linkResults.set(0,"无独立入口，已转到"+(fallback==2?"无线设置":"系统设置"));
      return;
     }catch(RuntimeException ignored){}
    }
    linkResults.set(n,missing.getClass().getSimpleName());
    if(n==3)android.widget.Toast.makeText(Main.this,"请尝试原车设置",android.widget.Toast.LENGTH_SHORT).show();
    else dispatchLibrary("unavailable20",Integer.toString(n));
   }
  });
 }
 @JavascriptInterface public void bluetoothMusic(){
  ui.post(()->{
   if(!acceptCommand(20))return;
   String result="manual";
   try{
    MediaController candidate=null;
    for(MediaController c:getSystemService(MediaSessionManager.class).getActiveSessions(new ComponentName(Main.this,Listener.class))){
     String pkg=c.getPackageName();
     if(!"com.android.bluetooth".equals(pkg)&&!"com.carocean.bluetooth".equals(pkg))continue;
     PlaybackState state=c.getPlaybackState();
     if(state==null)continue;
     if(state.getState()==PlaybackState.STATE_PLAYING){result="playing";candidate=null;break;}
     if((state.getState()==PlaybackState.STATE_PAUSED||state.getState()==PlaybackState.STATE_STOPPED)
        &&(state.getActions()&PlaybackState.ACTION_PLAY)!=0)candidate=c;
    }
    if(candidate!=null){candidate.getTransportControls().play();result="sent";}
   }catch(RuntimeException unavailable){result="manual";}
   linkResults.set(4,result);
   dispatchLibrary("result20",JSONObject.quote(result));
  });
 }
 @JavascriptInterface public boolean systemPage(int n){
 try{startActivity(new Intent(n==0?"android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS":android.provider.Settings.ACTION_MANAGE_APPLICATIONS_SETTINGS));return true;}catch(Exception e){return false;}}
 @JavascriptInterface public String memory(){
 ActivityManager.MemoryInfo m=new ActivityManager.MemoryInfo();getSystemService(ActivityManager.class).getMemoryInfo(m);
 return m.lowMemory?"内存紧张":"运行正常";}
 @JavascriptInterface public void trim(){ui.post(()->{w.clearCache(false);w.evaluateJavascript("toast('已清理桌面缓存')",null);});}

 @JavascriptInterface public int status(){
 int flags=0;
 try{if(android.bluetooth.BluetoothAdapter.getDefaultAdapter().isEnabled())flags|=1;}catch(Exception ignored){}
 try{android.net.NetworkInfo n=((android.net.ConnectivityManager)getSystemService(CONNECTIVITY_SERVICE)).getActiveNetworkInfo();
 if(n!=null&&n.isConnected()) flags|=n.getType()==1?2:4;}catch(Exception ignored){}
 if(((AudioManager)getSystemService(AUDIO_SERVICE)).getStreamVolume(3)>0)flags|=8;
 return flags;}
 @JavascriptInterface public boolean original(int i){
 String[] labels={"车辆设置","系统设置","消息中心","个人中心","腾讯王卡","天气"};
 if(i<0||i>=labels.length)return false;
 String[] known={"com.carocean.can","com.ckx.system.settings","com.beantechs.operatorcenter","com.beantechs.personalcenter","com.szunicom.tencentcarkcard"};
 String saved=getPreferences(0).getString("entry"+i,null);
 if(saved!=null)try{startActivity(Intent.parseUri(saved,0));return true;}catch(Exception ignored){}
 try{
 Intent query=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
 for(android.content.pm.ResolveInfo info:getPackageManager().queryIntentActivities(query,0)){
 if(i<known.length && known[i].equals(info.activityInfo.packageName) && info.activityInfo.exported &&
 (info.activityInfo.applicationInfo.flags&android.content.pm.ApplicationInfo.FLAG_SYSTEM)!=0){
 startActivity(new Intent(query).setClassName(info.activityInfo.packageName,info.activityInfo.name));return true;}
 }
 for(android.content.pm.ResolveInfo info:getPackageManager().queryIntentActivities(query,0)){
 if(!labels[i].equals(info.loadLabel(getPackageManager()).toString()))continue;
 if(i!=5&&(info.activityInfo.applicationInfo.flags&android.content.pm.ApplicationInfo.FLAG_SYSTEM)==0)continue;
 startActivity(new Intent(query).setClassName(info.activityInfo.packageName,info.activityInfo.name));return true;}
 
 }catch(Exception ignored){}
 return false;}
 private Intent target(int i){
  if(i<0||i>=pkgs.length)return null;
  android.content.pm.PackageManager pm=getPackageManager();
  for(String p:pkgs[i]){
   Intent intent=pm.getLaunchIntentForPackage(p);
   if(intent==null)intent=pm.getLeanbackLaunchIntentForPackage(p);
   if(intent!=null)return intent;
  }
  if(i==4||i==6){
   for(String category:new String[]{Intent.CATEGORY_LAUNCHER,Intent.CATEGORY_LEANBACK_LAUNCHER}){
    Intent q=new Intent(Intent.ACTION_MAIN).addCategory(category);
    for(android.content.pm.ResolveInfo info:pm.queryIntentActivities(q,0)){
     if(info.loadLabel(pm).toString().contains(i==6?"红果短剧":"夸克网盘"))
      return new Intent(q).setClassName(info.activityInfo.packageName,info.activityInfo.name);
    }
   }
  }
  return null;
 }
 @JavascriptInterface public boolean route21(boolean home,String dest){
   if(dest==null||dest.length()==0||dest.length()>60)return false;
  android.net.Uri.Builder uri=new android.net.Uri.Builder().scheme("androidauto").authority(home?"navi2SpecialDest":"keywordNavi")
   .appendQueryParameter("sourceApplication","Shanlan").appendQueryParameter(home?"dest":"keywords",home?"home":dest);
  try{startActivity(new Intent(Intent.ACTION_VIEW,uri.build()).setPackage("com.autonavi.amapauto"));return true;}
  catch(RuntimeException missing){return false;}
 }
 @JavascriptInterface public boolean open(int i){
  try{Intent intent=target(i);if(intent!=null){startActivity(intent);return true;}}catch(Exception ignored){}
  return false;
 }
 @JavascriptInterface public void chooseEntry(int i){
 if(i<0||i>1)return;
 runOnUiThread(()->{
 if(!active)return;
 java.util.TreeMap<String,Intent> list=new java.util.TreeMap<>();
 for(String cat:new String[]{Intent.CATEGORY_LAUNCHER,Intent.CATEGORY_LEANBACK_LAUNCHER}){
 Intent q=new Intent(Intent.ACTION_MAIN).addCategory(cat);
 for(android.content.pm.ResolveInfo r:getPackageManager().queryIntentActivities(q,0)){
 android.content.pm.ActivityInfo a=r.activityInfo;
 if(!a.exported||(a.applicationInfo.flags&android.content.pm.ApplicationInfo.FLAG_SYSTEM)==0)continue;
 list.put(r.loadLabel(getPackageManager())+"  ·  "+a.name,new Intent(q).setClassName(a.packageName,a.name));
 }}
 String[] names=list.keySet().toArray(new String[0]);
 new AlertDialog.Builder(Main.this).setTitle(i==0?"选择车辆设置入口":"选择系统设置入口")
 .setItems(names,(d,n)->{
 Intent t=list.get(names[n]);
 try{startActivity(t);getPreferences(0).edit().putString("entry"+i,t.toUri(0)).apply();}
 catch(Exception e){android.widget.Toast.makeText(Main.this,"入口不可用",0).show();}
 }).setNeutralButton("恢复自动识别",(d,n)->getPreferences(0).edit().remove("entry"+i).apply()).setNegativeButton("取消",null).show();
 });}
 @JavascriptInterface public boolean homeSettings(){
 try{startActivity(new Intent(android.provider.Settings.ACTION_HOME_SETTINGS));return true;}catch(Exception e){return false;}
 }
 @JavascriptInterface public void scanApps(){
  new Thread(()->{
   JSONArray results=new JSONArray();
   for(int i=0;i<pkgs.length;i++){
    String label="";
    try{Intent t=target(i);if(t!=null&&t.getComponent()!=null){
     String p=t.getComponent().getPackageName();
     label=p+" · "+getPackageManager().getPackageInfo(p,0).versionName;
    }}catch(Exception ignored){}
    results.put(label);
   }
   String script="showScan(JSON.parse("+JSONObject.quote(results.toString())+"))";
   runOnUiThread(()->{if(active&&ready)w.evaluateJavascript(script,null);});
  },"VV5-AppCheck").start();
 }

 @JavascriptInterface public void media(int n){AudioManager m=(AudioManager)getSystemService(AUDIO_SERVICE);int key=n==0?85:n<0?88:87;for(int a=0;a<=1;a++)m.dispatchMediaKeyEvent(new KeyEvent(a,key));}
 }
 final android.util.SparseBooleanArray handledKeys=new android.util.SparseBooleanArray();
 public boolean onKeyDown(int code,KeyEvent e){
  if(e.getRepeatCount()!=0&&handledKeys.get(code))return true;
  if(active&&hasWindowFocus()&&current!=null&&e.getRepeatCount()==0&&
     (code==KeyEvent.KEYCODE_MEDIA_NEXT||code==KeyEvent.KEYCODE_MEDIA_PREVIOUS)){
   boolean next=code==KeyEvent.KEYCODE_MEDIA_NEXT;
   if(latestState!=null&&(latestState.getActions()&
     (next?PlaybackState.ACTION_SKIP_TO_NEXT:PlaybackState.ACTION_SKIP_TO_PREVIOUS))!=0){
    handledKeys.put(code,true);control(next?1:-1);return true;
   }
  }
  return super.onKeyDown(code,e);
 }
 public boolean onKeyUp(int code,KeyEvent e){
  if(handledKeys.get(code)){handledKeys.delete(code);return true;}
  return super.onKeyUp(code,e);
 }
 protected void onNewIntent(Intent intent){
 super.onNewIntent(intent);markEntry(intent);setIntent(intent);ui.post(this::autoMusic);
 if(ready&&intent.hasCategory(Intent.CATEGORY_HOME))w.evaluateJavascript("go('')",null);
 }
 public void onCreate(Bundle b){super.onCreate(b);
 Listener.host=new java.lang.ref.WeakReference<>(this);
 // 1.0 retires the optional early-launch switch, including saved RC19 values.
 SharedPreferences startup20=getSharedPreferences("startup",0);
 if(startup20.contains("independent"))startup20.edit().remove("independent").apply();
 carFeed=new CarFeed(this,json->dispatchLibrary("receiveCar16",json));updater=new Updater(this,json->dispatchLibrary("updateState24",json));cabinKeys=new CabinKeys(this,json->dispatchLibrary("receiveKeys16",json));cabinPanel=new CabinPanel(this);link=new QueueLink(this);cloud=new CloudBrowser(this,json->dispatchLibrary("cloudReceive",json));markEntry(getIntent());w=new WebView(this);w.setBackgroundColor(0xff142237);setContentView(w);playerWidget=new PlayerWidget(this,w,json->dispatchLibrary("widgetReceive",json));event(this,"网页容器已创建");
 WebSettings s=w.getSettings();s.setDomStorageEnabled(true);s.setJavaScriptEnabled(true);s.setAllowContentAccess(false);s.setBlockNetworkLoads(true);
 w.addJavascriptInterface(new Bridge(),"VV");w.addJavascriptInterface(new AppShelf(this),"Shelf");w.setWebViewClient(new WebViewClient(){
 public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r){return true;}
 public void onPageFinished(WebView v,String url){ready=true;firstDraw=SystemClock.elapsedRealtime()-started;event(Main.this,"页面加载完成");
 v.postVisualStateCallback(1,new WebView.VisualStateCallback(){public void onComplete(long id){event(Main.this,"首屏可绘制");}});
 connectLater();}});
 w.addOnLayoutChangeListener((v,a1,b1,c1,d1,e1,f1,g1,h1)->survey.screen(this,w,"布局"));w.loadUrl("file:///android_asset/index.html");}
 void connectLater(){if(!active)return;ui.postDelayed(this::linkVehicle,1050);ui.postDelayed(()->{if(!active)return;connect();event(this,"媒体初始化");
 if(System.currentTimeMillis()>nextWeather)updateWeather(cityName());},250);ui.postDelayed(()->{if(active&&ready&&updater!=null)updater.check(false);},5000);}
 protected void onStart(){super.onStart();seat235.background(false);active=true;if(ready)connectLater();if(ready)w.evaluateJavascript("resumeCenter();cabinAfter16();if(page==='实车自检'&&diagTab===5)scan()",null);}
 protected void onStop(){seat235.background(true);active=false;airTest.close();carFeed.stop();cabinKeys.stop();playerWidget.stop();cloud.close();startupPending=false;serial++;ui.removeCallbacksAndMessages(null);unwatch();current=null;attempts=0;available=false;listening=false;
  needMetadata=true;metaReady=false;latestState=null;refreshQueued=false;handledKeys.clear();playRequest++;
  try{mgr.removeOnActiveSessionsChangedListener(sessions);}catch(Exception ignored){}
  w.evaluateJavascript("window.__slMeta={};stopCenter();stopCar16();clearSession();syncMusic({})",null);super.onStop();}
 void barMode(){
  int mode=View.SYSTEM_UI_FLAG_FULLSCREEN;
  if(getPreferences(0).getBoolean("immersive",false))mode|=View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY|View.SYSTEM_UI_FLAG_HIDE_NAVIGATION;
  getWindow().getDecorView().setSystemUiVisibility(mode);
 }
 public void onWindowFocusChanged(boolean focus){super.onWindowFocusChanged(focus);survey.screen(this,w,"焦点="+focus);event(this,focus?"窗口获得焦点":"窗口失去焦点");if(focus){
  barMode();autoMusic();
  if(ready&&active)w.evaluateJavascript("statusUpdate();if(showWidgetTab()&&!mc.stopped){widget14.rect='';requestAnimationFrame(placeWidget)}",null);
 }}
 protected void onDestroy(){seat235.stop("结束");if(updater!=null)updater.shutdown();playerWidget.destroy();cloud.close();worker.shutdownNow();net.shutdownNow();super.onDestroy();}
 public void onBackPressed(){w.evaluateJavascript("(!shade20.hidden||page.length>0)",v->{if("true".equals(v))w.evaluateJavascript("back()",null);else if(!getIntent().hasCategory(Intent.CATEGORY_HOME))finish();});}
}


