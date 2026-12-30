package cn.vv5.shanlan;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import org.json.*;

/** 内置车辆信息存储与协议解析（融合原 com.minilauncher.VehicleDataStore 核心能力） */
final class VehicleDataStore {
    static final String ACTION_UPDATE = "com.yu.vv.ACTION_VEHICLE_DATA_UPDATE";
    static final String ACTION_REQUEST = "com.yu.vv.ACTION_REQUEST_VEHICLE_DATA";
    static final String EXTRA_JSON = "vehicle_data_json";
    private static final String PREFS = "vehicle_data_cache";
    private static final String KEY_PREFIX = "v_";
    private static final String KEY_UPDATE_AT = "update_at";

    static final class Field {
        final String key, label, group;
        Field(String k, String l, String g) { key = k; label = l; group = g; }
    }

    interface Listener {
        void onVehicleJson(String json);
    }

    private static final List<String> GROUPS = Arrays.asList("车辆基础", "灯光", "空调", "车外与系统设置", "其它");
    private static final List<Field> FIELDS = Arrays.asList(
        new Field("car.basic.vehicle_speed", "车速", "车辆基础"),
        new Field("car.basic.engine_speed", "发动机转速", "车辆基础"),
        new Field("car.basic.engine_state", "发动机状态", "车辆基础"),
        new Field("car.basic.gear_status", "档位", "车辆基础"),
        new Field("car.basic.door_status", "车门状态", "车辆基础"),
        new Field("car.basic.battery_voltage", "电池电压", "车辆基础"),
        new Field("car.basic.coolant_temp", "冷却液温度", "车辆基础"),
        new Field("car.basic.transmission_oil_temp", "变速箱油温", "车辆基础"),
        new Field("car.basic.power_mode", "整车电源", "车辆基础"),
        new Field("car.basic.total_odometer", "总里程", "车辆基础"),
        new Field("car.basic.remain_odometer", "剩余续航", "车辆基础"),
        new Field("car.basic.avg_fuel_consumption", "平均油耗", "车辆基础"),
        new Field("car.basic.remain_fuel", "剩余油量", "车辆基础"),
        new Field("car.basic.steering_wheel_angle", "方向盘转角", "车辆基础"),
        new Field("car.basic.head_light_status", "大灯状态", "灯光"),
        new Field("car.basic.low_light_status", "小灯状态", "灯光"),
        new Field("car.basic.left_turn_light_status", "左转向灯", "灯光"),
        new Field("car.basic.right_turn_light_status", "右转向灯", "灯光"),
        new Field("car.comfort_setting.driver_seat_heating_level", "主驾加热", "空调"),
        new Field("car.comfort_setting.driver_seat_ventilation_level", "主驾通风", "空调"),
        new Field("car.comfort_setting.passenger_seat_heating_level", "副驾加热", "空调"),
        new Field("car.hvac.left_temperature", "左区温度", "空调"),
        new Field("car.hvac.right_temperature", "右区温度", "空调"),
        new Field("car.hvac.fan_speed", "风扇风速", "空调"),
        new Field("car.hvac.blower_mode", "风向", "空调"),
        new Field("car.hvac.ac_enable", "AC 压缩机", "空调"),
        new Field("car.hvac.cycle_mode", "循环模式", "空调"),
        new Field("car.hvac.auto_enable", "自动模式", "空调"),
        new Field("car.hvac.front_defrost_enable", "前除霜", "空调"),
        new Field("car.configure.outside_temp", "车外温度", "车外与系统设置"),
        new Field("sys.settings.audio.media_volume", "媒体音量", "车外与系统设置"),
        new Field("sys.settings.audio.phone_volume", "通话音量", "车外与系统设置"),
        new Field("sys.settings.audio.voice_volume", "语音音量", "车外与系统设置"),
        new Field("sys.settings.display.brightness_level", "屏幕亮度", "车外与系统设置")
    );

    private static final Map<String, String> VALUES = new LinkedHashMap<>();
    private static final CopyOnWriteArrayList<Listener> LISTENERS = new CopyOnWriteArrayList<>();
    private static SharedPreferences prefs;
    private static long lastUpdateAt;

    static synchronized void init(Context context) {
        if (prefs != null || context == null) return;
        SharedPreferences p = context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        prefs = p;
        for (Map.Entry<String, ?> e : p.getAll().entrySet()) {
            String k = e.getKey();
            Object v = e.getValue();
            if (k != null && k.startsWith(KEY_PREFIX) && v instanceof String) {
                VALUES.put(k.substring(KEY_PREFIX.length()), (String) v);
            }
        }
        lastUpdateAt = p.getLong(KEY_UPDATE_AT, 0L);
    }

    static void addListener(Listener l) {
        if (l != null && !LISTENERS.contains(l)) LISTENERS.add(l);
    }

    static void removeListener(Listener l) {
        if (l != null) LISTENERS.remove(l);
    }

    static void requestFull(Context context) {
        if (context == null) return;
        try {
            Intent req = new Intent(ACTION_REQUEST).addFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES);
            context.getApplicationContext().sendBroadcast(req);
        } catch (RuntimeException ignored) {}
    }

    static void handleJson(Context context, String json) {
        if (context == null || json == null || json.isEmpty() || json.length() > 65536) return;
        init(context);
        boolean changedAny = false;
        synchronized (VehicleDataStore.class) {
            try {
                JSONObject root = new JSONObject(json);
                Map<String, String> changed = new LinkedHashMap<>();
                if (root.has("dataId") || root.has("dataValue")) {
                    String id = root.optString("dataId", "").trim();
                    if (!id.isEmpty()) {
                        changed.put(id, normalize(root.optString("dataValue", "")));
                    }
                } else {
                    Iterator<String> it = root.keys();
                    while (it.hasNext()) {
                        String key = it.next();
                        if (key != null && !key.isEmpty()) {
                            changed.put(key, normalize(root.optString(key, "")));
                        }
                    }
                }
                if (!changed.isEmpty()) {
                    VALUES.putAll(changed);
                    lastUpdateAt = System.currentTimeMillis();
                    persistLocked();
                    changedAny = true;
                }
            } catch (Exception ignored) {}
        }
        if (changedAny) {
            for (Listener l : LISTENERS) {
                try { l.onVehicleJson(json); } catch (RuntimeException ignored) {}
            }
        }
    }

    private static String normalize(String raw) {
        if (raw == null) return "";
        String t = raw.trim();
        return (t.isEmpty() || "null".equalsIgnoreCase(t)) ? "" : t;
    }

    private static void persistLocked() {
        if (prefs == null) return;
        SharedPreferences.Editor e = prefs.edit();
        for (Map.Entry<String, String> entry : VALUES.entrySet()) {
            e.putString(KEY_PREFIX + entry.getKey(), entry.getValue());
        }
        e.putLong(KEY_UPDATE_AT, lastUpdateAt);
        e.apply();
    }

    static synchronized String snapshotJson(Context context) {
        init(context);
        JSONObject root = new JSONObject();
        try {
            for (Map.Entry<String, String> e : VALUES.entrySet()) {
                if (e.getValue() != null && !e.getValue().isEmpty()) {
                    root.put(e.getKey(), e.getValue());
                }
            }
        } catch (JSONException ignored) {}
        return root.length() > 0 ? root.toString() : "";
    }

    static synchronized String allEntriesJson(Context context) {
        init(context);
        JSONObject out = new JSONObject();
        try {
            out.put("updatedAt", lastUpdateAt);
            if (lastUpdateAt <= 0L) {
                out.put("updatedText", "内置车辆服务已就绪 · 尚未收到车机广播");
            } else {
                String fmt = new SimpleDateFormat("MM-dd HH:mm:ss", Locale.getDefault()).format(new Date(lastUpdateAt));
                out.put("updatedText", "更新于 " + fmt);
            }
            Set<String> known = new HashSet<>();
            for (Field f : FIELDS) known.add(f.key);

            JSONArray groupsArr = new JSONArray();
            for (String g : GROUPS) {
                JSONArray items = new JSONArray();
                int filled = 0;
                if ("其它".equals(g)) {
                    List<String> extras = new ArrayList<>();
                    for (String k : VALUES.keySet()) if (!known.contains(k)) extras.add(k);
                    Collections.sort(extras);
                    for (String k : extras) {
                        String v = normalize(VALUES.get(k));
                        if (!v.isEmpty()) filled++;
                        items.put(new JSONObject().put("key", k).put("label", k).put("value", v));
                    }
                    if (items.length() == 0) continue;
                } else {
                    for (Field f : FIELDS) {
                        if (!g.equals(f.group)) continue;
                        String v = normalize(VALUES.get(f.key));
                        if (!v.isEmpty()) filled++;
                        items.put(new JSONObject().put("key", f.key).put("label", f.label).put("value", v));
                    }
                }
                groupsArr.put(new JSONObject()
                    .put("name", g)
                    .put("filled", filled)
                    .put("total", items.length())
                    .put("items", items));
            }
            out.put("groups", groupsArr);
        } catch (JSONException ignored) {}
        return out.toString();
    }
}
