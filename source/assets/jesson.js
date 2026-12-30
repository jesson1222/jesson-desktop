// Jesson 夜航主题交互与车辆分段仪表条（非侵入式）
(function(){
 function isJesson(){return typeof jesson21==='function'&&jesson21()}

 function buildSegs(n){
  let h=''
  for(let i=0;i<n;i++)h+='<i></i>'
  return h
 }

 function fillBar(bar,ratio,warn){
  if(!bar)return
  const segs=bar.children,total=segs.length
  const has=ratio!==null&&isFinite(ratio)
  bar.classList.toggle('idle',!has)
  bar.classList.toggle('warn',!!(has&&warn))
  const lit=has?Math.max(1,Math.min(total,Math.round(ratio*total))):0
  for(let i=0;i<total;i++){
   segs[i].classList.toggle('on',has&&i<lit)
  }
 }

 function readVal(idx){
  if(typeof metric21==='function'){
   const m=metric21(idx)
   if(m!==null){
    const n=parseFloat(m)
    if(isFinite(n))return n
   }
  }
  return null
 }

 window.jessonMeters=function(){
  if(!isJesson()||typeof page==='undefined'||page)return
  const card=document.querySelector('#screenView.jesson .auto20')
  if(!card)return

  // 续航分段条（插入在续航数值行下方）
  let rangeBar=card.querySelector('.j-range-bar')
  if(!rangeBar){
   const rangeNum=card.querySelector('#range20')
   const rangeRow=rangeNum?rangeNum.parentNode:null
   if(rangeRow&&rangeRow.parentNode){
    rangeBar=document.createElement('div')
    rangeBar.className='j-seg j-range-bar'
    rangeBar.setAttribute('aria-hidden','true')
    rangeBar.innerHTML=buildSegs(10)
    rangeRow.parentNode.insertBefore(rangeBar,rangeRow.nextSibling)
   }
  }

  // 电压与水温分段条（插入在各自 label 内）
  const labels=card.querySelectorAll('.sensors label')
  const ensureSub=(lb,cls)=>{
   if(!lb)return null
   let b=lb.querySelector('.'+cls)
   if(!b){
    b=document.createElement('div')
    b.className='j-seg j-sub-bar '+cls
    b.setAttribute('aria-hidden','true')
    b.innerHTML=buildSegs(6)
    lb.appendChild(b)
   }
   return b
  }
  const voltBar=ensureSub(labels[0],'j-volt-bar')
  const coolBar=ensureSub(labels[1],'j-cool-bar')

  const r=readVal(0),v=readVal(3),c=readVal(2)
  fillBar(rangeBar,r===null?null:Math.max(0,Math.min(1,r/600)),r!==null&&r<80)
  fillBar(voltBar,v===null?null:Math.max(0,Math.min(1,(v-11.2)/3.8)),v!==null&&(v<11.8||v>15.0))
  fillBar(coolBar,c===null?null:Math.max(0,Math.min(1,(c-40)/70)),c!==null&&c>100)
 }

 window.jessonPaint=function(){
  const active=isJesson()
  if(typeof el!=='undefined'&&el){
   el.classList.toggle('jesson',active)
  }
  document.body.classList.toggle('jessonUI',active)
  const shade=document.getElementById('shade20')
  if(shade){
   if(active)shade.setAttribute('data-jesson','1')
   else shade.removeAttribute('data-jesson')
  }
  if(!active){
   document.querySelectorAll('.j-seg').forEach(n=>n.remove())
   return
  }
  window.jessonMeters()
 }
})()
