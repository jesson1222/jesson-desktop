function tab21(on){
 document.querySelector('.air-shell').classList.toggle('scenes21',on)
 document.querySelectorAll('.switch21 button').forEach((b,i)=>b.setAttribute('aria-pressed',String(i===+on)))
}



