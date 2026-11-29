# -*- coding: utf-8 -*-
"""把采集到的剧本封面统一压到宽 400（保持比例），体积降到 1/6 左右"""
import glob
import io
import os
import sys

from PIL import Image

TARGET_W = 400
QUALITY = 82
MAX_KB = 220

covers_dir = os.path.abspath(os.path.join(
    os.path.dirname(os.path.abspath(__file__)), '..', '..',
    'frontend', 'player', 'public', 'covers'))

files = sorted(glob.glob(os.path.join(covers_dir, '*.jpg')))
print(f'共 {len(files)} 张')

before = after = 0
for i, f in enumerate(files, 1):
    sz = os.path.getsize(f)
    before += sz
    try:
        im = Image.open(f)
        if im.mode not in ('RGB', 'L'):
            im = im.convert('RGB')
        w, h = im.size
        if w > TARGET_W:
            im = im.resize((TARGET_W, int(h * TARGET_W / w)), Image.LANCZOS)
        buf = io.BytesIO()
        im.save(buf, 'JPEG', quality=QUALITY, optimize=True, progressive=True)
        data = buf.getvalue()
        # 仍偏大就再压一档
        if len(data) > MAX_KB * 1024:
            buf = io.BytesIO()
            im.save(buf, 'JPEG', quality=70, optimize=True, progressive=True)
            data = buf.getvalue()
        io.open(f, 'wb').write(data)
        after += len(data)
    except Exception as e:
        print(f'  跳过 {os.path.basename(f)}: {e}')
        after += sz
    if i % 30 == 0:
        print(f'  {i}/{len(files)}')

print(f'完成：{before/1024/1024:.1f}MB -> {after/1024/1024:.1f}MB')
