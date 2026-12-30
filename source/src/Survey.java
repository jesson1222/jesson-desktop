package cn.vv5.shanlan;
import android.app.*;
import android.content.*;
import android.os.*;
import android.view.*;
import java.io.*;
import java.util.*;
import java.util.zip.*;
final class Survey {
 final ArrayDeque<String> events=new ArrayDeque<>();
 int dropped;
 synchronized void add(String s){
  if(events.size()>=2000){events.remove();dropped++;}
  events.add(SystemClock.elapsedRealtime()+" "+s);
 }
 synchronized String timeline(){return "时间单位：开机后毫秒，已淘汰 "+dropped+" 条\n"+android.text.TextUtils.join("\n",events);}
 String last="";
 void screen(Activity a,View w,String why){
  if(w==null)return;
  android.graphics.Rect r=new android.graphics.Rect();w.getWindowVisibleDisplayFrame(r);
  android.graphics.Point p=new android.graphics.Point();Display d=a.getWindowManager().getDefaultDisplay();d.getRealSize(p);
  WindowInsets i=w.getRootWindowInsets();
  String x="屏幕="+p+" Hz="+d.getRefreshRate()+" WebView="+w.getWidth()+"x"+w.getHeight()+" 可见="+r+" 底部inset="+(i==null?"未知":i.getSystemWindowInsetBottom())+" 加速="+w.isHardwareAccelerated();
  if(!why.equals("布局")||!x.equals(last))add(why+" "+x);last=x;
 }
 String root(boolean test){
  if(!test)return "未选授权验证";
  StringBuilder b=new StringBuilder("ROOT 详细验证\n应用UID="+android.os.Process.myUid()+"\n");
  String path=System.getenv("PATH");b.append("PATH=").append(path).append("\n");
  LinkedHashSet<String> candidates=new LinkedHashSet<>();
  if(path!=null)for(String dir:path.split(":"))candidates.add(dir+"/su");
  Collections.addAll(candidates,"/system/bin/su","/system/xbin/su","/sbin/su","/su/bin/su","/debug_ramdisk/su");
  String executable=null;
  for(String name:candidates){
   File f=new File(name);
   b.append(name).append(" exists=").append(f.exists()).append(" executable=").append(f.canExecute()).append("\n");
   if(executable==null&&f.isFile()&&f.canExecute())executable=name;
  }
  b.append("不存在可能也包括权限不可见。\n");
  java.lang.Process p=null;File out=null,err=null;
  try{
   out=File.createTempFile("rootcheck",".out");err=File.createTempFile("rootcheck",".err");
   String command=executable==null?"su":executable;
   b.append("执行 ").append(command).append(" -c id -u\n");
   p=new ProcessBuilder(command,"-c","id -u").redirectOutput(out).redirectError(err).start();
   boolean done=p.waitFor(25,java.util.concurrent.TimeUnit.SECONDS);
   if(!done){p.destroy();b.append("授权或执行超时，ROOT 未确认\n");}
   else{
    b.append("退出码=").append(p.exitValue()).append("\n");
    String result=readRootFile(out).trim();
    b.append("stdout=").append(result).append("\nstderr=").append(readRootFile(err)).append("\n");
    b.append(p.exitValue()==0&&"0".equals(result)?"本次su验证取得UID 0，应用进程仍是普通UID":"未取得UID 0，原因请结合退出码和错误信息判断");
   }
  }catch(Exception e){b.append("启动或验证异常 ").append(e.toString());Throwable cause=e.getCause();if(cause!=null)b.append("\n原因 ").append(cause.toString());}
  finally{if(p!=null)p.destroy();if(out!=null)out.delete();if(err!=null)err.delete();}
  return b.toString();
 }
 private String readRootFile(File f)throws IOException{
  try(FileInputStream in=new FileInputStream(f)){byte[] bytes=new byte[4096];int n=in.read(bytes);return n<0?"":new String(bytes,0,n,"UTF-8");}
 }
 String device(Activity a){
  ActivityManager.MemoryInfo m=new ActivityManager.MemoryInfo();
  a.getSystemService(ActivityManager.class).getMemoryInfo(m);
  android.content.pm.PackageInfo web=android.webkit.WebView.getCurrentWebViewPackage();
  return Build.MODEL+" / "+Build.HARDWARE+" Android "+Build.VERSION.RELEASE+" ABI "+Arrays.toString(Build.SUPPORTED_ABIS)+" 核心 "+Runtime.getRuntime().availableProcessors()+"\nWebView "+(web==null?"未知":web.versionName)+" DPI "+a.getResources().getDisplayMetrics().densityDpi+"\n可用/总内存 MiB "+m.availMem/1048576+"/"+m.totalMem/1048576+" Jesson PSS KiB "+Debug.getPss()+" 数据盘可用MiB "+a.getFilesDir().getUsableSpace()/1048576;
 }
 String apps(Activity a){
  android.content.pm.PackageManager pm=a.getPackageManager();TreeSet<String> rows=new TreeSet<>();
  for(android.content.pm.PackageInfo x:pm.getInstalledPackages(0)){
   if(x.applicationInfo!=null)rows.add(x.packageName+"  "+x.versionName+"  "+x.applicationInfo.loadLabel(pm));
  }
  return "本机可见应用（不代表运行中）\n"+android.text.TextUtils.join("\n",rows);
 }
 String seatInterfaces(Activity a){
  StringBuilder b=new StringBuilder("只读组件清单；可见组件不代表可调用或有控制权限。日志受系统权限限制。\n");
  android.content.pm.PackageManager pm=a.getPackageManager();
  for(android.content.pm.PackageInfo p:pm.getInstalledPackages(1|4|2)){
   String label=p.applicationInfo==null?"":String.valueOf(p.applicationInfo.loadLabel(pm));
   if(!(p.packageName+" "+label).toLowerCase(java.util.Locale.ROOT).matches(".*(car|auto|hvac|climate|vehicle|空调|车辆|minilauncher).*"))continue;
   b.append("\n").append(p.packageName).append(" ").append(label).append("\n");
   if(p.activities!=null)for(android.content.pm.ActivityInfo c:p.activities)b.append("activity ").append(c.name).append(" exported=").append(c.exported).append(" permission=").append(c.permission).append("\n");
   if(p.receivers!=null)for(android.content.pm.ActivityInfo c:p.receivers)b.append("receiver ").append(c.name).append(" exported=").append(c.exported).append(" permission=").append(c.permission).append("\n");
   if(p.services!=null)for(android.content.pm.ServiceInfo c:p.services)b.append("service ").append(c.name).append(" exported=").append(c.exported).append(" permission=").append(c.permission).append("\n");
  }
  b.append("\n座椅相关可见日志（最多80行）\n");
  java.lang.Process p=null;
  try{
   File f=File.createTempFile("seatlog",".txt",a.getCacheDir());
   try{
    p=new ProcessBuilder("logcat","-d","-t","400","-v","brief").redirectErrorStream(true).redirectOutput(f).start();
    if(p.waitFor(3,java.util.concurrent.TimeUnit.SECONDS)){
     int count=0;try(BufferedReader r=new BufferedReader(new FileReader(f))){String l;while((l=r.readLine())!=null&&count<80){
      if(l.toLowerCase(java.util.Locale.ROOT).matches(".*(seat|heating|ventilation|permission denied).*")){b.append(l.substring(0,Math.min(l.length(),350))).append("\n");count++;}
     }}
     b.append("匹配行数=").append(count).append("；无记录不代表原车未发送指令\n");
    }else b.append("日志读取超时\n");
   }finally{if(p!=null)p.destroy();f.delete();}
  }catch(Exception e){b.append("日志不可读 ").append(e.getClass().getSimpleName());}
  return b.toString();
 }
 static byte[] pack(String... parts)throws IOException{
  ByteArrayOutputStream out=new ByteArrayOutputStream();
  try(ZipOutputStream z=new ZipOutputStream(out)){
   for(int i=0;i<parts.length;i+=2){z.putNextEntry(new ZipEntry(parts[i]));z.write(parts[i+1].getBytes("UTF-8"));z.closeEntry();}
  }
  return out.toByteArray();
 }
}
