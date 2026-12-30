/* RC17 | Receive-only vehicle panel. Values are advisory, never control inputs. */
const cabin16={tab:0,group:0,active:false,link:'正在连接',adapter:false,connected:false,requests:0,ask:0,
 keys:{slots:[],armed:-1,missed:[],usable:[],blocked:[],enabled:false,message:''},confirm:false,calibrating:false}
const climateFields=['left_temperature','right_temperature','fan_speed','cycle_mode','ac_enable','auto_enable','blower_mode','front_defrost_enable']
const climateNames=['主驾温度','副驾温度','风量','空气循环','A/C','自动模式','出风方向','前除霜']
const keyNames16=['向左拨','向右拨','向上拨','向下拨','按下','逆时针一格','顺时针一格','方向盘 · 上一首','方向盘 · 下一首','面板 · 音量减','面板 · 音量加','面板 · 静音','方向盘 · 音量减','方向盘 · 音量加']
const moveLabels16=['左','右','上','下','确认','上','下']
const stale16=45000
function carValue16(id){
 if(!seen[id]||deviceMusic&&Date.now()-seen[id]>stale16)return ''
 return rawData[id]||''
}
function carField16(i){return 'car.hvac.'+climateFields[i]}
function carBasic16(i){return 'car.basic.'+fields[i]}
function cabinTitle(){
 if(!deviceMusic)return '电脑示例 · 未连接车辆'
 if(lastPacket&&Date.now()-lastPacket>stale16)return '数据已过期，请刷新'
 if(lastPacket)return '转发于 '+clockText(lastPacket)
 return cabin16.link
}
function refreshCar16(){
 if(!deviceMusic){
  const d={}
  fields.forEach((k,i)=>d[carBasic16(i)]=[486,8.6,89,14.2,0,780,68213,42][i])
  ;['23.5 ℃','24 °C',3,'内循环','开','关','面部','关'].forEach((v,i)=>d[carField16(i)]=v)
  d['car.configure.outside_temp']='-3.5 ℃'
  update(d);return
 }
 cabin16.ask=Date.now()
 if(VV.vehicleRefresh)VV.vehicleRefresh()
}
function receiveCar16(data){
 if(!deviceMusic)return
 if(data.requests!==cabin16.requests){requestTime=Date.now();cabin16.requests=data.requests}
 cabin16.connected=!!data.connected;cabin16.link=data.link;cabin16.adapter=!!data.adapter
 bad=data.bad||0
 if(data.data&&Object.keys(data.data).length)update(data.data)
 else paintCabin16()
}
function stopCar16(){
 cabin16.ask=0;
 cabin16.link='正在重新连接';cabin16.connected=false;cabin16.active=false;cabin16.calibrating=false
 cabin16.keys.armed=-1;cabin16.keys.message=''
}
function cabinTab16(n){
 if(n===3)return jump(1)
 if(cabin16.keys.armed>=0)keyCmd16('cancel')
 cabin16.tab=n;cabin16.confirm=false;cabin16.calibrating=false
 if(page!=='车辆信息')go('车辆信息');else draw()
}
function cabinAfter16(){
 if(page!=='车辆信息'||!real){
  if(cabin16.active&&cabin16.keys.armed>=0)keyCmd16('cancel')
  cabin16.active=false;return
 }
 if(!cabin16.active){
  cabin16.active=true;cabin16.ask=Date.now()
  if(!lastPacket||deviceMusic&&Date.now()-lastPacket>25000)refreshCar16()
  if(deviceMusic&&cabin16.tab===2)keyCmd16('read')
 }
 paintCabin16()
}
function cabinTick16(){
 if(real&&page==='车辆信息'){
  if(deviceMusic&&(cabin16.connected||lastPacket)&&Date.now()-cabin16.ask>28000&&cabin16.tab<2)refreshCar16()
  paintCabin16()
 }
 if(deviceMusic&&!page&&seen['car.configure.outside_temp']&&Date.now()-seen['car.configure.outside_temp']>stale16)paintOutside16()
}
function temp16(s){
 const m=String(s||'').match(/^(-?\d{1,2}(?:\.\d+)?)\s*(?:℃|°\s*C?|C)?$/i)
 return m?m[1]+'°C':/^(hi|lo|高温|低温)$/i.test(s)?s:'—'
}
let cityFallback16='',cityCheck16=0
function paintOutside16(){
 if(!real||page)return
 if(!cityCheck16||Date.now()-cityCheck16>60000){
  cityFallback16=deviceMusic?VV.weatherNow():'长沙市  18°  多云';cityCheck16=Date.now()
 }
 const t=temp16(carValue16('car.configure.outside_temp'))
 sky20(t,cityFallback16)
}
function measure16(value,unit){
 if(!value)return '—'
 if(unit==='°C')return temp16(value)
 if(/^[-+]?\d{1,8}(?:\.\d+)?$/.test(value))return value+' '+unit
 return /^[-+]?\d{1,8}(?:\.\d+)?\s*(km\/h|km|rpm|L\/100km|L|V|%|公里|公里\/小时|升|伏|转\/分|千米|升\/百公里)$/i.test(value)?value:'—'
}
function cycle16(){
 const v=carValue16(carField16(3))
 if(!v)return '—'
 if(/^(内循环|车内循环|内循环开启|recirc|recirculation|internal)$/i.test(v))return '内循环'
 if(/^(外循环|车外循环|外循环开启|fresh|fresh.air|external)$/i.test(v))return '外循环'
 try{
  const d=JSON.parse(localStorage.getItem('vv5.cycle16')||'{}')
  if(v===d.inside)return '内循环'
  if(v===d.outside)return '外循环'
 }catch(e){}
 return '待确认'
}
function markCycle16(n){
 const v=carValue16(carField16(3))
 if(!v||v!==cabin16.calibrating){cabin16.calibrating=false;draw();return toast('循环状态有变化，请重新确认')}
 try{
  const k='vv5.cycle16',d=JSON.parse(localStorage.getItem(k)||'{}')
  if(n===0){localStorage.removeItem(k)}
  else{
   if(n===1){d.inside=v;if(d.outside===v)delete d.outside}
   if(n===2){d.outside=v;if(d.inside===v)delete d.inside}
   localStorage.setItem(k,JSON.stringify(d))
  }
  cabin16.calibrating=false;draw();toast(n===0?'已清除标记':'已记住原车显示的模式')
 }catch(e){toast('未能保存标记')}
}
function identifyCycle16(){
 if(cabin16.calibrating){cabin16.calibrating=false;draw();return}
 const v=carValue16(carField16(3))
 if(!v)return toast('暂未收到循环状态，请用原车按键切换一次')
 if(!deviceMusic||/^(内循环|车内循环|内循环开启|recirc|recirculation|internal|外循环|车外循环|外循环开启|fresh|fresh.air|external)$/i.test(v))return toast('原车已提供循环模式名称')
 cabin16.calibrating=v;draw()
}
function climateValue16(i){
 const v=carValue16(carField16(i))
 if(!v)return '—'
 if([4,5,7].includes(i)&&/^[01]$/.test(v))return v==='1'?'开启':'关闭'
 if(i<2)return temp16(v)
 if(i===2)return /^\d{1,2}$/.test(v)?v+' 挡':v
 if(i===3)return cycle16()
 if(i===6)return /^\d+$/.test(v)?'模式 '+v:v
 if(/^(on|true|开|开启|已开启|打开|启用|enabled)$/i.test(v))return '开启'
 if(/^(off|false|关|关闭|已关闭|停用|disabled)$/i.test(v))return '关闭'
 return /^\d+$/.test(v)?'状态 '+v:v
}
function paintCabin16(){
 if(real)paint18()
 if(!real)return
 if(!page){paintOutside16();return}
 if(page!=='车辆信息')return
 const count=ids=>ids.filter(id=>carValue16(id)).length
 const hv=count(climateFields.map((_,i)=>carField16(i))),basic=count(fields.map((_,i)=>carBasic16(i)))
 setText('connection16',cabinTitle())
 const none=!deviceMusic?'电脑示例 · 数值仅用于演示':lastPacket&&Date.now()-lastPacket>stale16?'数据过期，已隐藏旧值':cabin16.connected?'等待车机返回数据':cabin16.link
 if(cabin16.tab===0){
  fields.forEach((k,i)=>setText('basic16_'+i,measure16(carValue16(carBasic16(i)),units[i])))
  setText('basicHint16',basic?'已收到 '+basic+' 项常用数据 · 仅供参考':none)
 }else if(cabin16.tab===1){
  climateFields.forEach((k,i)=>setText('hv16_'+i,climateValue16(i)))
  let label=cycle16(),icon=document.getElementById('cycleIcon16')
  if(icon&&icon.dataset.cycle!==label){icon.dataset.cycle=label;icon.innerHTML=['内循环','外循环'].includes(label)?I(label):''}
  setText('hvHint16',hv?'已收到 '+hv+' 项 · 含缓存':none)
 }
}
function readout16(c){
 const names=c?climateNames:labels
 return '<div class="read16">'+names.map((label,i)=>'<div><span>'+label+'</span><strong>'+(c&&i===3?'<i id=cycleIcon16></i>':'')+'<b id="'+(c?'hv16_':'basic16_')+i+'">—</b></strong></div>').join('')+'</div>'
}
function climate16(){return airPanel18()}
function cabin16Screen(){
 const heading='<div class=bar16><strong>'+(cabin16.tab===1?'空调':'车辆信息')+'</strong><span id=connection16></span>'+acBtn('返回','back()',I('x'))+'</div>'
 const body=[()=>overview18()+'<div class=under16><span id=basicHint16></span>'+B("diagTab=0;go('实车自检')","全部数据")+B("original(0)","原车设置","accent16")+'</div>',climate16,keyPage16][cabin16.tab]()
 return '<div class="panel cabin16">'+heading+'<div id=body16>'+body+'</div></div>'
}
function keyCmd16(action,slot=-1){
 if(deviceMusic){
  if(VV.learnCabin)VV.learnCabin(action,slot)
  return
 }
 if(action==='read')return
 if(action==='learn')return toast('在车机上点选，再操作对应实体键一次')
 toast('实体按键仅在车机上可用')
}
function receiveKeys16(data){
 if(data.move)return focusMove16(data.move)
 cabin16.keys=data
 if(page==='车辆信息'&&cabin16.tab===2){
  if(actionFocus16&&document.getElementById('body16').contains(actionFocus16))actionFocus16=null
  document.getElementById('body16').innerHTML=keyPage16()
 }
 paintCabin16()
}
function keyGroup16(i){
 if(cabin16.keys.armed!==-1)keyCmd16('cancel')
 cabin16.group=i;cabin16.confirm=false;draw()
}
function keyPage16(){
 const s=cabin16.keys,test=cabin16.group===1
 const list=keyNames16.map((k,i)=>{
  if((i>=7)!==test)return ''
  const hit=s.armed===i,info=hit?'请操作一次':s.missed.includes(i)?'未收到':!s.slots[i]?'点此学习':test?'已对照':s.blocked.includes(i)?(s.reasons&&s.reasons[i]?esc(s.reasons[i]):'待对照或冲突'):s.usable.includes(i)?'可用 · '+moveLabels16[i]:'已记录'
  return B('keyCmd16(&quot;'+(hit?'cancel':'learn')+'&quot;,'+i+')','<b>'+k+'</b><small>'+info+'</small>',hit?'armed16':s.usable.includes(i)?'ok16':'')
 }).join('')
 const help=s.armed!==-1?s.message:(s.message||'点下方一项，再操作一次对应按键。只对 Jesson 桌面有效。')
 const ctrl=B('keyCmd16(&quot;'+(s.enabled?'disable':'enable')+'&quot;) ',s.enabled?'关闭映射':'启用可用键',s.enabled?'':'accent16')
 return '<div class=keyBar16>'+B('keyGroup16(0)','中控旋钮',test?'':'focus16')+B('keyGroup16(1)','方向盘与面板',test?'focus16':'')+'<span>'+esc(help)+'</span></div><div class=keys16>'+list+
  B("if(cabin16.confirm){cabin16.confirm=false;keyCmd16('clear')}else{cabin16.confirm=true;draw()}",cabin16.confirm?'确认清空':'重置按键','clear16')+'</div><div class=under16><span>'+
  (s.enabled?'映射已开 · '+s.usable.length+' 个键可用，其他键保留原功能':test?'用原车按键作对照，信号相同的键不改。':'先学习旋钮，再做对照。按键不会自动改动。')+'</span>'+
  (s.armed!==-1?B("keyCmd16('cancel')",'取消学习'):ctrl)+'</div>'
}
let actionFocus16=null
function focusMove16(move){
 const input=document.activeElement
 if(input&&input.tagName==='INPUT'&&input.type!=='range')return
 const target=actionFocus16&&actionFocus16.isConnected?actionFocus16:null
 const nodes=Array.from(el.querySelectorAll('button:not([disabled])')).filter(n=>n.offsetWidth&&n.offsetHeight)
 if(move==='ok'&&target&&document.activeElement===target){target.click();return}
 let next=null
 if(target&&move!=='ok'){
  const r=target.getBoundingClientRect(),x=r.left+r.width/2,y=r.top+r.height/2
  const horizontal=['left','right'].includes(move)
  let score=Infinity
  for(const node of nodes){
   const b=node.getBoundingClientRect(),dx=b.left+b.width/2-x,dy=b.top+b.height/2-y
   const along=({left:-dx,right:dx,up:-dy,down:dy})[move],side=Math.abs(horizontal?dy:dx)
   if(along<4)continue
   const weight=along+side*2.2+side*side/along*.22
   if(weight<score){score=weight;next=node}
  }
  if(!next)return
 }
 if(!next)next=el.querySelector('.calendar .transport button, .cabin16 .bar16 .focus16, .stage .transport button:nth-child(2), .studio .bar14 .chosen')||nodes[0]
 if(!next)return
 if(target)target.classList.remove('selected16')
 next.classList.add('selected16');actionFocus16=next;next.focus()
 next.scrollIntoView({block:'nearest',inline:'nearest'})
}
el.addEventListener('pointerdown',()=>{if(actionFocus16)actionFocus16.classList.remove('selected16');actionFocus16=null})


