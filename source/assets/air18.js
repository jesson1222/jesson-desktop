function airDock18(){
 const zone=(n,title)=>'<button data-zone="'+n+'" class="zone18" aria-label="'+title+'温度，上下滑动调节，轻触打开空调" onclick="cabinTab16(1)"><span id="zone18_'+(n*2)+'">—</span></button>'
 return '<div class="deck18">'+zone(0,'左侧')+'<button class="fan18" data-zone=2 aria-label="风量，左右滑动调节，轻触打开空调" onclick="cabinTab16(1)">'+I('fan')+'<b id=fan18>—</b></button>'+zone(1,'右侧')+'</div>'
}
function airPanel18(){return '<div id="cab21"></div>'}
function overview18(){
 const order=[0,7,1,3,2,6,4,5]
 return '<div class="road18">'+order.map(i=>'<div><span>'+labels[i]+'</span><b id=basic16_'+i+'>—</b>'+(i===0?'<div class=ridge18><svg viewBox="0 0 400 120" preserveAspectRatio="none"><path fill="#c1fbf126" d="M0 99L92 60L127 70L224 19L251 38L287 23L400 80V120H0Z"/><path fill="#12374b59" d="M0 114L152 80L202 89L300 49L400 79V120H0Z"/><path fill="none" stroke="#d3fff8a3" stroke-width="2" d="M0 100L92 61L127 71L224 20L251 39L287 24L400 81"/></svg></div>':'')+'</div>').join('')+'</div>'
}
function paint18(){if(real)air21.paint()}
function tick18(){
 if(!real)return
 paint18()
 if(deviceMusic&&Date.now()-cabin16.ask>30000&&cabin16.connected&&(!page||page!=='车辆信息')){
  cabin16.ask=Date.now();VV.vehicleRefresh()
 }
}

// Only explicit user gestures dispatch requests. Live colors and numbers always come from the car.
const air21=(()=>{
 const key='vv5.scenes.21', dirs=['关闭','前窗','面部','面和前窗','脚部','脚和前窗','面和脚','全部']
 let host=null,choice=null,snapshot='',touch=null
 const $=id=>host.querySelector('#'+id)
 const template="<div class=airtop>\n<div class=wing><div id=l class=airtrack><i><span></span></i></div><div class=pair><div id=lv class=airtemp></div><div class=airrow id=ls></div></div></div>\n<div><div id=flowbody></div><div id=fanrow><button id=minus></button><div id=rail></div><button id=plus></button><span id=fan></span></div></div>\n<div class=\"wing right\"><div id=r class=airtrack><i><span></span></i></div><div class=pair><div id=rv class=airtemp></div><div class=airrow id=rs></div></div></div>\n</div>\n<div id=strip></div><div id=grid></div>\n<div id=sheet hidden><header><h1>编辑组合</h1><nav><button id=done>返回</button></nav></header>\n<div id=edit><div class=airrow><select id=slot></select><input id=scenename maxlength=7 placeholder=\"输入名称\"><button id=capture>载入当前空调状态</button></div><p id=editcaption></p><div id=opts></div><div class=airrow><button id=original>还原此场景默认值</button><button id=save class=on>保存组合</button></div></div></div><div id=pick hidden><div id=pickbox></div></div>"







const defaults=[['极速降温',{l:16,r:16,f:7,a:true,t:-3}],['极速升温',{l:32,r:32}],['抽烟模式',{f:4,c:false}],['长途舒适',{l:32,r:32,f:1,d:5,t:3,v:3,c:true}],['长途舒适',{l:16,r:16,f:2,d:3,t:-3,c:true,a:true}],['雨天去雾',{f:5,d:1,a:true,c:false,h:true}]]
const en=['RAPID COOL','RAPID HEAT','FRESH AIR','LONG DRIVE','LONG DRIVE','DEFOG']
const initial={l:23.5,r:24,f:3,d:6,a:true,c:false,s:false,u:false,h:false,t:0,v:0}

let presets=defaults.slice(),x=Object.assign({},initial),old=null,active=-1,drag=null,draft
let linked=false, undoTarget=null
const valid=(k,v)=>['l','r'].includes(k)?Number.isInteger(v*2)&&v>=16&&v<=32:
 k==='f'?Number.isInteger(v)&&v>=1&&v<=7:k==='d'?Number.isInteger(v)&&v>=0&&v<=7:
 ['v','t'].includes(k)?Number.isInteger(v)&&v>=(k==='v'?0:-3)&&v<=3:['a','c','s','h','u'].includes(k)&&typeof v==='boolean'
try{
 const v=JSON.parse(localStorage.getItem(key))
 if(Array.isArray(v))v.forEach((item,i)=>{
  if(Array.isArray(item)&&item[1]&&item[1].v<0){delete item[1].v;}
 })
 if(Array.isArray(v)&&v.length===6 && v.every(item=>Array.isArray(item)&&typeof item[0]==='string'&&item[0].length<=7&&item[0]&&item[1]&&Object.keys(item[1]).every(k=>valid(k,item[1][k]))))presets=v
}catch(e){}

function seatLevels236(){
 return ["car.comfort_setting.driver_seat_heating_level","car.comfort_setting.driver_seat_ventilation_level","car.comfort_setting.passenger_seat_heating_level"].map(id=>{
  const value=carValue16(id)
  return cabin16.connected&&/^[0-3](?:\.0+)?$/.test(value)?Number(value):null
 })
}
function read(){
 if(!deviceMusic)return x
 function num(i,k){const n=parseFloat(climateValue16(i));return valid(k,n)?n:null}
 function flag(i){const value=climateValue16(i);return value==='开启'?true:value==='关闭'?false:null}
 const c=cycle16(),flow=climateValue16(6)
 const rawDir=['','前窗','面部','','脚部','脚和前窗','面和脚'].indexOf(flow)
 const l=num(0,'l'),r=num(1,'r')
 if(l===null||r===null)linked=false
 return {l,r,f:num(2,'f'),d:rawDir>0?rawDir:flag(7)===true?1:null,a:flag(4),c:c==='内循环'?true:c==='外循环'?false:null,u:flag(5),h:null,s:linked,t:null,v:null,levels236:seatLevels236()}
}
function paint(){
 const h=document.getElementById('cab21')
 if(h!==host){
  host=h;drag=null;choice=null;touch=null;snapshot=''
  if(host)mount()
 }
 const live=read()
 setText('zone18_0',live.l===null?'—':live.l.toFixed(1)+'°')
 setText('zone18_2',live.r===null?'—':live.r.toFixed(1)+'°')
 setText('fan18',!deviceMusic&&glass21()&&live.power===false?'0':live.f===null?'—':String(live.f))
 if(drag||touch)return
 x=live
 if(!host)return
 const now=JSON.stringify(live)
 if(snapshot!==now){update();snapshot=now}
}
function crystalCab(){return host&&host.closest('.crystal')}
function thermal(v){
 if(v===null)return '148,150,155'
 const stops=[[36,117,250],[57,161,253],[151,177,211],[255,145,68],[248,82,39]]
 const f=(v-16)/4,i=Math.min(3,Math.floor(f))
 return stops[i].map((a,k)=>Math.round(a+(stops[i+1][k]-a)*(f-i))).join(',')
}
function mount(){
 host.closest('.cabin16').classList.add('air-shell')
 host.innerHTML=template
 let scene=host.querySelector('.airtop')
 let lines=''
 for(let j=0;j<3;j++) lines+='<path d="M473 '+(111+j*.65)+' C 340 '+(119+j*2)+' 302 '+(97+j*4)+' 135 '+(113+j*6)+'" stroke="url(#gl)" stroke-width="'+(.6+j*.11)+'" opacity="'+(.48-j*.1)+'"/>'
 scene.insertAdjacentHTML('beforeend','<svg class="breeze" viewBox="0 0 940 160" fill="none"><defs><linearGradient id="gl"><stop stop-color="var(--light)" stop-opacity="0"/><stop offset=".55" stop-color="var(--light)" /><stop offset=".8" stop-color="white"/><stop offset="1" stop-color="var(--light)" stop-opacity="0"/></linearGradient><filter id="soft" y="-200%" height="500%"><feGaussianBlur stdDeviation="6"/></filter><g id="stream">'+lines+'<path d="M472 108 Q377 135 159 123 Q387 104 472 108" fill="var(--light)" opacity=".31" filter="url(#soft)"/></g></defs><use href="#stream"/><use href="#stream" transform="translate(940 0) scale(-1 1)"/></svg>')
 host.closest('.air-shell').querySelector('strong').textContent=''
 
 host.classList.toggle('day',!host.closest('.night')&&!host.closest('.jesson'))
 seat('t',1);seat('t',-1);seat('v',1)
 mountStream()
 buildStrip()
 if(crystalCab())crystalControls()
 const bar=host.closest('.air-shell').querySelector('.bar16')
 for(const id of ['custom','undo']){
  const button=$(id),proxy=button.cloneNode(true)
  proxy.id=id+'Bar';proxy.onclick=()=>button.click();bar.appendChild(proxy)
 }
 installGestures()
 editSheet()
 cards()
}
const colors=['173452 277898 b8f3ff','502d2b a25836 ffdfb2','293c5a 5777a0 d0ecff','4a3530 b67744 ffebad','163d44 35736c b4f5e0','29354d 56657e dce7ff']
function landscape(i){
 const path=['M0 95L130 88 185 68 206 73 246 40 285 74 320 49V100H0','M0 99Q176 90 226 65T320 52V100H0','M0 92L174 75 198 57 216 69 238 46 276 71 304 54 320 67V100H0','M0 99Q147 86 209 72T320 61V100H0','M0 100Q220 40 268 75T340 46V100H0','M0 99Q142 89 217 66T320 69V100H0'][i]
 return '<svg class=art viewBox="0 0 320 100" preserveAspectRatio="none"><defs><linearGradient id="g'+i+'"><stop offset=".35" stop-color="var(--tint)" stop-opacity="0"/><stop offset="1" stop-color="var(--tint)" stop-opacity=".34"/></linearGradient></defs><path fill="url(#g'+i+')" d="'+path+'"/><path fill="var(--base)" opacity=".48" d="M0 100Q170 102 218 79T320 88V100H0"/><path fill="var(--base)" opacity=".5" d="M88 100Q223 92 320 71V100Z"/>'+ (i===5?'<path stroke="var(--tint)" opacity=".55" d="M210 85h94m-65-6h81m-89 12h55"/>':'')+'</svg>'+svg([icons[0],icons[1],air,snow,sun,def][i],'glyph')
}

function label(b,n){b.title=n;b.setAttribute('aria-label',n);return b}
function cards(){
 $('grid').innerHTML=''
 presets.forEach(([name,o],i)=>{
 const b=label(document.createElement('button'),name+(i===3?' · 冬':i===4?' · 夏':'')),j=[0,1,4,2,3,5][i],[a,z,t]=colors[j].split(' ')
 b.className='scene';b.style.cssText='--base:#'+a+';--end:#'+z+';--tint:#'+t
 b.innerHTML=symbols21[['rapid','fire','wind','winter','summer','defog'][i]].replace('sl-icon','sl-icon glyph')+'<b></b><small></small>';b.querySelector('b').textContent=name==='长途舒适'&&crystalCab()?(i===3?'冬季长途':i===4?'夏季长途':name):name;b.querySelector('small').textContent=en[i]
 b.onclick=()=>!deviceMusic&&active===i?undo():apply(o,i);$('grid').append(b)
 })
}

function seat(k,sign){
 const b=document.createElement('button'),cool=sign<0
 b.id=k+(cool?'cool':'heat');b.className=cool?'cool':'heat'
 b.innerHTML=symbols21[cool?'cool':'heat']+'<div class=level><i></i><i></i><i></i></div>'
 b.onclick=()=>{if(!deviceMusic)return apply({[k]:sign*(sign*x[k]>0?sign*x[k]-1:3)});const n=(read().levels236||[])[k==='v'?2:sign>0?0:1];if(n===null)return toast('请等待座椅档位回传');if(!window.VV||!VV.seatTest239)return toast('座椅控制不可用');VV.seatTest239(k==='v'?'passengerHeat':sign>0?'driverHeat':'driverVent',(n+1)%4)}
 if(deviceMusic)b.classList.add('factory236')
 $(k==='t'?'ls':'rs').append(b)
}

function mountStream(){

for(let i=0;i<3;i++){let b=label(document.createElement('button'),['前窗','面部','脚部'][i]);b.innerHTML=symbols21[['front','face','feet'][i]];b.id='out'+i;b.onclick=()=>deviceMusic?pickFlow(i):apply({d:x.d^(1<<i)});$('flowbody').append(b)}
}



const names={s:['独立调温','双区联动'],a:['关闭','开启'],c:['外循环','内循环'],u:['关闭','开启'],h:['关闭','开启']}
function tool(k,caption,html,fn){
 let b=label(document.createElement('button'),caption);b.innerHTML=html;b.id=k;if(k.length>1)b.className='tool'
 b.onclick=fn||(()=>apply(k==='s'&&!x.s?{s:true,r:x.l}:{[k]:!x[k]}));$('strip').append(b)
}

function crystalControls(){
 const strip=$('strip')
 for(let i=0;i<3;i++)strip.insertBefore($('out'+i),$('u'))
 tool('p','空调电源', '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round"><path d="M12 2v10M7.1 4.9a9 9 0 1 0 9.8 0"/></svg>',()=>deviceMusic?toast('请使用原车空调电源键'):apply({power:x.power===false}))
 strip.insertBefore($('p'),$('a'))
 for(const id of ['plus','minus'])$(id).innerHTML=symbols21.fan
 if(deviceMusic)$('p').setAttribute('aria-label','电源 · 原车按键调节')
 for(const k of ['l','r']){
  const t=document.createElement('div')
  t.className='thermLens '+k;t.innerHTML='<i></i><b></b>'
  $(k+'v').parentElement.appendChild(t)
 }
}
function buildStrip(){
tool('undo','撤回',symbols21.undo,undo)
function knownSwitch(k,title){
  if(x[k]!==null)return apply({[k]:!x[k]})
  pick(title+' · 状态以原车为准',[['开启',()=>apply({[k]:true})],['关闭',()=>apply({[k]:false})]])
 }
 tool('u','自动','AUTO',()=>knownSwitch('u','自动'));tool('a','制冷除湿','A/C',()=>knownSwitch('a','制冷除湿'));tool('c','循环','',()=>deviceMusic&&x.c===null?pickCycle():apply({c:!x.c}));tool('h','后窗除雾',symbols21.rear,()=>deviceMusic?pickDefrost():apply({h:!x.h}));tool('s','双区联动','SYNC')

tool('custom','编辑组合',symbols21.custom,()=>openSheet())
for(let [k,d] of [['minus',-1],['plus',1]]){label($(k),d<0?'减风量':'加风量').innerHTML=symbols21.fan;$(k).onclick=()=>x.f===null?toast('请等待风量读数'):apply({f:Math.min(7,Math.max(1,x.f+d))})}
}
function pick(title,list){
 $('pick').hidden=false
 const box=$('pickbox')
 box.innerHTML=''
 const heading=document.createElement('b')
 heading.textContent=title;box.appendChild(heading)
 list.concat([['取消',()=>{}]]).forEach(item=>{
  const b=document.createElement('button')
  b.textContent=item[0];b.onclick=()=>{$('pick').hidden=true;item[1]()};box.appendChild(b)
 })
}
function pickFlow(index){
 const allowed=[[1,5],[2,6],[4,5,6]][index]
 pick('选择送风组合',allowed.map(d=>[dirs[d],()=>apply({d})]))
}
function pickCycle(){
 pick('选择循环方式',[['内循环',()=>apply({c:true})],['外循环',()=>apply({c:false})]])
}
function pickDefrost(){
 pick('后窗除雾 · 状态以原车为准',[['开启',()=>apply({h:true})],['关闭',()=>apply({h:false})]])
}
function update(y=x){
 host.closest('.air-shell').dataset.tone=['cold','warm','','warm','cold',''][active]||''
 if(!y.f||!y.d)host.setAttribute('data-still','');else host.removeAttribute('data-still')
 for(let k of ['t','v'])for(let sign of [1,-1]){
 if(k==='v'&&sign<0)continue
 let b=$(k+(sign>0?'heat':'cool')),n=deviceMusic?(y.levels236||[])[k==="v"?2:sign>0?0:1]:Math.max(0,sign*y[k]);b.classList.toggle('enabled',n>0)
 label(b,(k==='t'?'主驾座椅':'副驾座椅')+(sign>0?'加热':'通风')+(n==null?' · 未收到档位':n?' · '+n+' 档':' · 关闭'+'')+(deviceMusic?' · 点击切换':''));b.classList.toggle('pending236',n==null);b.setAttribute('aria-pressed',n==null?'mixed':!!n)
 Array.from(b.querySelectorAll('i')).forEach((el,i)=>el.classList.toggle('on',i<n))
 }
 for(let i=0;i<3;i++){let on=!!(y.d&(1<<i));$('out'+i).setAttribute('aria-pressed',on)}
 for(const k in names){$(k).classList.toggle('unknown21',y[k]===null);$(k).classList.toggle('on',!!y[k]);$(k).setAttribute('aria-pressed',y[k])}
 label($('c'),y.c===null?'循环 · 选择模式':names.c[+y.c]).innerHTML=y.c===null?symbols21.内循环+'<small>?</small>':symbols21[y.c?'内循环':'外循环']
 $('undo').disabled=!old;host.closest('.air-shell').querySelector('#undoBar').disabled=!old
 Array.from($('grid').children).forEach((b,i)=>{b.classList.toggle('selected',i===active);b.setAttribute('aria-pressed',i===active)})
 for(const k of ['l','r']){const value=y[k],cell=$(k+'v');cell.textContent=value===null?'—':value.toFixed(1)+'°';cell.dataset.hi=value!==null&&value<32?(value+.5).toFixed(1)+'°':'';cell.dataset.lo=value!==null&&value>16?(value-.5).toFixed(1)+'°':'';$(k).querySelector('span').hidden=y[k]===null;$(k).querySelector('span').style.top=(32-y[k])*6.25+'%'}
 if(crystalCab()){
  const powered=y.power!==false
  $('p').classList.toggle('on',!deviceMusic&&powered)
  if(!deviceMusic)$('p').setAttribute('aria-pressed',powered)
  host.classList.toggle('cabOff',!powered)
  for(const k of ['l','r']){
   const cell=$(k+'v'),pair=cell.parentNode
   pair.style.setProperty('--thermal',thermal(y[k]))
   pair.classList.toggle('waiting23',y[k]===null)
   pair.style.setProperty('--tempY',(y[k]===null?50:(32-y[k])/16*100)+'%')
   pair.classList.toggle('adjust',!!drag&&drag.moved&&drag.el===cell)
  }
  $('rail').classList.toggle('adjust',!!drag&&drag.moved&&drag.el===$('rail'))
  const pos=drag&&drag.el===$('rail')?drag.pos:Math.max(0,y.f-1)/6
  $('rail').style.setProperty('--fanX',(7+pos*86)+'%')
 }
 $('fan').textContent=crystalCab()&&!deviceMusic&&y.power===false?'0':y.f===null?'—':y.f
 for(const key of ['l','r','f']){
  const slider=$(key==='f'?'rail':key+'v')
  const text=key==='f'?'风量':key==='l'?'主驾温度':'副驾温度'
  slider.setAttribute('aria-label',text+(y[key]===null?'，等待读数':'，'+y[key]+(key==='f'?'档':'度')))
 }
 const rail=$('rail')
 if(!rail.childElementCount)rail.innerHTML='<i></i>'.repeat(7)
 Array.from(rail.children).forEach((bar,i)=>bar.classList.toggle('on',i<y.f))
}
function next(o,i){
 let y=Object.assign({},x,o)
 if(!deviceMusic&&crystalCab()&&!('power'in o)&&Object.keys(o).some(k=>'lrfdau'.includes(k)))y.power=true
 if(!deviceMusic&&i!==4&&('f'in o||'a'in o||'d'in o)&&!('u'in o))y.u=false
 if(y.s&&y.l!==y.r)y.s=false
 return y
}

function apply(o,i=-1,restore=false){
 if(drag||document.hidden)return
 if(!deviceMusic){
  old=x;x=next(o,i);active=i
  if(host)update()
  return paint()
 }
 const current=read(),changes={},undoState={},after={},skip=[]
 if(!window.VV||!VV.climate21)return toast('请更新 Jesson 桌面后再调节')
 if('s' in o&&o.s&&(current.l===null||current.r===null))return toast('请等待双区温度读数')
 if('s' in o&&o.s&&!('l'in o))o=Object.assign({},o,{r:x.l})
 for(const k of Object.keys(o)){
  if(k==='s')continue
  if(k==='t'||k==='v'){if(!skip.includes('座椅'))skip.push('座椅');continue}
  if(k==='d'&&![1,2,4,5,6].includes(o[k])){skip.push('风向');continue}
  if(!valid(k,o[k])||current[k]!==x[k]||('lrf'.includes(k)&&current[k]===null))return toast('请等待空调读数同步')
  if(o[k]===x[k])continue
  changes[k]=o[k]
  if(x[k]!==null&&k!=='d'){undoState[k]=x[k];after[k]=o[k]}
 }
 if('s' in o||('r'in o&&!('l'in o))||('l'in o&&'r'in o&&o.l!==o.r)){
  undoState.s=linked
  linked=!!o.s
  after.s=linked
 }
 const sent=Object.keys(changes).length>0
 if(sent){
  changes.base=[x.l===null?null:x.l*2,x.r===null?null:x.r*2,x.f]
  VV.climate21(JSON.stringify(changes))
 }
 old=restore||!Object.keys(undoState).length?null:undoState
 undoTarget=after
 active=-1
 if(skip.length)toast(skip.join('、')+'请用原车调节'+(sent?' · 其余请核对原车':''))
 else if('s'in o&&o.s)toast('Jesson 联动 · 调左侧温度时同步右侧')
 else if(i>=0||Object.keys(changes).some(k=>'acudh'.includes(k)))toast(sent?'已请求调节，请核对原车显示':'当前读数已相同')
 else if(restore)toast('仅恢复有回传的项目，请核对原车')
 paint()
 if(host)update()
}
function undo(){
 if(!old)return
 if(deviceMusic){
  const now=read()
  if(Object.keys(undoTarget).some(k=>now[k]!==undoTarget[k]))return toast('读数已变化或未同步，无法撤回')
  return apply(old,-1,true)
 }
 x=old;old=null;active=-1;paint();if(host)update()
}
function cancelDrag(){if(drag){drag=null;if(host)update()}}
function installGestures(){
 for(const id of ['l','r','rail','lv','rv']){
  const el=$(id),fan=id==='rail',k=fan?'f':id[0]
  el.setAttribute("data-zone","panel")
  function move(e){
   if(!drag||drag.el!==el||drag.id!==e.pointerId)return
   const b=(fan||id.length===2?el:$(k).querySelector('i')).getBoundingClientRect()
   const v=Math.min(1,Math.max(0,fan?(e.clientX-b.left)/b.width:(b.bottom-e.clientY)/b.height))
   const dy=drag.start-e.clientY
   drag.moved=drag.moved||Math.abs(fan?e.clientX-drag.left:dy)>=4
   drag.pos=v
   const span=Math.min(b.height*.9,Math.max(1,dy<0?b.bottom-drag.start:drag.start-b.top))
   const ratio=Math.min(1,Math.abs(dy)/Math.max(b.height*.32,span*.86))
   // Keep the first few millimetres precise, then use the remaining travel to reach either end.
   const steps=(dy<0?x[k]-16:32-x[k])*2
   const change=Math.min(steps,Math.round(steps*ratio*ratio+Math.min(steps,11)*ratio*(1-ratio)))
   const n=crystalCab()&&id.length===2?x[k]+Math.sign(dy)*change/2:id.length===2?Math.min(32,Math.max(16,x[k]+Math.sign(dy)*Math.round(32*ratio*(.19+.81*ratio))/2)):16+Math.round(v*32)/2
   drag.o=fan?{f:1+Math.round(v*6)}:k==='r'?{r:n,s:false}:x.s?{l:n,r:n}:{l:n}
   const state23=(drag.moved?'drag':'rest')+':'+drag.o[k]
   if(drag.last23===state23){
    if(fan&&crystalCab())el.style.setProperty('--fanX',(7+v*86)+'%')
    return
   }
   drag.last23=state23
   update(next(drag.o))
  }
  el.onpointerdown=e=>{
   if(drag||!e.isPrimary||e.button!==0)return
   if(x[k]===null)return toast('请等待空调读数')
   el.setPointerCapture(e.pointerId);drag={id:e.pointerId,start:e.clientY,left:e.clientX,el};move(e)
  }
  el.onpointermove=move
  el.onpointerup=e=>{
   if(!drag||drag.el!==el||drag.id!==e.pointerId)return
   if(id.length===2&&Math.abs(e.clientY-drag.start)<4)return cancelDrag()
   move(e);const o=drag.o;drag=null
   if(deviceMusic&&crystalCab())update()
   apply(o)
  }
  el.onpointercancel=el.onlostpointercapture=e=>{
   if(drag&&drag.el===el&&drag.id===e.pointerId)cancelDrag()
  }
 }
}
const config=[['温度','lr'],['风量','f'],['风向','d'],['制冷','a'],['循环','c'],['后窗除雾','h'],['主驾座椅','t'],['副驾加热','v'],['联动','s']]

function openSheet(){
 $('sheet').hidden=false;$('slot').innerHTML=''
 presets.forEach(([n],i)=>$('slot').add(new Option(n+(i===3?' · 冬':i===4?' · 夏':''),i)))
 $('slot').value=Math.max(0,active);choose()
}
function closeSheet(){cancelDrag();$('sheet').hidden=true;update()}
function choose(original=false){
 const [n,o]=(original?defaults:presets)[+$('slot').value]
 $('scenename').value=n;draft=Object.assign({},x,o);options(o)
}
function options(o){
 
 $('editcaption').textContent=deviceMusic?'未选项保持原样 · 座椅、部分送风组合请用原车调节':'未选项保持原样 · 可载入当前空调状态'
 $('opts').innerHTML=config.map(([label,ks])=>{
  const k=ks[0],available=Array.from(ks).every(key=>valid(key,draft[key]))
  const detail=!available?'暂无读数':k==='l'?draft.l+'° / '+draft.r+'°':k==='f'?draft.f+' 挡':k==='d'?dirs[draft.d]:'tv'.includes(k)?(draft[k]?(draft[k]<0?'通风':'加热')+Math.abs(draft[k])+' 档':'关闭'):names[k][+draft[k]]
  return '<label><input type=checkbox '+(available?k in o?'checked':'':'disabled')+'> '+label+'<small>'+detail+'</small></label>'
 }).join('')
}
function editSheet(){
 $('slot').onchange=()=>choose()
 $('done').onclick=closeSheet
 $('capture').onclick=()=>{draft=Object.assign({},x);options(x)}
 $('original').onclick=()=>choose(true)
 $('save').onclick=()=>{
  const o={},n=$('scenename').value.trim()
  $('opts').querySelectorAll('input').forEach((a,i)=>{if(a.checked&&!a.disabled)for(const k of config[i][1])o[k]=draft[k]})
  if(!n||!Object.keys(o).length){$('editcaption').textContent='请填写名称，至少选择一项';return}
  const copy=presets.slice()
  copy[+$('slot').value]=[n,o]
  try{localStorage.setItem(key,JSON.stringify(copy))}catch(e){$('editcaption').textContent='存储不可用，组合未保存';return}
  presets=copy;active=-1;cards();closeSheet()
 }
}
function cancel(){
 if(touch&&touch.tip)touch.tip.remove()
 touch=null;cancelDrag()
}
function begin(e){
 if(touch||drag||e.isPrimary===false)return cancel()
 const node=e.target.closest('.deck18 [data-zone]')
 if(!node||e.button>0||host&&!$('sheet').hidden)return
 const k='lrf'[Number(node.dataset.zone)]
 touch={node,k,x:e.clientX,y:e.clientY,id:e.pointerId,unit:parseFloat(getComputedStyle(document.documentElement).fontSize)}
 node.setPointerCapture(e.pointerId)
}
function move(e){
 if(!touch||touch.id!==e.pointerId)return
 const g=touch
 if(!document.contains(g.node))return cancel()
 const k=g.k,fan=k==='f',along=fan?e.clientX-g.x:g.y-e.clientY,cross=Math.abs(fan?g.y-e.clientY:e.clientX-g.x)
 if(!g.tip){
  if(Math.max(Math.abs(along),cross)<g.unit*.65)return
  g.node.dataset.dragged='1'
  if(cross>Math.abs(along))return cancel()
  if(x[k]===null){toast('请等待空调读数');return cancel()}
  const r=g.node.getBoundingClientRect(),t=g.tip=document.createElement('div')
  t.className='drag19'
  t.style.left=(r.left+r.width/2)+'px'
  g.top=r.top;g.bottom=r.bottom
  document.body.appendChild(t)
 }
 if(cross>4*g.unit&&cross>Math.abs(along))return cancel()
 g.tip.style.bottom=Math.min(innerHeight-8*g.unit,innerHeight-Math.min(g.top,e.clientY)+2.8*g.unit)+'px'
 const span=fan?Math.max(1.5,Math.min(12,(along>0?el.getBoundingClientRect().right-g.x:g.x-el.getBoundingClientRect().left)/g.unit-.25)):along>0?15:Math.max(1.8,(g.bottom-g.y)/g.unit-.25)
 const delta=Math.round(along/g.unit*(fan?6:32)/span)
 g.n=fan?Math.min(7,Math.max(1,x.f+delta)):Math.min(32,Math.max(16,x[k]+delta/2))
 if(glass21()){g.tip.classList.toggle('dark21',el.classList.contains('night'));g.tip.style.setProperty('--dragInk',fan?'145,152,226':thermal(g.n))}
 g.tip.textContent=fan?g.n+' 挡':g.n.toFixed(1)+'°'
}
function end(e){
 move(e)
 if(!touch||e.pointerId!==touch.id)return
 const {k,n,tip}=touch
 cancel()
 if(tip&&n!==x[k])apply(k==='r'?{r:n,s:false}:k==='l'&&x.s?{l:n,r:n}:{[k]:n})
}
document.addEventListener('pointerdown',e=>{
 const node=e.target.closest('.deck18 [data-zone]')
 if(node)delete node.dataset.dragged
 begin(e)
},true)
document.addEventListener('pointermove',move,true)
document.addEventListener('pointerup',end,true)
document.addEventListener('pointercancel',cancel,true)
document.addEventListener('visibilitychange',()=>{if(document.hidden)cancel()})
document.addEventListener('click',e=>{
 const node=e.target.closest('.deck18 [data-dragged]')
 if(node){delete node.dataset.dragged;e.preventDefault();e.stopImmediatePropagation()}
},true)
window.addEventListener('blur',cancel)
document.addEventListener('visibilitychange',cancel)
return {paint}
})()

