const flow={panel:'',positions:new Map(),rows:[],index:-1}
function flowReset(){flow.panel='';flow.positions.clear();flow.rows=[]}
function flowData(){
 const demo=!deviceMusic&&(!live.pkg?preferred!==10:live.pkg===cloudPkg)
 const rows=demo?demoShelf.rows():mc.queue.pkg===live.pkg&&live.access?mc.queue.items||[]:[]
 const active=rows.findIndex(t=>t.now&&(!live.title||live.title===t.title))
 const index=demo?track:active>=0?active:rows.findIndex(t=>sameSong({...t,pkg:live.pkg},live))
 Object.assign(flow,{rows,index,demo})
 return rows[index]||{}
}
function panoramaArt(item){
 const art=live.art||item.art
 const fallback=['sail','lake','dusk','peak','moon'][flow.demo?track:0]+'.jpg'
 const url=art&&/^[a-zA-Z0-9+/=]+$/.test(art)?'data:image/jpeg;base64,'+art:fallback
 return '<img class="panArt" draggable="false" alt="" src="'+url+'" onerror="this.onerror=null;this.src=&quot;sail.jpg&quot;">'
}
function flowPlayer(compact=false){
 const item=flowData(),duration=flow.demo?245:(live.duration||0)/1000
 const title=live.title||item.title||(deviceMusic&&!live.access?'需要歌曲信息授权':live.buffering?'正在连接…':preferred===10?'连接蓝牙设备':'选择音乐')
 const artist=live.artist||live.album||item.subtitle||sourceTitle(live.pkg)
 const btn=acBtn
 const src=sourceTitle(live.pkg)
 const logo=I(src==='蓝牙音乐'?'bluetooth':src==='原车媒体'?'radio':'music-2')
 const keys='<div class="flowKeys transport">'+[-1,0,1].map((k,i)=>btn(['上一首',playing?'暂停':'播放','下一首'][i],'music('+k+')',I(['skip-back',playing?'pause':'play','skip-forward'][i]))).join('')+'</div>'
 const name='<div class="flowName"><strong>'+esc(title)+'</strong><span>'+esc(artist)+'</span></div>'
 const source=btn('切换音源',compact?"go('音乐来源')":"flowPanel('source')",logo+esc(src)+I('chevron-right'),false,'flowSource origin')
 if(compact)return '<div class="panMini">'+panoramaArt(item)+'<div class="miniDisc21" aria-hidden="true"><canvas width=280 height=280></canvas><div id=vinyl21></div></div>'+btn('展开播放',"go('正在播放')",name,false,'panOpen')+(duration?'<input id="progress" class="seek" aria-hidden="true" tabindex="-1" disabled type="range" max="'+duration+'" value="'+elapsed+'" style="--pct:'+elapsed/duration*100+'%">':'')+source+keys+'</div>'
 const bar=duration?'<span id="songpos">'+musicTime(elapsed)+'</span><input class="seek" id="progress" aria-label="播放进度" type="range" min="0" max="'+duration+'" value="'+elapsed+'" style="--pct:'+elapsed/duration*100+'%" '+(deviceMusic&&!live.seek?'disabled':'')+' oninput="scrubMusic(this,false)" onchange="scrubMusic(this,true)"><span>'+musicTime(duration)+'</span>':''
 const lyrics=flow.demo||linked&&linked===songKeyNow()
 if(!lyrics)flow.words=false
 return '<div class="flow panorama record21'+(flow.words?' hasWords':'')+'"><div id="flowStack"><canvas width=700 height=700></canvas><div id=vinyl21></div></div><div id=verse21></div>'+
 '<div class="flowTop">'+btn('返回','back()',I('chevron-left'))+source+'<div></div>'+
 btn('歌词',"openVerse21()",symbols21.text)+btn('音乐中心','center(1)',I('music-2'))+btn('播放队列',"flowPanel('queue')",libraryIcons.queue)+'</div>'+
 name+'<div class="flowTime">'+bar+'</div>'+keys+'<div id="flowOverlay"></div></div>'
}
function flowMount(){
 flowRefresh()
 if(deviceMusic&&!mc.opened&&!mc.stopped){mc.opened=true;queueRead()}
}
function flowRefresh(){
 const stack=document.getElementById('flowStack')
 if(!stack)return
 const item=flowData()
 mountDisc21(stack,item)
 let start
 stack.onpointerdown=e=>{start=e.clientX;stack.setPointerCapture(e.pointerId)}
 stack.onpointercancel=()=>{start=null}
 stack.onpointerup=e=>{
  if(start==null)return
  const dx=e.clientX-start
  start=null
  if(Math.abs(dx)>stack.offsetWidth*.06)music(dx<0?1:-1)
  else if(Math.abs(dx)<8)music(0)
 }
 flowPanel(flow.panel)
}
function flowPick(n){
 if(Date.now()<flow.ignore)return
 flowPanel('')
 const t=flow.rows[n]
 if(n===flow.index)return music(0)
 if(!t)return
 if(flow.demo)return demoShelf.select(n)
 if(t.playable)return VV.queuePlay(mc.queue.pkg,t.slot,t.title,t.subtitle||'')
 toast('播放器只提供了曲目名称')
}
function flowPanel(mode){
 const box=document.getElementById('flowOverlay')
 flow.panel=mode
 if(!mode){box.innerHTML='';return}
 let content=''
 
 if(mode==='source')content=sourceGrid().split('onclick=\"').join('onclick=\"flowPanel(\'\');')
 if(mode==='queue'){
  content=flow.rows.map((t,i)=>B('flowPick('+i+')','<span>'+esc(t.title)+'<small>'+esc(t.subtitle)+'</small></span>'+(i===flow.index?musical:t.playable?I('play'):''),i===flow.index?'current':'')).join('')||'<p>'+esc(mc.queue.message|| (mc.queue.state==='loading'?'正在读取队列…':'播放器暂未提供队列'))+'</p>'
 }
 box.innerHTML=`<div class="flowShade" onclick="flowPanel('')"></div><div class="flowDrawer"><div>${acBtn('收起',"flowPanel('')",I('x'))}${mode==='queue'?acBtn('刷新队列','queueRead()',libraryIcons.reload):''}</div><div class="flowList">${content}</div></div>`
 
 const current=box.querySelector('.current')
 if(current)current.parentNode.scrollTop=current.offsetTop-current.parentNode.clientHeight/2
}
const sampleVerse21=Array.from({length:49},(_,i)=>[i*5,['窗外的灯火渐渐远去','车窗收进了半片晚霞','沿着海岸听风说话','把今天留在山海之间','等星光落满你的肩','下一程去看清晨的海','有一束光正穿过云端','远处的帆慢慢靠岸'][(i+1)%8]])
function toggleVerse21(){
 const root=document.querySelector('.record21')
 if(!root)return
 const stack=root.querySelector('#flowStack')
 const animate=stack&&stack.animate&&!pref21('lite22','')&&!matchMedia('(prefers-reduced-motion: reduce)').matches
 const from=animate&&stack.getBoundingClientRect()
 if(stack&&stack.flight23)stack.flight23.cancel()
 flow.words=!flow.words
 root.classList.toggle('hasWords',flow.words)
 paintVerse21()
 if(!animate||!from.width)return
 const to=stack.getBoundingClientRect()
 if(!to.width)return
 const x=from.left-to.left+(from.width-to.width)/2,y=from.top-to.top+(from.height-to.height)/2
 const base=getComputedStyle(stack).transform
 const end=base==='none'?'translate(0,0)':base
 stack.flight23=stack.animate([{transform:'translate('+x+'px,'+y+'px) '+end+' scale('+from.width/to.width+')'},{transform:end}],{duration:275,easing:'cubic-bezier(.2,.72,.2,1)'})
 if(flow.words)root.querySelector('#verse21').animate([{opacity:0},{opacity:1}],{duration:190,delay:65,fill:'backwards'})
}
function paintVerse21(){
 const host=document.getElementById('verse21')
 if(!host)return
 const key=document.querySelector('.record21 [aria-label="歌词"]')
 if(key)key.setAttribute('aria-pressed',String(!!flow.words))
 if(!flow.words)return
 const valid=linked&&linked===songKeyNow(),demo=flow.demo&&!valid
 const list=demo?sampleVerse21:valid?lines:[]
 if(!demo&&(!list.length||live.posKnown===false)){
  host.classList.add('plain')
  const text=valid?plainLyrics||list.map(t=>t[1]).join('\n'):''
  if(host.textContent!==text)host.textContent=text
  host.rows21=null
  return
 }
 host.classList.remove('plain')
 const n=demo?Math.min(48,Math.floor(elapsed/5)):lyricIndex()
 if(host.rows21===list&&host.n21===n)return
 const step=host.rows21===list&&host.n21===n-1
 host.rows21=list;host.n21=n
 const bar=document.querySelector('#progress')
 const frag=document.createDocumentFragment()
 for(let j=-2;j<=3;j++){
  const row=list[n+j],b=document.createElement('button')
  b.className=j===0?'now':''
  b.textContent=row?row[1]:''
  b.disabled=!row||!bar||bar.disabled
  if(!b.disabled)b.onclick=()=>{bar.value=row[0];scrubMusic(bar,true);paintVerse21()}
  frag.appendChild(b)
 }
 host.innerHTML='';host.appendChild(frag)
 if(step&&host.animate&&!matchMedia('(prefers-reduced-motion: reduce)').matches)
 for(const b of host.children)b.animate([{transform:'translateY(100%)'},{transform:'none'}],{duration:350,easing:'ease-out'})
}
function mountDisc21(stack,item){
 const disc=stack.querySelector('#vinyl21'),canvas=stack.querySelector('canvas')
 if(stack.started21)return
 stack.started21=true
 const art=live.art||item.art
 if(art||flow.demo){
  const img=new Image()
  img.onload=()=>{disc.className=Math.min(img.naturalWidth,img.naturalHeight)<260?'small':'';disc.appendChild(img)}
  img.onerror=()=>{img.onerror=null;disc.classList.add('noCover23')}
  img.draggable=false;img.alt=''
  img.src=art?'data:image/jpeg;base64,'+art:['sail','lake','dusk','peak','moon'][track]+'.jpg'
 }
 disc.style.animationDelay=-(elapsed%32)+'s'
 const lite22=!!pref21('lite22','')
 disc.style.animationPlayState=playing&&!lite22?'running':'paused'
 paintVerse21()
 const ctx=canvas.getContext('2d'),night=stack.closest('.night')
 const mini=stack.classList.contains('miniDisc21'),count=mini?56:120
 canvas.width=canvas.height=mini?208:480
 ctx.scale(canvas.width/700,canvas.height/700);ctx.translate(350,350);ctx.lineWidth=mini?8:3;ctx.lineCap='round'
 const reduce=matchMedia('(prefers-reduced-motion: reduce)')
 const rays=Array.from({length:count},(_,j)=>{
  const a=j*2*Math.PI/count
  return [Math.cos(a),Math.sin(a),a]
 })
 const colors=rays.map(([x,y])=>'hsl('+Math.round(218+24*x-6*y)+',84%,'+(night?73:43)+'%)')
 let last=0,slow=0,step=1,steady23=0
 if(canvas.frame22)cancelAnimationFrame(canvas.frame22)
 function frame(now){
  if(!canvas.isConnected)return
  const motion=!lite22&&playing&&!live.buffering&&!reduce.matches
  canvas.frame22=0
  if(document.hidden){last=0;return}
  if(motion)canvas.frame22=requestAnimationFrame(frame)
  const gap=now-last
  if(last&&gap<(step===1?60:100))return
  if(last&&gap>115)slow++;else slow=Math.max(0,slow-1)
  if(step===1&&slow>=3){step=2;steady23=0}
  if(step===2){
   steady23=gap<=125?steady23+1:0
   if(steady23>=50){step=1;slow=0}
  }
  last=now
  const t=now*.001
  ctx.clearRect(-350,-350,700,700)
  for(let j=0;j<count;j+=8){
   ctx.strokeStyle=colors[j];ctx.beginPath()
   for(let k=j;k<j+8;k+=step){
    const [x,y,a]=rays[k]
    const v=motion?.5+.24*Math.sin(4*a+3*t)+.16*Math.cos(7*a-4*t)+.1*Math.sin(27*a+5*t):.12
    const r=mini?252+92*v*v:242+82*v*v
    ctx.moveTo(235*x,235*y);ctx.lineTo(r*x,r*y)
   }
   ctx.stroke()
  }
 }
 canvas.resume23=()=>{if(!canvas.frame22)frame(performance.now())}
 frame(performance.now())
}

function deskLyricOn24(){return pref21('deskLyric24','1')!=='0'}
function deskLyricMarkup24(){
 if(!deskLyricOn24())return ''
 return '<button id="deskLyric24" class="deskLyric24" aria-label="桌面实时歌词" onclick="openDeskLyric24()"><span class="dlNow24"></span><span class="dlNext24"></span></button>'
}
function openDeskLyric24(){
 if(flow.demo||(linked&&linked===songKeyNow())){
  flow.words=true
  go('正在播放')
  return
 }
 go('正在播放')
}
function openVerse21(){
 if(flow.demo||linked&&linked===songKeyNow())return toggleVerse21()
 if(!deviceMusic||!live.title)return toast('请先播放歌曲')
 if(confirm('播放器未提供歌词。为当前歌曲选择本地 UTF-8 歌词文件（LRC 或 TXT）？')&&!VV.pickLrc(songKeyNow()))toast('系统没有可用的文件选择器')
}
function importLocal21(key,text){
 if(key!==songKeyNow())return toast('歌曲已切换，请重新选择')
 readLrc(key,text)
 if(!linked)return toast('未读到歌词')
 flow.words=true
 if(page==='正在播放')draw()
}
