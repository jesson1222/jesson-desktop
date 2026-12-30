// Local launcher library. All native calls use a catalog token and an integer index.
// No app names from the package manager are interpreted as markup or actions.
const shelfUI=(()=>{
 const demos=[
  ['网易云音乐','com.netease.cloudmusic.iot','media','music',0],
  ['高德地图','com.autonavi.amapauto','nav','map',3],
  ['HGTV','com.hgtv.star','media','drama',6],
  ['原车媒体','com.ckx.media','media','radio',7,true],
  ['文件','com.android.documentsui','other','folder',-1,true],
  ['山岚读文','cn.vv5.reader','other','text',-1]
 ]
 const shapes={
  music:'<circle cx="16" cy="17" r="10"/><path d="M20 5c-6 0-4 7-2 10s0 7-4 6a4 4 0 0 1 1-8"/>',
  map:'<path fill="white" stroke="none" d="M4 15L28 4L17 28L14 18Z"/>',
  drama:'<path fill="white" stroke="none" d="M10 7L26 16L10 25Z"/>',
  radio:'<path d="M6 21V11M11 25V7M16 20V12M21 23V9M26 19V13"/>',
  bluetooth:'<path d="M8 9L22 22L15 28V4L22 10L8 23"/>',
  folder:'<path d="M4 25V8H13L17 12H28V25ZM4 15H28"/>',
  text:'<path d="M7 5H25V27H7ZM11 11H21M11 16H21M11 21H17"/>',
  store:'<path d="M6 11H26L28 27H4ZM11 14V9a5 5 0 0 1 10 0v5"/>',
  find:'<circle cx="14" cy="14" r="8"/><path d="M20 20L27 27"/>',
  sort:'<path d="M6 9H20M6 16H16M6 23H12M24 11V24L20 20M24 24L28 20"/>'
 }
 const icon=k=>symbols21[k]||'<svg viewBox="0 0 32 32" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">'+shapes[k]+'</svg>'
 const native=()=>deviceMusic&&typeof Shelf!=='undefined'
 let apps=[],store='',token=0,cycle=0,requestAt=0,query='',group='all',byDate=false,lastPage='',guest=-1
 let selected='',observer,loadSerial=0
 const root=()=>document.getElementById('shelfRoot')

 const notes={
  
  "com.beantechs.account": "管理车机账号登录。",
  "com.beantechs.accountservice": "为车机应用提供账号服务。",
  "com.beantechs.fotaService": "负责车机在线升级。",
  "com.beantechs.fotaui": "查看车机系统更新。",
  "com.beantechs.ime": "车机输入法。",
  "com.beantechs.iqiyi": "爱奇艺视频。",
  "com.beantechs.launcher": "原车桌面。",
  "com.beantechs.logmgrservice": "管理系统运行日志。",
  "com.beantechs.multinavimgrservice": "管理车机导航服务。",
  "com.beantechs.operatorcenter": "车机运营服务，具体功能待确认。",
  "com.beantechs.personalcenter": "查看个人账号和资料。",
  "com.beantechs.voiceprint": "管理语音声纹。",
  "com.beantechs.voiceprintservice": "为语音助手提供声纹服务。",
  "com.carocean.amap.aidl": "连接高德地图与车机服务。",
  "com.carocean.bluetooth": "使用蓝牙拨打和接听电话。",
  "com.carocean.can": "原车车辆控制与信息入口。",
  "com.carocean.life2": "原车车辆检测。",
  "com.carocean.mcuserver": "负责车机与车辆控制模块通信。",
  "com.carocean.mcuupgrade": "控制模块升级工具。",
  "com.carocean.rearcamera": "显示倒车影像。",
  "com.carocean.txvoiceadapter": "连接腾讯语音与车机功能。",
  "com.cargo.app": "CarGo 手机互联（支持有线与无线投屏）。",
  "com.minilauncher": "查看车辆信息。",
  "com.tencent.wecarspeech.gaodeagent": "连接腾讯语音与高德导航。"
,

  'com.android.settings':'调整安卓系统的网络、显示和应用权限。',
  'com.ckx.system.settings':'打开原车系统设置，调整车机选项。',
  'com.android.documentsui':'浏览本机和外接存储中的文件。',
  'com.android.packageinstaller':'负责安装和卸载安卓应用。',
  'com.android.systemui':'负责安卓状态栏、通知和系统导航。',
  'com.android.vending':'浏览、安装和更新 Google Play 应用。',
  'com.android.bluetooth':'管理蓝牙设备连接和数据传输。',
  'com.android.webview':'让其他应用在内部显示网页。',
  'com.google.android.webview':'让其他应用在内部显示网页。',
  'com.android.providers.downloads.ui':'查看已下载的文件和下载任务。',
  'com.android.browser':'打开网页和浏览网站。',
  'com.android.gallery3d':'浏览本机照片和视频。',
  'com.android.deskclock':'查看时间、设置闹钟和计时。',
  'com.android.calculator2':'进行日常数字计算。',
  'com.android.soundrecorder':'录制和查看音频。',
  'com.android.launcher3':'安卓系统桌面，用于打开应用。',
  'com.android.shell':'供系统调试工具执行命令。',
  'com.android.inputmethod.latin':'提供屏幕键盘和文字输入。'
 }
 const tips=[
  [/^(车辆信息|Car Info|Vehicle Info)$/i,'查看原车提供的车辆状态和相关信息。','car'],
  [/^(高德|amap|autonavi) *agent$/i,'高德导航的辅助组件，具体联动功能取决于车机版本。','navigation'],
  [/^(高德地图|amap)/i,'搜索地点、规划路线并开始导航。'],
  [/^(蓝牙音乐|BT Music|Bluetooth Music)$/i,'播放已连接手机上的音乐。'],
  [/^(蓝牙短信|BT SMS)$/i,'查看通过蓝牙同步的手机短信。'],
  [/^(网易云音乐|原车媒体|腾讯爱趣听)/,'浏览和播放音乐等音频内容。'],
  [/^(红果短剧|HGTV)$/i,'浏览和播放短剧。'],
  [/^(设置|Settings)$/i,'查看和调整设备设置。'],
  [/^(File Manager|Files|文件|文件管理器)$/i,'浏览和管理设备中的文件。'],
  [/^(System UI|SystemUI)$/i,'显示系统状态栏、通知和导航控件。'],
  [/^(Bluetooth|蓝牙)$/i,'配对手机和管理蓝牙连接。'],
  [/^(Downloads|Download Manager)$/i,'查看或管理下载任务。'],
  [/^(Gallery|Photos)$/i,'浏览设备中的图片和视频。'],
  [/^(Browser|Chrome)$/i,'浏览网页。'],
  [/^(GPS Test|GPS Status)$/i,'查看卫星信号和定位状态。'],
  [/^(Radio|FM Radio)$/i,'收听广播电台。'],
  [/^(DVR|Dash Cam)$/i,'行车记录仪入口，功能取决于车辆配置。'],
  [/^(OTA|System Update|FOTA)$/i,'检查和管理系统更新。'],
  [/^(Factory Settings|Factory Mode|EngineerMode)$/i,'供维修人员调试设备，修改参数可能影响原车功能。'],
  [/^山岚按键检测/,'记录车机收到的实体按键事件。'],
  [/^山岚图形检测/,'测试车机显示效果和图形性能。'],
  [/^山岚(读文|阅读)/,'打开并阅读文档。'],
  [/^叮当语音/,'通过语音操作车机功能。'],
  [/^快启动/,'查找并打开应用或其功能页面。']
 ]
 const tip=a=>tips.find(t=>t[0].test(name(a).trim()))
 function fallback(a){
  const t=tip(a),k=t&&t[2]||(a.group==='nav'?'navigation':a.group==='media'?'music-2':'layout-grid')
  return '<span class="shelfLogo unifiedMark s-'+a.group+'">'+symbols21[k]+'</span>'
 }
 // Sample the launcher template only once per package during this session.
 const defaults=new Map()
 function template(img,key){
  if(defaults.has(key))return defaults.get(key)
  const c=document.createElement('canvas');c.width=c.height=32
  const ctx=c.getContext('2d');ctx.drawImage(img,0,0,32,32)
  const d=ctx.getImageData(0,0,32,32).data
  let green=0,head=0,below=0,opaque=0
  for(let i=0;i<1024;i++){
   const x=i%32,y=i>>5,j=i*4,r=d[j],g=d[j+1],b=d[j+2]
   if(d[j+3]<110)continue
   opaque++
   if(g>75&&g>r+44&&b>r+25&&g>=b-12)green++
   if(r>192&&g>192&&b>192&&x>=11&&x<=20){
    if(y>=14&&y<=17)head++
    if(y>=21&&y<=24)below++
   }
  }
  const match=!opaque||(green>240&&green>opaque*.55&&head>=26&&below<6)
  defaults.set(key,match);return match
 }
 let hold,blocked,hideTimer
 function cancel(){if(hold)clearTimeout(hold.timer);hold=null}
 function dismiss(){clearTimeout(hideTimer);const n=document.getElementById('shelfNote');if(n)n.remove()}
 function explain(btn){
  const id=+btn.dataset.id,a=id===-1?{title:'蓝牙音乐',pkg:'bluetooth'}:apps[id]
  if(!a||!btn.isConnected)return
  dismiss()
  const n=document.createElement('div'),t=tip(a)
  n.id='shelfNote';n.setAttribute('role','status')
  const text=notes[a.pkg]||(t&&t[1])||({nav:'导航类应用，具体功能待确认。',media:'影音类应用，具体功能待确认。'}[a.group])||(a.system?'原车系统应用，具体用途待确认。':'暂未确认该应用的用途。')
  n.innerHTML=mark(a)+'<div><b>'+esc(name(a))+'</b><p>'+esc(text)+'</p>'+(!t&&!notes[a.pkg]?'<small>'+esc(a.pkg)+'</small>':'')+'</div>'
  const rect=root().getBoundingClientRect(),item=btn.getBoundingClientRect()
  if(item.bottom>rect.top+rect.height*.65){n.style.top='0';n.style.bottom='auto'}
  root().appendChild(n);hideTimer=setTimeout(dismiss,5500)
 }
 document.addEventListener('pointerdown',e=>{
  cancel();blocked=null;dismiss()
  const b=e.target.closest('#shelfRoot .shelfItem')
  if(!b||e.button!==0||!e.isPrimary)return
  hold={x:e.clientX,y:e.clientY,id:e.pointerId,b,timer:setTimeout(()=>{blocked=b;explain(b);cancel()},550)}
 },true)
 document.addEventListener('pointermove',e=>{
  if(hold&&e.pointerId===hold.id&&Math.hypot(e.clientX-hold.x,e.clientY-hold.y)>10)cancel()
 },true)
 ;['pointerup','pointercancel','scroll'].forEach(k=>document.addEventListener(k,cancel,true))
 window.addEventListener('blur',cancel)
 document.addEventListener('contextmenu',e=>{if(e.target.closest('#shelfRoot .shelfItem'))e.preventDefault()},true)
 document.addEventListener('click',e=>{
  if(blocked&&blocked.contains(e.target)){e.preventDefault();e.stopImmediatePropagation();blocked=null}
 },true)
 document.addEventListener('keydown',e=>{blocked=null;if(e.key==='Escape')dismiss()},true)
 function mark(a){
  const match=tip(a);if(match&&match[2])return fallback(a)
  const glass=document.getElementById('screenView').classList.contains('crystal')
  const brand=glass && (demos.find(d=>d[1]===a.pkg)||[])[3]
  const art=brand || (glass && a.pkg==='com.carocean.bluetooth'?'bluetooth':a.art)
  if(glass && ['music','map','drama','bluetooth','radio','folder'].includes(art)){
   const glyph=({music:'music-2',map:'navigation',drama:'play'})[art]||art
   return '<span class="shelfLogo s-'+art+' glassMark">'+(symbols21[glyph]||icon(art))+'</span>'
  }
  return '<span class="shelfLogo s-'+(art||a.group)+'" data-entry="'+a.id+'">'+(art?icon(art):symbols21['layout-grid'])+'</span>'
 }
 function demosForDriver(){
  return demos.filter((a,i)=>!profile||i<4).map((a,i)=>({title:a[0],pkg:a[1],group:a[2],art:a[3],link:a[4],system:!!a[5],id:i,installed:i,version:a[4]===6?'1.4.3':''}))
 }
 function name(a){return a.pkg==='com.hgtv.star'?'红果短剧':a.pkg==='com.carocean.bluetooth'?'蓝牙音乐':a.title}
 function tag(a){return /^com\.autonavi\.amapaut[op]$/.test(a.pkg)&&a.version?esc(String(a.version).split('.').slice(0,2).join('.')):a.pkg==='com.hgtv.star'?'HGTV':a.pkg==='com.quark.yun.tv'?'电视版':''}
 function results(){
  const q=query.trim().toLowerCase()
  const catalog=apps.slice()
  if(page==='应用'&&!apps.some(a=>name(a)==='蓝牙音乐'))catalog.push({id:-1,title:'蓝牙音乐',pkg:'bluetooth',group:'media',art:'bluetooth',installed:0})
  const rows=catalog.filter(a=>(group==='all'||group==='mine'&&!a.system||group==='os'&&a.system||group===a.group)&&
    (name(a)+' '+a.title+' '+a.pkg).toLowerCase().includes(q))
  return byDate?rows.sort((a,b)=>b.installed-a.installed):rows
 }
 function labels(){
  const side=page==='应用市场'
  const choices=side?[['all','全部'],['mine','自行安装'],['os','系统预装']]:[['all','全部'],['media','影音'],['nav','导航'],['other','其他']]
  return choices.map(([id,label])=>B("shelfUI.filter('"+id+"')",label,group===id?'sActive':'')).join('')
 }
 function footerStore(){
  return B("shelfUI.market()",icon('store')+'应用市场','shelfShop')
 }
 function content(){
  const side=page==='应用市场'
  if(profile&&side)return '<div class="shelfEmpty">访客模式下无法管理应用</div>'
  if(guest!==profile){apps=[];store='';token=0}
  if(guest!==profile||lastPage!==page){query='';group='all';selected='';byDate=false}
  guest=profile;lastPage=page
  const id=++cycle
  setTimeout(()=>{if(id===cycle&&root())load()},0)
  return '<div id="shelfRoot"><div class="shelfTools"><nav>'+labels()+'</nav>'+
   '<label>'+icon('find')+'<input type="search" placeholder="搜索应用" aria-label="搜索应用" maxlength="48" oninput="shelfUI.search(this.value)"></label>'+
   B('shelfUI.sort()',icon('sort')+'<span>最近安装</span>','shelfSort')+
   (side?B('systemPage(1)','系统管理','shelfManage'):profile?'':footerStore())+
   '</div><div class="shelfLower"><div class="shelfList'+(side?' sCompact':'')+'"><div class="shelfEmpty">读取应用中…</div></div>'+
   (side?'<div class="shelfSide"></div>':'')+'</div></div>'
 }
 function load(){
  const r=root();if(!r)return
  const id=++cycle
  requestAt=Date.now()
  r.querySelector('input').value=query
  if(!native()){
   apps=deviceMusic?[]:demosForDriver();store=''
   drawList()
   return
  }
  function failure(){
   if(!root())return
   apps=[];store='';drawList()
   r.querySelector('.shelfList').innerHTML='<div class="shelfEmpty">读取应用失败　'+B('shelfUI.reload()','重试')+'</div>'
  }
  try{token=Shelf.scan(!!profile)}catch(e){return failure()}
  function poll(){
   if(cycle!==id||r!==root())return
   try{
    const raw=Shelf.read(token)
    if(!raw&&Date.now()-requestAt<9000)return setTimeout(poll,100)
    const catalog=JSON.parse(raw)
    if(!catalog||!Array.isArray(catalog.items))return failure()
    apps=catalog.items.map((a,i)=>Object.assign(a,{id:i}))
    store=catalog.store||''
    drawList()
   }catch(e){failure()}
  }
  poll()
 }
 function paintIcons(){
  if(!native()||!root())return
  const serial=++loadSerial
  if(observer)observer.disconnect()
  const queue=[]
  let active=false
  function next(){
   if(serial!==loadSerial||!root())return
   const node=queue.shift()
   if(node&&node.isConnected){
    try{
     const png=Shelf.icon(token,+node.dataset.entry)
     if(png==='pending'){
      if(!node.wait22)node.wait22=Date.now()
      if(Date.now()-node.wait22<8000)queue.push(node)
      setTimeout(next,35)
      return
     }
     if(png){
      const img=new Image(),a=apps[+node.dataset.entry];img.alt='';img.onload=()=>{
      if(!node.isConnected||serial!==loadSerial)return
      try{if(template(img,a.pkg))return}catch(ignore){}
      node.textContent='';node.appendChild(img);node.classList.add('realLogo')
      };img.src='data:image/png;base64,'+png
     }
    }catch(e){}
   }
   if(queue.length)requestAnimationFrame(next);else active=false
  }
  function request(node){queue.push(node);if(!active){active=true;requestAnimationFrame(next)}}
  if(typeof IntersectionObserver==='function'){
   observer=new IntersectionObserver(entries=>entries.forEach(e=>{
    if(serial!==loadSerial)return
    if(!e.target.isConnected||e.isIntersecting)observer.unobserve(e.target)
    if(e.isIntersecting)request(e.target)
   }))
  }
  root().querySelectorAll('.shelfLogo:not(.realLogo):not(.glassMark)').forEach(n=>{if(+n.dataset.entry>=0)observer?observer.observe(n):request(n)})
 }
 function drawList(){
  const r=root();if(!r)return
  cancel();dismiss()
  const rows=results(),side=page==='应用市场',target=r.querySelector('.shelfList')
  r.querySelector('nav').innerHTML=labels()
  r.querySelector('.shelfSort').classList.toggle('sActive',byDate)
  if(!rows.some(a=>a.pkg===selected))selected=side&&rows.length?rows[0].pkg:''
  target.innerHTML=rows.length?rows.map(a=>B('shelfUI.pick('+a.id+')',mark(a)+'<span class="shelfName">'+esc(name(a))+
    (tag(a)?'<small>'+tag(a)+'</small>':'')+'</span>','shelfItem'+(selected===a.pkg?' sChosen':'' )).replace('<button','<button data-id="'+a.id+'"')).join(''):
    '<div class="shelfEmpty">'+(query?'未找到匹配的应用':'暂无应用')+'</div>'
  target.scrollTop=0
  if(side)detail(rows.find(a=>a.pkg===selected))
  paintIcons()
 }
 function detail(a){
  const r=root().querySelector('.shelfSide')
  const mb=a&&a.size?Math.max(.1,a.size/1048576).toFixed(1)+' MB':''
  const meta=a?[a.version?'版本 '+esc(a.version):'',mb?'安装包 '+mb:'',a.system?'系统预装':'自行安装'].filter(Boolean).join('　'):''
  r.innerHTML='<div class="shelfStore"><b>'+icon('store')+(store?esc(store):'安装应用')+'</b>'+
   (store?B("shelfUI.browse()","浏览与下载","shelfShop"):'')+B("openFiles()","U 盘文件","shelfManage")+'</div>'+
   (store?'':'<small class="storeHint">'+(deviceMusic?'未发现独立应用商店，可从 U 盘选择安装包':'电脑预览 · 车机将检测已安装商店')+'</small>')+
   (a?'<div class="shelfDetail">'+mark(a)+'<div><b>'+esc(name(a))+'</b><small>'+esc(a.title===name(a)?a.pkg:a.title+' · '+a.pkg)+'</small></div></div>'+
   '<small class="shelfMeta">'+meta+'</small><div class="shelfActions">'+B('shelfUI.open('+a.id+',false)','打开','shelfShop')+
    B('shelfUI.open('+a.id+',true)',a.system?'应用信息':'详情与卸载','shelfManage')+'</div>':'')
 }
 function launchApp(i,info){
  const a=apps[i];if(!a||!root()||profile&&info)return
  if(!native())return info?toast('预览 · 在系统详情中管理应用'):a.link>=0?launch(a.link):toast('预览 · '+a.title)
  if(!Shelf.launch(token,i,info)){toast(info?'无法打开应用详情':'未能打开，请确认应用状态');load()}
 }
 window.addEventListener('focus',()=>{if(root()&&native()&&Date.now()-requestAt>1000)load()})
 document.addEventListener('visibilitychange',()=>{if(!document.hidden&&root()&&native()&&Date.now()-requestAt>1000)load()})
 return {content,reload:load,filter(id){group=id;drawList()},sort(){byDate=!byDate;drawList()},search(value){query=value;drawList()},
  market(){if(!profile)go('应用市场')},browse(){if(!profile&&native()&&!Shelf.market(token)){toast('无法打开应用商店');load()}},
  open:launchApp,pick(i){
   if(page==='应用'&&(i===-1||apps[i]&&apps[i].pkg==='com.carocean.bluetooth'))return bluetooth20()
   if(page!=='应用市场')return launchApp(i,false)
   if(profile||!apps[i])return
   selected=apps[i].pkg
   root().querySelectorAll('.shelfItem').forEach(n=>n.classList.toggle('sChosen',+n.dataset.id===i))
   detail(apps[i]);paintIcons()
  }}
})()
function apps20(){return shelfUI.content()}
function openMarket20(){shelfUI.market()}

