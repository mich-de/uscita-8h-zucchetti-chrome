const $ = id => document.getElementById(id);
const fields = ['in1','out1','in2','target'];
const todayKey = () => new Date().toLocaleDateString('en-CA');

function toMin(v){ if(!v) return null; const [h,m]=v.split(':').map(Number); return h*60+m; }
function fmt(min){ min=Math.max(0,Math.round(min)); return Math.floor(min/60)+'h'+String(min%60).padStart(2,'0'); }
function clock(min){ min=((Math.round(min)%1440)+1440)%1440; return String(Math.floor(min/60)).padStart(2,'0')+':'+String(min%60).padStart(2,'0'); }
function nowMin(){ const d=new Date(); return d.getHours()*60+d.getMinutes()+d.getSeconds()/60; }

function compute(){
  const in1=toMin($('in1').value), out1=toMin($('out1').value), in2=toMin($('in2').value);
  const target=toMin($('target').value) || 480;
  const now=nowMin();
  let worked=0, pause=0, exit=null, state='—', msg="Inserisci l'entrata per iniziare";
  if(in1!==null){
    if(out1!==null && out1>in1){
      worked += out1-in1;
      if(in2!==null && in2>out1){
        pause = in2-out1;
        worked += Math.max(0, now-in2);
        exit = in2 + Math.max(0, target-(out1-in1));
        state = now>=exit ? 'Fatto ✓' : 'In servizio';
      } else {
        pause = Math.max(0, now-out1);
        exit = now + Math.max(0, target-worked);
        state = 'In pausa';
      }
    } else {
      worked = Math.max(0, now-in1);
      exit = in1 + target;
      state = now>=exit ? 'Fatto ✓' : 'In servizio';
    }
  }
  const missing = Math.max(0, target-worked);
  $('exit').textContent = exit===null ? '--:--' : clock(exit);
  $('worked').textContent = fmt(worked);
  $('missing').textContent = fmt(missing);
  $('break').textContent = fmt(pause);
  $('progress').style.width = Math.min(100, worked/target*100)+'%';
  const pill=$('status'); pill.textContent=state; pill.classList.toggle('done', state==='Fatto ✓');
  if(exit!==null){
    const diff=exit-now;
    msg = diff>0 ? 'Mancano '+fmt(diff)+' all\'uscita' : 'Obiettivo raggiunto da '+fmt(-diff)+' — puoi timbrare l\'uscita';
    if(state==='In pausa') msg='Se rientri ora, esci alle '+clock(exit);
  }
  $('countdown').textContent=msg;
  // Timbratura mancante / secondo ingresso entro le 15:00
  const deadline=15*60; let warn='';
  const n=[in1,out1,in2].filter(v=>v!==null).length;
  if(n===0 && now>=570) warn='⚠ Entrata mancante: aggiorna da Zucchetti o inseriscila a mano.';
  else if(n===1 && now>=deadline-90) warn='⚠ Manca uscita pausa e rientro: secondo ingresso entro le 15:00 per le 8 ore.';
  else if(n===2){
    const closed=out1-in1, exitDl=deadline+Math.max(0,target-closed), exitNow=now+Math.max(0,target-closed);
    if(now<deadline-15) warn='In pausa: secondo ingresso entro le 15:00, rientrando allora esci alle '+clock(exitDl)+'.';
    else if(now<deadline) warn='⏰ Secondo ingresso entro le 15:00: rientrando ora esci alle '+clock(exitNow)+'.';
    else warn='⚠ Rientro mancante oltre le 15:00: rientrando ora esci alle '+clock(exitNow)+' per le 8 ore.';
  } else if(n>=3 && in2>deadline) warn='Secondo ingresso oltre le 15:00: uscita alle '+clock(exit)+' per le 8 ore.';
  // Finestra primo ingresso 08:30–09:30, uscita massima 19:30
  const firstFrom=510, firstBy=570, exitBy=1170; let extra='';
  if(in1!==null && in1<firstFrom) extra+='Primo ingresso prima delle 08:30 (finestra 08:30–09:30). ';
  if(in1!==null && in1>firstBy) extra+='⚠ Primo ingresso oltre le 09:30 (finestra 08:30–09:30). ';
  if(in1===null && now>=firstFrom && now<firstBy) extra+='Finestra primo ingresso aperta: entra entro le 09:30. ';
  if(out1!==null && out1<750) extra+='Uscita pausa prima delle 12:30. ';
  if(in2!==null && out1!==null && in2-out1<30) extra+='⚠ Pausa sotto i 30 minuti minimi. ';
  if(n===2 && now-out1<30) extra+='Pausa minima 30 minuti: rientro non prima delle '+clock(out1+30)+'. ';
  if(exit!==null && exit>exitBy && n%2===1) extra+='⚠ Uscita calcolata '+clock(exit)+' oltre il massimo 19:30: uscendo alle 19:30 mancano '+Math.round(exit-exitBy)+' minuti alle 8 ore. ';
  if(extra) warn=(warn?warn+' ':'')+extra.trim();
  const w=$('warn'); w.textContent=warn; w.style.display=warn?'block':'none';
  return exit;
}

function saasUrl(){
  let u=($('saas').value||'').trim().replace(/\/+$/,'');
  if(u && !/^https?:\/\//i.test(u)) u='https://'+u;
  return u || 'https://saas.hrzucchetti.it/tuaazienda';
}

async function save(){
  const data={date:todayKey(), notify:$('notify').checked, saas:$('saas').value.trim()};
  fields.forEach(f=>data[f]=$(f).value);
  await chrome.storage.local.set({uscita8h:data});
  const exit=compute();
  chrome.runtime.sendMessage({type:'schedule', exitMinutes:exit, notify:$('notify').checked});
}

async function load(){
  $('today').textContent=new Date().toLocaleDateString('it-IT',{weekday:'long',day:'numeric',month:'long'});
  const {uscita8h}=await chrome.storage.local.get('uscita8h');
  if(uscita8h && uscita8h.date===todayKey()){
    fields.forEach(f=>{ if(uscita8h[f]) $(f).value=uscita8h[f]; });
    $('notify').checked = uscita8h.notify!==false;
  }
  const {saasConfig}=await chrome.storage.local.get('saasConfig');
  if(saasConfig) $('saas').value=saasConfig;
  else if(uscita8h && uscita8h.saas) $('saas').value=uscita8h.saas;
  compute();
}

fields.forEach(f=>$(f).addEventListener('change',save));
$('notify').addEventListener('change',save);
$('saas').addEventListener('change',async()=>{
  await chrome.storage.local.set({saasConfig:$('saas').value.trim()});
  $('syncmsg').textContent='Portale salvato: '+saasUrl();
  save();
});
document.querySelectorAll('[data-now]').forEach(b=>b.addEventListener('click',()=>{
  const d=new Date();
  $(b.dataset.now).value=String(d.getHours()).padStart(2,'0')+':'+String(d.getMinutes()).padStart(2,'0');
  save();
}));
async function applyPunches(punches, when){
  if(!punches || !punches.length) return false;
  $('in1').value=punches[0]||''; $('out1').value=punches[1]||''; $('in2').value=punches[2]||'';
  await save();
  $('syncmsg').textContent='Timbrature lette da Zucchetti'+(when?' alle '+when:'')+': '+punches.join(' · ');
  return true;
}

async function syncFromZucchetti(openIfMissing){
  $('syncmsg').textContent='Leggo le timbrature da Zucchetti…';
  const tabs=await chrome.tabs.query({url:'https://saas.hrzucchetti.it/*'});
  for(const tab of tabs){
    try{
      const res=await chrome.tabs.sendMessage(tab.id,{type:'scrape'});
      if(res && await applyPunches(res.punches)) return;
    }catch(e){}
  }
  // Ultima sincronizzazione salvata dal content script
  const {zucchettiSync}=await chrome.storage.local.get('zucchettiSync');
  if(zucchettiSync && Date.now()-zucchettiSync.at<12*3600*1000 &&
     await applyPunches(zucchettiSync.punches, new Date(zucchettiSync.at).toLocaleTimeString('it-IT',{hour:'2-digit',minute:'2-digit'}))) return;
  if(openIfMissing){
    $('syncmsg').textContent='Apro Zucchetti: accedi se richiesto, scorri fino a «Visualizzazione timbrature», poi riapri l\'add-on.';
    await chrome.tabs.create({url:saasUrl()+'/jsp/home.jsp'});
  } else {
    $('syncmsg').textContent='Nessuna timbratura letta: premi «Aggiorna da Zucchetti».';
  }
}
$('sync').addEventListener('click',()=>syncFromZucchetti(true));
$('reset').addEventListener('click',async()=>{
  ['in1','out1','in2'].forEach(f=>$(f).value='');
  await save();
});
setInterval(compute,20000);
load().then(()=>syncFromZucchetti(false));

$('update').addEventListener('click', async () => {
  $('syncmsg').textContent='Controllo aggiornamenti…';
  try {
    const r = await fetch('https://api.github.com/repos/mich-de/uscita-8h-zucchetti-chrome/releases/latest');
    if (r.status === 404) { $('syncmsg').textContent='Nessuna release pubblicata ancora su GitHub.'; return; }
    const j = await r.json();
    const latest = (j.tag_name||'').replace(/[^0-9.]/g,'');
    const cur = chrome.runtime.getManifest().version;
    const newer = latest.split('.').map(Number).join('.') !== cur &&
      latest.localeCompare(cur, undefined, {numeric:true}) > 0;
    $('syncmsg').textContent = newer
      ? 'Aggiornamento disponibile: '+j.tag_name+' (hai la '+cur+').'
      : 'Add-on aggiornato: versione '+cur+'.';
    if (newer && j.html_url) chrome.tabs.create({url:j.html_url});
  } catch(e) { $('syncmsg').textContent='Controllo aggiornamenti non riuscito.'; }
});

function simulate(){
  const out=$('simout'); const d=toMin($('desired').value);
  const in1=toMin($('in1').value);
  if(in1===null||d===null){ out.textContent='Inserisci entrata e ora di uscita desiderata.'; return; }
  const target=480, pause=d-in1-target;
  if(pause<30){ out.textContent='Troppo presto: con pausa minima 30 min esci alle '+clock(in1+target+30)+'.'; return; }
  if(d>1170){ out.textContent='Oltre uscita massima 19:30.'; return; }
  const latestReturn=Math.min(900,d-1), latestOut=latestReturn-pause;
  const earliestOut=Math.max(750,latestOut);
  if(latestOut<750){ out.textContent='Non torna: pausa '+pause+' min con rientro entro le 15:00 richiede uscita pausa prima delle 12:30.'; return; }
  out.textContent='Pausa necessaria '+pause+' min: uscita pausa tra '+clock(earliestOut)+' e '+clock(latestOut)+
    ', rientro '+pause+' min dopo. Esempio: esci '+clock(latestOut)+', rientri '+clock(latestReturn)+
    ' · oppure esci '+clock(earliestOut)+', rientri '+clock(earliestOut+pause)+'.';
}
$('desired').addEventListener('input', simulate);
setInterval(simulate, 5000); simulate();
