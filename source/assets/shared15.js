// Filter the selected session's shared text only. Never query an online lyric source.
const lyricStamp=/\[\d{1,3}:\d{1,2}(?:[.:,]\d{1,3})?\]/
let previousExtras={},plainLyrics='',activeLyrics=''
function sharedText(obj,old){
 const switching=old.pkg===obj.pkg&&old.title&&obj.title&&
   (old.title!==obj.title||(old.artist&&obj.artist&&old.artist!==obj.artist))
 let timed='',plain=''
 if(!obj.pkg||old.pkg!==obj.pkg)previousExtras={}
 for(const key of ['lrc','stateLrc','sessionLrc','notifyLrc']){
  const s=obj[key]
  if(typeof s!=='string'||s.length>65536||!s.trim())continue
  // A player may leave a previous track's extras attached for several callbacks.
  {
   if(switching&&s===old[key])previousExtras[key]=s
   if(previousExtras[key]===s)continue
   delete previousExtras[key]
  }
  const v=s.replace(/\\r\\n|\\n|\r\n?/g,'\n').replace(/\u0000/g,'').trim()
  if(lyricStamp.test(v)){if(v.length>timed.length)timed=v}
  else if(!plain)plain=v
 }
 return timed||plain
}
function readLrc(key,text){
 if(key!==songKeyNow()||typeof text!=='string')return
 const rows=[],offset=Number((text.match(/\[offset:\s*([+-]?\d+)\]/i)||[])[1]||0)/1000
 for(const row of text.split(/\r\n?|\n/)){
  const re=/\[(\d{1,3}):(\d{1,2})(?:[.:,](\d{1,3}))?\]/g
  const content=row.replace(re,'').replace(/<\d+:\d+(?:\.\d+)?>/g,'').trim()
  if(!content)continue
  let m
  while((m=re.exec(row))&&rows.length<2400){
   if(Number(m[2])<60)rows.push([Number(m[1])*60+Number(m[2])+Number('0.'+(m[3]||0))-offset,content])
  }
 }
 lines=rows.sort((a,b)=>a[0]-b[0])
 plainLyrics=lines.length?'':text.replace(/^\s*\[(?:ar|ti|al|by|offset|length|re|ve):[^\]]*\]\s*$/gim,'').trim()
 linked=lines.length||plainLyrics?key:''
}
let lyricAnchor=0,lyricBase=0
function anchorLyrics(){lyricAnchor=performance.now();lyricBase=elapsed}
function lyricIndex(){
 // Use the native position as the anchor, not the rounded one-second progress display.
 const running=playing&&!live.buffering&&!document.querySelector('#progress:active')
 const now=running?lyricBase+(performance.now()-lyricAnchor)/1000*(Number(live.speed)||1):elapsed
 let low=0,high=lines.length
 while(low<high){const mid=(low+high)>>1;if(lines[mid][0]<=now)low=mid+1;else high=mid}
 return low-1
}
function paintLyrics(){
 if(page==="正在播放")paintVerse21()
 const el=document.getElementById('words'),home=document.getElementById('homeLyric'),desk=document.getElementById('deskLyric24')
 if(!el&&!home&&!desk)return
 const valid=linked&&linked===songKeyNow(),timed=valid&&lines.length&&live.posKnown!==false
 const n=timed?lyricIndex():-1
 if(desk){
  let nowText='',nextText='',empty=false
  if(timed&&n>=0){
   nowText=lines[n][1]||''
   nextText=(lines[n+1]&&lines[n+1][1])||''
  }else if(valid&&plainLyrics){
   const split=plainLyrics.split(/\r?\n/).map(s=>s.trim()).filter(Boolean)
   nowText=split[0]||''
   nextText=split[1]||''
  }else if(!deviceMusic&&typeof flow!=='undefined'&&flow.demo&&typeof sampleVerse21!=='undefined'){
   const idx=Math.min(sampleVerse21.length-1,Math.max(0,Math.floor(elapsed/5)))
   nowText=sampleVerse21[idx][1]||''
   nextText=(sampleVerse21[idx+1]&&sampleVerse21[idx+1][1])||''
  }else{
   empty=true
   nowText=live.title?(live.title+(live.artist?' · '+live.artist:'')):'暂无歌词 · 点击播放或导入歌词'
  }
  desk.classList.toggle('empty',empty)
  const nowEl=desk.querySelector('.dlNow24'),nextEl=desk.querySelector('.dlNext24')
  if(nowEl&&nowEl.textContent!==nowText)nowEl.textContent=nowText
  if(nextEl&&nextEl.textContent!==nextText)nextEl.textContent=nextText
 }
 if(home){
  const text=n>=0?lines[n][1]:valid&&plainLyrics&&!plainLyrics.includes('\n')?plainLyrics:''
  const value=text||home.dataset.rest
  if(home.textContent!==value)home.textContent=value
 }
 if(!el||!valid)return
 if(!timed){
  if(el.dataset.line!=='text'){
   el.dataset.line='text'
   el.innerHTML='<div class="sharedText"></div>'
   el.firstChild.textContent=plainLyrics||lines.map(l=>l[1]).join('\n')
  }
  return
 }
 if(el.dataset.line===String(n))return
 el.dataset.line=String(n)
 el.innerHTML=[n-1,n,n+1].map(i=>'<div class="'+(i===n?'lineCurrent':'lineSide')+'">'+esc(lines[i]&&lines[i][1])+'</div>').join('')
}
