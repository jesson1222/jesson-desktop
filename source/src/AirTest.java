package cn.vv5.shanlan;
import android.app.*;
import android.content.*;
import android.os.*;
import android.widget.Toast;
import java.util.ArrayDeque;
import org.json.*;

/** User input only. Report telemetry separately, never retry. */
final class AirTest {
    private final Main owner;
    private final ArrayDeque<String> log=new ArrayDeque<>();
    private AlertDialog dialog;
    private long last=-3000;
    private int pending=-1;
    private String before;
    private final ArrayDeque<Step> queue=new ArrayDeque<>();
    private final Runnable advance=this::next;
    private int target=-1;
    private static final String ACTION="action.carocean.tx.can_air_msg";
    private static final class Step {
        final String name;
        final Intent request;
        final int zone,base,goal;
        Step(String label,int cmd){this(label,new Intent(ACTION).putExtra("cmd",cmd),-1,-1,-1);}
        Step(String label,Intent intent,int z,int b,int g){
            name=label;request=intent;zone=z;base=b;goal=g;
        }
    }
    private final Runnable timeout=()->finish("未观察到变化，请看原车显示");
    static final String[] labels={"主驾升","主驾降","副驾升","副驾降","风量加","风量减","切换内循环","切换外循环","开启 A/C","关闭 A/C"};
    static final int[] commands={4,5,4,5,23,24,85,86,87,88};
    static final String[] fields={"left_temperature","right_temperature","fan_speed","cycle_mode","ac_enable"};
    AirTest(Main a){owner=a;}
    private String field(int i){return "car.hvac."+fields[i/2];}
    private void record(String text){
        if(log.size()>=36)log.removeFirst();
        log.add(SystemClock.elapsedRealtime()/1000+"s "+text);
    }
    void close(){
        stopQueue();
        if(dialog!=null)dialog.dismiss();
        dialog=null;
        if(pending>=0)finish("页面已退出，停止观察");
    }
    void ask(int i){
        if(i<6||i>=commands.length||!owner.active||!owner.hasWindowFocus()||owner.isFinishing()
            ||(dialog!=null&&dialog.isShowing()))return;
        if(!queue.isEmpty()||pending>=0||SystemClock.elapsedRealtime()-last<280){toast("请稍候，正在核对原车读数");return;}
        dialog=new AlertDialog.Builder(owner).setTitle(labels[i])
          .setMessage("请在停车时确认，调节后以原车空调栏为准。")
          .setNegativeButton("取消",null).setPositiveButton("确认调节",(d,w)->send(i)).show();
        dialog.getButton(DialogInterface.BUTTON_POSITIVE).setFilterTouchesWhenObscured(true);
    }
    // Only explicit, whitelisted targets from one unobscured touch. Never accept raw broadcast extras.
    private int read(int z) {
        String v=owner.airReading(field(z*2));
        try {
            double n=Double.parseDouble(v==null?"":v.replace("°C","").replace("℃","").trim())*(z==2?1:2);
            if(n==(int)n && n>=(z==2?1:32) && n<=(z==2?7:64))return (int)n;
        }catch(NumberFormatException ignored){}
        return -1;
    }
    private boolean ready(){
        return owner.active&&owner.hasWindowFocus()&&!owner.isFinishing()&&(dialog==null||!dialog.isShowing());
    }
    void apply(String payload) {
        if(!ready()||payload==null||payload.length()>384)return;
        if(!queue.isEmpty()||pending>=0||SystemClock.elapsedRealtime()-last<280){toast("正在同步空调");return;}
        if(read(0)<0 && read(1)<0 && read(2)<0){toast("请等待空调读数同步");return;}
        ArrayDeque<Step> plan=new ArrayDeque<>();
        try {
            JSONObject obj=new JSONObject(payload);
            JSONArray base=obj.getJSONArray("base");
            String[] names={"主驾","副驾","风量"};
            for(int z=0;z<3;z++){
                String k=new String[]{"l","r","f"}[z];
                if(!obj.has(k))continue;
                int b=read(z);
                if(b<0||base.getDouble(z)!=b){toast("空调读数已变化，请重新调整");return;}
                double n=obj.getDouble(k)*(z==2?1:2);
                if(n!=(int)n||n<(z==2?1:32)||n>(z==2?7:64))return;
                int g=(int)n;
                if(b==g)continue;
                Intent cmd=new Intent(ACTION);
                if(z==2){
                    int count=Math.abs(g-b);
                    cmd.putExtra("cmd",count==1?(g>b?23:24):(g>b?26:27));
                    if(count>1)cmd.putExtra("level",count);
                }else cmd.putExtra("cmd",6).putExtra("area",z==0?"左":"右").putExtra("temp",g/2f);
                plan.add(new Step(names[z]+" "+obj.getDouble(k),cmd,z,b,g));
            }
            // Direction is a named combination, not the reported blower_mode number.
            if(obj.has("d")){
                double d=obj.getDouble("d");
                int cmd=d==1?40:d==2?44:d==4?42:d==5?43:d==6?45:0;
                if(cmd==0)return;
                Step direction=new Step("送风 "+cmd,cmd);
                if(cmd>=42)direction.request.putExtra("area","全部");
                plan.add(direction);
            }
            if(obj.has("a"))plan.add(obj.getBoolean("a")?new Step(labels[8],87):new Step(labels[9],88));
            if(obj.has("c"))plan.add(obj.getBoolean("c")?new Step(labels[6],85):new Step(labels[7],86));
            if(obj.has("h"))plan.add(obj.getBoolean("h")?new Step("开后除霜",64):new Step("关后除霜",65));
            if(obj.has("u"))plan.add(obj.getBoolean("u")?new Step("开自动",80):new Step("关自动",91));
        }catch(JSONException bad){return;}
        if(plan.isEmpty())return;
        queue.addAll(plan);
        next();
    }
    private void stopQueue(){
        queue.clear();owner.ui.removeCallbacks(advance);
    }
    private void next(){
        if(!ready()){stopQueue();return;}
        Step step=queue.peek();
        if(step==null)return;
        if(read(0)<0&&read(1)<0&&read(2)<0){stopQueue();toast("读数过期，已停止后续调节");return;}
        if(step.zone>=0){
            int current=read(step.zone);
            if(current==step.goal){queue.removeFirst();next();return;}
            if(current!=step.base){stopQueue();toast("读数已变化，已停止后续调节");return;}
        }
        queue.removeFirst();
        try{owner.sendBroadcast(step.request);}
        catch(RuntimeException denied){stopQueue();record(step.name+" 发送失败");toast("未发出，请用原车按键");return;}
        last=SystemClock.elapsedRealtime();
        record(step.name+" 已发");
        if(step.zone<0){
            // Explicit switch request only. The protocol gives no universal feedback mapping.
            if(!queue.isEmpty())owner.ui.postDelayed(advance,320);
        }else{
            pending=step.zone*2+(step.goal<step.base?1:0);
            target=step.goal;
            before=owner.airReading(field(pending));
            owner.ui.postDelayed(timeout,4800);
        }
    }
    void adjust(int zone,int delta,int base){
        if(!queue.isEmpty()||!ready()||zone<0||zone>2||delta==0||delta < -32||delta>32)return;
        int i=zone*2+(delta<0?1:0);
        String reading=owner.airReading(field(i));
        try{
            double current=Double.parseDouble(reading==null?"":reading.replace("°C","").replace("℃","").trim());
            if(current*(zone==2?1:2)!=base)throw new NumberFormatException();
        }catch(NumberFormatException bad){toast("读数已变化，请重新滑动");return;}
        Intent request=new Intent("action.carocean.tx.can_air_msg");
        if(zone==2){
            int count=Math.abs(delta);
            if(base<1||base>8||count>6)return;
            request.putExtra("cmd",count==1?commands[i]:(delta>0?26:27));
            if(count>1)request.putExtra("level",count);
            send(i,request,"风量 "+(delta>0?"+":"")+delta);
        }else{
            if(base<32||base>64||base+delta<32||base+delta>64)return;
            float target=(base+delta)/2f;
            request.putExtra("cmd",6).putExtra("area",zone==0?"左":"右").putExtra("temp",target);
            send(i,request,(zone==0?"主驾 ":"副驾 ")+target+"°");
        }
    }
    private void send(int i){
        send(i,new Intent("action.carocean.tx.can_air_msg").putExtra("cmd",commands[i]),labels[i]);
    }
    private void send(int i,Intent request,String label){
        if(!owner.active||owner.isFinishing())return;
        long now=SystemClock.elapsedRealtime();
        if(pending>=0||now-last<280){toast("请稍等，正在同步空调");return;}
        last=now;
        before=owner.airReading(field(i));
        try{owner.sendBroadcast(request);}
        catch(RuntimeException denied){record(labels[i]+" 发送失败");toast("未发出，请用原车按键");return;}
        pending=i;record(label+" 已发，原读数 "+ReportParts.display(before));

        owner.ui.postDelayed(timeout,4800);
    }
    void observe(String key,String value){
        if(pending<0||!field(pending).equals(key)||value.isEmpty()||value.equals(before))return;
        if(target>=0){
            try{
                if(Double.parseDouble(value.replace("°C","").replace("℃","").trim())*(pending/2==2?1:2)!=target)return;
            }catch(NumberFormatException invalid){return;}
        }
        String v=ReportParts.display(value);
        if(v.equals("未显示"))return;
        finish((before==null||before.isEmpty()?"收到读数 ":"读数变化至 ")+v+"，请核对原车");
    }
    private void finish(String result){
        if(pending<0)return;
        owner.ui.removeCallbacks(timeout);
        record(labels[pending]+" "+result);
        pending=-1;target=-1;
        if(result.startsWith("未观察"))stopQueue();
        if(!queue.isEmpty())owner.ui.postDelayed(advance,Math.max(1,320-(SystemClock.elapsedRealtime()-last)));
        if(owner.active&&result.startsWith("未观察"))toast(result);
    }
    private void toast(String s){Toast.makeText(owner,s,Toast.LENGTH_SHORT).show();}
    String report(){return "空调请求及回传观察（含缓存，非执行确认） "+log.toString()+"\n";}
}
