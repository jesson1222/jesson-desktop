// Only the Android bridge opens real settings. The desktop preview has isolated state.
const link20={wifi:false,paired:false,playing:false,pending:false,timer:0}
function shortcut20(icon,title,sub,action){
 return B(action,I(icon)+'<span>'+title+'<small>'+sub+'</small></span>'+I('chevron-right'),'link20')
}
function statusUpdate(){
 syncShade20()
 const bar=document.getElementById('actual')
 if(!real||!bar)return
 const state=previewCar?(link20.wifi?2:4)|(link20.paired?1:0):VV.status()
 if(bar.dataset.state===String(state&7))return
 bar.dataset.state=String(state&7)
 bar.innerHTML=acBtn('蓝牙配对','settings20(1)',I('bluetooth'),!!(state&1))+
 acBtn('无线网络','settings20(0)',I(state&2?'wifi':state&4?'signal':'wifi'),!!(state&6))
}
function settings20(i){
 if(!deviceMusic){
  if(i===0||i===1){toggleConnection20(i===1);return toast(i===1?(link20.paired?'已连接示例手机':'已断开示例手机'):(link20.wifi?'已连接手机热点':'已断开手机热点'))}
  return toast(i===2?'预览 · 车机将打开热点与共享设置':'预览 · 打开系统设置')
 }
 VV.connectionSettings(i)
}
function unavailable20(i){
 if(i===3)return toast('系统设置不可用');go(i===1?'蓝牙配对':'网络设置')
}
function bluetooth20(){
 if(!deviceMusic)return go('蓝牙音乐')
 if(link20.pending)return
 link20.pending=true
 link20.timer=setTimeout(()=>result20('manual'),3000)
 VV.bluetoothMusic()
}
function result20(value){
 if(!link20.pending)return
 clearTimeout(link20.timer);link20.pending=false
 if(value==='playing')return toast('手机播放器正在播放')
 if(value==='sent')return toast('已请求手机播放，请确认车机音源')
 go('蓝牙音乐')
}
function connectionPage20(){
 const demo=!deviceMusic
 let title='',sub='',items=''
 if(page==='蓝牙音乐'){
  title=demo&&link20.paired?'示例手机':'蓝牙音乐'
  sub=demo?(link20.paired?(link20.playing?'模拟播放中':'已配对，试试播放'):'先配对一部手机'):'暂时无法直接播放。已配对时，请在原车媒体中选择蓝牙。'
  if(demo&&link20.paired)items+=shortcut20('music-2',link20.playing?'暂停':'播放','示例手机','link20.playing=!link20.playing;draw()')
  items+=shortcut20('bluetooth','蓝牙配对','连接或更换手机','settings20(1)')+shortcut20('radio','原车媒体','手动选择蓝牙音源',demo?"toast('预览 · 打开原车媒体')":'launch(7)')
 }else if(demo){
  let bt=page==='蓝牙配对',k=bt?'paired':'wifi'
  title=page;sub='电脑演示 · 不会更改系统连接'
  items=page==='网络设置'?shortcut20('radio','热点与网络共享','车机能否开启热点取决于系统',`toast('预览 · 安卓网络设置')`):shortcut20(bt?'bluetooth':'wifi',bt?'示例手机':'示例手机热点',link20[k]?'已连接 · 点击断开':'点击模拟连接','toggleConnection20('+Number(bt)+')')
 }else{
  title='系统未开放直接入口';sub='可以从系统设置中查找'+(page==='蓝牙配对'?'蓝牙':'无线网络')
  items=shortcut20('settings','安卓设置','系统选项','settings20(3)')+shortcut20('car','原车设置','车机系统设置','original(1)')
 }
 return '<div class=connect20><h2>'+title+'</h2><p>'+sub+'</p><div class=links20>'+items+'</div></div>'
}
function toggleConnection20(bt){
 if(deviceMusic)return
 if(bt){link20.paired=!link20.paired;link20.playing=false}else link20.wifi=!link20.wifi
 draw()
}
