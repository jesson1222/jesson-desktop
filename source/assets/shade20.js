const shade20=document.createElement('div')
shade20.id='shade20'
shade20.hidden=true
shade20.setAttribute('role','dialog')
shade20.setAttribute('aria-label','下拉快捷栏')
shade20.setAttribute('aria-modal','true')
document.body.appendChild(shade20)
const get20=id=>document.getElementById(id)
let prevFocus20=null,cleanTimer20=0
function position20(){
 const r=el.getBoundingClientRect()
 Object.assign(shade20.style,{left:r.left+'px',top:r.top+'px',width:r.width+'px',height:r.height+'px'})
}
window.addEventListener('resize',position20)
function shadeButton20(id,name,icon,act){
 return '<button id="'+id+'" aria-label="'+name+'" onclick="'+act+'">'+icon+'<span>'+name+'</span></button>'
}
function showShade20(dragging=false){
 if(!shade20.hidden)return
 prevFocus20=document.activeElement
 const s=shadeButton20
 const broom=symbols21.broom
 shade20.innerHTML='<div class=veil onclick="hideShade20()"></div><div id=tray20>'+
 '<div class=row20>'+s('wifi20','Wi-Fi',I('wifi'),'closeAction20(0)')+s('pair20','蓝牙配对',I('bluetooth'),'closeAction20(1)')+s('hot20','热点设置',I('radio'),'closeAction20(2)')+s('mode20','切换外观','','switchNight20()')+s('clear20','清理后台',broom,'clean20()')+'</div>'+
 '<div class=light20>'+I('sun')+'<span>Jesson 亮度</span><input id=brightness20 aria-label="Jesson 亮度" type=range min=15 max=100><output id=value20></output><button id=follow20 onclick="follow20()">跟随系统</button></div>'+
 '<button id=handle20 aria-label="收起快捷栏" onclick="hideShade20()"></button><span role=status id=notice20></span></div>'
 shade20.hidden=false;position20();el.classList.add('shadeBlocked');el.setAttribute('aria-hidden','true');el.inert=true
 placeWidget();syncShade20()
 const slider=get20('brightness20')
 slider.value=Math.max(15,level[0])
 slider.oninput=()=>{customLight20=true;level[0]=+slider.value;light();brightnessLabel20()}
 slider.onchange=savePrefs;brightnessLabel20()
 if(!dragging)get20('handle20').focus({preventScroll:true})
}
function syncShade20(){
 if(shade20.hidden)return
 shade20.classList.toggle('night',on('夜间模式'))
 get20('mode20').innerHTML=I(on('夜间模式')?'sun':'moon')+'<span>'+(on('夜间模式')?'切到日间':'切到夜间')+'</span>'
 const n=deviceMusic?VV.status():(link20.wifi?2:0)|(link20.paired?1:0)
 get20('wifi20').classList.toggle('current',!!(n&2))
 get20('pair20').classList.toggle('current',!!(n&1))
 get20('wifi20').querySelector('span').textContent=n&2?'Wi-Fi 已连接':'连接 Wi-Fi'
 get20('pair20').querySelector('span').textContent=n&1?(deviceMusic?'蓝牙已开启':'蓝牙已连接'):'蓝牙配对'
}
function follow20(){customLight20=false;level[0]=70;get20('brightness20').value=70;light();savePrefs();brightnessLabel20()}
function brightnessLabel20(){
 const v=get20('brightness20').value
 get20('brightness20').style.setProperty('--pct',((v-15)/85*100)+'%')
 get20('value20').textContent=customLight20?v+'%':''
 get20('follow20').classList.toggle('system',!customLight20)
 get20('follow20').setAttribute('aria-pressed',!customLight20)
}
function manual20(night){
 followLamp20=false
 if(on('夜间模式')!==night)switchNight20()
 savePrefs();draw()
}
function switchNight20(auto=false){
 if(!auto)followLamp20=false
 const night=on('夜间模式')
 flags=night?flags.filter(k=>k!=='夜间模式'):flags.concat('夜间模式')
 el.classList.toggle('night',!night);savePrefs();syncShade20()
 if(get20('cab21'))get20('cab21').classList.toggle('day',night)
 if(!page)paintOutside16()
 else if(page==='天气')draw()
 el.querySelectorAll('.modes20 button').forEach((b,i)=>b.classList.toggle('active',i===(followLamp20?0:night?1:2)))
 const btn=el.querySelector('footer [aria-label="日夜模式"]')
 if(btn)btn.innerHTML=I(night?'moon':'sun')+'<span class=caption>日夜模式</span>'

}
function hideShade20(){
 if(shade20.hidden)return
 shade20.hidden=true;el.inert=false;el.classList.remove('shadeBlocked');el.removeAttribute('aria-hidden')
 clearTimeout(cleanTimer20);placeWidget()
 if(prevFocus20&&prevFocus20.isConnected)prevFocus20.focus({preventScroll:true})
 prevFocus20=null
}
function closeAction20(i){
 hideShade20()
 settings20(i)
}
function clean20(){
 if(!deviceMusic)return cleanResult20('模拟清理 · 保留导航和正在播放的应用')
 get20('clear20').disabled=true
 cleanTimer20=setTimeout(()=>cleanResult20('未收到系统结果'),4500)
 VV.cleanIdle20()
}
function cleanResult20(msg){
 if(shade20.hidden)return
 clearTimeout(cleanTimer20);get20('clear20').disabled=false;get20('notice20').textContent=msg
}
function brightness20(){
 if(deviceMusic&&VV.windowBrightness20){
  el.style.filter='';VV.windowBrightness20(customLight20?Math.max(15,Math.round(level[0])):-1);return
 }
 const value=customLight20?'brightness('+(0.25+Math.max(15,level[0])*.0075)+')':''
 el.style.filter=value;shade20.style.filter=value
}
;(function(){
 let g=null,blocked=false
 function reset(cancel=true){
  const dismiss=cancel&&g&&g.started
  g=null
  const t=get20('tray20')
  if(t){t.style.transform='';shade20.querySelector('.veil').style.opacity=''}
  if(dismiss)hideShade20()
 }
 window.addEventListener('blur',reset)
 window.addEventListener('pointercancel',reset,true)
 window.addEventListener('pointerdown',e=>{
  blocked=false
  if(!e.isPrimary||e.button!==0){reset();return}
  if(e.target.closest('input,textarea,select,.sharedText,[data-zone],.fan18'))return
  const r=el.getBoundingClientRect(),up=!shade20.hidden
  if(up&&!shade20.contains(e.target)||!up&&!el.contains(e.target))return
  const top=e.clientY-r.top<r.height*.135
  if(!up&&!top&&page!=='正在播放')return
  g={id:e.pointerId,x:e.clientX,y:e.clientY,h:r.height,up,player:!up&&!top}
 },true)
 function travel(e){
  if(!g||g.id!==e.pointerId)return
  const d=(e.clientY-g.y)*(g.up?-1:1),cross=Math.abs(e.clientX-g.x)
  if(!g.dragging&&(d< -8||cross>Math.max(10,d))){reset();return}
  if(d>g.h*.025){blocked=true;g.dragging=true}
  if(g.dragging&&!g.player){
   if(!g.up&&!g.started){g.started=true;showShade20(true)}
   const t=get20('tray20')
   const offset=Math.min(t.offsetHeight,Math.max(0,g.up?d:t.offsetHeight-d))
   t.style.transform='translateY(-'+offset+'px)'
   shade20.querySelector('.veil').style.opacity=1-offset/t.offsetHeight
  }
  return d
 }
 window.addEventListener('pointermove',travel,true)
 window.addEventListener('pointerup',e=>{
  const d=travel(e)
  if(!g)return
  const {h,up,player,started}=g;reset(false)
  if(d>h*(player ? .22 : .09)){
   if(up)hideShade20()
   else if(player)back()
   else if(!started)showShade20()
  }else if(started)hideShade20()
 },true)
 window.addEventListener('click',e=>{if(blocked&&e.detail){e.preventDefault();e.stopImmediatePropagation();blocked=false}},true)
 window.addEventListener('keydown',e=>{
  if(shade20.hidden)return
  if(e.key==='Escape'){e.preventDefault();e.stopImmediatePropagation();hideShade20()}
  if(e.key==='Tab'){
   const list=Array.from(shade20.querySelectorAll('button:enabled,input'))
   const at=list.indexOf(document.activeElement)
   e.preventDefault();list[(at+(e.shiftKey?-1:1)+list.length)%list.length].focus()
  }
 },true)
})()
