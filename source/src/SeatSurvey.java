package cn.vv5.shanlan;
import android.content.*;
import android.os.*;
import java.util.*;
import org.json.JSONObject;

final class SeatSurvey {
 private final Handler timer=new Handler(Looper.getMainLooper());
 private final Map<String,String> last=new LinkedHashMap<>();
 private final StringBuilder rows=new StringBuilder();
 private Context ctx;
 private int packets,bad,unknown,other,background,omitted;
 private boolean away;
 private final Runnable timeout=()->stop("已满 5 分钟");
 private void log(String s){
  if(rows.length()<58000)rows.append(SystemClock.elapsedRealtime()).append(" ").append(s).append("\n");
  else omitted++;
 }
 void background(boolean b){away=b;if(ctx!=null)log(b?"Jesson 后台":"Jesson 前台");}
 void start(Context c){
  stop("重新开始");rows.setLength(0);last.clear();away=false;
  packets=bad=unknown=other=background=omitted=0;
  try{
   IntentFilter filter=new IntentFilter();
   filter.addAction(VehicleDataStore.ACTION_UPDATE);
   filter.addAction("com.minilauncher.ACTION_VEHICLE_DATA");
   c.registerReceiver(rx,filter);
   ctx=c;log("监听开始");timer.postDelayed(timeout,300000);
  }catch(RuntimeException e){log("注册失败");}
 }
 void stop(String why){
  if(ctx==null)return;
  timer.removeCallbacks(timeout);
  try{ctx.unregisterReceiver(rx);}catch(RuntimeException ignored){}
  ctx=null;log(why);
 }
 private boolean field(String k,Object v){
  boolean extra=!CarFeed.known235(k);
  if(!extra&&!k.startsWith("car.hvac.")&&!k.startsWith("car.seat."))return false;
  if(!k.matches("[a-zA-Z0-9_.-]{1,90}")||k.toLowerCase(Locale.ROOT).matches(".*(vin|imei|phone|location|latitude|longitude|password|token|account|serial|macaddr|deviceid|gps).*")){other++;return extra;}
  String s=v==JSONObject.NULL?"null":v instanceof JSONObject?"[对象]":String.valueOf(v);
  if(!s.matches("(?i)[+-]?[0-9]{1,5}([.][0-9]{1,4})?|true|false|on|off|null|low|high|mid|heat|cool|加热|通风|关闭"))s="[非档位值已省略]";
  if(!last.containsKey(k)&&last.size()>=200){omitted++;return extra;}
  String old=last.put(k,s);
  if(!s.equals(old))log((extra?"新增字段 ":"")+k+" "+(old==null?"初值":old+" → ")+s);
  return extra;
 }
 private final BroadcastReceiver rx=new BroadcastReceiver(){
  public void onReceive(Context c,Intent i){
   if(ctx==null)return;
   packets++;if(away)background++;
   try{
    String s=i.getStringExtra("vehicle_data_json");
    if(s==null||s.length()>65536)throw new IllegalArgumentException();
    JSONObject j=new JSONObject(s);boolean extra=false;
    if(j.has("dataId")||j.has("dataValue")){
     if(!(j.get("dataId") instanceof String))throw new IllegalArgumentException();
     extra=field(j.getString("dataId"),j.get("dataValue"));
    }else{
     if(j.length()==0||j.length()>512)throw new IllegalArgumentException();
     Iterator<String> it=j.keys();while(it.hasNext()){String k=it.next();extra|=field(k,j.get(k));}
    }
    if(extra)unknown++;
   }catch(Exception e){bad++;if(bad<=5)log("格式异常 "+e.getClass().getSimpleName());}
  }
 };
 String report(){return "座椅专项 · 开机毫秒 · 只读飞鱼转发，未验证执行结果\n广播="+packets+" 后台广播="+background+" 含未知字段包="+unknown+" 格式异常="+bad+" 过滤="+other+" 超限省略="+omitted+"\n"+rows;}
}
