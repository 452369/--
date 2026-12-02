import puppeteer from 'puppeteer-core'
import fs from 'node:fs'
import path from 'node:path'

const OUT = path.resolve(process.argv[2] || './out')
const BASE = process.argv[3] || 'http://localhost:5173'
const TARGETS = (process.argv[4] || '/groups,/community').split(',')
const TOKEN = process.env.TOKEN || ''
const W = Number(process.env.W || 390)
const H = Number(process.env.H || 844)

fs.mkdirSync(OUT, { recursive: true })

let browser
if (process.env.HEADLESS === '1') {
  browser = await puppeteer.launch({
    executablePath: 'C:/Program Files/Google/Chrome/Application/chrome.exe',
    headless: 'new',
    args: ['--no-sandbox', '--disable-gpu'],
  })
} else {
  browser = await puppeteer.connect({
    browserURL: 'http://127.0.0.1:9222',
    defaultViewport: null,
  })
}

const page = await browser.newPage()
await page.setViewport({ width: W, height: H, deviceScaleFactor: 2, isMobile: W < 500, hasTouch: W < 500 })

if (TOKEN) {
  const origin = new URL(BASE).origin
  const key = process.env.TOKEN_KEY || 'jb_player_token'
  await page.evaluateOnNewDocument((tk, og, k) => {
    if (location.origin === og) localStorage.setItem(k, tk)
  }, TOKEN, origin, key)
}

const sleep = (ms) => new Promise((r) => setTimeout(r, ms))

for (const t of TARGETS) {
  const url = BASE + t
  await page.goto(url, { waitUntil: 'networkidle2', timeout: 45000 })
  await sleep(1200)
  if (process.env.NO_SCROLL !== '1') {
    // 触发懒加载：滚到底再回顶
    await page.evaluate(async () => {
      const step = window.innerHeight * 0.8
      for (let y = 0; y < document.body.scrollHeight; y += step) {
        window.scrollTo(0, y)
        await new Promise((r) => setTimeout(r, 260))
      }
      window.scrollTo(0, 0)
    })
    await sleep(1200)
  }
  const name = t.replace(/[^a-z0-9]+/gi, '_').replace(/^_|_$/g, '') || 'root'
  const file = path.join(OUT, `${name}.png`)
  const full = process.env.FULL !== '0'
  await page.screenshot({ path: file, fullPage: full })
  if (full) {
    await page.screenshot({ path: path.join(OUT, `${name}_top.png`), fullPage: false })
  }
  console.log('OK', file)
}

await page.close()
// launch 模式必须 close（结束子进程），否则 node 挂着不退出
if (process.env.HEADLESS === '1') await browser.close()
else await browser.disconnect()
