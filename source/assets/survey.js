(function(){
 var history=[],active=false,seq=0,hardware='未测'
 function log(s){if(history.length>=180)history.shift();history.push(Math.round(performance.now())+' '+s)}
 function sample(){
  if(!active||document.hidden)return
  var packets22=received,t=++seq,start=0,last=0,gaps=[],name=typeof page==='string'&&page||'桌面'
  function frame(ms){
   if(t!==seq||document.hidden||!active)return
   if(last)gaps.push(ms-last);else start=ms
   last=ms
   if(ms-start<3000||!gaps.length)return requestAnimationFrame(frame)
   gaps.sort(function(a,b){return a-b})
   log((document.getElementById('cab21')?'空调':name)+' theme='+pref21('style.'+profile,'classic')+' playing='+playing+' lite='+!!pref21('lite22','')+' hidden='+document.hidden+' viewport='+innerWidth+'x'+innerHeight+' rAF FPS='+Math.round(gaps.length*1000/(ms-start))+' maxMs='+Math.round(gaps[gaps.length-1])+' packets='+(received-packets22)+' P95ms='+Math.round(gaps[Math.floor(gaps.length*.95)])+' >50ms='+gaps.filter(function(n){return n>50}).length+'/'+gaps.length)
   if(active&&t===seq)timer=setTimeout(sample,1500)
  }
  requestAnimationFrame(frame)
 }
 function geometry(){
  var boxes={},s=[]
  ;['.forecast','.stack20','.panMini','.auto20','.miniDisc21','#vinyl21','#flowStack','footer'].forEach(function(k){
   var n=document.querySelector(k);if(!n)return
   var b=n.getBoundingClientRect();if(!b.width||!b.height)return
   boxes[k]=b;s.push(k+' '+[b.x,b.y,b.width,b.height].map(Math.round).join(',')+(b.left< -1||b.top< -1||b.right>innerWidth+1||b.bottom>innerHeight+1?' 越界':''))
  })
  var a=boxes['.forecast'],b=boxes['.stack20']
  if(a&&b&&a.bottom>b.top&&a.right>b.left&&b.right>a.left&&b.bottom>a.top)s.push('天气与导航区域相交')
  log((typeof page==='string'&&page||'桌面')+' '+innerWidth+'x'+innerHeight+' '+s.join(' / '))
 }
 window.vvSurvey=function(mode){
  if(mode==='start'){
   history=[];active=true
   try{var g=document.createElement('canvas').getContext('webgl');if(g){var e=g.getExtension('WEBGL_debug_renderer_info');hardware=g.getParameter(e?e.UNMASKED_RENDERER_WEBGL:g.RENDERER);var l=g.getExtension('WEBGL_lose_context');if(l)l.loseContext()}}catch(e){}
   sample()
  }
  if(mode==="report"){active=false;seq++;clearTimeout(timer)}
  geometry()
  return 'WebGL '+hardware+' 页面毫秒 / 坐标 x,y,w,h / 未停留满3秒的页面无完整帧样本\n'+history.join('\n')
 }
 var timer
 new MutationObserver(function(){if(active){clearTimeout(timer);timer=setTimeout(function(){geometry();sample()},280)}}).observe(document.getElementById('screenView'),{childList:true})
 window.addEventListener('error',function(e){if(active)log('资源或脚本错误 '+(e.target.tagName||'JS')+' 行 '+(e.lineno||0))},true)
 document.addEventListener('visibilitychange',function(){seq++;if(active&&!document.hidden)sample()})
})()
