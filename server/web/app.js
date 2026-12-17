'use strict';

const $ = (id) => document.getElementById(id);
const SVG = 'http://www.w3.org/2000/svg';
const CARDIO = new Set(['hiit', 'liss']);
// Rowing and swimming are counted in metres, the rest in kilometres.
const ACTIVITIES = [
  ['row', 'm', () => t('act_row')], ['run', 'km', () => t('act_run')], ['bike', 'km', () => t('act_bike')],
  ['elliptical', 'km', () => t('act_elliptical')], ['swim', 'm', () => t('act_swim')], ['walk', 'km', () => t('act_walk')],
  ['other', 'km', () => t('act_other')],
];
// The first versions only knew rowing.
const activityOf = (log, workout) => log.activities?.[workout] ?? 'row';
const RANGES = [['12w', t('r_12w')], ['6m', t('r_6m')], ['1y', t('range_year')], ['all', t('range_all')]];

let data = null, catalog = null, savedAt = null;
let range = 'all', exerciseKey = null, logRows = 30;
// Who is signed in, and whether the diary or the account is on screen.
let me = null, view = 'diary';

// ---------- DOM helpers (never innerHTML: nothing stored is ever parsed as markup) ----------

function el(tag, attrs = {}, ...children) {
  const node = tag.startsWith('svg:') ? document.createElementNS(SVG, tag.slice(4)) : document.createElement(tag);
  for (const [k, v] of Object.entries(attrs)) {
    if (k.startsWith('on')) node.addEventListener(k.slice(2), v);
    else if (k === 'style') Object.assign(node.style, v);
    else if (v !== null && v !== undefined && v !== false) node.setAttribute(k, v);
  }
  node.append(...children.filter((c) => c !== null && c !== undefined && c !== false));
  return node;
}
const card = (...children) => el('div', { class: 'card' }, ...children);

function tip(node, text) {
  const show = (e) => {
    const box = $('tooltip');
    box.textContent = text;
    box.hidden = false;
    box.style.left = Math.min(e.clientX + 12, innerWidth - box.offsetWidth - 8) + 'px';
    box.style.top = Math.max(e.clientY - box.offsetHeight - 10, 8) + 'px';
  };
  node.addEventListener('pointermove', show);
  node.addEventListener('pointerdown', show);
  node.addEventListener('pointerleave', () => { $('tooltip').hidden = true; });
  return node;
}

// ---------- dates and numbers ----------

const parseDate = (s) => new Date(s + 'T12:00:00');
const iso = (d) => `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
const addDays = (d, n) => { const r = new Date(d); r.setDate(r.getDate() + n); return r; };
const addMonths = (d, n) => new Date(d.getFullYear(), d.getMonth() + n, 1, 12);
const monday = (d) => addDays(d, -((d.getDay() + 6) % 7));
const daysBetween = (a, b) => Math.round((b - a) / 86400000);
const today = () => { const d = new Date(); d.setHours(12, 0, 0, 0); return d; };
const fmt = (d, o) => d.toLocaleDateString(LANG_TAG, o);
const short = (d) => fmt(d, { day: 'numeric', month: 'short' });
const long = (d) => fmt(d, { day: 'numeric', month: 'short', year: 'numeric' });
const num = (v) => v === null || v === undefined ? '—' : v.toLocaleString(LANG_TAG, { maximumFractionDigits: 1 });
const parseNumber = (s) => { const t = String(s ?? '').trim().replace(',', '.'); const v = Number(t); return t && Number.isFinite(v) ? v : null; };
const percentValue = (s) => { const v = parseNumber(s); return v !== null && v >= 0 && v <= 100 ? v : null; };
const sum = (a) => a.length ? a.reduce((x, y) => x + y, 0) : null;
const mean = (a) => a.length ? sum(a) / a.length : null;
const present = (a) => a.filter((v) => v !== null && v !== undefined);
const ratio = (a, b) => b ? Math.round(a * 100 / b) + ' %' : '—';

// ---------- model ----------

const dayLog = (key) => ({ done: [], extra: [], sets: {}, ...(data.days?.[key] ?? {}) });
const measureList = () => Object.entries(data.measures ?? {}).sort(([a], [b]) => a.localeCompare(b));

/** A block on one's own plan carries it; the others are in the catalog. */
function programOf(c) {
  if (!c.plan) return catalog.programs[c.programId];
  return { name: c.plan.name, days: c.plan.order.flatMap((i) => c.plan.weeks[i] ?? []) };
}

function cycleOn(date) {
  for (const c of data.cycles ?? []) {
    const program = programOf(c);
    if (!program) continue;
    const i = daysBetween(parseDate(c.start), date);
    if (i >= 0 && i < program.days.length) return { cycle: c, program, index: i };
  }
  return null;
}
// The app sends the names in English; the sessions of our own are translated here.
const workoutName = (w) => w === 'hiit' ? t('workout_hiit') : w === 'liss' ? t('workout_liss') : catalog.workouts[w]?.name ?? w;
const workoutShort = (w) => w === 'liss' ? t('short_liss') : catalog.workouts[w]?.short ?? w;
/** Whether an exercise, as "workout/name", is logged in seconds. */
const isTimed = (key) => {
  const [workout, ...name] = key.split('/');
  return catalog.workouts[workout]?.seconds?.includes(name.join('/')) ?? false;
};
/** What was done, with what each cardio session was done on. */
const doneNames = (log) => log.done.map((w) => {
  const activity = CARDIO.has(w) && ACTIVITIES.find(([id]) => id === log.activities?.[w]);
  return activity ? `${workoutName(w)} (${activity[2]()})` : workoutName(w);
}).join(', ');
const scheduledOn = (date) => { const c = cycleOn(date); const removed = dayLog(iso(date)).removed ?? []; return c ? c.program.days[c.index].filter((w) => !removed.includes(w)) : []; };

function firstDate() {
  const keys = [...Object.keys(data.days ?? {}), ...Object.keys(data.measures ?? {}), ...(data.cycles ?? []).map((c) => c.start)].sort();
  const first = keys.length ? parseDate(keys[0]) : today();
  return first < today() ? first : today();
}

/** Start of the selected range. */
function rangeStart() {
  const now = today();
  if (range === '12w') return monday(addDays(now, -77));
  if (range === '6m') return addMonths(now, -5);
  if (range === '1y') return addMonths(now, -11);
  if (range.startsWith('cycle:')) return parseDate((data.cycles ?? []).find((c) => 'cycle:' + c.id === range).start);
  return firstDate();
}
function rangeEnd() {
  if (!range.startsWith('cycle:')) return today();
  const c = data.cycles.find((x) => 'cycle:' + x.id === range);
  return addDays(parseDate(c.start), programOf(c).days.length - 1);
}

/** Weeks while the range is short, months afterwards. */
function periods() {
  const from = rangeStart(), to = rangeEnd(), out = [];
  if (daysBetween(monday(from), to) < 27 * 7) {
    for (let d = monday(from); d <= to; d = addDays(d, 7)) {
      out.push({ from: d, to: addDays(d, 6), tick: short(d), title: t('week_of', short(d)) });
    }
  } else {
    for (let d = addMonths(from, 0); d <= to; d = addMonths(d, 1)) {
      out.push({ from: d, to: addDays(addMonths(d, 1), -1), tick: fmt(d, { month: 'short' }), title: fmt(d, { month: 'long', year: 'numeric' }) });
    }
  }
  return out;
}

function datesOf(period) {
  const out = [];
  for (let d = period.from; d <= period.to; d = addDays(d, 1)) out.push(d);
  return out;
}

function stats(period) {
  const dates = datesOf(period);
  const past = dates.filter((d) => d <= today());
  const logs = dates.map((d) => dayLog(iso(d)));
  const sets = logs.flatMap((l) => Object.entries(l.sets));
  // Times held are not reps.
  const counted = sets.filter(([k]) => !isTimed(k.slice(0, k.lastIndexOf('/'))));
  const reps = (filter) => sum(present(counted.filter(([k]) => filter(k)).flatMap(([, v]) => [parseNumber(v.reps), parseNumber(v.left)])));
  const food = present(logs.map((l) => l.food));
  let minutes = null;
  const distance = {};
  for (const log of logs) {
    for (const [key, set] of Object.entries(log.sets)) {
      const [workout, field] = key.split('/');
      const value = parseNumber(set.reps);
      if (!CARDIO.has(workout) || value === null || value === undefined) continue;
      if (field === 'Minutes') minutes = (minutes ?? 0) + value;
      const activity = activityOf(log, workout);
      if (field === 'Meters') distance[activity] = (distance[activity] ?? 0) + value;
    }
  }
  const alcohol = present(logs.map((l) => l.alcoholFree));
  return {
    done: past.length ? logs.reduce((n, l) => n + l.done.length, 0) : null,
    scheduled: past.reduce((n, d) => n + scheduledOn(d).length, 0),
    scheduledDone: past.reduce((n, d) => n + scheduledOn(d).filter((w) => dayLog(iso(d)).done.includes(w)).length, 0),
    reps: reps((k) => !CARDIO.has(k.split('/')[0])),
    minutes, distance,
    ateWell: food.length ? food.filter(Boolean).length : null, foodDays: food.length,
    dry: alcohol.length ? alcohol.filter(Boolean).length : null, alcoholDays: alcohol.length,
  };
}

function streak(field) {
  let d = today();
  if (dayLog(iso(d))[field] === undefined || dayLog(iso(d))[field] === null) d = addDays(d, -1);
  let n = 0;
  while (dayLog(iso(d))[field] === true) { n++; d = addDays(d, -1); }
  return n;
}

// ---------- charts ----------

// Narrow screens get a narrower drawing, so that its text is not scaled down.
let W = 560;
const H = 220, LEFT = 44, BOTTOM = 22, TOP = 8;

function frame(low, high) {
  const svg = el('svg:svg', { viewBox: `0 0 ${W} ${H}`, role: 'img' });
  const y = (v) => H - BOTTOM - (v - low) / (high - low) * (H - BOTTOM - TOP);
  for (const v of [low, (low + high) / 2, high]) {
    svg.append(el('svg:line', { x1: LEFT, x2: W, y1: y(v), y2: y(v), stroke: 'var(--line)' }),
      el('svg:text', { x: 0, y: y(v) + 4 }, num(v)));
  }
  return { svg, y };
}

function xLabel(svg, x, text) {
  svg.append(el('svg:text', { x, y: H - 5, 'text-anchor': x < LEFT + 30 ? 'start' : x > W - 30 ? 'end' : 'middle' }, text));
}

/** Measurements on their own dates, spaced by time. */
function dateChart(title, unit, points) {
  if (!points.length) return null;
  const values = points.map((p) => p[1]);
  const margin = Math.max((Math.max(...values) - Math.min(...values)) * 0.15, 0.5);
  const { svg, y } = frame(Math.min(...values) - margin, Math.max(...values) + margin);
  const first = points[0][0], span = daysBetween(first, points.at(-1)[0]);
  const x = (d) => span ? LEFT + 8 + (W - LEFT - 16) * daysBetween(first, d) / span : (W + LEFT) / 2;
  const line = points.map(([d, v]) => `${x(d)},${y(v)}`).join(' ');
  if (points.length > 1) {
    svg.append(el('svg:polygon', { points: `${x(first)},${H - BOTTOM} ${line} ${x(points.at(-1)[0])},${H - BOTTOM}`, fill: 'var(--s1)', opacity: 0.12 }),
      el('svg:polyline', { points: line, fill: 'none', stroke: 'var(--s1)', 'stroke-width': 2.5, 'stroke-linejoin': 'round' }));
  }
  for (const [d, v] of points) {
    svg.append(el('svg:circle', { cx: x(d), cy: y(v), r: 4, fill: 'var(--s1)', stroke: 'var(--card)', 'stroke-width': 2 }),
      tip(el('svg:circle', { cx: x(d), cy: y(v), r: 11, fill: 'transparent' }), `${long(d)}\n${num(v)} ${unit}`));
  }
  xLabel(svg, x(first), long(first));
  if (span) xLabel(svg, x(points.at(-1)[0]), long(points.at(-1)[0]));
  return card(el('h3', {}, title), svg);
}

/** Bars per period; with two series they sit side by side under a legend. */
function barChart(title, list, series) {
  const all = present(series.flatMap((s) => s.values));
  if (!all.length) return null;
  const { svg, y } = frame(0, Math.max(...all, 1));
  const slot = (W - LEFT) / list.length;
  const bar = Math.max(Math.min((slot * 0.7 - 2 * (series.length - 1)) / series.length, 22), 1.5);
  const group = bar * series.length + 2 * (series.length - 1);
  const every = Math.ceil(list.length / (W < 400 ? 4 : 7));
  list.forEach((p, i) => {
    const centre = LEFT + slot * (i + 0.5);
    series.forEach((s, j) => {
      const v = s.values[i];
      if (v === null || v === undefined || v <= 0) return;
      const x = centre - group / 2 + j * (bar + 2), top = y(v), base = H - BOTTOM, r = Math.min(4, bar / 2, base - top);
      svg.append(el('svg:path', { d: `M${x} ${base}V${top + r}Q${x} ${top} ${x + r} ${top}H${x + bar - r}Q${x + bar} ${top} ${x + bar} ${top + r}V${base}Z`, fill: s.color }));
    });
    const text = p.title + '\n' + series.map((s) => (series.length > 1 ? s.name + ': ' : '') + num(s.values[i])).join('\n');
    svg.append(tip(el('svg:rect', { x: LEFT + slot * i, y: 0, width: slot, height: H - BOTTOM, fill: 'transparent' }), text));
    if (i % every === 0) xLabel(svg, centre, p.tick);
  });
  const legend = series.length > 1 && el('div', { class: 'legend' }, ...series.map((s) => el('span', {}, el('i', { style: { background: s.color } }), s.name)));
  return card(el('h3', {}, title), legend, svg);
}

// ---------- sections ----------

function kpi(label, value, unit, delta) {
  return card(el('div', { class: 'label' }, label), el('div', { class: 'value' }, value, unit && el('small', {}, unit)),
    delta && el('div', { class: 'delta' }, delta));
}

const METRICS = [['weight', t('weight'), 'kg', parseNumber], ['fat', t('fat'), '%', percentValue], ['muscle', t('muscle'), '%', percentValue], ['water', t('water'), '%', percentValue]];

function pointsOf(field, parse) {
  const from = iso(rangeStart()), to = iso(rangeEnd() < today() ? rangeEnd() : today());
  return measureList().filter(([d]) => d >= from && d <= to)
    .map(([d, m]) => [parseDate(d), parse(m[field])]).filter(([, v]) => v !== null);
}

function hero() {
  const now = today(), c = cycleOn(now);
  const names = scheduledOn(now).map((w) => workoutName(w));
  const next = (data.cycles ?? []).find((x) => parseDate(x.start) > now);
  const title = names.length ? t('today_is', names.join(' + ')) : c ? t('rest_today')
    : next ? t('block_starts', next.name, long(parseDate(next.start))) : t('diary');
  const sub = [c && t('block_week', c.cycle.name, Math.floor(c.index / 7) + 1, c.program.days.length / 7),
    savedAt && t('synced', new Date(savedAt).toLocaleString(LANG_TAG, { dateStyle: 'medium', timeStyle: 'short' }))].filter(Boolean).join(' — ');
  return el('section', { class: 'hero' }, el('h1', {}, title), el('p', {}, sub));
}

function summary(list, values) {
  const cards = METRICS.map(([field, label, unit, parse]) => {
    const p = pointsOf(field, parse);
    if (!p.length) return null;
    const change = p.length > 1 ? p.at(-1)[1] - p[0][1] : null;
    return kpi(label, num(p.at(-1)[1]), unit, change === null ? short(p.at(-1)[0]) : t('in_period', (change > 0 ? '▲ +' : '▼ ') + num(change)));
  });
  const total = (f) => values.reduce((n, v) => n + (v[f] ?? 0), 0);
  cards.push(
    kpi(t('plan_done'), ratio(total('scheduledDone'), total('scheduled')), '', t('sessions_of', total('scheduledDone'), total('scheduled'))),
    kpi(t('sessions'), num(total('done')), '', total('reps') ? t('reps_n', num(total('reps'))) : null),
    kpi(t('eating_well'), ratio(total('ateWell'), total('foodDays')), '', t('streak_days', streak('food'))),
    kpi(t('no_alcohol'), ratio(total('dry'), total('alcoholDays')), '', t('streak_days', streak('alcoholFree'))),
  );
  return el('section', { class: 'kpis' }, ...cards.filter(Boolean));
}

function heatmap() {
  const to = today();
  // From the first thing logged, a year at most.
  const from = monday(new Date(Math.max(rangeStart(), firstDate(), addDays(to, -364))));
  const cells = [];
  for (let d = from; d <= to; d = addDays(d, 1)) {
    const l = dayLog(iso(d)), answers = present([l.food, l.alcoholFree]), good = answers.filter(Boolean).length;
    const color = !answers.length ? null : good === answers.length ? 'var(--good)' : good ? 'var(--mid)' : 'var(--bad)';
    const word = (v, yes, no) => v === true ? yes : v === false ? no : t('not_logged');
    const done = doneNames(l);
    cells.push(tip(el('span', { style: color ? { background: color } : {} }),
      `${long(d)}\n${t('food')}: ${word(l.food, t('good'), t('poor'))}\n${t('alcohol')}: ${word(l.alcoholFree, t('no'), t('yes'))}${done ? '\n' + done : ''}`));
  }
  const key = (c, text) => el('span', {}, el('i', { style: { background: c } }), text);
  const scroll = el('div', { class: 'scroll' }, el('div', { class: 'heat' }, ...cells));
  // The latest days are the ones to see.
  requestAnimationFrame(() => { scroll.scrollLeft = scroll.scrollWidth; });
  return card(el('h3', {}, t('day_by_day')),
    el('div', { class: 'legend' }, key('var(--good)', t('all_good')), key('var(--mid)', t('half')), key('var(--bad)', t('poor_day')), key('var(--empty)', t('not_logged'))),
    scroll);
}

function exercises(list) {
  const keys = new Set(list.flatMap(datesOf).flatMap((d) => Object.keys(dayLog(iso(d)).sets)).map((k) => k.slice(0, k.lastIndexOf('/'))));
  const options = [...keys].filter((k) => !CARDIO.has(k.split('/')[0])).sort();
  if (!options.length) return null;
  if (!options.includes(exerciseKey)) exerciseKey = options[0];
  const label = (k) => { const [w, ...name] = k.split('/'); return `${name.join('/')} (${workoutShort(w)})`; };
  const select = el('select', { 'aria-label': t('exercise'), onchange: (e) => { exerciseKey = e.target.value; render(); } },
    ...options.map((k) => el('option', { value: k, selected: k === exerciseKey }, label(k))));
  const values = list.map((p) => {
    const sets = datesOf(p).flatMap((d) => Object.entries(dayLog(iso(d)).sets)).filter(([k]) => k.startsWith(exerciseKey + '/')).map(([, v]) => v);
    const weights = present(sets.map((s) => parseNumber(s.weight)));
    const loads = sets.filter((s) => parseNumber(s.weight) != null).map((s) => parseNumber(s.weight) * sum(present([parseNumber(s.reps), parseNumber(s.left)])));
    return { reps: sum(present(sets.flatMap((s) => [parseNumber(s.reps), parseNumber(s.left)]))), weight: weights.length ? Math.max(...weights) : null, volume: loads.length ? sum(loads) : null };
  });
  return el('div', {}, el('h2', {}, t('by_exercise')), select, el('div', { class: 'grid', style: { marginTop: '12px' } },
    barChart(isTimed(exerciseKey) ? t('seconds') : t('reps'), list, [{ name: isTimed(exerciseKey) ? t('seconds') : t('reps'), color: 'var(--s1)', values: values.map((v) => v.reps) }]),
    barChart(t('max_weight'), list, [{ name: 'kg', color: 'var(--s2)', values: values.map((v) => v.weight) }]),
    ...(values.some((v) => v.weight != null) ? [barChart(t('volume'), list, [{ name: 'kg', color: 'var(--s1)', values: values.map((v) => v.volume) }])] : [])));
}

function photoFigure(date, measure) {
  const weight = parseNumber(measure.weight);
  return el('figure', {}, el('a', { href: 'api/photos/' + encodeURIComponent(measure.photo), target: '_blank' },
    el('img', { src: 'api/photos/' + encodeURIComponent(measure.photo), alt: t('photo_of', long(parseDate(date))), loading: 'lazy' })),
    el('figcaption', {}, long(parseDate(date)) + (weight ? ` · ${num(weight)} kg` : '')));
}

function photos() {
  const list = measureList().filter(([, m]) => m.photo);
  if (!list.length) return null;
  const column = (index) => {
    const holder = el('div', {}, photoFigure(...list[index]));
    const select = el('select', { onchange: (e) => holder.replaceChildren(photoFigure(...list[e.target.value])) },
      ...list.map(([d], i) => el('option', { value: i, selected: i === index }, long(parseDate(d)))));
    return el('div', {}, select, holder);
  };
  return el('div', {}, el('h2', {}, t('photos')),
    list.length > 1 && card(el('h3', {}, t('before_after')), el('div', { class: 'compare' }, column(0), column(list.length - 1))),
    el('div', { class: 'photos', style: { marginTop: '14px' } }, ...[...list].reverse().map(([d, m]) => photoFigure(d, m))));
}

function history() {
  const keys = [...new Set([...Object.keys(data.days ?? {}), ...Object.keys(data.measures ?? {})])].sort().reverse()
    .filter((k) => { const l = dayLog(k); return data.measures?.[k] || l.done.length || present([l.food, l.alcoholFree]).length || Object.keys(l.sets).length; });
  if (!keys.length) return null;
  const pill = (v, yes, no) => v === true || v === false ? el('span', { class: 'pill', style: { background: v ? 'var(--good)' : 'var(--bad)' } }, v ? yes : no) : '';
  const rows = keys.slice(0, logRows).map((k) => {
    const l = dayLog(k), m = data.measures?.[k] ?? {};
    const n = (v) => v === null ? '' : num(v);
    return el('tr', {}, el('td', {}, fmt(parseDate(k), { weekday: 'short', day: 'numeric', month: 'short', year: '2-digit' })),
      el('td', { class: 'wrap' }, doneNames(l)),
      el('td', {}, pill(l.food, t('good'), t('poor'))), el('td', {}, pill(l.alcoholFree, t('no_alcohol'), t('drank'))),
      el('td', {}, n(parseNumber(m.weight))), el('td', {}, n(percentValue(m.fat))), el('td', {}, n(percentValue(m.muscle))), el('td', {}, n(percentValue(m.water))));
  });
  return el('div', {}, el('h2', {}, t('log')), card(el('div', { class: 'scroll' }, el('table', {},
    el('thead', {}, el('tr', {}, ...[t('date'), t('workouts'), t('food'), t('alcohol'), t('weight'), t('fat') + ' %', t('muscle') + ' %', t('water') + ' %'].map((text) => el('th', {}, text)))),
    el('tbody', {}, ...rows))),
  keys.length > logRows && el('button', { class: 'ghost more', type: 'button', onclick: () => { logRows += 60; render(); } }, t('more'))));
}

function render() {
  if (view !== 'diary' || me?.admin) return;
  W = innerWidth < 600 ? 330 : 560;
  $('tooltip').hidden = true;
  const chosen = (value) => () => { range = value; render(); };
  const cycleSelect = (data?.cycles?.length) ? el('select', { 'aria-label': t('training_block'), onchange: (e) => { if (e.target.value) { range = e.target.value; render(); } } },
    el('option', { value: '' }, t('block_placeholder')),
    ...data.cycles.filter((c) => programOf(c)).map((c) => el('option', { value: 'cycle:' + c.id, selected: range === 'cycle:' + c.id }, c.name))) : null;
  $('ranges').replaceChildren(...RANGES.map(([v, text]) => el('button', { type: 'button', 'aria-pressed': String(range === v), onclick: chosen(v) }, text)), ...(cycleSelect ? [cycleSelect] : []));

  if (!data) {
    $('content').replaceChildren(el('p', { class: 'empty' }, t('web_empty')));
    return;
  }
  const list = periods();
  const values = list.map(stats);
  const series = (name, field, color = 'var(--s1)') => ({ name, color, values: values.map((v) => v[field]) });
  const body = METRICS.map(([field, label, unit, parse]) => dateChart(`${label} (${unit})`, unit, pointsOf(field, parse))).filter(Boolean);
  const training = [
    values.some((v) => v.scheduled) ? barChart(t('sessions_planned'), list, [
      series(t('done_s'), 'done'), { name: t('planned'), color: 'var(--s2)', values: values.map((v) => v.scheduled || null) }]) : barChart(t('sessions_done'), list, [series(t('done_s'), 'done')]),
    barChart(t('total_reps'), list, [series(t('reps'), 'reps')]),
    barChart(t('cardio_minutes'), list, [series(t('minutes'), 'minutes')]),
    // Each activity on its own: metres rowed and kilometres cycled do not add up.
    ...ACTIVITIES.map(([id, unit, name]) => barChart(`${t('distance')} · ${name()} (${unit})`, list,
      [{ name: unit, color: 'var(--s1)', values: values.map((v) => v.distance[id] ?? null) }])),
  ].filter(Boolean);
  $('content').replaceChildren(...[
    hero(), summary(list, values),
    body.length && el('h2', {}, t('sec_body')), body.length && el('div', { class: 'grid' }, ...body),
    el('h2', {}, t('sec_habits')), heatmap(),
    el('div', { class: 'grid', style: { marginTop: '14px' } },
      barChart(t('days_ate_well'), list, [series(t('days'), 'ateWell')]),
      barChart(t('days_no_alcohol'), list, [series(t('days'), 'dry')])),
    training.length && el('h2', {}, t('sec_training')), training.length && el('div', { class: 'grid' }, ...training),
    exercises(list), photos(), history(),
  ].filter(Boolean));
}

// ---------- session ----------

function showLogin() {
  me = data = catalog = null;
  view = 'diary';
  range = 'all';
  exerciseKey = null;
  $('content').replaceChildren();
  $('app').hidden = true;
  $('login').hidden = false;
  $('code').hidden = true;
  $('code').value = '';
  $('username').focus();
}

/** Draws the header and whichever page is on: diary, account or, for root, the server. */
async function showView(next) {
  view = next;
  const diary = !me.admin && view === 'diary';
  $('tooltip').hidden = true;
  $('ranges').hidden = !diary;
  $('account').hidden = me.admin;
  $('account').replaceChildren(avatar(me, 26), el('span', {}, me.name));
  if (diary) return render();
  $('content').replaceChildren(...(me.admin ? await adminView() : accountView()));
}

async function load() {
  const who = await fetch('api/me', { cache: 'no-store' });
  if (who.status === 401) return showLogin();
  if (!who.ok) throw new Error(who.status);
  me = await who.json();
  if (!me.admin) {
    const res = await fetch('api/data', { cache: 'no-store' });
    if (res.status !== 204 && !res.ok) throw new Error(res.status);
    const snap = res.status === 204 ? null : await res.json();
    data = snap?.data ?? null;
    catalog = snap?.catalog ?? { workouts: {}, programs: {} };
    savedAt = snap?.savedAt ?? null;
  }
  $('login').hidden = true;
  $('app').hidden = false;
  await showView(view);
  if (!me.admin) offerApp();
}

/** On an Android phone without the app, offer to install it. */
async function offerApp() {
  if (!/Android/i.test(navigator.userAgent) || sessionStorage.getItem('no-install')) return;
  // Only Chrome can tell whether it is installed; elsewhere the offer is just closable.
  const installed = await navigator.getInstalledRelatedApps?.().catch(() => []);
  if (installed?.length) return;
  const apk = await fetch('app/noventa.apk', { method: 'HEAD' }).catch(() => null);
  $('install').hidden = !apk?.ok;
}

$('install-close').addEventListener('click', () => {
  sessionStorage.setItem('no-install', '1');
  $('install').hidden = true;
});

function setTheme(theme) {
  document.documentElement.dataset.theme = theme;
  localStorage.setItem('theme', theme);
}

$('login').addEventListener('submit', async (e) => {
  e.preventDefault();
  const res = await fetch('api/login', {
    method: 'POST', headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ username: $('username').value, password: $('password').value, code: $('code').value, device: 'web' }),
  });
  // The password was right: ask for the code too.
  if (res.status === 428) {
    $('code').hidden = false;
    $('code').focus();
    $('login-error').textContent = t('code_needed');
    return;
  }
  const text = res.ok ? '' : (await res.text()).trim();
  $('login-error').textContent = res.ok ? '' : res.status === 429 ? t('err_attempts') : text === 'wrong code' ? t('wrong_code') : t('wrong_login');
  if (!res.ok) return;
  $('password').value = $('code').value = '';
  $('code').hidden = true;
  load();
});
$('account').addEventListener('click', () => showView('account'));
let width = innerWidth;
addEventListener('resize', () => {
  if ((width < 600) !== (innerWidth < 600) && !$('app').hidden) render();
  width = innerWidth;
});
$('logout').addEventListener('click', async () => {
  await fetch('api/logout', { method: 'POST' });
  showLogin();
});
$('theme').addEventListener('click', () => setTheme(document.documentElement.dataset.theme === 'dark' ? 'light' : 'dark'));
setTheme(localStorage.getItem('theme') ?? (matchMedia('(prefers-color-scheme: dark)').matches ? 'dark' : 'light'));
document.addEventListener('visibilitychange', () => { if (!document.hidden && !$('app').hidden && me && !me.admin && view === 'diary') load(); });
load().catch(() => { $('app').hidden = false; $('content').textContent = t('load_error'); });
