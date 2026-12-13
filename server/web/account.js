'use strict';

// One's own account (picture, name, password, two-step verification) and, for
// root, the server and its users. Uses the helpers of app.js.

/** A change to the server, with the header that shows it comes from this page. */
async function send(method, path, body) {
  const json = body && !(body instanceof Blob);
  const res = await fetch(path, {
    method,
    headers: { 'X-Noventa': '1', ...(json ? { 'Content-Type': 'application/json' } : {}) },
    body: json ? JSON.stringify(body) : body,
  });
  if (res.status === 401) showLogin();
  return res;
}

async function problem(res) {
  const text = (await res.text()).trim();
  if (res.status === 429) return t('err_attempts');
  if (text === 'wrong password') return t('wrong_password');
  if (text === 'wrong code' || text === 'code needed') return t('wrong_code');
  if (text === 'username taken') return t('err_taken');
  if (text === 'bad username') return t('username_rule');
  if (text.startsWith('the password needs')) return t('password_rule');
  if (text === 'bad picture') return t('picture_error');
  return t('err_code', res.status);
}

const field = (type, label, attrs = {}) => el('input', { type, placeholder: label, 'aria-label': label, required: '', ...attrs });
const secretField = (label, autocomplete) => field('password', label, { autocomplete });
const codeField = () => field('text', t('code_label'), { autocomplete: 'one-time-code' });

/** A form that reports how it went underneath. */
function form(button, fields, submit) {
  const note = el('p', { class: 'note', role: 'status' });
  const node = el('form', { class: 'form' }, ...fields, el('button', { type: 'submit' }, button), note);
  node.addEventListener('submit', async (e) => {
    e.preventDefault();
    note.textContent = '';
    const res = await submit();
    if (!res) return;
    if (res.ok) note.textContent = t('saved');
    else note.textContent = await problem(res);
    note.classList.toggle('bad', !res.ok);
  });
  return node;
}

function avatar(user, size = 34) {
  const style = { width: size + 'px', height: size + 'px', fontSize: size / 2 + 'px' };
  return user.avatar
    ? el('img', { class: 'avatar', src: `api/avatar/${user.id}?v=${user.avatar}`, alt: '', style })
    : el('span', { class: 'avatar', 'aria-hidden': 'true', style }, [...user.name][0].toUpperCase());
}

/** The middle of the picture, small enough to send. */
async function squared(file) {
  const picture = await createImageBitmap(file);
  const side = Math.min(picture.width, picture.height);
  const canvas = el('canvas', { width: 256, height: 256 });
  canvas.getContext('2d').drawImage(picture, (picture.width - side) / 2, (picture.height - side) / 2, side, side, 0, 0, 256, 256);
  return new Promise((done) => canvas.toBlob(done, 'image/jpeg', 0.9));
}

function profileCard() {
  const name = field('text', t('your_name'), { value: me.name, maxlength: 60 });
  const note = el('p', { class: 'note bad', role: 'status' });
  const file = el('input', { type: 'file', accept: 'image/*', hidden: '' });
  file.addEventListener('change', async () => {
    try {
      const res = await send('PUT', 'api/me/avatar', await squared(file.files[0]));
      if (res.ok) await load();
      else note.textContent = await problem(res);
    } catch {
      note.textContent = t('picture_error');
    }
  });
  return card(el('h3', {}, t('profile')), el('div', { class: 'who' }, avatar(me, 84), el('div', {},
    el('strong', {}, me.name), el('div', { class: 'label' }, '@' + me.username),
    el('div', { class: 'row' },
      el('button', { class: 'ghost', type: 'button', onclick: () => file.click() }, t('change_picture')),
      me.avatar ? el('button', { class: 'ghost', type: 'button', onclick: async () => { if ((await send('DELETE', 'api/me/avatar')).ok) load(); } }, t('remove_picture')) : null))),
  file, note,
  form(t('save'), [name], async () => {
    const res = await send('PUT', 'api/me', { name: name.value });
    if (res.ok) await load();
    return res;
  }));
}

function passwordCard() {
  const current = secretField(t('current_password'), 'current-password');
  const next = secretField(t('new_password'), 'new-password');
  return card(el('h3', {}, t('password')), el('p', { class: 'label' }, t('password_rule') + ' ' + t('password_closes')),
    form(t('change_password'), [current, next], async () => {
      const res = await send('POST', 'api/me/password', { current: current.value, new: next.value });
      if (res.ok) current.value = next.value = '';
      return res;
    }));
}

function qrImage(rows) {
  const size = rows.length + 8;
  let path = '';
  rows.forEach((row, y) => [...row].forEach((dark, x) => { if (dark === '1') path += `M${x + 4} ${y + 4}h1v1h-1z`; }));
  return el('svg:svg', { viewBox: `0 0 ${size} ${size}`, class: 'qr', 'shape-rendering': 'crispEdges', role: 'img', 'aria-label': 'QR' },
    el('svg:rect', { width: size, height: size, fill: '#fff' }), el('svg:path', { d: path, fill: '#000' }));
}

function twoStepCard() {
  const box = card(el('h3', {}, t('two_factor')));
  const show = (...nodes) => box.replaceChildren(box.firstChild, ...nodes);
  if (me.twoFactor) {
    const password = secretField(t('password'), 'current-password');
    const code = codeField();
    show(el('p', {}, t('two_factor_on', me.recoveryLeft)),
      form(t('turn_off'), [password, code], async () => {
        const res = await send('POST', 'api/me/2fa/disable', { password: password.value, code: code.value });
        if (res.ok) await load();
        return res;
      }));
    return box;
  }
  const password = secretField(t('password'), 'current-password');
  show(el('p', { class: 'label' }, t('two_factor_intro')), form(t('turn_on'), [password], async () => {
    const res = await send('POST', 'api/me/2fa/start', { password: password.value });
    if (!res.ok) return res;
    const setup = await res.json();
    const code = codeField();
    show(el('p', {}, t('scan_qr')), qrImage(setup.qr), el('code', { class: 'secret' }, setup.secret.replace(/(.{4})/g, '$1 ').trim()),
      el('p', {}, el('a', { href: setup.uri }, t('open_authenticator'))),
      form(t('confirm_code'), [code], async () => {
        const confirmed = await send('POST', 'api/me/2fa/enable', { code: code.value });
        if (!confirmed.ok) return confirmed;
        const { recovery } = await confirmed.json();
        show(el('p', {}, el('strong', {}, t('recovery_title'))), el('p', { class: 'label' }, t('recovery_text')),
          el('pre', { class: 'secret' }, recovery.join('\n')),
          el('button', { type: 'button', onclick: load }, t('recovery_saved')));
      }));
  }));
  return box;
}

function accountView() {
  return [
    el('button', { class: 'ghost', type: 'button', onclick: () => showView('diary') }, t('back')),
    el('h2', {}, t('account')),
    el('div', { class: 'grid cards' }, profileCard(), passwordCard(), twoStepCard()),
  ];
}

// ---------- root ----------

const megabytes = (bytes) => num(Math.round(bytes / 1e5) / 10);

function userRow(user) {
  const password = secretField(t('new_password'), 'new-password');
  const disable = el('input', { type: 'checkbox' });
  const reset = form(t('reset_password'), [password,
    user.twoFactor ? el('label', { class: 'check' }, disable, t('reset_2fa')) : null].filter(Boolean), async () => {
    const res = await send('POST', `api/admin/users/${user.id}/password`, { password: password.value, disable2fa: disable.checked });
    if (res.ok) password.value = '';
    return res;
  });
  reset.hidden = true;
  const own = secretField(t('root_password'), 'current-password');
  const remove = form(t('delete_user'), [el('p', { class: 'note bad' }, t('delete_user_warning', user.name)), own], async () => {
    const res = await send('DELETE', `api/admin/users/${user.id}`, { password: own.value });
    if (res.ok) await load();
    return res;
  });
  remove.hidden = true;
  // Only one of the two forms at a time.
  const toggle = (shown, other) => () => { shown.hidden = !shown.hidden; other.hidden = true; };
  return el('li', {},
    el('div', { class: 'who' }, avatar(user, 44), el('div', {}, el('strong', {}, user.name),
      el('div', { class: 'label' }, `@${user.username} · ${megabytes(user.bytes)} MB${user.twoFactor ? ' · 2FA' : ''}`)),
    el('div', { class: 'actions' },
      el('button', { class: 'ghost', type: 'button', onclick: toggle(reset, remove) }, t('reset_password')),
      el('button', { class: 'ghost', type: 'button', onclick: toggle(remove, reset) }, t('delete_user')))),
    reset, remove);
}

async function adminView() {
  const res = await fetch('api/admin', { cache: 'no-store' });
  if (!res.ok) throw new Error(res.status);
  const { users, server } = await res.json();
  const username = field('text', t('username'), { autocomplete: 'off', autocapitalize: 'none', maxlength: 32 });
  const name = field('text', t('your_name'), { autocomplete: 'off', maxlength: 60 });
  name.required = false;
  const password = secretField(t('password'), 'new-password');
  return [
    el('h2', {}, t('users')),
    card(users.length ? el('ul', { class: 'users' }, ...users.map(userRow)) : el('p', { class: 'empty' }, t('no_users'))),
    el('h2', {}, t('server_section')),
    el('div', { class: 'grid cards' },
      card(el('h3', {}, t('add_user')), el('p', { class: 'label' }, t('username_rule') + ' ' + t('password_rule')),
        form(t('create'), [username, name, password], async () => {
          const created = await send('POST', 'api/admin/users', { username: username.value, name: name.value, password: password.value });
          if (created.ok) await load();
          return created;
        })),
      card(el('h3', {}, t('server_info')),
        el('p', {}, t('user_count', users.length)),
        el('p', {}, t('space_used', megabytes(sum(users.map((u) => u.bytes))))),
        el('p', {}, server.apkDate ? t('apk_info', megabytes(server.apkBytes), fmt(new Date(server.apkDate), { dateStyle: 'medium' })) : t('no_apk')))),
    el('h2', {}, t('account')),
    el('div', { class: 'grid cards' }, passwordCard(), twoStepCard()),
  ];
}
