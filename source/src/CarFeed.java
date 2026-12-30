package cn.vv5.shanlan;

import android.app.Activity;
import android.content.*;
import android.content.pm.PackageManager;
import android.os.*;
import org.json.JSONObject;
import java.util.*;
import java.util.function.Consumer;

/** Foreground, advisory data. The upstream feed is not authenticated.
 *  Never use it to actuate equipment or make safety decisions.
 */
final class CarFeed {
    private static final String PLUGIN="com.minilauncher", ADAPTER="com.beantechs.adapterservice";
    private static final String REQUEST="com.minilauncher.ACTION_REQUEST_VEHICLE_DATA";
    private static final Set<String> FIELDS=new HashSet<>(Arrays.asList(
        "car.basic.vehicle_speed",
        "car.basic.engine_speed",
        "car.basic.engine_state",
        "car.basic.gear_status",
        "car.basic.door_status",
        "car.basic.battery_voltage",
        "car.basic.coolant_temp",
        "car.basic.transmission_oil_temp",
        "car.basic.power_mode",
        "car.basic.total_odometer",
        "car.basic.remain_odometer",
        "car.basic.avg_fuel_consumption",
        "car.basic.remain_fuel",
        "car.basic.steering_wheel_angle",
        "car.basic.head_light_status",
        "car.basic.low_light_status",
        "car.basic.left_turn_light_status",
        "car.basic.right_turn_light_status",
        "car.comfort_setting.driver_seat_heating_level",
        "car.comfort_setting.driver_seat_ventilation_level",
        "car.comfort_setting.passenger_seat_heating_level",
        "car.hvac.left_temperature",
        "car.hvac.right_temperature",
        "car.hvac.fan_speed",
        "car.hvac.blower_mode",
        "car.hvac.ac_enable",
        "car.hvac.cycle_mode",
        "car.hvac.auto_enable",
        "car.hvac.front_defrost_enable",
        "car.configure.outside_temp",
        "sys.settings.audio.media_volume",
        "sys.settings.audio.phone_volume",
        "sys.settings.audio.voice_volume",
        "sys.settings.display.brightness_level"
    ));
    private final Main main;
    private final Map<String,Long> times=new HashMap<>();
    String reading(String key){return SystemClock.elapsedRealtime()-times.getOrDefault(key,-50000L)<45000?latest.get(key):null;}
    private final Handler ui=new Handler(Looper.getMainLooper());
    private final Consumer<String> sink;
    private final Map<String,String> pending=new TreeMap<>(),latest=new TreeMap<>();
    private final Map<String,Integer> changes=new TreeMap<>();
    private boolean alive,registered,waiting,adapter,connected;
    private int requests,packets,invalid,raw,sessionRaw,sessionValid,directRaw,compatRaw;
    private String link="等待车辆数据",installed="内置直连";
    private boolean bridge;
    private long forwarded;
    private long lastAsk=-5000;
    private final Runnable flush=this::flushNow;
    private final VehicleDataStore.Listener storeListener=json->ui.post(()->{
        if(!alive)return;
        raw++;directRaw++;sessionRaw++;
        forwarded=System.currentTimeMillis();
        receive(json);
        link=connected?"已收到车辆数据（内置直连）":"收到消息，暂无有效数据";
        schedule();
    });
    CarFeed(Main activity,Consumer<String> callback){main=activity;sink=callback;}
    private final BroadcastReceiver rx=new BroadcastReceiver(){
        @Override public void onReceive(Context context,Intent i){
            if(!alive||i==null)return;
            String act=i.getAction();
            boolean isDirect=VehicleDataStore.ACTION_UPDATE.equals(act);
            boolean isCompat="com.minilauncher.ACTION_VEHICLE_DATA".equals(act);
            if(!isDirect&&!isCompat)return;
            String payload=i.getStringExtra("vehicle_data_json");
            if(isDirect){
                // 写入内置持久化缓存（不重复触发 storeListener 计数）
                VehicleDataStore.removeListener(storeListener);
                try{VehicleDataStore.handleJson(context,payload);}finally{VehicleDataStore.addListener(storeListener);}
                directRaw++;
                forwarded=System.currentTimeMillis();
            }else{
                compatRaw++;
                try{forwarded=i.getLongExtra("forward_at",0);}catch(RuntimeException ignored){forwarded=0;}
            }
            raw++;sessionRaw++;
            try{receive(payload);}
            catch(RuntimeException ignored){invalid++;}
            link=connected?(isDirect?"已收到车辆数据（内置直连）":"已收到车辆数据"):"收到消息，暂无有效数据";
            schedule();
        }
    };
    void start(){
        if(alive)return;
        alive=true;sessionRaw=sessionValid=0;connected=false;
        VehicleDataStore.init(main);
        PackageManager pm=main.getPackageManager();
        try{adapter=pm.getApplicationInfo(ADAPTER,0).enabled;}catch(Exception ignored){adapter=false;}
        try{android.content.pm.PackageInfo p=pm.getPackageInfo(PLUGIN,0);
            installed="内置直连 + 外部 "+p.versionName+" ("+p.versionCode+")";
        }catch(Exception missing){installed="内置直连（无需外部 APK）";}
        bridge=false;
        try{bridge=pm.getServiceInfo(new ComponentName(PLUGIN,PLUGIN+".VehicleBridgeService"),0).enabled;}catch(Exception ignored){}
        link="内置车辆服务已就绪 · 等待车机回传";
        try{
            IntentFilter filter=new IntentFilter();
            filter.addAction(VehicleDataStore.ACTION_UPDATE);
            filter.addAction("com.minilauncher.ACTION_VEHICLE_DATA");
            main.registerReceiver(rx,filter);
            VehicleDataStore.addListener(storeListener);
            registered=true;
        }catch(RuntimeException e){registered=false;link="系统未允许接收数据";}
        // 启动时先回放内置持久化缓存，再向车机请求最新全量数据
        String cached=VehicleDataStore.snapshotJson(main);
        if(!cached.isEmpty())receive(cached);
        ask();flushNow();
    }
    void stop(){
        alive=false;connected=false;
        ui.removeCallbacksAndMessages(null);
        VehicleDataStore.removeListener(storeListener);
        if(registered)try{main.unregisterReceiver(rx);}catch(RuntimeException ignored){}
        registered=false;waiting=false;pending.clear();times.clear();lastAsk=-5000;
    }
    void refresh(){
        if(!alive||!registered){stop();start();}else ask();
    }
    private void ask(){ask(false);}
    private void ask(boolean retried){
        if(!alive||!registered||SystemClock.elapsedRealtime()-lastAsk<1000)return;
        lastAsk=SystemClock.elapsedRealtime();
        try{
            VehicleDataStore.requestFull(main);
            if(bridge)main.sendBroadcast(new Intent(REQUEST).addFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES));
            requests++;
            if(!connected)link="内置车辆服务已就绪 · 等待车机回传";
            final int turn=requests, before=raw;
            ui.postDelayed(()->{
                if(!alive||turn!=requests||raw!=before)return;
                if(!retried){ask(true);return;}
                connected=false;
                link="内置车辆服务已就绪 · 暂未收到车机回传";
                schedule();
            },3000);
        }catch(RuntimeException e){link="系统未允许请求数据";}
        schedule();
    }
    private void schedule(){if(!waiting){waiting=true;ui.postDelayed(flush,180);}}
    private void flushNow(){
        ui.removeCallbacks(flush);waiting=false;
        if(!alive)return;
        try{
            JSONObject result=new JSONObject().put("link",link).put("adapter",adapter)
                .put("connected",connected).put("requests",requests).put("bad",invalid)
                .put("data",new JSONObject(pending));
            pending.clear();
            sink.accept(result.toString());
        }catch(Exception ignored){}
    }
    static boolean known235(String key){return FIELDS.contains(key);}
    private boolean hasValue;
    private boolean add(String id,Object obj){
        if(!FIELDS.contains(id))return false;
        if(obj!=JSONObject.NULL&&!(obj instanceof Number||obj instanceof Boolean||obj instanceof String))return false;
        String value=obj==JSONObject.NULL?"":obj.toString().trim();
        if(value.length()>48||value.matches("(?s).*[\\p{Cntrl}\\u2028\\u2029\\u202a-\\u202e\\u2066-\\u2069].*"))return false;
        if(!value.isEmpty())hasValue=true;
        times.put(id,SystemClock.elapsedRealtime());
        if(id.startsWith("car.hvac."))main.observeAir(id,value);
        String last=latest.put(id,value);
        if(main.surveying&&!value.equals(last)&&id.matches("car[.](hvac|comfort_setting|seat|light|basic|drive|configure)[.][a-zA-Z0-9_.]+")&&value.matches("[-+.0-9]{1,12}|true|false|on|off"))
            main.survey.add(id+"="+value);
        if(last!=null&&!last.equals(value))changes.put(id,changes.getOrDefault(id,0)+1);
        pending.put(id,value);
        return true;
    }
    private void receive(String raw){
        if(!alive)return;
        try{
            if(raw==null||raw.length()>65536)throw new IllegalArgumentException();
            JSONObject j=new JSONObject(raw);
            boolean ok=false;hasValue=false;
            if(j.has("dataId")||j.has("dataValue")){
                if(j.has("dataValue"))ok=add(j.getString("dataId"),j.get("dataValue"));
            }else for(String field:FIELDS)if(j.has(field))ok|=add(field,j.get(field));
            if(ok){packets++;if(hasValue){connected=true;sessionValid++;}}else invalid++;
        }catch(Exception malformed){invalid++;}
        schedule();
    }
    String report(){
        StringBuilder b=new StringBuilder("车辆数据  ").append(link).append("\n车辆服务=").append(installed).append(" 直连广播=").append(directRaw).append(" 兼容转发=").append(compatRaw).append(" 最近时间戳=").append(forwarded).append(" 注册=").append(registered).append(" 本轮广播=").append(sessionRaw).append(" 有值包=").append(sessionValid)
            .append("\n适配服务可见=").append(adapter).append(" 只读请求=").append(requests)
            .append(" 数据包=").append(packets).append(" 原始广播=").append(raw)
            .append(" 未识别=").append(invalid).append("\n本次桌面进程收到的字段与变化次数（非实时仪表）\n");
        for(Map.Entry<String,String> e:latest.entrySet()){
            String id=e.getKey();
            b.append(id).append(" 变化=").append(changes.getOrDefault(id,0));
            if(id.startsWith("car.hvac.")||id.equals("car.configure.outside_temp")){
                String v=e.getValue();
                b.append(" 最近值=").append(ReportParts.display(v));
            }
            b.append('\n');
        }
        return b.toString();
    }
}

