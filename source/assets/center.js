// Playback uses only the media session and directories provided by the installed player.
const deviceMusic=real&&!previewCar
const musical=symbols21.disc
const libraryIcons={
 search:symbols21.search,
 queue:symbols21.queue,
 reload:symbols21.reload,
 folder:symbols21.folder
}
let musicAppCache24=null
function customMusic24(){
 if(deviceMusic&&VV.musicApp24){
  if(!musicAppCache24){
   try{musicAppCache24=JSON.parse(VV.musicApp24())||{}}catch(e){musicAppCache24={}}
  }
  if(musicAppCache24.pkg)return {pkg:musicAppCache24.pkg,label:musicAppCache24.label||musicAppCache24.pkg}
 }
 const raw=pref21('musicApp.'+profile,'')
 if(raw){
  try{
   const o=JSON.parse(raw)
   if(o&&o.pkg)return {pkg:o.pkg,label:o.label||o.pkg}
  }catch(e){}
 }
 if(preferred===10)return {pkg:'__bluetooth__',label:'蓝牙音乐'}
 return {pkg:'com.netease.cloudmusic.iot',label:'网易云音乐'}
}
function pickMusicApp24(pkg,label){
 const cleanPkg=String(pkg||'').trim(),cleanLabel=String(label||cleanPkg||'网易云音乐').trim()
 musicAppCache24={pkg:cleanPkg,label:cleanLabel}
 store21('musicApp.'+profile,cleanPkg?JSON.stringify(musicAppCache24):'')
 preferred=cleanPkg==='__bluetooth__'?10:0
 source=preferred
 savePrefs()
 if(deviceMusic&&VV.setMusicApp24)VV.setMusicApp24(cleanPkg,cleanLabel)
 else if(deviceMusic&&VV.prefs)VV.prefs(autoStart,preferred)
 toast('已设为默认音乐源：'+cleanLabel)
 draw()
}
function openCustomMusic24(pkg,label){
 const cur=pkg?{pkg,label:label||pkg}:customMusic24()
 if(cur.pkg==='__bluetooth__')return bluetooth20()
 if(cur.pkg==='com.ckx.media')return launch(7)
 if(!deviceMusic)return toast('预览 · 打开 '+cur.label)
 if(VV.openPkg24&&VV.openPkg24(cur.pkg))return
 if(cur.pkg.indexOf('netease')>=0)return launch(0)
 toast('未能打开 '+cur.label)
}
const demoMusicApps24=[
 {pkg:'com.netease.cloudmusic.iot',label:'网易云音乐',media:true},
 {pkg:'com.tencent.qqmusiccar',label:'QQ音乐车机版',media:true},
 {pkg:'com.luna.music',label:'汽水音乐',media:true},
 {pkg:'com.kugou.android.auto',label:'酷狗音乐车机版',media:true},
 {pkg:'cn.kuwo.kwmusiccar',label:'酷我音乐车机版',media:true},
 {pkg:'com.ximalaya.ting.android.car',label:'喜马拉雅车机版',media:true},
 {pkg:'com.beibei.music',label:'贝贝音乐',media:true},
 {pkg:'com.spotify.music',label:'Spotify',media:true},
 {pkg:'com.apple.android.music',label:'Apple Music',media:true}
]
let musicListCache24=null,musicFilter24=''
function loadMusicApps24(force){
 if(!force&&musicListCache24)return musicListCache24
 if(deviceMusic&&VV.listMusicApps24){
  try{
   const arr=JSON.parse(VV.listMusicApps24())
   if(Array.isArray(arr))return musicListCache24=arr
  }catch(e){}
 }
 return musicListCache24=demoMusicApps24
}
function filterMusicApps24(val){
 musicFilter24=String(val||'').trim().toLowerCase()
 const box=document.getElementById('musicPickList24')
 if(box)box.innerHTML=musicPickerRows24()
}
function musicPickerRows24(){
 const cur=customMusic24().pkg
 const builtins=[
  {pkg:'__bluetooth__',label:'蓝牙音乐',media:true,builtin:true},
  {pkg:'com.ckx.media',label:'原车媒体',media:true,builtin:true}
 ]
 const q=musicFilter24
 const list=builtins.concat(loadMusicApps24(false)).filter(a=>!q||(a.label+' '+a.pkg).toLowerCase().indexOf(q)>=0)
 if(!list.length)return '<div class="empty14"><b>未找到匹配应用</b><p>可清空关键词查看车机全部已安装应用。</p></div>'
 return list.map(a=>{
  const active=cur===a.pkg
  const pArg=JSON.stringify(a.pkg).replace(/"/g,'&quot;')
  const lArg=JSON.stringify(a.label).replace(/"/g,'&quot;')
  return '<div class="mpRow24'+(active?' chosen':'')+'">'+
   '<button class="mpMain24" onclick="pickMusicApp24('+pArg+','+lArg+')">'+
   '<span><b>'+esc(a.label)+'</b>'+(a.media&&!a.builtin?'<em>推荐</em>':'')+'<small>'+esc(a.pkg==='__bluetooth__'?'蓝牙音频通道':a.pkg)+'</small></span>'+
   '<strong>'+(active?'当前默认 ✓':'设为默认')+'</strong></button>'+
   '<button class="mpOpen24" onclick="openCustomMusic24('+pArg+','+lArg+')">打开</button></div>'
 }).join('')
}
function musicPickerPage24(){
 const cur=customMusic24()
 return '<div class="musicPick24"><div class="mpBar24"><div>当前默认音乐源：<b>'+esc(cur.label)+'</b></div>'+
  '<input type="search" maxlength="40" value="'+esc(musicFilter24)+'" placeholder="搜索车机应用名或包名…" oninput="filterMusicApps24(this.value)">'+
  B('musicListCache24=null;draw()','刷新列表','')+'</div>'+
  '<div class="mpList24" id="musicPickList24">'+musicPickerRows24()+'</div></div>'
}
function sourceTitle(p){
 const cur=customMusic24()
 if(p&&cur.pkg&&p===cur.pkg)return cur.label
 if(p&&p.indexOf('bluetooth')>=0)return '蓝牙音乐'
 if(p==='com.ckx.media')return '原车媒体'
 if(p&&p.indexOf('netease')>=0)return '网易云音乐'
 if(p&&p.indexOf('luna')>=0)return '汽水音乐'
 if(p&&p.indexOf('beibei')>=0)return '贝贝音乐'
 if(p&&p.indexOf('tencent')>=0)return 'QQ音乐'
 if(p&&p.indexOf('kugou')>=0)return '酷狗音乐'
 if(p&&p.indexOf('kuwo')>=0)return '酷我音乐'
 if(p&&p.indexOf('ximalaya')>=0)return '喜马拉雅'
 if(p&&p.indexOf('spotify')>=0)return 'Spotify'
 if(p&&p.indexOf('apple.android.music')>=0)return 'Apple Music'
 if(p&&p.indexOf('bilibili')>=0)return '哔哩哔哩'
 if(p)return p.split('.').pop()||'音乐'
 return cur.label||'音乐'
}
const cloudPkg='com.netease.cloudmusic.iot'
const mc={tab:0,opened:false,request:0,queue:{},cloud:{},path:[],matches:[],stopped:false}
function sameSong(a,b){return !!a&&!!b&&!!a.title&&a.title===b.title&&a.pkg===b.pkg&&(a.artist||a.subtitle||'')===(b.artist||b.subtitle||'')}
// Keep callback names for existing native builds. The player does not host a widget.
function showWidgetTab(){return false}
function placeWidget(){}
function widgetReceive(){}
function loadShelf(){mc.path=[];mc.cloud={};mc.queue={};mc.matches=[]}
function musicNotice(s){toast(s)}
function queueRead(){
 if(!mc.opened||mc.stopped)return
 const pkg=live.pkg||cloudPkg,request=++mc.request
 if(deviceMusic&&!live.access)return queueReceive({state:'absent',request,pkg})
 if(mc.queue.pkg!==pkg)mc.queue={state:'loading',pkg}
 if(deviceMusic)VV.queueRead(pkg,request)
 else queueReceive({state:'ready',items:demoShelf.rows(),request,pkg})
}
function queueReceive(data){
 if(!mc.opened||data.request!==mc.request||data.pkg!==(live.pkg||cloudPkg))return
 mc.queue=data
 if(page==="正在播放")flowRefresh()
 if(page==='Jesson音乐'&&mc.tab===0)updatePane()
}
function cloudReceive(data){
 if(!mc.opened||mc.stopped)return
 if(data.state==='requested')return musicNotice(data.message)
 if(data.state==='ready'&&data.id!==currentFolder())return
 mc.cloud=data
 if(page==='Jesson音乐'&&mc.tab===1)updatePane(false)
}
function currentFolder(){return mc.path.length?mc.path[mc.path.length-1].id:''}
function openCloud(num){
 mc.cloud={state:'loading'}
 updatePane(false)
 if(deviceMusic)VV.cloudOpen(currentFolder(),num||0)
 else demoShelf.cloud()
}
function stopCenter(){
 mc.stopped=true;mc.opened=false;mc.request++;loadShelf()
}
function resumeCenter(){mc.stopped=false;if(page==='Jesson音乐'||page==='正在播放')draw()}
function startCenter(){
 if(mc.opened||mc.stopped)return
 mc.opened=true
 queueRead()
 if(mc.tab===1)openCloud()
}
function leaveCenter(){
 if(!mc.opened)return
 if(deviceMusic)VV.cloudClose()
 stopCenter();mc.stopped=false
}
function center(index){
 const next=index||0
 if(page==='Jesson音乐')return switchPane(next)
 mc.tab=next
 if(next===1){mc.path=[];mc.cloud={}}
 const opened=mc.opened
 go('Jesson音乐')
 if(opened&&next===1)openCloud()
 if(opened&&next===0)queueRead()
}
function switchPane(n){
 if(mc.tab===n&&n!==1)return
 mc.tab=n
 if(n===1){mc.path=[];mc.cloud={}}
 draw()
 if(n===0)queueRead()
 if(n===1)openCloud()
}
function centerBack(){
 if(mc.tab===1&&mc.path.length){const parent=mc.path.pop();openCloud(parent.from);return true}
 if(mc.tab!==0){switchPane(0);return true}
 return false
}
function centerChanged(changedTrack){
 if(mc.stopped||!mc.opened)return
 if(changedTrack)queueRead()
 if(page!=='Jesson音乐')return
 updateMini()
 if(mc.tab!==5)updatePane()
}
function chooseRow(n){
 const item=mc.matches[n];if(!item)return
 if(item.browsable){
  mc.path.push({id:item.id,title:item.title,from:mc.cloud.page||0})
  openCloud();return
 }
 if(!deviceMusic)return demoShelf.select(item.slot)
 if(item.now||sameSong(item,live)){if(playing)go('正在播放');else music(0);return}
 if(!item.playable)return toast('播放器只提供了曲目名称')
 if(item.slot!==undefined)return VV.queuePlay(item.pkg,item.slot,item.title,item.subtitle||'')
 if(item.id)return VV.cloudPlay(item.id)
}
function playSearch(){
 const input=document.getElementById('find14'),q=mc.queue
 if(!input||!input.value.trim())return
 if(deviceMusic&&q.search&&q.pkg===live.pkg&&q.pkg.includes('netease')){
  input.blur();VV.cloudQuery(q.pkg,input.value.trim())
 }
}
function toggleTrackSearch(){
 const row=document.getElementById('search14')
 if(!row)return
 row.hidden=!row.hidden
 if(!row.hidden)row.querySelector('input').focus()
}
function smallMedia(){
 let title=live.title||sourceTitle(live.pkg),sub=live.artist||(live.buffering?'连接中…':live.album||(!live.access&&deviceMusic?'请开启歌曲信息授权':'等待播放'))
 const art=live.art?'<img alt="" src="data:image/jpeg;base64,'+live.art+'">':''
 return '<button aria-label="打开播放器" class="jacket" onclick="go(\'正在播放\')"><span class="wax"></span><span class="sleeve scene'+sceneIndex(live)+'">'+art+'</span></button>'+
 '<div class="miniTitle"><button onclick="go(\'正在播放\')"><b>'+esc(title)+'</b><small>'+esc(sub)+'</small></button></div>'+
 '<div class="miniMeter"><div id=miniFill style="width:'+Math.max(0,Math.min(100,live.duration?elapsed*100000/live.duration:0))+'%"></div></div>'+
 '<div class="miniButtons">'+[-1,0,1].map((k,i)=>acBtn(['上一首','播放或暂停','下一首'][i],'music('+k+')',I(['skip-back',playing?'pause':'play','skip-forward'][i]))).join('')+'</div>'
}
function updateMini(){const box=document.getElementById('mini14');if(box)box.innerHTML=smallMedia()}
function sceneIndex(v){if(!deviceMusic&&window.demoShelf){const i=demoShelf.rows().findIndex(t=>t.title===v.title);if(i>=0)return i}let h=0;for(let c of (v.title||''))h=(h+c.charCodeAt(0))%6;return h}
function entryButton(label,action,icon,cls=''){return B(action,(icon||'')+label,'text14 '+cls)}
function requestCloudPlay(){
 if(!deviceMusic)return playing?go('正在播放'):demoShelf.select(track,true,elapsed)
 if(!live.access)return go('歌曲信息授权')
 if(live.pkg&&live.pkg.indexOf('netease')>=0){
  if(playing)return go('正在播放')
  return VV.play(0)
 }
 if(playing)return toast('请先暂停当前音源')
 VV.playNetEase();toast('正在请求网易云继续播放')
}
function emptyBlock(title,hint,cta=''){
 return '<div class=empty14><b>'+esc(title)+'</b>'+(hint?'<p>'+esc(hint)+'</p>':'')+'<div>'+cta+'</div></div>'
}
function displayList(){
 const queue=mc.tab===0,data=queue?mc.queue:mc.cloud
 const rows=(data.items||[]).map(t=>Object.assign({pkg:data.pkg},t))
 const search=queue&&data.search&&data.pkg&&data.pkg===live.pkg&&data.pkg.includes('netease')
 let title='',tools='',empty='',tail=''
 if(queue){
  const needsAccess=deviceMusic&&!live.access
  title=rows.length?'播放队列 · '+rows.length+(data.total>rows.length?' / '+data.total:''):sourceTitle(live.pkg)
  if(search)tools+=acBtn('网易云搜索播放','toggleTrackSearch()',libraryIcons.search)
  if(!needsAccess)tools+=acBtn('刷新队列','queueRead()',libraryIcons.reload)
  if(!rows.length){
   if(live.title)rows.push({title:live.title,subtitle:live.artist||live.album,pkg:live.pkg,now:true})
   if(needsAccess)empty=emptyBlock('连接播放器','授权后显示播放器分享的曲目、封面和歌词。',entryButton('歌曲信息授权',"go('歌曲信息授权')",I('settings')))
   else if(data.state==='loading')empty=emptyBlock('正在读取队列…')
   else if(live.title)empty=emptyBlock('仅同步了当前歌曲',data.message||'可用左侧按键切歌。')
   else empty=emptyBlock('还没有播放歌曲',data.message||'',entryButton('继续播放','music(0)',I('play'))+entryButton('浏览歌单','switchPane(1)',libraryIcons.folder))
  }
 }else{
  title=mc.path.length?mc.path[mc.path.length-1].title:'网易云音乐'
  if(mc.path.length)tools+=entryButton('上一级','centerBack()',I('chevron-left'))
  if(data.state!=='loading'&&!playing)tools+=entryButton('继续播放','requestCloudPlay()',I('play'))
  if(!rows.length){
   if(!data.state||data.state==='loading')empty=emptyBlock('正在读取歌单…')
   else empty=emptyBlock(data.state==='error'?'暂时无法读取歌单':'歌单为空',data.message||'播放器未分享歌单。',entryButton('重新连接','switchPane(1)',libraryIcons.reload)+entryButton('打开网易云','launch(0)',I('music-2')))
  }
  if(data.page||data.more)tail='<div class="pages14">'+(data.page?entryButton('上一页','openCloud('+(data.page-1)+')',I('chevron-left')):'')+(data.more?entryButton('下一页','openCloud('+(data.page+1)+')',I('chevron-right')):'')+'</div>'
  if(data.truncated)tail+='<small>此目录显示前 240 项</small>'
 }
 mc.matches=rows
 const head='<div class="listTitle"><b>'+esc(title)+'</b>'+tools+'</div>'
 const searchField=search?'<div class="search14" id="search14" hidden><input id="find14" type="search" maxlength="100" autocomplete="off" placeholder="输入歌曲或歌手" onkeydown="if(event.key===\'Enter\')playSearch()">'+entryButton('搜索播放','playSearch()',I('play'))+'</div>':''
 return head+searchField+'<div class="songList14">'+rows.map((t,i)=>{
  const selected=!t.browsable&&(sameSong(t,live)||(t.now&&t.pkg===live.pkg))
  const art=t.browsable?libraryIcons.folder:selected&&live.art?'<img alt="" src="data:image/jpeg;base64,'+live.art+'">':''
  const control=t.browsable?I('chevron-right'):selected?musical:t.playable?I('play'):''
  return '<div class="song14 '+(selected?'current':'')+'"><button '+(control?'onclick="chooseRow('+i+')"':'disabled')+'><span class="square14 '+(t.browsable?'folder14':'scene'+sceneIndex(t))+'">'+art+'</span><span><b>'+esc(t.title)+'</b><small>'+esc(t.subtitle||t.album||(t.browsable?'歌单':sourceTitle(t.pkg)))+'</small></span>'+control+'</button></div>'
 }).join('')+empty+tail+'</div>'
}
function updatePane(keep=true){
 const box=document.getElementById('list14');if(!box)return
 const list=box.querySelector('.songList14'),y=keep&&list?list.scrollTop:0
 const input=box.querySelector('#find14'),focus=input&&document.activeElement===input
 const searching=input&&!input.parentNode.hidden
 box.innerHTML=displayList()
 box.querySelector('.songList14').scrollTop=y
 const next=box.querySelector('#find14')
 if(next&&searching){next.parentNode.hidden=false;next.value=input.value;if(focus)next.focus()}
}
function sourceGrid(){
 const cur=customMusic24()
 const curBtn=B('openCustomMusic24()',I(cur.pkg==='__bluetooth__'?'bluetooth':cur.pkg==='com.ckx.media'?'radio':'music-2')+esc(cur.label)+'（默认）'+I('chevron-right'))
 return '<div class=sources14>'+curBtn+B("go('选择音乐应用')",I('settings')+'自选默认音乐应用'+I('chevron-right'))+B('bluetooth20()',I('bluetooth')+'蓝牙音乐'+I('chevron-right'))+B('settings20(1)',I('settings')+'蓝牙配对'+I('chevron-right'))+B('launch(7)',I('radio')+'原车媒体'+I('chevron-right'))+'</div>'
}
function musicCenter(){
 const items=[[0,'播放队列'],[1,'网易云歌单'],[5,'音源']]
 return '<div class="panel studio"><div class="bar14"><h2>'+musical+' 音乐中心</h2>'+(deviceMusic?'':'<small class=demo14>无声预览</small>')+items.map(([i,t])=>B('switchPane('+i+')',t,mc.tab===i?'chosen':'')).join('')+acBtn('关闭音乐中心',"go('')",I('x'))+'</div><div class="space14"><div id=mini14>'+smallMedia()+'</div><div class="pane14">'+(mc.tab===5?sourceGrid():'<div id=list14>'+displayList()+'</div>')+'</div></div></div>'
}
// Desktop-only silent fixtures. No device state, files, or networking.
if(!deviceMusic)window.demoShelf={
 rows(){return songs.concat(['远山','月下']).map((title,slot)=>({slot,title,subtitle:['白屿','夏日来信','南岸','林川','澄海'][slot],playable:true,pkg:cloudPkg}))},
 cloud(){cloudReceive({state:'ready',id:currentFolder(),pkg:cloudPkg,items:mc.path.length?this.rows():[{id:'demo',title:'沿途风景',subtitle:'示例歌单 · 5 首',browsable:true}]})},
 select(i,play=true,pos=0){
  const song=this.rows()[i]
  if(!song)return
  track=i
  syncMusic({access:true,pkg:cloudPkg,title:song.title,artist:song.subtitle,playing:play,duration:245000,pos:pos*1000,seek:true})
 },
 key(k){
  if(!live.pkg&&preferred===10)return bluetooth20()
  this.select((track+k+this.rows().length)%this.rows().length,k?true:!playing,k?0:elapsed)
 }
}
