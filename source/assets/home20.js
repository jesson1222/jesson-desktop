const themes20=['雪境','静界','云端']
function themeIndex20(){try{return ['0','1','2'].indexOf(localStorage[styleKey21('theme20.'+profile)])>0?Number(localStorage[styleKey21('theme20.'+profile)]):0}catch(e){return 0}}
function themeName20(){return themes20[themeIndex20()]}
function themePick20(){go('主题包')}
function themePage20(){
 return '<div class="themes20">'+themes20.map((t,i)=>B('useTheme20('+i+')','<span>'+t+(i===themeIndex20()?' ✓':'')+'</span>','sample20 t'+i)).join('')+'</div>'
}
function useTheme20(i){try{localStorage[styleKey21('theme20.'+profile)]=i+''}catch(e){return toast('主题保存失败')}draw()}
function navAllowed20(){try{return localStorage.route20==='1'}catch(e){return false}}
function navAllow20(){
 try{localStorage.route20=navAllowed20()?'0':'1'}catch(e){return toast('未能保存')}
 draw();if(navAllowed20()&&deviceMusic&&!live.access)go('歌曲信息授权')
}
function festival20(t){
 const f={'1-1':'元旦','3-8':'妇女节','5-1':'劳动节','6-1':'儿童节','10-1':'国庆节','12-25':'圣诞节'}[(t.getMonth()+1)+'-'+t.getDate()]
 let lunar=''
 try{
  const parts=new Intl.DateTimeFormat('zh-CN-u-ca-chinese',{month:'numeric',day:'numeric'}).formatToParts(t)
  const key=parts.filter(x=>x.type==='month'||x.type==='day').map(x=>x.value).join('-')
  lunar=({'1-1':'春节','1-15':'元宵节','5-5':'端午节','7-7':'七夕','8-15':'中秋节','9-9':'重阳节'})[key]||''
 }catch(e){}
 return f||lunar?'　·　'+(lunar||f):''
}
let skyIndex20=0
function skyKind20(c,w){
 return c>=95?'雷雨':c>=71&&c<=77||c===85||c===86?'雪':c>=51?'雨':c>=45?'雾':w>=30?'大风':c===3?'阴':c?'多云':'晴'
}
function light20(v){
 const n=String(v).trim().toLowerCase()
 if(['1','true','on','开','开启'].includes(n))return true
 if(['0','false','off','关','关闭'].includes(n))return false
 return null
}
function syncLamp20(v){
 const night=light20(v)
 if(followLamp20&&night!==null&&on('夜间模式')!==night)switchNight20(true)
}
function followLampMode20(){
 followLamp20=true
 const k='car.basic.head_light_status'
 if(Date.now()-seen[k]<60000&&light20(rawData[k])!==null)syncLamp20(rawData[k])
 else toast('等待车辆大灯信号')
 savePrefs();draw()
}
