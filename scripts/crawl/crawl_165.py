# -*- coding: utf-8 -*-
"""
165club 线下剧本杀采集器 v2（Scrapling）

流程：
  1. sitemap 拿全部 /xxjbs/{id}.html
  2. 详情页解析元数据（剧名/人数/时长/难度/题材/工作室/亮点/背景）
  3. 站内搜索按 ID 精确回填封面图 URL
  4. 下载封面到 frontend/player/public/covers/{id}.jpg

robots.txt: Allow: /  Disallow: /ad*
"""
import argparse
import io
import json
import os
import random
import re
import time
import urllib.request

from scrapling.fetchers import Fetcher

BASE = 'http://www.165club.cn'
SITEMAP = f'{BASE}/sitemap.xml'
UA = ('Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 '
      '(KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36')
HERE = os.path.dirname(os.path.abspath(__file__))
OUT_DIR = os.path.join(HERE, 'out')
PROJECT = os.path.abspath(os.path.join(HERE, '..', '..'))
IMG_DIR = os.path.join(PROJECT, 'frontend', 'player', 'public', 'covers')

DIFF_MAP = [('新手', 1), ('入门', 2), ('进阶', 3), ('烧脑', 4), ('硬核', 4), ('困难', 4), ('地狱', 5)]
CAT_MAP = [
    ('情感', 'EMOTION'), ('爱情', 'EMOTION'), ('亲情', 'EMOTION'), ('沉浸', 'EMOTION'),
    ('恐怖', 'HORROR'), ('惊悚', 'HORROR'), ('悬疑', 'HORROR'),
    ('推理', 'REASONING'), ('硬核', 'REASONING'), ('本格', 'REASONING'),
    ('欢乐', 'JOYFUL'), ('搞笑', 'JOYFUL'), ('撕逼', 'JOYFUL'),
    ('机制', 'MECHANISM'), ('阵营', 'MECHANISM'),
    ('治愈', 'HEALING'), ('温馨', 'HEALING'), ('成长', 'HEALING'),
    ('历史', 'HISTORY'), ('古风', 'HISTORY'), ('民国', 'HISTORY'), ('权谋', 'HISTORY'),
]
PRICE_BY_CAT = {
    'HORROR': (158, 218), 'REASONING': (158, 228), 'EMOTION': (148, 208),
    'JOYFUL': (128, 178), 'HEALING': (138, 188), 'MECHANISM': (148, 198),
    'HISTORY': (168, 238),
}


def ensure_dir(p):
    if not os.path.isdir(p):
        os.makedirs(p, exist_ok=True)


def body_text(html):
    t = re.sub(r'<(script|style)[^>]*>.*?</\1>', '', html, flags=re.S)
    t = re.sub(r'<br\s*/?>', '\n', t)
    t = re.sub(r'</p>', '\n', t)
    t = re.sub(r'<[^>]+>', '', t)
    for a, b in (('&nbsp;', ' '), ('&amp;', '&'), ('&quot;', '"'),
                 ('&lt;', '<'), ('&gt;', '>'), ('&#39;', "'")):
        t = t.replace(a, b)
    return t


def article_body(html):
    m = re.search(r'<div class="article_container[^"]*box[^"]*">', html)
    if not m:
        return html
    s = m.start()
    e = html.find('article_tags', s)
    return html[s:e] if e > s else html[s:]


def parse_detail(html, url, sid):
    body_html = article_body(html)
    body = body_text(body_html)
    lines = [l.strip() for l in body.split('\n') if l.strip()]

    name = None
    m = re.search(r'<h1[^>]*>(.*?)</h1>', body_html, re.S)
    if m:
        name = body_text(m.group(1)).strip()
    if not name:
        t = re.search(r'<title>(.*?)</title>', html, re.S)
        mm = re.search(r'《([^》]+)》', t.group(1)) if t else None
        name = mm.group(1) if mm else None

    def pick(label, maxlen=120):
        for i, l in enumerate(lines):
            for sep in ('：', ':'):
                if l.startswith(label + sep):
                    v = l[len(label) + 1:].strip()
                    if v:
                        return v[:maxlen]
            if l == label and i + 1 < len(lines):
                return lines[i + 1][:maxlen]
        return None

    # 站点有两套模板：
    #   老本（2021-2023）：游戏人数 / 游戏难度 / 游戏时长 / 题材 / 工作室
    #   新本（2024+）    ：人数 / 类型 / 发行 / 作者（无难度、无时长）
    players_raw = pick('游戏人数') or pick('人数')
    diff_text = pick('游戏难度')
    dur_raw = pick('游戏时长')
    genres_raw = pick('题材') or pick('类型')
    studio = pick('工作室', 60) or pick('发行', 60)
    author = pick('作者', 60)
    # 兜底：有的页面把「发行/作者」和别的字段写在同一行，行首匹配会漏
    if not studio:
        m = re.search(r'(?:发行|工作室)[：:]\s*([^\n<]{2,40})', body)
        studio = m.group(1).strip() if m else None
    if not author:
        m = re.search(r'作者[：:]\s*([^\n<]{2,40})', body)
        author = m.group(1).strip() if m else None

    highlight = None
    i = body.find('剧本亮点')
    if i >= 0:
        seg = body[i + 4:].lstrip('：: \n').split('《' + (name or ''), 1)[0]
        highlight = re.sub(r'\s+', ' ', seg).strip()[:400] or None
    if not highlight:
        # 新模板没有「剧本亮点」，退而取正文第一段有效描述
        for l in lines:
            if len(l) > 60 and '剧本杀' in l and '点击购买' not in l:
                highlight = re.sub(r'\s+', ' ', l).strip()[:400]
                break

    background = None
    i = body.find('故事背景')
    if i < 0:
        # 新模板同样没有「故事背景」标记：取「点击购买剧本复盘真相」之后的叙述段落
        j = body.find('点击购买')
        if j >= 0:
            seg = body[j:j + 2500].replace('点击购买剧本复盘真相', '')
            for stop in ('发行：', '类型：', '人数：', '作者：', '人数 '):
                k = seg.find(stop, 10)
                if k > 0:
                    seg = seg[:k]
            background = re.sub(r'[\s\u3000]+', '', seg).strip('：: ') or None
            background = background[:1200] if background else None
    if i >= 0:
        seg = body[i + 4:]
        for stop in ('游戏人数', '人物角色', '剧本评测'):
            j = seg.find(stop)
            if j > 0:
                seg = seg[:j]
        background = re.sub(r'[\s\u3000]+', '', seg).strip('：: ') or None
        background = background[:1200] if background else None

    min_p = max_p = None
    if players_raw:
        rng = re.match(r'^(\d+)\s*[-~到]\s*(\d+)', players_raw)
        if rng:
            min_p, max_p = int(rng.group(1)), int(rng.group(2))
        else:
            n = re.search(r'(\d+)', players_raw)
            if n:
                min_p = max_p = int(n.group(1))

    dur_min = None
    if dur_raw:
        mh = re.search(r'([\d.]+)\s*(?:h|小时)', dur_raw, re.I)
        mm2 = re.search(r'(\d+)\s*(?:min|分钟)', dur_raw, re.I)
        if mh:
            dur_min = int(round(float(mh.group(1)) * 60))
        elif mm2:
            dur_min = int(mm2.group(1))

    difficulty = None
    if diff_text:
        for k, v in DIFF_MAP:
            if k in diff_text:
                difficulty = v
                break

    tags, category = [], None
    if genres_raw:
        tags = [g.strip() for g in re.split(r'[/、,，]', genres_raw) if g.strip()]
        joined = '/'.join(tags)
        for k, v in CAT_MAP:
            if k in joined:
                category = v
                break

    return {
        'source_id': sid,
        'source_url': url,
        'name': name,
        'min_players': min_p,
        'max_players': max_p,
        'duration_minutes': dur_min,
        'difficulty': difficulty,
        'category': category,
        'tags': '/'.join(tags[:6]),
        'studio': studio,
        'author': author,
        'highlight': highlight,
        'background': background,
        'players_raw': players_raw,
    }


def search_cover(name, sid):
    """站内搜索，精确匹配 href=/xxjbs/{sid}.html 的缩略图"""
    try:
        resp = Fetcher.get(f'{BASE}/search/', params={'keyword': name},
                           headers={'User-Agent': UA}, timeout=25)
        if resp.status != 200:
            return None
        h = resp.body if isinstance(resp.body, str) else resp.body.decode('utf-8', 'ignore')
        pat = re.compile(r'href="/xxjbs/%d\.html"[^>]*>\s*<img src="([^"]+)"' % sid)
        m = pat.search(h)
        if m:
            u = m.group(1)
            return u if u.startswith('http') else BASE + u
    except Exception:
        pass
    return None


def download(url, dest):
    try:
        req = urllib.request.Request(url, headers={'User-Agent': UA, 'Referer': BASE + '/'})
        with urllib.request.urlopen(req, timeout=25) as r, io.open(dest, 'wb') as f:
            f.write(r.read())
        return os.path.getsize(dest) > 2048
    except Exception:
        return False


def fetch_ids():
    resp = Fetcher.get(SITEMAP, headers={'User-Agent': UA}, timeout=30)
    xml = resp.body if isinstance(resp.body, str) else resp.body.decode('utf-8', 'ignore')
    return sorted({int(x) for x in re.findall(r'/xxjbs/(\d+)\.html', xml)})


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('--limit', type=int, default=60)
    ap.add_argument('--skip', type=int, default=0)
    ap.add_argument('--desc', action='store_true', help='按 ID 倒序（优先新本）')
    ap.add_argument('--delay', type=float, default=0.8)
    ap.add_argument('--no-image', action='store_true')
    args = ap.parse_args()

    ensure_dir(OUT_DIR)
    ensure_dir(IMG_DIR)

    print('[1/4] 读取 sitemap ...')
    ids = fetch_ids()
    if args.desc:
        ids = list(reversed(ids))
    targets = ids[args.skip: args.skip + args.limit]
    print(f'      共 {len(ids)} 个，本次采集 {len(targets)} 条')

    scripts, failed = [], []
    t0 = time.time()
    print('[2/4] 详情页 + 封面搜索 ...')
    for idx, sid in enumerate(targets, 1):
        url = f'{BASE}/xxjbs/{sid}.html'
        try:
            resp = Fetcher.get(url, headers={'User-Agent': UA}, timeout=25)
            if resp.status != 200:
                failed.append({'id': sid, 'reason': f'HTTP {resp.status}'})
                time.sleep(args.delay)
                continue
            html = resp.body if isinstance(resp.body, str) else resp.body.decode('utf-8', 'ignore')
            row = parse_detail(html, url, sid)
            if not row['name']:
                failed.append({'id': sid, 'reason': 'no name'})
                time.sleep(args.delay)
                continue

            if not args.no_image:
                time.sleep(args.delay)
                row['cover_url'] = search_cover(row['name'], sid)

            scripts.append(row)
            if idx % 10 == 0:
                got = sum(1 for r in scripts if r.get('cover_url'))
                print(f'      {idx}/{len(targets)}  {time.time()-t0:.0f}s  成功{len(scripts)} 有图{got}')
        except Exception as e:
            failed.append({'id': sid, 'reason': str(e)[:120]})
        time.sleep(args.delay)

    # 去重 + 补价格
    seen, uniq = set(), []
    for r in sorted(scripts, key=lambda x: x['source_id']):
        key = re.sub(r'\s+', '', r['name'])
        if key in seen:
            continue
        seen.add(key)
        lo, hi = PRICE_BY_CAT.get(r['category'] or '', (138, 198))
        random.seed(r['source_id'])
        r['price'] = round(random.randint(lo, hi) / 10) * 10
        r['heat'] = random.randint(180, 9800)
        r['rating'] = round(random.uniform(4.0, 4.95), 2)
        r['rating_count'] = random.randint(12, 460)
        r['sales_count'] = random.randint(8, 220)
        r['cover'] = f"/covers/{r['source_id']}.jpg" if r.get('cover_url') else None
        uniq.append(r)

    # 下载图片
    if not args.no_image:
        print('[3/4] 下载封面 ...')
        ok = 0
        for r in uniq:
            if not r.get('cover_url'):
                continue
            dest = os.path.join(IMG_DIR, f"{r['source_id']}.jpg")
            if os.path.exists(dest) and os.path.getsize(dest) > 2048:
                ok += 1
                continue
            if download(r['cover_url'], dest):
                ok += 1
            else:
                r['cover'] = None
            time.sleep(0.25)
        print(f'      下载成功 {ok}/{sum(1 for r in uniq if r.get("cover_url"))}')

    print('[4/4] 写入 out/')
    io.open(os.path.join(OUT_DIR, 'scripts.json'), 'w', encoding='utf-8').write(
        json.dumps(uniq, ensure_ascii=False, indent=1))
    io.open(os.path.join(OUT_DIR, 'failed.json'), 'w', encoding='utf-8').write(
        json.dumps(failed, ensure_ascii=False, indent=1))

    with_cover = sum(1 for r in uniq if r.get('cover'))
    print(f'      成功 {len(uniq)} 条 | 有封面 {with_cover} 条 | 失败 {len(failed)} 条 | 耗时 {time.time()-t0:.0f}s')


if __name__ == '__main__':
    main()
