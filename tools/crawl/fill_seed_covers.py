# -*- coding: utf-8 -*-
"""
给 14 条历史种子剧本补真实封面。

种子剧本（年轮 / 古木吟 / ...）被订单、场次、评价引用，不能直接删，
但 cover 是 NULL，导致「我的订单」「我的评价」里全是排版占位图。
这里用 165club 站内搜索按剧名找封面，下载 → 压到宽 400 → 存进后端上传目录。
"""
import io
import os
import re
import shutil
import subprocess
import urllib.parse
import urllib.request

from PIL import Image

BASE = 'http://www.165club.cn'
UA = 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Safari/537.36'

HERE = os.path.dirname(os.path.abspath(__file__))
COVERS_DIR = os.path.abspath(os.path.join(HERE, '..', '..', 'backend', 'uploads', 'covers'))
MYSQL = os.environ.get('MYSQL_CLIENT') or shutil.which('mysql') or 'mysql'
DB_USER = os.environ.get('DB_USER', 'jubensha')
DB = os.environ.get('DB_NAME', 'jubensha_store')


def db_env():
    pwd = os.environ.get('MYSQL_PWD')
    if not pwd:
        raise SystemExit('请设置环境变量 MYSQL_PWD（数据库口令）')
    return {**os.environ, 'MYSQL_PWD': pwd}

TARGET_W = 400
QUALITY = 82


def sql(query):
    r = subprocess.run([MYSQL, f'-u{DB_USER}', '--default-character-set=utf8mb4',
                        DB, '-N', '-B', '-e', query],
                       env=db_env(), capture_output=True, text=True,
                       encoding='utf-8', errors='replace')
    return r.stdout


def http(url, binary=False):
    # 165club 的图片路径里带中文，必须先百分号编码，否则 http.client 按 ASCII 发送会炸
    url = urllib.parse.quote(url, safe=':/%?&=#+')
    req = urllib.request.Request(url, headers={'User-Agent': UA, 'Referer': BASE + '/'})
    with urllib.request.urlopen(req, timeout=30) as r:
        data = r.read()
    return data if binary else data.decode('utf-8', 'replace')


def search(name):
    """返回 [(title, img_url)]，按匹配度排序：完全相等 > 包含 > 被包含"""
    html = http(f'{BASE}/search/?keyword={urllib.parse.quote(name)}')
    cards = html.split('<li class="post box row')
    out = []
    for c in cards[1:]:
        m_href = re.search(r'href="(/xxjbs/\d+\.html)"', c)
        m_img = re.search(r'<img\s+src="([^"]+)"', c)
        m_title = re.search(r'<h2>\s*<a[^>]*>(.*?)</a>', c, re.S)
        if not (m_href and m_img and m_title):
            continue
        title = re.sub(r'<[^>]+>', '', m_title.group(1)).strip()
        img = m_img.group(1)
        if img.startswith('//'):
            img = 'http:' + img
        elif img.startswith('/'):
            img = BASE + img
        score = 0
        if title == name:
            score = 3
        elif name in title:
            score = 2
        elif title and title in name:
            score = 1
        if score:
            out.append((score, title, img))
    out.sort(key=lambda x: -x[0])
    return [(t, u) for _, t, u in out]


def save_cover(raw, sid):
    im = Image.open(io.BytesIO(raw))
    if im.mode not in ('RGB', 'L'):
        im = im.convert('RGB')
    w, h = im.size
    if w > TARGET_W:
        im = im.resize((TARGET_W, int(h * TARGET_W / w)), Image.LANCZOS)
    buf = io.BytesIO()
    im.save(buf, 'JPEG', quality=QUALITY, optimize=True, progressive=True)
    data = buf.getvalue()
    if len(data) > 220 * 1024:
        buf = io.BytesIO()
        im.save(buf, 'JPEG', quality=70, optimize=True, progressive=True)
        data = buf.getvalue()
    name = f'seed-{sid}.jpg'
    io.open(os.path.join(COVERS_DIR, name), 'wb').write(data)
    return name, len(data)


def main():
    rows = sql("SELECT id, name FROM sc_script WHERE source='SEED' AND deleted=0 "
               "AND (cover IS NULL OR cover='') ORDER BY id;")
    todo = []
    for line in rows.strip().split('\n'):
        parts = line.split('\t')
        if len(parts) >= 2:
            todo.append((int(parts[0]), parts[1]))

    print(f'待补封面 {len(todo)} 条')
    ok = fail = 0
    for sid, name in todo:
        try:
            hits = search(name)
            if not hits:
                print(f'  未搜到  {sid} {name}')
                fail += 1
                continue
            title, img = hits[0]
            raw = http(img, binary=True)
            if len(raw) < 2048:
                print(f'  图太小  {sid} {name}')
                fail += 1
                continue
            fname, size = save_cover(raw, sid)
            sql(f"UPDATE sc_script SET cover='/api/v1/files/covers/{fname}' WHERE id={sid};")
            print(f'  OK  {sid} {name}  <- 《{title}》  {size/1024:.0f}KB')
            ok += 1
        except Exception as e:
            print(f'  失败  {sid} {name}: {e}')
            fail += 1

    print(f'完成：成功 {ok} / 失败 {fail}')
    left = sql("SELECT COUNT(*) FROM sc_script WHERE source='SEED' AND deleted=0 "
               "AND (cover IS NULL OR cover='');")
    print('仍无封面：', left.strip())


if __name__ == '__main__':
    main()
