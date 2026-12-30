let live={},autoStart=real&&!previewCar?VV.autoEnabled():false
const esc=v=>String(v||'').replace(/&/g,'&amp;').replace(/</g,'&lt;').replace(/>/g,'&gt;')
function musicTime(t){t=Math.floor(Math.max(0,t));return Math.floor(t/60)+':'+('0'+t%60).slice(-2)}
function syncMusic(obj){
 const old=live
 live=obj;playing=!!obj.playing
 const changedTrack=['pkg','title','artist','album','access'].some(k=>old[k]!==obj[k])
 if(changedTrack||obj.posKnown!==false&&!document.querySelector('#progress:active')){
  elapsed=Math.max(0,(obj.pos||0)/1000)
  anchorLyrics()
 }
 const nextText=sharedText(obj,old),lyricChanged=nextText!==activeLyrics||changedTrack
 const changed=['pkg','title','artist','duration','access','art','seek','playing','album','buffering','canPrev','canNext'].some(k=>old[k]!==obj[k])
 const hadLyrics=!!linked
 if(lyricChanged){
  lines=[];linked='';plainLyrics='';activeLyrics=nextText
  if(nextText)readLrc(songKeyNow(),nextText)
  const words=document.getElementById('words')
  if(words)delete words.dataset.line
 }
 if(changed&&(!page||page==='正在播放'||page==='歌曲信息授权')||
   page==='正在播放'&&lyricChanged&&hadLyrics!==!!linked)draw()
 if(changed)centerChanged(changedTrack)
 paintLyrics()
}
function systemPage(i){if(!real||previewCar)return toast('电脑模拟 · 系统设置入口');if(!VV.systemPage(i))toast('车机未开放此设置入口')}
function scrubMusic(input,commit){
 elapsed=Number(input.value)
 anchorLyrics()
 input.style.setProperty('--pct',elapsed/input.max*100+'%')
 setText('songpos',musicTime(elapsed))
 paintLyrics()
 if(commit&&deviceMusic&&live.seek)VV.seek(Math.round(elapsed*1000))
}
function player(big=false){return flowPlayer(!big)}
function grid(entries){return '<div class="quickgrid">'+entries.map(([name,act,icon])=>B(act,(I(icon)||I('settings'))+'<span>'+name+'</span>')).join('')+'</div>'}
function extras(){
 if(page==='正在播放')return player(true)
 if(page==='歌曲信息授权')return '<div class=sheet><h2>'+(real?live.access?'已授权':'未授权':'电脑演示')+'</h2><p>用于显示歌名、封面和播放器提供的歌词。</p><p>安卓通知使用权范围较广。Jesson 桌面读取媒体会话。开启导航提示后还会读取高德常驻通知，内容不写入报告。授权后先播放一首歌，再返回桌面。</p>'+B('systemPage(0)','打开通知使用权设置','primary')+'</div>'

}
function changeAuto(){autoStart=!autoStart;if(real&&!previewCar)VV.prefs(autoStart,preferred);draw()}
function services(){
 return grid([['车辆设置','original(0)','car'],['系统设置','original(1)','settings'],['消息中心','original(2)','bell'],['个人中心','original(3)','circle-user-round'],['原车空调',"if(deviceMusic)VV.openClimate();else toast('预览 · 原车空调')",'fan']])
}
function library(){
 if(page==='音乐来源')return sourceGrid()
 return grid(apps.map((a,i)=>[a,'launch('+i+')',['music-2','music-2','music-2','navigation','cloud','music-2','play','radio','bluetooth','cloud'][i]]))
}

const songKeyNow=()=>real||live.pkg?JSON.stringify([live.pkg,live.title,live.artist]):songs[track]
let lines=[],linked=''
setInterval(()=>{if(!document.hidden&&playing&&(linked||!deviceMusic)&&(!page||page==='正在播放'))paintLyrics()},300)
