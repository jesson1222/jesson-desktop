function style21(){const s=pref21('style.'+profile,'jesson');return (s==='classic'||s==='glass'||s==='jesson')?s:'jesson'}
function glass21(){return style21()==='glass'}
function jesson21(){return style21()==='jesson'}
function styleKey21(key){const s=style21();return s==='classic'?key:s+'.'+key}
function compact21(){return pref21(styleKey21('compact'),'1')==='1'}
function settings(){
 const sections=[[0,'外观','sun'],[4,'出行','navigation'],[3,'用户与音乐','music-2'],[2,'原车服务','car'],[1,'系统维护','settings']]
 if(!sections.some(a=>a[0]===tab))tab=0
 const line=(t,a,v='',desc='')=>B(a,'<span>'+t+(desc?'<small>'+desc+'</small>':'')+'</span><em>'+v+' '+I('chevron-right')+'</em>','prefLine')
 const toggle=(t,a,enabled)=>B(a,'<span>'+t+'</span><i></i>','prefLine bool21'+(enabled?' enabled':'')).replace('<button','<button aria-pressed="'+enabled+'"')
 const modes=(labels,actions,selected,cls)=>'<div class="seg21 '+cls+'">'+labels.map((t,i)=>B(actions[i],t,selected===i?'active':'')).join('')+'</div>'
 let body=''
 if(tab===0){
  body=space21()+'<div class=looks21>'+themes20.map((name,i)=>B('useTheme20('+i+')','<span>'+name+'</span>','look21 look'+i+(i===themeIndex20()?' chosen':'')).replace('<button','<button aria-pressed="'+(themeIndex20()===i)+'"')).join('')+'</div>'+
  modes(['随大灯','日间','夜间'],['followLampMode20()','manual20(false)','manual20(true)'],followLamp20?0:on('夜间模式')?2:1,'modes20')+
  (profile?'':'<div class=photoLine>'+B('choosePhoto()','<i id=yourPhoto>'+(I('plus')||'+')+'</i> 自定义壁纸 <small>'+(deviceMusic?'本机或 U 盘':'从电脑选择')+'</small>')+(savedPhoto()?B('restore21()','恢复主题壁纸'):'')+'</div>')+
  (profile?'':'<div class=barOpts>'+toggle('精简空调栏',`store21(styleKey21('compact'),compact21()?'0':'1');draw()`,compact21())+toggle('隐藏安卓导航栏','bars21()',pref21('immersive','')==='yes')+'</div>')
 }else if(tab===4){
  body='<div class=prefTitle>天气城市</div>'+modes(['长沙市',deviceMusic?'其他城市':'切换天气预览'],['area21(0)',deviceMusic?'VV.city()':'skyIndex20=(skyIndex20+1)%8;go(\'\')'],city21()==='长沙市'?0:1,'')+

  (profile?'<p>访客不显示车主的常用地点和回家快捷键。</p>':'<div class=prefTitle>常用目的地</div><div class=place21><input id=editPlace maxlength=60 value="'+esc(dest21()).replace(/"/g,'&quot;')+'" aria-label="常用目的地">'+B('saveDest21()','保存','primary')+'</div>'+
   toggle('首页显示高德导航提示','navAllow20()',navAllowed20())+'<p>「回家」使用高德收藏的地址。导航提示取自高德通知。</p>')
 }else if(tab===3){
  const curMusic=customMusic24()
  body='<div class=prefTitle>当前用户</div>'+modes(['车主','访客'],['choose(0)','choose(1)'],profile,'')+
  '<div class=prefTitle>默认音乐来源</div>'+line('自选音乐应用',"go('选择音乐应用')",esc(curMusic.label),'支持从车机全部已装应用中任选')+
   toggle('桌面显示实时歌词',"store21('deskLyric24',deskLyricOn24()?'0':'1');draw()",deskLyricOn24())+
   toggle('音乐轻量模式 · 静止唱片与音波',"store21('lite22',pref21('lite22','')?'':'1');draw()",!!pref21('lite22',''))+
  (profile?'<p>访客独立保存外观和音源。车机仍共用第三方应用账号。</p>':toggle('开机续播音乐','changeAuto()',autoStart)+
  (live.access===false?line('歌曲信息授权',"go('歌曲信息授权')",'未开启'):''))
 }else if(tab===2){
  body='<div class=oem21>'+[['CarGo 手机互联','openCarGo24()','cargo'],['实时车辆数据',"go('实时车辆数据')",'car'],['车辆设置','original(0)','car'],['系统设置','original(1)','settings'],['打开原车空调',"if(deviceMusic)VV.openClimate();else toast('预览 · 打开原车空调')",'fan'],['消息中心','original(2)','bell'],['个人中心','original(3)','circle-user-round'],['安卓系统设置','settings20(3)','settings']].map(a=>B(a[1],I(a[2])+a[0]+I('chevron-right'))).join('')+'</div>'
 }else body=line('软件更新','openUpdate24()',updateBadge24(),'GitHub 自动检测与一键安装')+line('连接自检',"go('连接自检')",'车辆与应用')+(profile?'':line('综合诊断中心','diagnose20()','本机或 U 盘')+line('默认桌面','homeSettings()','系统选择'))+
  '<div class=signature21>Jesson桌面　v'+esc(appVerText24())+'　 /　 WEY VV5</div>'
 return '<div class=prefs21><nav>'+sections.map(([i,t,k])=>B('jump('+i+')',(i===4?pin21:I(k))+'<span>'+t+'</span>',tab===i?'active':'')).join('')+'</nav><div class=options21>'+body+'</div></div>'
}
function bars21(){
 const hide=pref21('immersive','')!=='yes'
 if(!store21('immersive',hide?'yes':''))return
 if(deviceMusic&&VV.bars21)VV.bars21(hide)
 draw();toast(hide?'仅限 Jesson 桌面，原车空调栏由系统管理':'已恢复系统导航')
}
function healthFinal(){
 return '<div class=health21><div><h2 id=carHealth></h2><p id=healthTime></p>'+B("refreshCar16();toast(previewCar?'已刷新示例':'已请求车辆数据')",'重新读取','primary')+B("go('实时车辆数据')",'查看全部数据','')+'</div><div>'+['车辆信息','空调状态','大灯信号','网络','音乐授权','蓝牙'].map((v,i)=>'<div>'+v+'<b id=health'+i+'></b></div>').join('')+'</div></div>'
}
function vehicleDataPage24(){
 let snap=null
 if(deviceMusic&&VV.vehicleSnapshot24){
  try{snap=JSON.parse(VV.vehicleSnapshot24())}catch(e){}
 }
 if(!snap){
  const groups={}
  catalog.forEach(item=>{
   if(!groups[item.group])groups[item.group]=[]
   const val=carValue16(item.id)
   groups[item.group].push({key:item.id,label:item.name,value:val||''})
  })
  snap={
   updatedText:lastPacket?'更新于 '+clockText(lastPacket):'等待车机广播 (com.yu.vv)',
   groups:Object.keys(groups).map(name=>({
    name,
    filled:groups[name].filter(x=>x.value).length,
    total:groups[name].length,
    items:groups[name]
   }))
  }
 }
 return '<div class="vdata24"><div class="vdHead24"><div><b>内置车辆数据服务</b><small>'+esc(snap.updatedText||'')+'</small></div>'+
  B("refreshCar16();toast('已向车机请求全量车辆数据');setTimeout(function(){if(page==='实时车辆数据')draw()},600)",'请求数据','primary')+'</div>'+
  '<div class="vdGrid24">'+(snap.groups||[]).map(g=>'<div class="vdCard24"><div class="vdGroup24"><b>'+esc(g.name)+'</b><em>'+g.filled+' / '+g.total+'</em></div>'+
   (g.items||[]).map(it=>'<div class="vdRow24"><span>'+esc(it.label)+'</span><strong class="'+(it.value?'has':'empty')+'">'+esc(it.value||'无数据')+'</strong></div>').join('')+'</div>').join('')+'</div></div>'
}
function healthData21(){
 const n=previewCar?((link20.wifi?2:4)|(link20.paired?1:0)):VV.status(),old=lastPacket&&Date.now()-lastPacket>stale16
 const basic=fields.some((x,i)=>metric21(i)!==null),air=climateFields.some((x,i)=>!!carValue16(carField16(i)))
 setText('carHealth',previewCar?'电脑预览':old?'车辆数据已过期':basic||air?'已收到车辆数据':'等待车辆数据')
 setText('healthTime',previewCar?'以下为示例状态':lastPacket?'最近更新　'+clockText(lastPacket):cabin16.link)
 ;[basic?'有数据':'未收到',air?'有数据':'未收到',light20(carValue16('car.basic.head_light_status'))===null?'未收到':'有数据',n&2?'Wi-Fi 已连接':n&4?'已连接':'未连接',live.access?'已开启':'未开启',n&1?'已开启':'未开启'].forEach((s,i)=>setText('health'+i,s))
}
function chooseMusic20(){
 return musicPickerPage24()
}
function diagnose20(){
 if(deviceMusic)return VV.diagnose20()
 go('诊断')
}
function previewReport20(){
 return '<div class="sheet care"><h2>综合诊断中心</h2><p>包含启动、网络、蓝牙、音乐、车辆、空调和按键状态。</p><p>车机上可保存到 U 盘或本机，不自动上传。</p>'+B('back()','返回','primary')+'</div>'
}
function space21(){
 const cur=style21()
 const pick=(key,label)=>B("store21('style.'+profile,'"+key+"');draw()",label,'stylePick '+key+(cur===key?' selectedStyle':'')).replace('<button','<button aria-pressed="'+(cur===key)+'"')
 return '<div class=spaceTitle>主题空间</div><div class=styleRow>'+pick('jesson','Jesson 夜航')+pick('classic','经典')+pick('glass','琉璃')+'</div>'+palette21()+'<div class=spaceTitle>桌面卡片位置</div>'
}

const glassColors21=[
 ['海蓝',214,78,0],['紫罗兰',264,66,50],['樱粉',337,68,123],['琥珀橙',26,82,172],['松绿',155,60,-59],['深灰',218,8,0],['白灰',215,14,0]
]
const customColorVars21=[
 'tintBase','tintWash','tintLight','tintPane','tintSoft','tintEdge','tintWave',
 'tint','lit','accent','sea21','soft','edge21','hair','glass21','wash','base21','surface21',
 'j-accent','j-corner','j-glow','j-glow-soft','j-bg-glow','j-surface','j-btn-grad'
]
function colorKey21(){
 const s=style21()
 return (s==='glass'?'glassColor.':s==='jesson'?'jessonColor.':'classicColor.')+profile
}
function defaultTint21(){
 const s=style21()
 if(s==='glass')return [214,78,50]
 if(s==='jesson')return [188,100,56]
 return [183,100,26]
}
function savedTint21(){
 const raw=pref21(colorKey21(),'')
 if(/^\d{1,3},\d{1,3},\d{1,3}$/.test(raw)){
  const v=raw.split(',').map(Number)
  if(v[0]<=360&&v[1]<=100&&v[2]<=100)return v
 }
 if(glass21()&&raw!==''){
  const i=Number(raw),a=glassColors21[i]||glassColors21[0]
  return [a[1],a[2],i===5?23:i===6?84:50]
 }
 return defaultTint21().slice()
}
function tintCSS21(v){return 'hsl('+v[0]+','+v[1]+'%,'+v[2]+'%)'}
function palette21(){
 return '<button class="openTint21" onclick="openTint21()"><i style="background:'+tintCSS21(savedTint21())+'"></i>自定义颜色'+I('chevron-right')+'</button>'
}
function openTint21(){
 if(document.getElementById('tintDialog21'))return
 const box=document.createElement('div'),v=savedTint21(),key=colorKey21()
 box.id='tintDialog21'
 box.innerHTML='<div role="dialog" aria-modal="true" aria-label="自定义颜色"><div class="tintSquare" tabindex="0" aria-label="左右调整饱和度，上下调整明暗"><i></i></div><section><b>自定义颜色</b><div class="tintSample"><i></i><strong></strong></div><input aria-label="色相" type="range" min="0" max="360"><div class="palette21">'+glassColors21.map(([n,h,s],i)=>'<button aria-label="'+n+'" style="background:'+tintCSS21([h,s,i===5?23:i===6?84:50])+'"></button>').join('')+'</div><div class="tintActions"><button>取消</button><button>默认</button><button>确定</button></div></section></div>'
 el.appendChild(box)
 const pad=box.querySelector('.tintSquare'),rail=box.querySelector('input'),actions=box.querySelectorAll('.tintActions button')
 let frame=0
 function paint(){
  const [h,s,l]=v
  pad.style.setProperty('--h',h)
  pad.firstChild.style.left=s+'%';pad.firstChild.style.top=(100-l)+'%'
  rail.value=h
  box.querySelector('.tintSample i').style.background=tintCSS21(v)
  box.querySelector('strong').textContent=h+'°  ·  '+s+'%  ·  '+l+'%'
  if(!frame)frame=requestAnimationFrame(()=>{frame=0;if(box.isConnected)applyColor21(v)})
 }
 function finish(mode){
  if(mode==='save'&&!store21(key,v.join(',')))return
  if(mode==='reset'&&!store21(key,''))return
  cancelAnimationFrame(frame);box.remove();applyColor21()
  const btn=el.querySelector('.openTint21')
  if(btn){btn.firstChild.style.background=tintCSS21(savedTint21());btn.focus()}
 }
 box.onclick=e=>{if(e.target===box)finish('cancel')}
 actions[0].onclick=()=>finish('cancel')
 actions[1].onclick=()=>finish('reset')
 actions[2].onclick=()=>finish('save')
 box.onkeydown=e=>{
  if(e.key==='Escape'){e.stopPropagation();finish('cancel')}
  if(e.key==='Tab'&&((e.shiftKey&&e.target===pad)||(!e.shiftKey&&e.target===actions[2]))){e.preventDefault();(e.shiftKey?actions[2]:pad).focus()}
 }
 const clamp=n=>Math.min(100,Math.max(0,Math.round(n)))
 function move(e){
  const r=pad.getBoundingClientRect()
  v[1]=clamp((e.clientX-r.left)*100/r.width);v[2]=clamp((r.bottom-e.clientY)*100/r.height);paint()
 }
 pad.onpointerdown=e=>{if(e.isPrimary){pad.setPointerCapture(e.pointerId);move(e)}}
 pad.onpointermove=e=>{if(pad.hasPointerCapture(e.pointerId))move(e)}
 pad.onkeydown=e=>{
  if(!/^Arrow/.test(e.key))return
  e.preventDefault();e.stopPropagation()
  v[1]=clamp(v[1]+(e.key==='ArrowRight')-(e.key==='ArrowLeft'))
  v[2]=clamp(v[2]+(e.key==='ArrowUp')-(e.key==='ArrowDown'));paint()
 }
 rail.oninput=()=>{v[0]=+rail.value;paint()}
 box.querySelectorAll('.palette21 button').forEach((b,i)=>b.onclick=()=>{
  v[0]=glassColors21[i][1];v[1]=glassColors21[i][2];v[2]=i===5?23:i===6?84:50;paint()
 })
 paint();pad.focus()
}
function clearColorVars21(shade){
 customColorVars21.forEach(k=>el.style.removeProperty('--'+k))
 if(shade){
  shade.removeAttribute('data-tinted')
  ;['shadeBase','shadeAccent','shadeSoft','teal'].forEach(k=>shade.style.removeProperty('--'+k))
 }
}
function applyColor21(v=savedTint21()){
 const [h,s,l]=v,night=el.classList.contains('night'),d=(l-50)/50
 const shade=document.getElementById('shade20')
 clearColorVars21(shade)
 if(v.join(',')===defaultTint21().join(',')){el.removeAttribute('data-palette');return}
 el.dataset.palette='custom'
 const warm=Math.max(0,1-Math.abs(h-83)/85)
 const tone=(light,a=1,k=1)=>'hsla('+h+','+Math.round(s*k*(1-.34*warm))+'%,'+light+'%,'+a+')'
 if(glass21()){
  const vals={
   tintBase:tone(night?14+d*10:90+d*8,1,.68),
   tintWash:tone(night?17+d*10:91+d*7,.8,.7),tintLight:tone(night?79+d*5:30+d*4-warm*9,1,.85),
   tintPane:tone(night?24+d*12:90+d*8,.64,.63),tintSoft:tone(night?68:45,.13),
   tintEdge:tone(night?78:70,.35),tintWave:tone(night?26+d*9:72+d*8,1,night?.74:.47)
  }
  if(shade){
   shade.dataset.tinted='1'
   shade.style.setProperty('--shadeBase',tone(night?15+d*7:94+d*4,.96,.52))
   shade.style.setProperty('--shadeAccent',vals.tintLight)
   shade.style.setProperty('--shadeSoft',vals.tintSoft)
  }
  Object.keys(vals).forEach(k=>el.style.setProperty('--'+k,vals[k]))
  return
 }
 if(jesson21()){
  const mainS=Math.max(20,Math.round(s*(1-.18*warm)))
  const mainL=Math.round(Math.max(54,Math.min(76,58+d*14)))
  const main='hsl('+h+','+mainS+'%,'+mainL+'%)'
  const dark='hsl('+h+','+mainS+'%,'+Math.max(34,mainL-18)+'%)'
  const vals={
   'j-accent':main,tint:main,lit:main,accent:main,sea21:main,
   soft:'hsla('+h+','+mainS+'%,'+mainL+'%,0.14)',
   edge21:'hsla('+h+','+mainS+'%,'+mainL+'%,0.30)',
   hair:'hsla('+h+','+mainS+'%,'+mainL+'%,0.19)',
   'j-corner':'hsla('+h+','+mainS+'%,'+mainL+'%,0.90)',
   'j-glow':'hsla('+h+','+mainS+'%,'+mainL+'%,0.42)',
   'j-glow-soft':'hsla('+h+','+mainS+'%,'+mainL+'%,0.22)',
   'j-bg-glow':'hsla('+h+','+mainS+'%,48%,0.19)',
   'j-surface':'linear-gradient(152deg,hsla('+h+','+Math.round(mainS*0.42)+'%,14%,0.90) 0%,hsla('+h+','+Math.round(mainS*0.38)+'%,7%,0.95) 100%)',
   'j-btn-grad':'linear-gradient(135deg,'+main+' 0%,'+dark+' 100%)'
  }
  if(shade){
   shade.dataset.tinted='1'
   shade.style.setProperty('--teal',main)
   shade.style.setProperty('--shadeAccent',main)
  }
  Object.keys(vals).forEach(k=>el.style.setProperty('--'+k,vals[k]))
  return
 }
 // 经典主题自定义颜色
 const accent=tone(night?Math.round(74+d*8):Math.round(34+d*6-warm*6),1,.88)
 const vals={
  tint:accent,lit:accent,accent:accent,sea21:accent,
  soft:tone(night?66:46,.15,.85),
  edge21:tone(night?76:54,.30,.75),
  hair:tone(night?76:42,.18,.65),
  base21:tone(night?15+d*6:94+d*4,1,.45),
  glass21:'linear-gradient(125deg,'+tone(night?22+d*6:98,0.95,.42)+','+tone(night?14+d*5:92+d*3,0.93,.48)+')',
  surface21:'linear-gradient(125deg,'+tone(night?22+d*6:98,0.95,.42)+','+tone(night?14+d*5:92+d*3,0.93,.48)+')',
  wash:'linear-gradient(135deg,'+tone(night?14+d*5:95+d*3,1,.42)+','+tone(night?19+d*5:90+d*4,1,.50)+')'
 }
 if(shade){
  shade.dataset.tinted='1'
  shade.style.setProperty('--shadeBase',tone(night?16+d*6:95+d*3,.96,.48))
  shade.style.setProperty('--shadeAccent',accent)
  shade.style.setProperty('--shadeSoft',vals.soft)
 }
 Object.keys(vals).forEach(k=>el.style.setProperty('--'+k,vals[k]))
}

window.updateInfo24={state:'idle'}
function appVerText24(){
 if(deviceMusic&&VV.appVersion24){
  try{
   const v=JSON.parse(VV.appVersion24())
   if(v&&v.name)return String(v.name)
  }catch(e){}
 }
 return '1.0.2'
}
function updateBadge24(){
 const u=window.updateInfo24||{}
 if(u.state==='available')return '发现新版本 v'+esc(u.remoteName||u.tag||'')
 if(u.state==='downloading')return '下载中 '+(u.progress>=0?u.progress+'%':'…')
 if(u.state==='ready'||u.state==='need_permission')return '待安装 v'+esc(u.remoteName||'')
 return 'v'+appVerText24()
}
function closeUpdateModal24(){
 const m=document.getElementById('updateModal24')
 if(m)m.remove()
}
function renderUpdateModal24(){
 const u=window.updateInfo24||{}
 let box=document.getElementById('updateModal24')
 if(!box){
  box=document.createElement('div')
  box.id='updateModal24'
  el.appendChild(box)
 }
 const cur=u.currentName||appVerText24()
 const title=u.state==='available'?'发现新版本 v'+esc(u.remoteName||u.tag||'')
  :u.state==='downloading'?'正在下载更新…'
  :u.state==='ready'?'更新包已就绪'
  :u.state==='need_permission'?'需要安装权限'
  :u.state==='checking'?'正在检查更新…'
  :u.state==='up_to_date'?'已是最新版本'
  :u.state==='error'?'检查/更新未完成'
  :'Jesson桌面 软件更新'
 const sub=u.state==='available'?'当前 v'+esc(cur)+' → 最新 v'+esc(u.remoteName||u.tag||'')
  :u.state==='downloading'?(u.total>0?((u.loaded/1048576).toFixed(1)+' MB / '+(u.total/1048576).toFixed(1)+' MB'):'正在从 GitHub 下载安装包…')
  :u.message||('当前版本 v'+esc(cur)+' · GitHub 仓库 jesson1222/jesson-desktop')
 const notes=u.notes?'<div class="umNotes24">'+esc(u.notes)+'</div>':''
 const bar=u.state==='downloading'?'<div class="umBar24"><i style="width:'+Math.max(4,u.progress||0)+'%"></i></div>':''
 let btns=''
 if(u.state==='available'){
  btns=B('closeUpdateModal24()','稍后')+B('if(deviceMusic&&VV.downloadUpdate24)VV.downloadUpdate24();else toast("电脑预览 · 上车后点击即可下载安装")','立即更新','primary')
 }else if(u.state==='downloading'){
  btns=B('closeUpdateModal24()','后台下载')
 }else if(u.state==='ready'||u.state==='need_permission'){
  btns=B('closeUpdateModal24()','稍后')+B('if(deviceMusic&&VV.installUpdate24)VV.installUpdate24()','立即安装','primary')
 }else{
  btns=B('closeUpdateModal24()','关闭')+B('if(deviceMusic&&VV.checkUpdate24)VV.checkUpdate24(true);else{window.updateInfo24={state:"up_to_date",message:"电脑预览 · 上车后自动连接 GitHub Release 检查更新"};renderUpdateModal24()}','检查更新','primary')
 }
 box.innerHTML='<div class="umCard24" role="dialog" aria-modal="true" aria-label="软件更新"><h3>'+title+'</h3><p>'+sub+'</p>'+notes+bar+'<div class="umActs24">'+btns+'</div></div>'
}
function openUpdate24(){
 const u=window.updateInfo24||{}
 renderUpdateModal24()
 if(deviceMusic&&VV.checkUpdate24&&(u.state==='idle'||u.state==='up_to_date'||u.state==='error')){
  VV.checkUpdate24(true)
 }
}
window.updateState24=function(st){
 window.updateInfo24=Object.assign({},window.updateInfo24||{},st||{})
 if(page==='设置'&&tab===1)draw()
 const open=!!document.getElementById('updateModal24')
 if(st&&(st.state==='available'||st.state==='downloading'||st.state==='ready'||st.state==='need_permission'||open)){
  renderUpdateModal24()
 }
}
