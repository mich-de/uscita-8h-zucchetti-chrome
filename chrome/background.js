function scheduleAlarms(exitMinutes, notify) {
  chrome.alarms.clearAll(() => {
    if (!notify || exitMinutes == null) return;
    const now = new Date();
    const exit = new Date(now); exit.setHours(0,0,0,0);
    exit.setMinutes(exitMinutes);
    const warn = new Date(exit.getTime() - 15*60000);
    if (warn > now) chrome.alarms.create('warn15', {when: warn.getTime()});
    if (exit > now) chrome.alarms.create('exit', {when: exit.getTime()});
  });
}

chrome.runtime.onMessage.addListener(msg => {
  if (msg.type === 'punches' && msg.punches && msg.punches.length >= 3) {
    const toMin = v => { const [h,m]=v.split(':').map(Number); return h*60+m; };
    const exit = toMin(msg.punches[2]) + 480 - (toMin(msg.punches[1]) - toMin(msg.punches[0]));
    const label = String(Math.floor(exit/60)).padStart(2,'0') + ':' + String(exit%60).padStart(2,'0');
    chrome.action.setBadgeText({text: label});
    chrome.action.setBadgeBackgroundColor({color: '#2563eb'});
    scheduleAlarms(exit, true);
    return;
  }
  if (msg.type === 'schedule') scheduleAlarms(msg.exitMinutes, msg.notify);
});

chrome.alarms.onAlarm.addListener(alarm => {
  const warn = alarm.name === 'warn15';
  chrome.notifications.create(alarm.name + Date.now(), {
    type: 'basic',
    iconUrl: 'icons/icon128.png',
    title: warn ? 'Uscita tra 15 minuti' : 'Ora di uscire ✓',
    message: warn ? 'Tra 15 minuti totalizzi le 8 ore.' : 'Hai totalizzato le 8 ore: timbra l\'uscita su Zucchetti.',
    priority: 2
  });
});
