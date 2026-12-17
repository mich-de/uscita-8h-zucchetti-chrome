// Legge le timbrature di oggi dalle pagine Zucchetti già loggate (sola lettura).
(function () {
  function pageText() {
    let text = document.body ? document.body.innerText : '';
    document.querySelectorAll('iframe, frame').forEach(f => {
      try { if (f.contentDocument && f.contentDocument.body) text += '\n' + f.contentDocument.body.innerText; } catch (e) {}
    });
    return text.replace(/\u00a0/g, ' ');
  }

  function parsePunches(text) {
    // Cerca coppie etichetta+orario: "Entrata 09:06", "Uscita 13:59", anche con
    // parole in mezzo (es. "Entrata timbratura off-line 09:06") entro 40 caratteri.
    const found = [];
    const re = /(entrata|uscita)\b[^\d]{0,40}?(\d{1,2})[:.](\d{2})/gi;
    let m;
    while ((m = re.exec(text)) !== null) {
      const time = String(m[2]).padStart(2, '0') + ':' + m[3];
      found.push({ type: m[1].toLowerCase(), time });
    }
    // Dedup consecutivi identici (stessa timbratura in più sezioni)
    const dedup = found.filter((p, i) => i === 0 || p.type !== found[i-1].type || p.time !== found[i-1].time);
    // Sequenza attesa: entrata, uscita, entrata, [uscita]
    const seq = [];
    let expect = 'entrata', last = -1;
    for (const p of dedup) {
      const min = (+p.time.slice(0,2))*60 + (+p.time.slice(3,5));
      if (p.type === expect && min > last) { seq.push(p.time); last = min; expect = expect === 'entrata' ? 'uscita' : 'entrata'; }
      if (seq.length === 4) break;
    }
    return seq;
  }

  function scrape() {
    const text = pageText();
    const punches = parsePunches(text);
    const result = {
      punches,
      url: location.href,
      title: document.title,
      at: Date.now(),
      noData: /nessun dato/i.test(text)
    };
    if (punches.length) {
      chrome.storage.local.set({ zucchettiSync: result });
      chrome.runtime.sendMessage({ type: 'punches', punches });
    }
    return result;
  }

  chrome.runtime.onMessage.addListener((msg, sender, sendResponse) => {
    if (msg.type === 'scrape') { sendResponse(scrape()); return true; }
  });

  // Scrape automatico all'apertura e quando la pagina cambia (menu dinamici)
  let timer = null;
  const run = () => { clearTimeout(timer); timer = setTimeout(scrape, 800); };
  run();
  new MutationObserver(run).observe(document.documentElement, { childList: true, subtree: true });
  // I widget Zucchetti si popolano in modo dinamico: riprova per ~40 secondi
  let tries = 0;
  const iv = setInterval(() => { scrape(); if (++tries > 20) clearInterval(iv); }, 2000);
})();
