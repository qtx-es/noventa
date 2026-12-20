// After a person has used the app for a minute, offers to install it: a shortcut with its own window, which works offline.
// Chrome, Edge and Android hand over an install prompt; Safari on iPhone has none, so there the steps are explained.
(() => {
  const TEXT = {
    en: ['Install Noventa?', 'Add it to your home screen or desktop to open it in its own window, even without a connection. It is only a shortcut to this same page: it adds no other software, asks for no extra permissions and takes no more room than the page already uses. Your data stays on this device. You can remove it whenever you like, like any other app.', 'Install', 'Not now', 'Don\u2019t ask again', 'Tap the Share button, then \u201cAdd to Home Screen\u201d.', 'Got it'],
    es: ['\u00bfInstalar Noventa?', 'A\u00f1\u00e1dela a la pantalla de inicio o al escritorio para abrirla en su propia ventana, incluso sin conexi\u00f3n. Es solo un acceso directo a esta misma p\u00e1gina: no instala otro software, no pide m\u00e1s permisos y no ocupa m\u00e1s de lo que ya usa la p\u00e1gina. Tus datos siguen en este dispositivo. Puedes quitarla cuando quieras, como cualquier otra app.', 'Instalar', 'Ahora no', 'No volver a preguntar', 'Pulsa el bot\u00f3n Compartir y luego \u00abA\u00f1adir a pantalla de inicio\u00bb.', 'Entendido'],
    ca: ['Instal\u00b7lar Noventa?', 'Afegeix-la a la pantalla d\u2019inici o a l\u2019escriptori per obrir-la a la seva pr\u00f2pia finestra, fins i tot sense connexi\u00f3. \u00c9s nom\u00e9s una drecera a aquesta mateixa p\u00e0gina: no instal\u00b7la cap altre programari, no demana m\u00e9s permisos i no ocupa m\u00e9s del que ja fa servir la p\u00e0gina. Les teves dades es queden en aquest dispositiu. La pots treure quan vulguis, com qualsevol altra app.', 'Instal\u00b7lar', 'Ara no', 'No tornis a preguntar', 'Toca el bot\u00f3 Comparteix i despr\u00e9s \u00abAfegeix a la pantalla d\u2019inici\u00bb.', 'Entesos'],
    de: ['Noventa installieren?', 'F\u00fcge sie dem Startbildschirm oder dem Desktop hinzu, um sie in einem eigenen Fenster zu \u00f6ffnen, auch ohne Verbindung. Es ist nur eine Verkn\u00fcpfung zu genau dieser Seite: Es wird keine weitere Software installiert, es braucht keine zus\u00e4tzlichen Berechtigungen und nicht mehr Platz, als die Seite ohnehin nutzt. Deine Daten bleiben auf diesem Ger\u00e4t. Du kannst sie jederzeit entfernen, wie jede andere App.', 'Installieren', 'Nicht jetzt', 'Nicht mehr fragen', 'Tippe auf \u201eTeilen\u201c und dann auf \u201eZum Home-Bildschirm\u201c.', 'Verstanden'],
    fr: ['Installer Noventa\u00a0?', 'Ajoutez-la \u00e0 l\u2019\u00e9cran d\u2019accueil ou au bureau pour l\u2019ouvrir dans sa propre fen\u00eatre, m\u00eame sans connexion. Ce n\u2019est qu\u2019un raccourci vers cette m\u00eame page\u00a0: aucun autre logiciel n\u2019est install\u00e9, aucune autorisation suppl\u00e9mentaire n\u2019est demand\u00e9e et elle ne prend pas plus de place que la page n\u2019en utilise d\u00e9j\u00e0. Vos donn\u00e9es restent sur cet appareil. Vous pouvez la retirer quand vous voulez, comme n\u2019importe quelle app.', 'Installer', 'Pas maintenant', 'Ne plus demander', 'Touchez le bouton Partager, puis \u00ab\u00a0Sur l\u2019\u00e9cran d\u2019accueil\u00a0\u00bb.', 'Compris'],
    it: ['Installare Noventa?', 'Aggiungila alla schermata Home o al desktop per aprirla in una finestra tutta sua, anche senza connessione. \u00c8 solo un collegamento a questa stessa pagina: non installa altro software, non chiede permessi aggiuntivi e non occupa pi\u00f9 spazio di quello che la pagina usa gi\u00e0. I tuoi dati restano su questo dispositivo. Puoi rimuoverla quando vuoi, come qualsiasi altra app.', 'Installa', 'Non ora', 'Non chiedermelo pi\u00f9', 'Tocca il pulsante Condividi, poi \u201cAggiungi alla schermata Home\u201d.', 'Ho capito'],
    pt: ['Instalar o Noventa?', 'Adicione-o ao ecr\u00e3 inicial ou ao ambiente de trabalho para o abrir na sua pr\u00f3pria janela, mesmo sem liga\u00e7\u00e3o. \u00c9 apenas um atalho para esta mesma p\u00e1gina: n\u00e3o instala outro software, n\u00e3o pede permiss\u00f5es extra e n\u00e3o ocupa mais espa\u00e7o do que a p\u00e1gina j\u00e1 usa. Os seus dados ficam neste dispositivo. Pode remov\u00ea-lo quando quiser, como qualquer outra app.', 'Instalar', 'Agora n\u00e3o', 'N\u00e3o perguntar mais', 'Toque no bot\u00e3o Partilhar e depois em \u201cAdicionar ao ecr\u00e3 principal\u201d.', 'Entendido'],
    ru: ['\u0423\u0441\u0442\u0430\u043d\u043e\u0432\u0438\u0442\u044c Noventa?', '\u0414\u043e\u0431\u0430\u0432\u044c\u0442\u0435 \u0435\u0451 \u043d\u0430 \u0433\u043b\u0430\u0432\u043d\u044b\u0439 \u044d\u043a\u0440\u0430\u043d \u0438\u043b\u0438 \u0440\u0430\u0431\u043e\u0447\u0438\u0439 \u0441\u0442\u043e\u043b, \u0447\u0442\u043e\u0431\u044b \u043e\u0442\u043a\u0440\u044b\u0432\u0430\u0442\u044c \u0432 \u043e\u0442\u0434\u0435\u043b\u044c\u043d\u043e\u043c \u043e\u043a\u043d\u0435, \u0434\u0430\u0436\u0435 \u0431\u0435\u0437 \u0438\u043d\u0442\u0435\u0440\u043d\u0435\u0442\u0430. \u042d\u0442\u043e \u043f\u0440\u043e\u0441\u0442\u043e \u044f\u0440\u043b\u044b\u043a \u043d\u0430 \u044d\u0442\u0443 \u0436\u0435 \u0441\u0442\u0440\u0430\u043d\u0438\u0446\u0443: \u043d\u0438\u043a\u0430\u043a\u043e\u0435 \u0434\u0440\u0443\u0433\u043e\u0435 \u041f\u041e \u043d\u0435 \u0443\u0441\u0442\u0430\u043d\u0430\u0432\u043b\u0438\u0432\u0430\u0435\u0442\u0441\u044f, \u0434\u043e\u043f\u043e\u043b\u043d\u0438\u0442\u0435\u043b\u044c\u043d\u044b\u0445 \u0440\u0430\u0437\u0440\u0435\u0448\u0435\u043d\u0438\u0439 \u043d\u0435 \u0442\u0440\u0435\u0431\u0443\u0435\u0442\u0441\u044f, \u043c\u0435\u0441\u0442\u0430 \u043e\u043d\u043e \u0437\u0430\u043d\u0438\u043c\u0430\u0435\u0442 \u043d\u0435 \u0431\u043e\u043b\u044c\u0448\u0435, \u0447\u0435\u043c \u0443\u0436\u0435 \u0437\u0430\u043d\u0438\u043c\u0430\u0435\u0442 \u0441\u0442\u0440\u0430\u043d\u0438\u0446\u0430. \u0414\u0430\u043d\u043d\u044b\u0435 \u043e\u0441\u0442\u0430\u044e\u0442\u0441\u044f \u043d\u0430 \u044d\u0442\u043e\u043c \u0443\u0441\u0442\u0440\u043e\u0439\u0441\u0442\u0432\u0435. \u0423\u0434\u0430\u043b\u0438\u0442\u044c \u043c\u043e\u0436\u043d\u043e \u0432 \u043b\u044e\u0431\u043e\u0435 \u0432\u0440\u0435\u043c\u044f, \u043a\u0430\u043a \u043b\u044e\u0431\u043e\u0435 \u043f\u0440\u0438\u043b\u043e\u0436\u0435\u043d\u0438\u0435.', '\u0423\u0441\u0442\u0430\u043d\u043e\u0432\u0438\u0442\u044c', '\u041d\u0435 \u0441\u0435\u0439\u0447\u0430\u0441', '\u0411\u043e\u043b\u044c\u0448\u0435 \u043d\u0435 \u0441\u043f\u0440\u0430\u0448\u0438\u0432\u0430\u0442\u044c', '\u041d\u0430\u0436\u043c\u0438\u0442\u0435 \u00ab\u041f\u043e\u0434\u0435\u043b\u0438\u0442\u044c\u0441\u044f\u00bb, \u0437\u0430\u0442\u0435\u043c \u00ab\u041d\u0430 \u044d\u043a\u0440\u0430\u043d \u00ab\u0414\u043e\u043c\u043e\u0439\u00bb\u00bb.', '\u041f\u043e\u043d\u044f\u0442\u043d\u043e'],
    zh: ['\u5b89\u88c5 Noventa\uff1f', '\u628a\u5b83\u6dfb\u52a0\u5230\u4e3b\u5c4f\u5e55\u6216\u684c\u9762\uff0c\u5c31\u80fd\u5728\u72ec\u7acb\u7a97\u53e3\u4e2d\u6253\u5f00\uff0c\u65ad\u7f51\u65f6\u4e5f\u80fd\u4f7f\u7528\u3002\u5b83\u53ea\u662f\u6307\u5411\u672c\u9875\u9762\u7684\u5feb\u6377\u65b9\u5f0f\uff1a\u4e0d\u4f1a\u5b89\u88c5\u5176\u4ed6\u8f6f\u4ef6\uff0c\u4e0d\u9700\u8981\u989d\u5916\u6743\u9650\uff0c\u5360\u7528\u7684\u7a7a\u95f4\u4e5f\u4e0d\u4f1a\u8d85\u8fc7\u9875\u9762\u672c\u8eab\u3002\u4f60\u7684\u6570\u636e\u4ecd\u4fdd\u5b58\u5728\u8fd9\u53f0\u8bbe\u5907\u4e0a\u3002\u968f\u65f6\u53ef\u4ee5\u50cf\u5176\u4ed6\u5e94\u7528\u4e00\u6837\u5c06\u5b83\u5220\u9664\u3002', '\u5b89\u88c5', '\u4ee5\u540e\u518d\u8bf4', '\u4e0d\u518d\u8be2\u95ee', '\u70b9\u6309\u201c\u5206\u4eab\u201d\u6309\u94ae\uff0c\u7136\u540e\u9009\u62e9\u201c\u6dfb\u52a0\u5230\u4e3b\u5c4f\u5e55\u201d\u3002', '\u77e5\u9053\u4e86'],
    ko: ['Noventa\ub97c \uc124\uce58\ud560\uae4c\uc694?', '\ud648 \ud654\uba74\uc774\ub098 \ub370\uc2a4\ud06c\ud1b1\uc5d0 \ucd94\uac00\ud558\uba74 \uc5f0\uacb0\uc774 \uc5c6\uc5b4\ub3c4 \uc790\uccb4 \ucc3d\uc5d0\uc11c \uc5f4 \uc218 \uc788\uc2b5\ub2c8\ub2e4. \uc774 \ud398\uc774\uc9c0\ub85c \uac00\ub294 \ubc14\ub85c\uac00\uae30\uc77c \ubfd0\uc774\uba70, \ub2e4\ub978 \uc18c\ud504\ud2b8\uc6e8\uc5b4\ub97c \uc124\uce58\ud558\uc9c0 \uc54a\uace0 \ucd94\uac00 \uad8c\ud55c\ub3c4 \uc694\uccad\ud558\uc9c0 \uc54a\uc73c\uba70 \ud398\uc774\uc9c0\uac00 \uc774\ubbf8 \uc4f0\ub294 \uc6a9\ub7c9\uc744 \ub118\uc9c0 \uc54a\uc2b5\ub2c8\ub2e4. \ub370\uc774\ud130\ub294 \uc774 \uae30\uae30\uc5d0 \uadf8\ub300\ub85c \ub0a8\uc2b5\ub2c8\ub2e4. \ub2e4\ub978 \uc571\ucc98\ub7fc \uc5b8\uc81c\ub4e0 \uc9c0\uc6b8 \uc218 \uc788\uc2b5\ub2c8\ub2e4.', '\uc124\uce58', '\ub098\uc911\uc5d0', '\ub2e4\uc2dc \ubb3b\uc9c0 \uc54a\uae30', '\uacf5\uc720 \ubc84\ud2bc\uc744 \ub204\ub978 \ub4a4 \u201c\ud648 \ud654\uba74\uc5d0 \ucd94\uac00\u201d\ub97c \ub204\ub974\uc138\uc694.', '\ud655\uc778'],
    hi: ['Noventa \u0907\u0902\u0938\u094d\u091f\u0949\u0932 \u0915\u0930\u0947\u0902?', '\u0907\u0938\u0947 \u0939\u094b\u092e \u0938\u094d\u0915\u094d\u0930\u0940\u0928 \u092f\u093e \u0921\u0947\u0938\u094d\u0915\u091f\u0949\u092a \u092a\u0930 \u091c\u094b\u0921\u093c\u0947\u0902, \u0924\u093e\u0915\u093f \u092f\u0939 \u0905\u092a\u0928\u0940 \u0939\u0940 \u0935\u093f\u0902\u0921\u094b \u092e\u0947\u0902 \u0916\u0941\u0932\u0947, \u092c\u093f\u0928\u093e \u0915\u0928\u0947\u0915\u094d\u0936\u0928 \u0915\u0947 \u092d\u0940\u0964 \u092f\u0939 \u0938\u093f\u0930\u094d\u092b\u093c \u0907\u0938\u0940 \u092a\u0947\u091c \u0915\u093e \u0936\u0949\u0930\u094d\u091f\u0915\u091f \u0939\u0948: \u0915\u094b\u0908 \u0914\u0930 \u0938\u0949\u092b\u093c\u094d\u091f\u0935\u0947\u092f\u0930 \u0907\u0902\u0938\u094d\u091f\u0949\u0932 \u0928\u0939\u0940\u0902 \u0939\u094b\u0924\u093e, \u0915\u094b\u0908 \u0905\u0924\u093f\u0930\u093f\u0915\u094d\u0924 \u0905\u0928\u0941\u092e\u0924\u093f \u0928\u0939\u0940\u0902 \u092e\u093e\u0901\u0917\u0924\u093e \u0914\u0930 \u092a\u0947\u091c \u0938\u0947 \u091c\u093c\u094d\u092f\u093e\u0926\u093e \u091c\u0917\u0939 \u0928\u0939\u0940\u0902 \u0932\u0947\u0924\u093e\u0964 \u0906\u092a\u0915\u093e \u0921\u0947\u091f\u093e \u0907\u0938\u0940 \u0921\u093f\u0935\u093e\u0907\u0938 \u092a\u0930 \u0930\u0939\u0924\u093e \u0939\u0948\u0964 \u0906\u092a \u0907\u0938\u0947 \u0915\u093f\u0938\u0940 \u092d\u0940 \u0906\u092e \u0910\u092a \u0915\u0940 \u0924\u0930\u0939 \u0915\u092d\u0940 \u092d\u0940 \u0939\u091f\u093e \u0938\u0915\u0924\u0947 \u0939\u0948\u0902\u0964', '\u0907\u0902\u0938\u094d\u091f\u0949\u0932 \u0915\u0930\u0947\u0902', '\u0905\u092d\u0940 \u0928\u0939\u0940\u0902', '\u0926\u094b\u092c\u093e\u0930\u093e \u0928 \u092a\u0942\u091b\u0947\u0902', '\u0936\u0947\u092f\u0930 \u092c\u091f\u0928 \u0926\u092c\u093e\u090f\u0901, \u092b\u093f\u0930 \u201c\u0939\u094b\u092e \u0938\u094d\u0915\u094d\u0930\u0940\u0928 \u092a\u0930 \u091c\u094b\u0921\u093c\u0947\u0902\u201d \u091a\u0941\u0928\u0947\u0902\u0964', '\u0920\u0940\u0915 \u0939\u0948'],
  };
  const lang = (navigator.language || 'en').slice(0, 2).toLowerCase();
  const t = TEXT[lang] || TEXT.en;

  const KEY = 'install.offer';
  // Opened as an installed app (any of the modes an installed app can use): never offer again from this browser.
  const standalone = ['standalone', 'minimal-ui', 'fullscreen', 'window-controls-overlay'].some((m) => matchMedia('(display-mode: ' + m + ')').matches)
    || navigator.standalone === true;
  if (standalone) { try { const o = JSON.parse(localStorage.getItem(KEY) || '{}'); o.never = true; localStorage.setItem(KEY, JSON.stringify(o)); } catch (e) { /* storage may be off */ } }
  const ios = /iphone|ipad|ipod/i.test(navigator.userAgent) || (navigator.platform === 'MacIntel' && navigator.maxTouchPoints > 1);
  if (standalone) return;

  const DAY = 86400000;
  let state = {};
  try { state = JSON.parse(localStorage.getItem(KEY) || '{}'); } catch (e) { state = {}; }
  const save = () => { try { localStorage.setItem(KEY, JSON.stringify(state)); } catch (e) { /* storage may be off */ } };
  const postpone = (days) => { state.asked = (state.asked || 0) + 1; state.next = Date.now() + days * DAY; if (state.asked >= 3) state.never = true; save(); };
  if (state.never || (state.next && Date.now() < state.next)) return;
  // Already installed, and this is a tab of the browser: the browser says so where it can.
  if (navigator.getInstalledRelatedApps) {
    navigator.getInstalledRelatedApps().then((apps) => { if (apps.length > 0) { state.never = true; save(); close(); } }, () => {});
  }

  let prompt = null;
  window.addEventListener('beforeinstallprompt', (event) => { event.preventDefault(); prompt = event; });
  window.addEventListener('appinstalled', () => { state.never = true; save(); close(); });

  let box = null;
  const close = () => { if (box) { box.remove(); box = null; document.removeEventListener('keydown', onKey); } };
  const onKey = (event) => { if (event.key === 'Escape') { postpone(7); close(); } };
  const button = (label, primary, onclick) => {
    const b = document.createElement('button');
    b.type = 'button';
    b.textContent = label;
    b.className = primary ? 'primary' : '';
    b.onclick = onclick;
    return b;
  };
  const offer = () => {
    if (box || (!prompt && !ios)) return;
    box = document.createElement('div');
    box.id = 'install';
    box.setAttribute('role', 'dialog');
    box.setAttribute('aria-labelledby', 'install-title');
    const title = document.createElement('h2');
    title.id = 'install-title';
    title.textContent = t[0];
    const text = document.createElement('p');
    text.textContent = t[1];
    box.append(title, text);
    const row = document.createElement('div');
    row.className = 'row';
    if (prompt) {
      row.append(
        button(t[2], true, async () => {
          const asked = prompt; prompt = null; close();
          asked.prompt();
          const choice = await asked.userChoice;
          if (choice.outcome !== 'accepted') postpone(30);
        }),
        button(t[3], false, () => { postpone(7); close(); }),
      );
    } else {
      const steps = document.createElement('p');
      steps.className = 'steps';
      steps.textContent = t[5];
      box.append(steps);
      row.append(button(t[6], true, () => { postpone(30); close(); }));
    }
    const never = button(t[4], false, () => { state.never = true; save(); close(); });
    never.className = 'never';
    box.append(row, never);
    document.body.append(box);
    document.addEventListener('keydown', onKey);
    row.querySelector('button').focus();
  };

  // A minute of use, with the page in view, before asking anything.
  let seen = 0;
  const timer = setInterval(() => {
    if (document.visibilityState === 'visible') seen += 1;
    if (seen >= 60) { clearInterval(timer); offer(); }
  }, 1000);
  // The prompt may arrive after the minute is up.
  window.addEventListener('beforeinstallprompt', () => { if (seen >= 60) offer(); });
})();
