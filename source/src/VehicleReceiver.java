package cn.vv5.shanlan;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** 静态广播接收器：直接接收车机上游 com.yu.vv.ACTION_VEHICLE_DATA_UPDATE 广播，无需单独安装车辆信息 APK */
public final class VehicleReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (context == null || intent == null) return;
        if (!VehicleDataStore.ACTION_UPDATE.equals(intent.getAction())) return;
        String json = intent.getStringExtra(VehicleDataStore.EXTRA_JSON);
        if (json != null && !json.isEmpty()) {
            VehicleDataStore.handleJson(context, json);
        }
    }
}
