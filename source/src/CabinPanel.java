package cn.vv5.shanlan;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.*;
import android.widget.Toast;

/** Only normal, public launcher entries. Never infer a vehicle command from telemetry. */
final class CabinPanel {
    private final Activity activity;
    private String result="未查找";
    CabinPanel(Activity a){activity=a;}
    private Intent find(){
        Intent menu=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        PackageManager pm=activity.getPackageManager();
        for(ResolveInfo r:pm.queryIntentActivities(menu,0)){
            ActivityInfo a=r.activityInfo;
            if(a==null||!a.exported||!a.enabled||(a.applicationInfo.flags &
              (ApplicationInfo.FLAG_SYSTEM|ApplicationInfo.FLAG_UPDATED_SYSTEM_APP))==0)continue;
            String name=String.valueOf(r.loadLabel(pm)).trim();
            if(name.matches("(?i)空调|空调控制|空调设置|汽车空调|空调面板|HVAC|Climate( Control)?"))
                return new Intent(menu).setClassName(a.packageName,a.name);
        }
        return null;
    }
    void open(){
        try{
            // The factory seat key opens the SystemUI climate surface this way.
            activity.sendBroadcast(new Intent("sys_bean_open_airview").setPackage("com.android.systemui"));
            result="已请求原车系统打开空调界面";
            return;
        }catch(RuntimeException blocked){
            result="原车空调广播不可用";
        }
        try{
            Intent i=find();
            if(i!=null){
                activity.startActivity(i);
                result="已请求打开 "+i.getComponent().flattenToShortString();return;
            }
            result="未发现独立空调入口";
        }catch(RuntimeException e){result="系统未开放空调入口";}
        Toast.makeText(activity,result+"，请从原车中控查看座椅设置",Toast.LENGTH_LONG).show();
    }
    String report(){return "原车空调入口："+result;}
}
