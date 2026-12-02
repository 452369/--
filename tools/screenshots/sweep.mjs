import puppeteer from 'puppeteer-core'

const BASE = process.argv[2] || 'http://localhost:5173'
const PATHS = (process.argv[3] || '').split(',').filter(Boolean)
const TOKEN = process.env.TOKEN || ''
const TOKEN_KEY = process.env.TOKEN_KEY || 'jb_player_token'
const W = Number(process.env.W || 390)
const H = Number(process.env.H || 844)

const browser = await puppeteer.connect({ browserURL: 'http://127.0.0.1:9222', defaultViewport: null })
const page = await browser.newPage()
await page.setViewport({ width: W, height: H, deviceScaleFactor: 1, isMobile: W < 500, hasTouch: W < 500 })

const origin = new URL(BASE).origin
if (TOKEN) {
  await page.evaluateOnNewDocument((tk, og, k) => {
    if (location.origin === og) localStorage.setItem(k, tk)
  }, TOKEN, origin, TOKEN_KEY)
}

const sleep = (ms) => new Promise((r) => setTimeout(r, ms))
const report = []

for (const p of PATHS) {
  const errs = []
  const fails = []
  const onConsole = (m) => {
    if (m.type() === 'error') errs.push(m.text().slice(0, 220))
  }
  const onFail = (r) => fails.push(`${r.failure()?.errorText} ${r.url().slice(0, 110)}`)
  page.on('console', onConsole)
  page.on('requestfailed', onFail)

  await page.goto(BASE + p, { waitUntil: 'networkidle2', timeout: 45000 }).catch((e) => errs.push('GOTO ' + e.message))
  await sleep(900)
  await page.evaluate(async () => {
    const step = window.innerHeight * 0.9
    for (let y = 0; y < document.body.scrollHeight; y += step) {
      window.scrollTo(0, y)
      await new Promise((r) => setTimeout(r, 180))
    }
    window.scrollTo(0, 0)
  })
  await sleep(700)

  const stats = await page.evaluate(() => ({
    text: (document.body.innerText || '').length,
    skel: document.querySelectorAll('.van-skeleton, [class*="skeleton"]').length,
    imgs: Array.from(document.images).filter((i) => i.naturalWidth === 0).length,
    title: document.title,
  }))

  page.off('console', onConsole)
  page.off('requestfailed', onFail)
  report.push({ p, ...stats, errs: [...new Set(errs)].slice(0, 4), fails: [...new Set(fails)].slice(0, 4) })
}

for (const r of report) {
  const flag = r.errs.length || r.fails.length || r.imgs > 0 || r.text < 60 ? '!!' : 'ok'
  console.log(`${flag} ${r.p}  text=${r.text} skel=${r.skel} brokenImg=${r.imgs}`)
  r.errs.forEach((e) => console.log('    console:', e))
  r.fails.forEach((e) => console.log('    net    :', e))
}

await page.close()
await browser.disconnect()
