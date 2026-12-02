# -*- coding: utf-8 -*-
"""
从 haowallpaper.com/headImgView 爬取头像，替换系统里的默认 preset 头像。

- 列表页：GET /headImgView?page=N，每页 12 张卡片（class=cardHead，alt 是关键词）
- 图片：GET /link/common/file/getCroppingImg/{id} → 301 → img.haowallpaper.com（webp，约 890x470 横向裁剪）
- 处理：中心裁方 → 256x256 JPEG(q85) → backend/uploads/avatar/hw-{id}.jpg
- 产出清单 out/avatars_manifest.json，供人工把头像分配给具体账号

用法：
  python fill_avatars.py            # 抓取并生成清单
  python fill_avatars.py --apply    # 抓取 + 按 out/avatar_map.json 分配入库
"""
import argparse
import hashlib
import io
import json
import os
import re
import shutil
import time
import urllib.parse
import urllib.request

from PIL import Image

BASE = 'https://haowallpaper.com'
UA = 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Safari/537.36'

HERE = os.path.dirname(os.path.abspath(__file__))
OUT_DIR = os.path.join(HERE, 'out')
AVATAR_DIR = os.path.abspath(os.path.join(HERE, '..', '..', 'backend', 'uploads', 'avatar'))
MANIFEST = os.path.join(OUT_DIR, 'avatars_manifest.json')
MAP_FILE = os.path.join(OUT_DIR, 'avatar_map.json')

MAX_PAGES = 8          # 8 页 ≈ 96 张，足够 20+ 账号挑
TARGET = 256
QUALITY = 85
DELAY = 0.35           # 限速，别给人家压力


def http(url, binary=False, timeout=30):
    url = urllib.parse.quote(url, safe=':/%?&=#+')
    req = urllib.request.Request(url, headers={'User-Agent': UA, 'Referer': BASE + '/'})
    with urllib.request.urlopen(req, timeout=timeout) as r:
        data = r.read()
    return data if binary else data.decode('utf-8', 'replace')


def crawl_ids():
    seen = {}
    for page in range(1, MAX_PAGES + 1):
        html = http(f'{BASE}/headImgView?page={page}')
        cards = re.findall(
            r'class="cardHead"[^>]*>\s*<img[^>]+src="[^"]*getCroppingImg/(\d+)"[^>]+alt="([^"]*)"',
            html)
        if not cards:
            # 兼容属性顺序不同的写法
            cards = [(m.group(1), m.group(2) or '') for m in re.finditer(
                r'<img[^>]+getCroppingImg/(\d+)"[^>]*alt="([^"]*)"', html)]
        new = 0
        for aid, alt in cards:
            if aid not in seen:
                seen[aid] = alt.strip()
                new += 1
        print(f'page {page}: {len(cards)} 张，新增 {new}，累计 {len(seen)}')
        if new == 0:
            break
        time.sleep(DELAY)
    return seen


def square_crop(raw):
    im = Image.open(io.BytesIO(raw))
    if im.mode not in ('RGB', 'L'):
        im = im.convert('RGB')
    w, h = im.size
    s = min(w, h)
    # 稍微偏上取框：人像/主体一般在画面中上部
    top = max(0, int((h - s) * 0.42))
    im = im.crop((max(0, (w - s) // 2), top, max(0, (w - s) // 2) + s, top + s))
    return im.resize((TARGET, TARGET), Image.LANCZOS)


def fetch_all(ids):
    os.makedirs(AVATAR_DIR, exist_ok=True)
    os.makedirs(OUT_DIR, exist_ok=True)
    manifest = []
    ok = fail = dup = 0
    for i, (aid, alt) in enumerate(ids.items(), 1):
        fname = f'hw-{aid}.jpg'
        dest = os.path.join(AVATAR_DIR, fname)
        if os.path.exists(dest) and os.path.getsize(dest) > 2048:
            with io.open(dest, 'rb') as f:
                digest = hashlib.md5(f.read()).hexdigest()
            manifest.append({'file': fname, 'alt': alt, 'url': f'/api/v1/files/avatar/{fname}',
                             'md5': digest, 'kb': round(os.path.getsize(dest) / 1024)})
            ok += 1
            continue
        try:
            raw = http(f'{BASE}/link/common/file/getCroppingImg/{aid}', binary=True)
            digest = hashlib.md5(raw).hexdigest()
            if any(m.get('md5') == digest for m in manifest):
                dup += 1
                continue
            im = square_crop(raw)
            buf = io.BytesIO()
            im.save(buf, 'JPEG', quality=QUALITY, optimize=True)
            data = buf.getvalue()
            if len(data) < 2048:
                fail += 1
                continue
            with io.open(dest, 'wb') as f:
                f.write(data)
            manifest.append({'file': fname, 'alt': alt, 'url': f'/api/v1/files/avatar/{fname}',
                             'md5': digest, 'kb': round(len(data) / 1024)})
            ok += 1
        except Exception as e:
            print(f'  失败 {aid}: {e}')
            fail += 1
        time.sleep(DELAY)
        if i % 12 == 0:
            print(f'  进度 {i}/{len(ids)}')
    # md5 只在生成阶段用，清单里保留便于续跑去重
    io.open(MANIFEST, 'w', encoding='utf-8').write(
        json.dumps(manifest, ensure_ascii=False, indent=1))
    print(f'完成：成功 {ok} / 重复 {dup} / 失败 {fail} → {AVATAR_DIR}')
    print(f'清单：{MANIFEST}')


def apply_map():
    import subprocess
    MYSQL = os.environ.get('MYSQL_CLIENT') or shutil.which('mysql') or 'mysql'
    DB_USER = os.environ.get('DB_USER', 'jubensha')
    DB = os.environ.get('DB_NAME', 'jubensha_store')
    pwd = os.environ.get('MYSQL_PWD')
    if not pwd:
        raise SystemExit('请设置环境变量 MYSQL_PWD（数据库口令）')
    if not os.path.exists(MAP_FILE):
        raise SystemExit(f'缺少分配表 {MAP_FILE}（username → 头像文件），先填好再 --apply')
    mapping = json.load(io.open(MAP_FILE, encoding='utf-8'))
    lines = ['START TRANSACTION;']
    for username, fname in mapping.items():
        if not re.fullmatch(r'[A-Za-z0-9._-]+\.(jpg|png|webp)', fname):
            raise SystemExit(f'非法文件名 {fname}')
        if not re.fullmatch(r'[A-Za-z0-9_]{1,64}', username):
            raise SystemExit(f'非法用户名 {username}')
        lines.append("UPDATE sys_user SET avatar='/api/v1/files/avatar/{}' "
                     "WHERE username='{}' AND deleted=0;".format(fname, username))
    lines.append('COMMIT;')
    r = subprocess.run([MYSQL, f'-u{DB_USER}', '--default-character-set=utf8mb4', DB],
                       input='\n'.join(lines) + '\n',
                       env={**os.environ, 'MYSQL_PWD': pwd},
                       capture_output=True, text=True, encoding='utf-8', errors='replace')
    print(r.stdout[-500:] if r.stdout else '')
    if r.returncode != 0:
        print(r.stderr[-800:])
        raise SystemExit(1)
    print('入库完成')


def main():
    global MAX_PAGES
    ap = argparse.ArgumentParser()
    ap.add_argument('--apply', action='store_true')
    ap.add_argument('--pages', type=int, default=MAX_PAGES)
    args = ap.parse_args()
    MAX_PAGES = args.pages

    ids = crawl_ids()
    print(f'共 {len(ids)} 个候选头像')
    fetch_all(ids)

    if args.apply:
        apply_map()


if __name__ == '__main__':
    main()
