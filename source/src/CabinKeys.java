package cn.vv5.shanlan;

import android.app.Activity;
import android.media.AudioManager;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.InputDevice;
import android.view.InputEvent;
import android.view.KeyEvent;
import android.view.MotionEvent;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.util.Arrays;
import java.util.HashSet;
import java.util.function.Consumer;
import static android.view.KeyEvent.*;

/** Only events delivered to the focused launcher. No accessibility service or global key hooks. */
final class CabinKeys {
    private static final String[] MOVES={"left","right","up","down","ok","up","down"};
    private static final String[] NAMES={"左","右","上","下","按下","逆时针","顺时针",
        "方向盘上一首","方向盘下一首","面板音量减","面板音量加","面板静音","方向盘音量减","方向盘音量加"};
    private static final int SCROLL_NEG=-1, SCROLL_POS=-2;
    private final Activity owner;
    private final SharedPreferences prefs;
    private final Consumer<String> event;
    private final Handler main=new Handler(Looper.getMainLooper());
    private final String[] slots=new String[NAMES.length];
    private final HashSet<Long> held=new HashSet<>();
    private int armed=-1, missed, lastMove=-1;
    private long lastTime, deadline;
    private int beforeVolume=-1;
    private String beforeLight="";
    private final String[] lightNote={"",""};
    private String brightness(){
        int level=-1;
        try{level=android.provider.Settings.System.getInt(owner.getContentResolver(),android.provider.Settings.System.SCREEN_BRIGHTNESS,-1);}
        catch(RuntimeException ignored){}
        String raw=((Main)owner).airReading("sys.settings.display.brightness_level");
        return "系统 "+(level<0?"未知":String.valueOf(level))+" 飞鱼 "+(raw!=null&&raw.matches("[0-9]{1,5}")?raw:"未知");
    }
    private int volumeChange;
    private int volume(){
        try{
            AudioManager a=owner.getSystemService(AudioManager.class);
            return a.getStreamVolume(AudioManager.STREAM_MUSIC)*2+(a.isStreamMute(AudioManager.STREAM_MUSIC)?1:0);
        } catch(RuntimeException e){return -1;}
    }
    private boolean enabled;
    private String message="";
    private volatile String summary="";

    CabinKeys(Activity activity, Consumer<String> event){
        owner=activity;
        this.event=event;
        prefs=activity.getSharedPreferences("cabinKeys",Activity.MODE_PRIVATE);
        for(int i=0;i<slots.length;i++)slots[i]=prefs.getString("slot"+i,"");
        missed=prefs.getInt("missed",0);volumeChange=prefs.getInt("volumeChange",0);
        enabled=prefs.getBoolean("enabled",false)&&anyUsable();
        snapshot(false);
    }

    private static boolean allowed(int code){
        switch(code){
            case KEYCODE_DPAD_LEFT: case KEYCODE_DPAD_RIGHT: case KEYCODE_DPAD_UP:
            case KEYCODE_DPAD_DOWN: case KEYCODE_DPAD_CENTER:
            case KEYCODE_MEDIA_PREVIOUS: case KEYCODE_MEDIA_NEXT:
            case KEYCODE_VOLUME_DOWN: case KEYCODE_VOLUME_UP: case KEYCODE_VOLUME_MUTE:
            case KEYCODE_MEDIA_PLAY_PAUSE: return true;
            default:return false;
        }
    }
    private static String signature(InputEvent e,int key,int scan){
        InputDevice d=e.getDevice();
        String descriptor=d==null?null:d.getDescriptor();
        // Runtime device numbers can change after a reboot. The descriptor never leaves private preferences.
        return key+":"+scan+":"+(descriptor==null?"":descriptor);
    }
    private int code(int i){
        return slots[i].isEmpty()?0:Integer.parseInt(slots[i].substring(0,slots[i].indexOf(':')));
    }
    private String label(int i){
        if(slots[i].isEmpty())return "";
        int key=code(i);
        if(key<0)return key==SCROLL_NEG?"旋转 −":"旋转 +";
        return keyCodeToString(key).replace("KEYCODE_","")+" · "+slots[i].split(":",3)[1];
    }
    private boolean sameSignal(int a,int b){
        String[] x=slots[a].split(":",3),y=slots[b].split(":",3);
        return x[0].equals(y[0])&&x[1].equals(y[1])
            &&(x[2].isEmpty()||y[2].isEmpty()||x[2].equals(y[2]));
    }
    private String blockedBy(int i){
        for(int j=0;j<slots.length;j++){
            if(i!=j&&!slots[j].isEmpty()&&sameSignal(i,j))return "与"+NAMES[j]+"信号相同";
        }
        int[] refs;
        switch(code(i)){
            case KEYCODE_MEDIA_PREVIOUS:refs=new int[]{7};break;
            case KEYCODE_MEDIA_NEXT:refs=new int[]{8};break;
            case KEYCODE_VOLUME_DOWN:refs=new int[]{9,12};break;
            case KEYCODE_VOLUME_UP:refs=new int[]{10,13};break;
            case KEYCODE_VOLUME_MUTE:case KEYCODE_MEDIA_PLAY_PAUSE:refs=new int[]{11};break;
            default:return "";
        }
        for(int r:refs)if(slots[r].isEmpty())return "请对照"+NAMES[r];
        return "";
    }
    private boolean usable(int i){return !slots[i].isEmpty()&&blockedBy(i).isEmpty();}
    private boolean anyUsable(){
        for(int i=0;i<MOVES.length;i++)if(usable(i))return true;
        return false;
    }
    private void save(){
        SharedPreferences.Editor ed=prefs.edit().putBoolean("enabled",enabled).putInt("missed",missed).putInt("volumeChange",volumeChange);
        for(int i=0;i<slots.length;i++)ed.putString("slot"+i,slots[i]);
        ed.apply();
    }
    private void snapshot(boolean emit){
        JSONArray reasons=new JSONArray(),names=new JSONArray(),ok=new JSONArray(),blocked=new JSONArray(),none=new JSONArray();
        StringBuilder text=new StringBuilder("Jesson 前台按键映射").append(enabled?"已启用":"已关闭");
        for(int i=0;i<slots.length;i++){
            String label=label(i);
            names.put(label);
            reasons.put(i<MOVES.length&&!label.isEmpty()?blockedBy(i):"");
            boolean timeout=(missed&(1<<i))!=0;
            if(timeout)none.put(i);
            if(label.isEmpty()&&!timeout)continue;
            text.append("\n").append(NAMES[i]).append("  ").append(timeout?"未收到":label);
            if(timeout&&(volumeChange&(1<<i))!=0)text.append("（期间媒体音量或静音变化）");
            if(i<MOVES.length&&!label.isEmpty()){
                String why=blockedBy(i);
                if(why.isEmpty()){ok.put(i);text.append("  可用");}
                else{blocked.put(i);text.append("  ").append(why);}
            }
        }
        summary=text.toString();
        if(!emit)return;
        try{
            event.accept(new JSONObject().put("slots",names).put("armed",armed).put("enabled",enabled)
                .put("reasons",reasons).put("usable",ok).put("blocked",blocked).put("missed",none).put("message",message).toString());
        }catch(JSONException ignored){}
    }
    private final Runnable expire=()->{
        if(armed<0)return;
        missed|=1<<armed;
        slots[armed]="";
        int after=volume();
        volumeChange&=~(1<<armed);
        boolean changed=after>=0&&beforeVolume>=0&&after!=beforeVolume;
        if(changed)volumeChange|=1<<armed;
        message=changed?"音量或静音有变化，但车机未传入按键":NAMES[armed]+"未收到可识别的信号";
        if(armed==2||armed==3){
            String afterLight=brightness();
            lightNote[armed-2]=NAMES[armed]+" 亮度对照 "+beforeLight+" → "+afterLight;
            if(!beforeLight.equals(afterLight))message="亮度读数变化，未收到独立按键";
        }
        armed=-1;save();snapshot(true);
    };
    void command(String action,int slot){
        boolean valid=slot>=0&&slot<slots.length;
        if("read".equals(action)){snapshot(true);return;}
        if(!("learn".equals(action)&&valid||"clear".equals(action)&&(valid||slot==-1)
                ||"enable".equals(action)||"disable".equals(action)||"cancel".equals(action)))return;
        main.removeCallbacks(expire);armed=-1;
        switch(action){
            case "learn":
                enabled=false;armed=slot;beforeVolume=volume();if(slot==2||slot==3)beforeLight=brightness();deadline=SystemClock.uptimeMillis()+6000;
                message="请在 6 秒内操作一次"+NAMES[slot];
                main.postAtTime(expire,deadline);break;
            case "clear":
                enabled=false;
                if(slot==-1){Arrays.fill(lightNote,"");Arrays.fill(slots,"");missed=0;volumeChange=0;}
                else{slots[slot]="";missed&=~(1<<slot);volumeChange&=~(1<<slot);}
                message="已清除，映射关闭";break;
            case "enable":
                enabled=anyUsable();message=enabled?"已启用可用按键":"请先学习按键并完成对照";break;
            case "disable":enabled=false;message="已关闭按键映射";break;
            default:message="已取消学习";break;
        }
        save();snapshot(true);
    }
    private boolean receive(String signal){
        if(armed>=0){
            if(SystemClock.uptimeMillis()>=deadline){main.removeCallbacks(expire);expire.run();return false;}
            int i=armed;armed=-1;main.removeCallbacks(expire);
            slots[i]=signal;missed&=~(1<<i);volumeChange&=~(1<<i);
            String why=i<MOVES.length?blockedBy(i):"";
            message=NAMES[i]+"已记录"+(why.isEmpty()?"":"，"+why);
            save();snapshot(true);return true;
        }
        if(enabled)for(int i=0;i<MOVES.length;i++){
            if(!slots[i].equals(signal)||!usable(i))continue;
            long now=SystemClock.uptimeMillis();
            if(i!=lastMove||now-lastTime>=90){
                lastMove=i;lastTime=now;
                event.accept("{\"move\":\""+MOVES[i]+"\"}");
            }
            return true;
        }
        return false;
    }
    boolean key(KeyEvent e){
        int k=e.getKeyCode();
        if(!allowed(k))return false;
        long id=((long)e.getDeviceId()<<32)|(k&0xffffffffL);
        if(e.getAction()==ACTION_UP)return held.remove(id);
        if(e.getAction()!=ACTION_DOWN)return false;
        if(e.getRepeatCount()!=0)return held.contains(id);
        if((armed<0&&!enabled)||!owner.hasWindowFocus()||!e.hasNoModifiers()
                ||(e.getFlags()&(FLAG_SOFT_KEYBOARD|FLAG_EDITOR_ACTION))!=0)return false;
        if(!receive(signature(e,k,e.getScanCode())))return false;
        held.add(id);return true;
    }
    boolean motion(MotionEvent e){
        if((armed<0&&!enabled)||!owner.hasWindowFocus()||e.getActionMasked()!=MotionEvent.ACTION_SCROLL
                ||!e.isFromSource(InputDevice.SOURCE_ROTARY_ENCODER))return false;
        float amount=e.getAxisValue(MotionEvent.AXIS_SCROLL);
        return Float.isFinite(amount)&&amount!=0&&receive(signature(e,amount<0?SCROLL_NEG:SCROLL_POS,0));
    }
    void stop(){
        main.removeCallbacks(expire);armed=-1;held.clear();lastMove=-1;message="";
    }
    String report(){return summary+"\n"+lightNote[0]+"\n"+lightNote[1];}
}

