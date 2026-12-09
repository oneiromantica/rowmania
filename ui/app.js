// Beispieldaten nur für das Mockup: Sessions als [Tag seit Start, km]
const GOAL = 600
const START = new Date(2026, 9, 1)
const DAYS = 20
const CREW = [
  { name: 'Anna',  color: '#e98fa8', sessions: [[0, 14], [2, 18], [3, 16], [6, 12], [8, 20], [11, 16], [13, 18], [16, 14], [19, 20]] },
  { name: 'Jonas', color: '#5aa89d', sessions: [[1, 12], [4, 10], [5, 14], [9, 16], [10, 8], [14, 26], [17, 26]] },
  { name: 'Mira',  color: '#9a86c2', sessions: [[2, 10], [3, 8], [7, 14], [8, 10], [12, 16], [15, 16], [18, 22]], me: true },
  { name: 'Timo',  color: '#f6b99a', sessions: [[5, 8], [9, 12], [13, 16], [19, 20]] },
]
// Kumuliert: 0 km am Start, dann der Stand am Ende jedes Tages
CREW.forEach((c) => {
  c.daily = [0]
  for (let d = 0; d <= DAYS; d++) {
    const gained = c.sessions.filter(([day]) => day === d).reduce((s, [, k]) => s + k, 0)
    c.daily.push(c.daily.at(-1) + gained)
  }
})
const NS = 'http://www.w3.org/2000/svg'
const svg = (tag, attrs, text) => {
  const el = document.createElementNS(NS, tag)
  Object.entries(attrs).forEach(([k, v]) => el.setAttribute(k, v))
  if (text !== undefined) el.textContent = text
  return el
}
const km = (c) => c.daily.at(-1)
const total = CREW.reduce((s, c) => s + km(c), 0)

document.getElementById('track').append(...CREW.map((c) => {
  const seg = document.createElement('span')
  seg.style.cssText = `width:${(km(c) / GOAL) * 100}%;background:${c.color}`
  return seg
}))

const WEEKDAYS = ['So', 'Mo', 'Di', 'Mi', 'Do', 'Fr', 'Sa']
const MONTH_NAMES = ['Januar', 'Februar', 'März', 'April', 'Mai', 'Juni', 'Juli', 'August', 'September', 'Oktober', 'November', 'Dezember']
const formatDay = (offset) => {
  const date = new Date(START.getTime() + offset * 86400000)
  return `${WEEKDAYS[date.getDay()]}, ${date.getDate()}. ${MONTH_NAMES[date.getMonth()]}`
}
const formatKm = (km) => `${String(km).replace('.', ',')} km`
const sessionCount = (c) => `${c.sessions.length} ${c.sessions.length === 1 ? 'Session' : 'Sessions'}`
const newestFirst = (sessions) => [...sessions].sort(([a], [b]) => b - a)

document.getElementById('contrib').innerHTML = CREW.map((c) => `
  <li><details>
    <summary>
      <i style="background:${c.color}"></i>
      <span>${c.name}${c.me ? ' (du)' : ''}</span>
      <span><b>${formatKm(km(c))}</b><em>${Math.round((km(c) / total) * 100)} %</em><em>${sessionCount(c)}</em></span>
    </summary>
    <ul class="sessions">${newestFirst(c.sessions).map(([day, k]) =>
      `<li><span>${formatDay(day)}</span><span>${formatKm(k)}</span></li>`).join('')}</ul>
  </details></li>`).join('')

// Gestapelte Schichten je Teilnehmer, kumuliert pro Tag: die oberste Kante ist der Gesamtstand
const chart = document.getElementById('chart')
const W = 760, H = 300, L = 36, R = 24, T = 10, B = 30
const days = CREW[0].daily.length - 1
const x = (i) => L + (i / days) * (W - L - R)
const TOP = 500
const y = (v) => H - B - (v / TOP) * (H - T - B)
;[0, 250, 500].forEach((v) => {
  chart.append(svg('line', { x1: L, x2: W - R, y1: y(v), y2: y(v), stroke: '#e8e1f1', 'stroke-width': 1.5 }))
  chart.append(svg('text', { x: L - 8, y: y(v) + 4, 'text-anchor': 'end' }, v))
})
const MONTHS = ['Jan', 'Feb', 'Mär', 'Apr', 'Mai', 'Jun', 'Jul', 'Aug', 'Sep', 'Okt', 'Nov', 'Dez']
for (let i = 0; i <= days; i += 4) {
  const date = new Date(START.getTime() + i * 86400000)
  chart.append(svg('text', { x: x(i), y: H - 8, 'text-anchor': 'middle' }, `${date.getDate()}. ${MONTHS[date.getMonth()]}`))
}
// Obergrenze jeder Schicht = Stand dieses Teilnehmers plus aller Teilnehmer darunter
const upper = CREW.map((_, i) => CREW[0].daily.map((_, t) => CREW.slice(0, i + 1).reduce((s, c) => s + c.daily[t], 0)))
const edge = (values) => values.map((v, t) => `${x(t)},${y(v)}`)
const floor = (i) => (i === 0 ? CREW[0].daily.map(() => 0) : upper[i - 1])
// Von oben nach unten zeichnen, damit untere Schichten nicht verdeckt werden
for (let i = CREW.length - 1; i >= 0; i--) {
  const c = CREW[i]
  const outline = [...edge(upper[i]), ...edge(floor(i)).reverse()].join(' ')
  chart.append(svg('polygon', { points: outline, fill: c.color, 'fill-opacity': 0.45, stroke: 'none' }))
  chart.append(svg('polyline', { points: edge(upper[i]).join(' '), fill: 'none', stroke: c.color, 'stroke-width': 4, 'stroke-linecap': 'round', 'stroke-linejoin': 'round' }))
  chart.append(svg('text', { x: x(days) - 8, y: y(upper[i].at(-1)) - 10, 'text-anchor': 'end', style: 'fill:#4b3668' }, c.name))
}

// Wechsel der Challenge-Chips
document.querySelectorAll('.chip').forEach((chip) => chip.addEventListener('click', () => {
  document.querySelectorAll('.chip').forEach((o) => o.setAttribute('aria-pressed', String(o === chip)))
}))
