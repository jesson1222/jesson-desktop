function vvModel21(slot){
 const render=(mode,x,y,w,h,d)=>'<svg class="vv'+mode+'" viewBox="'+[x,y,w,h].join(' ')+'" aria-hidden="true"><defs><clipPath id="vv'+slot+mode+'"><path d="'+d+'"/></clipPath></defs><image xlink:href="vv5-'+mode+'.png" width="1536" height="1024" clip-path="url(#vv'+slot+mode+')"/></svg>'
 const day=render('B',558,24,430,854,'M591 316L591 180Q596 99 654 61Q684 36 774 35Q864 36 894 61Q951 99 955 180L955 316Q978 333 977 371Q969 375 954 361L949 665Q947 789 914 824Q886 866 774 865Q662 866 632 824Q600 789 598 665L593 361Q578 375 569 371Q570 333 591 316Z')
 const night=render('F',1077,56,406,809,'M1109 337L1108 194Q1116 116 1177 87Q1212 67 1280 67Q1349 67 1383 87Q1444 116 1452 194L1451 337Q1472 355 1472 384Q1464 386 1451 376L1446 673Q1443 786 1414 818Q1387 857 1280 855Q1173 857 1146 818Q1117 786 1114 673L1109 376Q1096 386 1088 384Q1088 355 1109 337Z')
 return '<div class="vvModel" role="img" aria-label="VV5 车型示意">'+day+night+'</div>'
}
// Shanlan 1.0. All preview data stays on the desktop side of the bridge.
function pref21(k,v){try{return localStorage.getItem('sl.'+k)||v}catch(e){return v}}
function store21(k,v){try{if(v)localStorage.setItem('sl.'+k,v);else localStorage.removeItem('sl.'+k);return true}catch(e){toast('存储空间不足，原设置已保留');return false}}
function city21(){return deviceMusic&&VV.town21?VV.town21():pref21('town','长沙市')}
function area21(i){if(deviceMusic)VV.area21(i);else{store21('town','长沙市');draw()}}
function dest21(){return profile?'长沙市':pref21('dest','长沙市')}
function commute20(home){
 if(home&&profile)return launch(3)
 const name=dest21()==='长沙市'?'湖南省长沙市':dest21()
 if(!deviceMusic)return toast(home?'预览 · 使用高德收藏的家':'预览 · 导航至'+name)
 if(!VV.route21(home,name)){launch(3);toast('请在高德选择目的地')}
}
function saveDest21(){
 const input=get20('editPlace'),place=input.value.trim()
 if(place.length>60||!place)return toast('请填写常用目的地')
 if(!profile&&store21('dest',place)){input.blur();toast('常用地点已保存')}
}
const pin21=symbols21['map-pin']
function openCarGo24(){
 if(!deviceMusic)return toast('预览 · 打开 CarGo 手机互联（有线 / 无线）')
 if(VV.openCarGo24&&VV.openCarGo24())return
 toast('未检测到 CarGo（com.cargo.app），请先在车机安装')
}
function dashboard20(){
 return '<article class="main20">'+player()+
 '<div class="stack20"><div class="card nav20">'+B('launch(3)',I('navigation')+'<span id=route20>高德地图</span>'+I('chevron-right'),'map20')+
 '<div class="trip20">'+B('commute20(false)',pin21+'<span>'+esc(dest21())+'</span>')+B('commute20(true)',I(profile?'navigation':'house')+(profile?'地图':'回家'))+'</div></div>'+
 B('openCarGo24()',I('cargo')+'<span>CarGo 手机互联</span>'+I('chevron-right'),'card show20 cargo24')+'</div>'+
 '<button class="card auto20" aria-label="车辆信息" onclick="cabinTab16(0)">' +vvModel21('home')+'<span>剩余续航</span><div><b id=range20>—</b> km</div><div class=sensors><label>电压<strong id=volt21></strong></label><label>水温<strong id=cool21></strong></label></div></button></article>'
}
function metric21(i){
 let x=String(carValue16(carBasic16(i))).trim()
 if(!x||measure16(x,units[i])==='—')return null
 let v=parseFloat(x)
 if(!isFinite(v)||v<0&&i!==2||v===0&&[1,3,6,7].includes(i))return null
 return String(v)
}
function garageFinal(){
 const icon=i=>I(['gauge','rpm','water','battery'][[4,5,2,3].indexOf(i)])
 const col=idx=>'<div class=spec21>'+idx.map(i=>'<div id="line21_'+i+'">'+([4,5,2,3].includes(i)?icon(i):'')+'<span>'+(['剩余续航','平均油耗','水温','电瓶电压','车速','发动机转速','总里程','剩余油量'][i])+'</span><strong id=meter21_'+i+'>—</strong><small id=unit21_'+i+'></small></div>').join('')+'</div>'
 return '<div class="panel garage21"><div class=row><h2>WEY　VV5</h2><small id=carTime21></small>'+acBtn('返回','back()',I('x'))+'</div><div class=garageGrid>'+col([0,7,1,6])+'<div class=carPad>' +vvModel21('info')+'</div>'+col([4,5,2,3])+'</div></div>'
}
function paintMeters(){
 if(page==='车辆信息'&&cabin16.tab===0){
  setText('carTime21',previewCar?'车辆数据示例':lastPacket&&Date.now()-lastPacket<stale16?'上次更新　'+clockText(lastPacket):lastPacket?'数据已过期':'等待车辆数据')
  fields.forEach((k,i)=>{
   const val=metric21(i),row=get20('line21_'+i)
   if(!row)return
   row.hidden=val===null&&[1,6,7].includes(i)
   setText('meter21_'+i,val===null?'—':val);setText('unit21_'+i,val===null?'':units[i])
  })
 }
 if(page)return
 const metric=(i,u)=>{const x=metric21(i);return x===null?'—':x+u}
 setText('range20',metric(0,''))
 setText('volt21',metric(3,' V'));setText('cool21',metric(2,'°C'))
 if(window.jessonMeters)jessonMeters()
}
function homeData20(){
 paintMeters()
 if(page)return
 let route=''
 if(navAllowed20()&&!profile)route=previewCar?'800 米后右转':deviceMusic&&VV.route20?VV.route20():''
 setText('route20',route||'高德地图')
}
function paintHome20(){
 el.classList.toggle('ocean20',themeIndex20()===1)
 homeData20()
}
function finalPaint(){
 applyColor21()
 el.classList.toggle('glassCompact',glass21()&&!!el.querySelector('footer>.slim21'))

 el.classList.toggle('crystal',glass21());el.dataset.screen=page;el.dataset.layout=page?"":themes20[themeIndex20()]
 const wallpaper=page?'':savedPhoto()
 el.classList.toggle('photo21',!!wallpaper)
 if(wallpaper){if(!el.style.getPropertyValue('--image21'))el.style.setProperty('--image21','url("'+wallpaper+'")')}
 else el.style.removeProperty('--image21')
 if(page==='壁纸预览'&&get20('test21'))get20('test21').style.backgroundImage='url("'+pendingPhoto+'")'
 if(page==='设置'&&get20('yourPhoto')&&savedPhoto())get20('yourPhoto').style.backgroundImage='url("'+savedPhoto()+'")'
 if(page==='天气')paintWeather21()
 if(page==='车辆信息'&&cabin16.tab===1){
  const key=el.querySelector('.slim21')
  if(key){key.classList.add('selected');key.onclick=back;key.setAttribute('aria-label','收起空调')}
 }
 if(page==='连接自检')healthData21()
 const nightNow=on('夜间模式')
 if(deviceMusic&&VV.syncCarGoTheme24&&window._lastCarGoNight24!==nightNow){
  window._lastCarGoNight24=nightNow
  VV.syncCarGoTheme24(nightNow)
 }
 if(window.jessonPaint)jessonPaint()
}
setInterval(()=>{if(document.hidden)return;homeData20();if(page==='连接自检')healthData21()},2000)

let pendingPhoto=''
const cachedPhoto21=Object.create(null)
function savedPhoto(){if(profile)return '';const key=styleKey21('photo');if(key in cachedPhoto21)return cachedPhoto21[key];const s=pref21(key,'');return cachedPhoto21[key]= /^data:image\/jpeg;base64,[A-Za-z0-9+/=]+$/.test(s)?s:''}
function previewPhoto(data){
 if(profile||data.profile!==profile||!/^data:image\/jpeg;base64,[A-Za-z0-9+/=]+$/.test(data.src))return
 pendingPhoto=data.src;go('壁纸预览')
}
function choosePhoto(){
 if(profile)return
 if(deviceMusic){VV.wallpaper21(profile);return}
 const input=document.createElement('input')
 input.type='file';input.accept='image/jpeg,image/png,image/webp'
 input.onchange=()=>{
  const f=input.files[0]
  if(!f)return
  if(f.size>30*1024*1024)return toast('请使用 30 MB 以内的图片')
  const img=new Image(),url=URL.createObjectURL(f)
  img.onload=()=>{
   URL.revokeObjectURL(url)
   try{
    const canvas=document.createElement('canvas');canvas.width=1600;canvas.height=800
    const ctx=canvas.getContext('2d'),scale=Math.max(1600/img.width,800/img.height)
    ctx.fillStyle='#142237';ctx.fillRect(0,0,1600,800)
    ctx.drawImage(img,(1600-img.width*scale)/2,(800-img.height*scale)/2,img.width*scale,img.height*scale)
    previewPhoto({profile:0,src:canvas.toDataURL('image/jpeg',.86)})
   }catch(e){toast('图片读取失败，请换一张')}
  }
  img.onerror=()=>{URL.revokeObjectURL(url);toast('请使用 JPG、PNG 或 WebP 图片')}
  img.src=url
 }
 input.click()
}
function photoPage(){return '<div class=review21><div id=test21><b>08:26</b><span>长沙市　晴</span></div><div>'+B('back()','取消')+B('choosePhoto()','重选')+B('savePhoto()','设为壁纸','primary')+'</div></div>'}
function savePhoto(){if(!profile&&pendingPhoto&&store21(styleKey21('photo'),pendingPhoto)){cachedPhoto21[styleKey21('photo')]=pendingPhoto;go('');toast('壁纸已保存')}}
function restore21(){if(!profile&&store21(styleKey21('photo'),'')){cachedPhoto21[styleKey21('photo')]='';draw();toast('已恢复主题壁纸')}}

let preWeather21=null,weatherAt21=0
function forecast21(){
 if(!previewCar){
  if(page!=='天气'&&preWeather21&&Date.now()-weatherAt21<15000&&cityCheck16<=weatherAt21)return preWeather21
  try{weatherAt21=Date.now();return preWeather21=JSON.parse(VV.weatherDetails20())||{}}catch(e){return {}}
 }
 const t=new Date()
 return {town:city21(),code:[2,3,63,73,1,0,95,45][skyIndex20],temp:18,hi:22,lo:13,feel:17,humidity:64,wind:skyIndex20===4?32:10,at:t.getTime(),
 hours:[18,19,20,19,17,15].map((v,i)=>[('0'+((t.getHours()+i+1)%24)).slice(-2)+':00',v,[2,2,1,3,3,2][i],[10,15,10,25,30,15][i]]),
 days:[2,1,3,0,2].map((v,i)=>{let d=new Date(t);d.setDate(d.getDate()+i);return [(d.getMonth()+1)+'/'+d.getDate(),[13,14,12,11,13][i],[22,23,20,19,21][i],v]})}
}
function skyIcon21(code,wind,uid,night){
 if(code==null)return ''
 const kind=skyKind20(code,wind),s='sun'+uid,c='cloud'+uid
 const sun=night?'<path style="fill:#fff2bc" d="M42 7A23 23 0 1 0 68 36A23 23 0 0 1 42 7"/>':'<circle style="fill:url(#'+s+')" cx="40" cy="36" r="24"/>'
 const cloud='<path style="fill:url(#'+c+')" d="M18 56a13 13 0 0 1 2-26 21 21 0 0 1 41 4 11 11 0 0 1 0 22Z"/>'
 const extra={'雨':'M25 61l-4 9m20-9-4 9m20-9-4 9','雪':'M25 65h.1M40 69h.1M55 65h.1','雾':'M20 62h46M30 70h25','雷雨':'M42 52l-9 12h12l-8 11','大风':'M9 33h42a9 9 0 1 0-9-9M14 43h49a8 8 0 1 0-8-8M22 53h23a8 8 0 1 1-8 8'}
 return '<svg viewBox="0 0 80 80" aria-label="'+kind+'" style="stroke:none"><defs><radialGradient id="'+s+'" cx=".35" cy=".22" r=".8"><stop stop-color="#fffacb"/><stop offset=".45" stop-color="#ffda60"/><stop offset="1" stop-color="#ff8f18"/></radialGradient><linearGradient id="'+c+'" x2=".3" y2="1"><stop stop-color="#fff"/><stop offset="1" stop-color="'+(kind==='多云'?'#c0d0e5':'#7d98b9')+'"/></linearGradient></defs>'+(kind==='晴'?sun:kind==='大风'?'':(kind==='多云'?'<g transform="translate(-9 -8) scale(.88)">'+sun+'</g>':'')+cloud)+(extra[kind]?'<path d="'+extra[kind]+'" stroke="'+(kind==='雷雨'?'#ffb324':night?'#a6dfff':'#237ab8')+'" stroke-width="'+(kind==='雪'?6:4)+'" stroke-linecap="round" style="fill:none"/>':'')+'</svg>'
}
function sky20(outside,fallback){
 const sky=get20('sky20');if(!sky)return
 const d=forecast21(),kind=d.code==null?'':skyKind20(d.code,d.wind),night=on('夜间模式')
 if(sky.dataset.kind!==kind+night){sky.dataset.kind=kind+night;sky.innerHTML=skyIcon21(d.code,d.wind,'home',night)}
 setText('outside',kind?(d.town||city21())+'　'+d.temp+'° '+kind:fallback)
 setText('city18',(kind?d.lo+'° / '+d.hi+'°　':'')+(outside==='—'||!outside?'':'车外 '+outside))
}
function weatherRange21(d,a){
 const lo=Math.min(...d.days.map(v=>v[1])),span=Math.max(1,Math.max(...d.days.map(v=>v[2]))-lo)
 return '<i style="--span:'+Math.max(2,100*(a[2]-a[1])/span)+'%;--left:'+(100*(a[1]-lo)/span)+'%"></i>'
}
function weather20(){
 const d=forecast21(),t=temp16(carValue16('car.configure.outside_temp'))
 const button=B("jump(4)",I('settings-2')+' 城市','town21')
 if(d.code==null)return '<div class="sheet care"><h2>'+esc((deviceMusic&&VV.weatherNow())||'暂无预报')+'</h2><p>车外实测　'+esc(t)+'</p>'+button+B('if(deviceMusic)VV.refreshWeather21()','刷新')+'</div>'
 const stat=[['车外实测',t],['体感',d.feel+'°'],['湿度',d.humidity+'%'],['风速',d.wind+' km/h']]
 return '<div class=weather21><div class=wNow><div class=row><b>'+esc(d.town)+'</b>'+button+'</div><div class=wTemp>'+skyIcon21(d.code,d.wind,'now',on('夜间模式'))+'<strong>'+d.temp+'°</strong>'+skyKind20(d.code,d.wind)+'</div><div class=wStats>'+stat.map(a=>'<div>'+a[0]+'<b>'+esc(a[1])+'</b></div>').join('')+'</div></div><div class=wNext><div class=wHours>'+(d.hours||[]).map((a,i)=>'<div>'+esc(a[0])+skyIcon21(a[2],0,'h'+i,+a[0].slice(0,2)>=19||+a[0].slice(0,2)<6)+'<b>'+a[1]+'°</b><small>'+(a[3]>=0?'降水 '+a[3]+'%':'')+'</small></div>').join('')+'</div><div class=wDays>'+(d.days||[]).map((a,i)=>'<div><span>'+(['今天','明天','后天'][i]||esc(a[0]))+'</span>'+skyIcon21(a[3],0,'d'+i,false)+'<b>'+skyKind20(a[3],0)+'</b><label>'+a[1]+'°</label>'+weatherRange21(d,a)+'<strong>'+a[2]+'°</strong></div>').join('')+'</div></div></div>'
}
function paintWeather21(){
 const h=el.querySelector('.panel>.row small'),d=forecast21()
 if(h)h.textContent=previewCar?'示例预报':d.at?'Open-Meteo　'+clockText(d.at).slice(0,5)+(Date.now()-d.at>3600000?' · 缓存预报':' 更新'):''
}


