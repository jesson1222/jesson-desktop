const symbols21=(()=>{
const path=d=>'<path d="'+d+'"/>', accent=s=>'<g stroke="#008e91">'+s+'</g>',fill=d=>'<path fill="#b9e7e7" stroke="none" d="'+d+'"/>',circle=(x,y,r)=>'<circle cx="'+x+'" cy="'+y+'" r="'+r+'"/>',repeat=(n,x,y,s)=>Array.from({length:n},(_,i)=>'<g transform="rotate('+360*i/n+' '+x+' '+y+')">'+s+'</g>').join('')
const fan=repeat(5,50,50,'<path fill="#c4ebea" d="M45 38C39 24 47 11 61 13Q72 15 66 22Q58 29 56 38Z"/>')+accent(circle(50,50,6))
const seat=path('M22 15Q29 13 31 19L33 26Q34 30 30 31L20 32Q16 32 15 28L14 22Q13 16 22 15ZM19 40Q31 35 35 46L43 63Q57 58 74 59Q84 59 85 68Q86 74 79 75L43 77Q33 77 30 69Z M39 86H79')
const snow=repeat(6,50,50,path('M50 50V15M41 22L50 30L59 22'))
const road=path('M12 60Q36 54 53 59T88 60M21 85C24 73 58 73 48 58M79 85C80 72 62 70 57 60')+accent(path('M48 85L51 81M55 73L56 71'))
const samples=[
['主页',path('M14 45Q14 39 20 34L43 16Q50 11 57 16L80 34Q86 39 86 45V74Q86 85 75 85H63V65Q63 59 57 59H43Q37 59 37 65V85H25Q14 85 14 74Z')+accent(path('M41 44H59'))],
['车辆',path('M12 57Q12 48 20 42L27 26Q29 21 37 21H63Q71 21 73 26L80 42Q88 48 88 57V76Q88 80 84 80H77Q73 80 73 73H27Q27 80 23 80H16Q12 80 12 76ZM20 42Q50 39 80 42M11 37L20 40M89 37L80 40M21 53L30 55M79 53L70 55')+accent('<path fill="#c3ebea" d="M38 54H62L59 64H41Z"/>'+path('M50 54V60'))],
['设置',repeat(8,50,50,path('M35.46 14.89Q39 13 42 13L44 7H56L58 13Q62 13 64.54 14.89').replace('14.89','14.89'))+accent(circle(50,50,15))],
['风量',fan],
['前窗除雾',path('M30 76L10 31Q50 10 90 31L70 76M30 76L34 75M66 75L70 76')+accent([38,50,62].map(x=>path('M'+x+' 81c6 -14 -6 -20 0 -36m-4 5 4 -6 4 6')).join(''))],
['座椅加热',seat+accent([50,64,78].map(x=>path('M'+x+' 48c8 -11 -8 -15 0 -27')).join(''))],
['座椅通风',seat+'<g transform="translate(41 6) scale(.47)" stroke-width="6">'+fan+'</g>'],
['极速降温',accent('<g transform="translate(15 1) scale(.97)">'+snow+'</g>')+path('M13 34H24M6 50H38M13 66H24')],
['长途舒适',road+accent('<g transform="translate(23 4) scale(.54)" stroke-width="6">'+snow+'</g>')],
['长途舒适',road+accent(circle(50,30,12)+repeat(8,50,30,path('M50 8V12')))]
]

const art={}
'house car settings fan front heat cool rapid winter summer'.split(' ').forEach((k,i)=>art[k]=samples[i][1])
const plus=(k,d,a='')=>art[k]=path(d)+(a?accent(path(a)):'')
const box=(x,y,w,h,r)=>'<rect x="'+x+'" y="'+y+'" width="'+w+'" height="'+h+'" rx="'+r+'"/>'
plus('files','M10 30Q10 20 20 20H39L49 30H80Q90 30 90 40V72Q90 81 81 81H19Q10 81 10 72Z','M11 42H89')
art['layout-grid']=box(13,13,29,29,8)+box(13,58,29,29,8)+box(58,58,29,29,8)+accent(box(58,13,29,29,8))
plus('fire','M36 86C4 64 43 39 44 12Q69 25 63 52Q74 47 76 37Q94 65 65 86','M44 86Q33 74 51 56Q69 75 56 86')
plus('wind','M10 36H51C70 36 65 9 49 17L44 22M9 52H78C96 52 93 28 79 30L74 32','M19 68H57C75 68 67 93 51 83')
art.defog=art.front+path('M50 9V2')
art.rear=box(11,18,78,64,7)+accent([33,50,67].map(x=>path('M'+x+' 68c11 -13 -11 -20 0 -36')).join(''))
for(const k of ['face','feet'])art[k]=circle(76,17,7)+path('M73 36L62 57Q60 62 54 62H35L22 85')+accent(path(k==='face'?'M10 34H49L37 22M49 34L37 46':'M10 19L38 47H18M38 47V27'))
plus('内循环','M9 70V52L22 44L34 26H66L78 44L91 52V70Z','M31 57Q30 41 50 41T69 57L59 51M69 57L76 48')
plus('外循环','M10 53V71H90V52L77 44L65 26H39L34 33','M8 23Q32 27 50 56L33 53M50 56L52 40')
plus('undo','M36 17L14 39L36 61M14 39H59A22 22 0 0 1 59 83H51')
plus('custom','M14 85L19 63L69 13L86 30L36 80Z','M59 23L76 40')
plus('play','M27 18Q27 12 33 15L84 47Q89 50 84 53L33 85Q27 88 27 82Z')
art.pause=box(24,17,14,66,5)+box(62,17,14,66,5)
plus('skip-forward','M18 20L65 50L18 80Z','M81 20V80')
art['skip-back']='<g transform="translate(100 0) scale(-1 1)">'+art['skip-forward']+'</g>'
plus('navigation','M10 45L89 11L56 90L44 57Z','M44 57L62 39')
art['map-pin']=path('M50 90Q18 60 18 40A32 32 0 1 1 82 40Q82 60 50 90Z')+accent(circle(50,40,10))
plus('bluetooth','M23 27L73 68L46 90V10L73 32L23 73')
plus('signal','M15 78V73M38 78V55M61 78V36','M84 78V17')
plus('wifi','M8 35Q50 1 92 35M22 51Q50 28 78 51M36 66Q50 55 64 66','M49 80H51')
plus('settings-2','M12 31H24M46 31H88M12 69H54M76 69H88')
art['settings-2']+=accent(circle(35,31,11)+circle(65,69,11))
plus('x','M21 21L79 79M21 79L79 21')
plus('chevron-left','M62 19L31 50L62 81')
plus('chevron-right','M38 19L69 50L38 81')
plus('store','M17 32H83L89 84H11Z','M34 43V28A16 16 0 0 1 66 28V43')
art.search=circle(42,42,29)+accent(path('M63 63L87 87'))
plus('queue','M13 21H86M13 49H54M13 77H45','M65 47L87 62L65 77Z')
plus('sort','M12 22H62M12 49H48M12 76H36','M76 30V79L64 67M76 79L88 67')
plus('reload','M84 41A35 35 0 1 0 82 65','M84 16V41H59')
plus('text','M21 12H79V88H21Z','M35 33H65M35 50H65M35 67H54')
plus('broom','M10 64L46 28L73 55L43 85H29Z','M60 41L88 13M28 47L55 74')
art.snowflake=snow
art.sun=circle(50,50,20)+accent(repeat(8,50,50,path('M50 9V17')))
plus('moon','M62 12A39 39 0 1 0 88 59A32 32 0 0 1 62 12Z')
plus('cloud','M27 66A17 17 0 0 1 26 32A25 25 0 0 1 74 36A15 15 0 0 1 74 66Z')
art['cloud-rain']=art.cloud+accent(path('M32 77L27 87M52 77L47 87M72 77L67 87'))
art['cloud-snow']=art.cloud+accent(path('M29 81H30M49 81H50M69 81H70'))
art['cloud-sun']=art.cloud+accent(path('M66 15Q85 9 86 28'))
plus('radio','M29 27Q7 50 29 73M71 27Q93 50 71 73M15 14Q-14 50 15 86M85 14Q114 50 85 86')
art.radio+=accent(circle(50,50,9))
plus('volume-2','M12 37H27L50 18V82L27 63H12Z','M64 36Q77 50 64 64M76 23Q100 50 76 77')
art['volume-x']=art['volume-2'].split('<g')[0]+accent(path('M65 39L87 61M65 61L87 39'))
art['circle-user-round']=circle(50,50,39)+circle(50,39,13)+accent(path('M24 78Q50 46 76 78'))
art['credit-card']=box(9,20,82,60,10)+accent(path('M10 39H90M23 65H40'))
plus('gauge','M15 76A40 40 0 1 1 85 76Z','M50 60L69 36')
plus('bell','M15 72Q25 64 25 40A25 25 0 0 1 75 40Q75 64 85 72Z','M42 84Q50 91 58 84')
art['music-2']=path('M37 72V24L83 14V62M37 39L83 29')+accent(circle(25,72,12)+circle(71,62,12))
Object.assign(art,{audio:art['music-2'],weatherCloud:art.cloud,'refresh-cw':art['内循环'],folder:art.files,find:art.search})
plus('plus','M16 50H84M50 16V84')
art.disc=circle(50,50,39)+circle(50,50,8)+accent(path('M24 50A26 26 0 0 1 50 24M76 50A26 26 0 0 1 50 76'))
art.rpm=path('M12 66a39 39 0 1 1 76 0M18 82H82M26 34L32 40M50 20V28')+accent(path('M50 58L70 32'))
plus('water','M33 58V20a9 9 0 0 1 18 0V58a17 17 0 1 1-18 0M66 28H83M66 45H79M66 62H83','M42 39V71')
art.battery=box(10,30,80,53,6)+path('M24 17H38M62 17H76')+accent(path('M24 56H38M60 56H76M68 48V64'))
const result={}
for(const [k,s] of Object.entries(art)){
 result[k]='<svg class="sl-icon" aria-hidden="true" viewBox="0 0 100 100" fill="none" stroke="currentColor" stroke-linecap="round" stroke-linejoin="round"><g stroke-width="5">'+s.replace(/#008e91/g,'var(--detail21,currentColor)').replace(/#c4ebea/g,'var(--blade21,#b9e7e7)')+'</g></svg>'
}
Object.assign(icons,result)
return result
})()
