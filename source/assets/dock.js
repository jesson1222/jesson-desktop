const glyph=(body,fill='none',extra='')=>`<svg viewBox="0 0 32 32" fill="${fill}" stroke="currentColor" stroke-linecap="round" stroke-linejoin="round" ${extra}>${body}</svg>`
const solid=d=>glyph('<path d="'+d+'"/>','currentColor','style="stroke:none"')
const tile=(bg,art)=>`<span class="tile" style="background:linear-gradient(145deg,${bg})">${glyph(art)}</span>`
icons.weatherCloud=icons.cloud; Object.assign(icons,{
house:glyph('<path d="M4 15Q4 12 7 10L13 6Q16 4 19 6L25 10Q28 12 28 15V23Q28 27 24 27H21V22Q21 18 17 18H15Q11 18 11 22V27H8Q4 27 4 23Z"/>'),
car:glyph('<path d="M4 18Q4 16 6 14L8 9Q9 7 12 7H20Q23 7 24 9L26 14Q28 16 28 18V24Q28 26 25 26L23 23H9L7 26Q4 26 4 24ZM6 14Q16 13 26 14M3 13H5M27 13H29M7 18L11 19M25 18L21 19"/>'),
fan:solid('M16 14C9 11 10 4 16 3C24 2 24 8 18 14Z M18 16C21 9 28 10 29 16C30 24 24 24 18 18Z M16 18C23 21 22 28 16 29C8 30 8 24 14 18Z M14 16C11 23 4 22 3 16C2 8 8 8 14 14Z M18 16A2 2 0 1 1 14 16A2 2 0 1 1 18 16'),
'refresh-cw':glyph('<path d="M3 21V17Q3 15 7 14L11 9H21L26 14Q29 15 29 18V22H4M10 18Q15 13 22 18M19 14L22 18L18 19"/>'),
play:solid('M8 6Q8 3 11 5L27 14Q30 16 27 18L11 27Q8 29 8 26Z'),
pause:solid('M8 6H14V26H8ZM18 6H24V26H18Z'),
'skip-back':solid('M6 6H9V26H6ZM25 6Q25 4 23 5L10 15V17L23 27Q25 28 25 26Z'),
'skip-forward':solid('M26 6H23V26H26ZM7 6Q7 4 9 5L22 15V17L9 27Q7 28 7 26Z'),
audio:tile('#ff70ae,#b537ef 55%,#663bf5','<path d="M6 14V18M11 10V22M16 6V26M21 12V20M26 14V18"/>'),
navigation:tile('#56d7ff,#1765ef 75%','<path fill="white" stroke="none" d="M5 17L27 5L18 28L15 19Z"/>'),
cloud:tile('#73afff,#5a54ea','<path d="M10 23A6 6 0 0 1 9 11A8 8 0 0 1 24 14A5 5 0 0 1 23 24H10Z"/>'),
'layout-grid':tile('#6bcfff,#3765ed','<g fill="white" stroke="none"><rect x="5" y="5" width="10" height="10" rx="4"/><rect x="17" y="5" width="10" height="10" rx="4"/><rect x="5" y="17" width="10" height="10" rx="4"/><rect x="17" y="17" width="10" height="10" rx="4"/></g>')
})
icons.files=tile('#ffce58,#ee9224','<path fill="#ffe8b4" stroke="none" d="M3 10Q3 7 6 7H12L15 10H26Q29 10 29 13V23H3Z"/><rect fill="white" stroke="none" x="3" y="13" width="26" height="13" rx="3"/>')
function openFiles(){if(real&&!previewCar&&VV.files)VV.files();else toast('文件 · 在车机上选择 U 盘')}
icons['layout-grid']=glyph('<rect x="4" y="4" width="9" height="9" rx="2.7"/><rect x="19" y="4" width="9" height="9" rx="2.7"/><rect x="4" y="19" width="9" height="9" rx="2.7"/><rect x="19" y="19" width="9" height="9" rx="2.7"/>')
icons.files=glyph('<path d="M3 23V8Q3 5 6 5H13L16 9H26Q29 9 29 12V23Q29 26 26 26H6Q3 26 3 23Z"/>')
function dock(){
const key=(action,k,title,active=false)=>B(action,I(k)+(real?'<span class=caption>'+title+'</span>':''),active?'selected':'').replace('<button','<button aria-label="'+title+'" title="'+title+'"')
if(real)return key("go('')",'house','首页',!page)+key('jump(0)','settings','设置',page==='设置')+(compact21()?B('cabinTab16(1)',I('fan'),'slim21').replace('<button','<button aria-label="空调"'):airDock18())+key("go('应用')",'layout-grid','全部应用',page==='应用')+key('openFiles()','files','文件')
return key("go('')",'house','首页',!page)+key("go('车辆信息')",'car','车辆信息',page==='车辆信息')+key("jump(0)",'settings','设置',page==='设置')+'<i></i>'+
(real?B("go('空调')",I('fan')+' 空调预览'):zone(0)+B("go('空调')",I('fan')+' '+(on('电源')?fan:0),'air')+key("acSwitch('内循环')",airName(),airName(),on('电源')&&on('内循环')))+
'<i></i>'+key("go('音乐来源')",'audio','音乐来源')+key('launch(3)','navigation','高德地图')+key('launch(6)','play','红果短剧')+key("go('应用')",'layout-grid','应用',page==='应用')+key('openFiles()','files','文件')+'<i></i>'+
(real?B("showShade20()",'控制中心'):B("acSwitch('A/C')",'A/C',on('电源')&&on('A/C')?'on':'')+zone(1))}



icons.drama=tile("#ff7757,#e22448",'<path fill="white" stroke="none" d="M12 8L25 16L12 24Z"/>')
icons.cargo=tile("#22e5ff,#0284c7 58%,#4f46e5",'<rect x="9" y="5" width="14" height="22" rx="3" stroke="white" stroke-width="2.2" fill="none"/><path d="M14 23h4" stroke="white" stroke-width="2.2" stroke-linecap="round"/><path d="M4 12a9 9 0 0 1 3-3M28 12a9 9 0 0 0-3-3" stroke="white" stroke-width="2" stroke-linecap="round"/>')

const shape=d=>'<svg viewBox="0 0 32 32" fill="currentColor"><path d="'+d+'"/></svg>'
icons.play=shape('M7 5Q7 2 10 4L28 15Q30 16 28 17L10 28Q7 30 7 27Z')
icons.pause=shape('M7 5H13V27H7ZM19 5H25V27H19Z')
icons['skip-forward']=shape('M5 7Q5 5 7 6L22 15V7Q22 5 24 5Q26 5 26 7V25Q26 27 24 27Q22 27 22 25V17L7 26Q5 27 5 25Z')
icons['skip-back']=icons['skip-forward'].replace('<svg ','<svg style="transform:scaleX(-1)" ')

