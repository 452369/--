# -*- coding: utf-8 -*-
"""
把 out/scripts.json 导入 sc_script 表。

策略：
  - 新增字段 source / source_url，用于追溯与幂等
  - 旧 14 条种子数据保留（订单/场次/拼局/评论都引用它们），只把 recommended 置 0 让位
  - 爬取数据 recommended=1、heat 3000-9800，稳定排在最前
  - 重复执行时先删掉 source='165CLUB' 的旧行再插入（幂等）

用法：
  python build_sql.py            # 只生成 SQL
  python build_sql.py --apply    # 生成并执行
"""
import argparse
import io
import json
import os
import shutil
import subprocess

HERE = os.path.dirname(os.path.abspath(__file__))
OUT_DIR = os.path.join(HERE, 'out')
SQL_FILE = os.path.join(OUT_DIR, 'import_scripts.sql')
MYSQL = os.environ.get('MYSQL_CLIENT') or shutil.which('mysql') or 'mysql'
DB_USER = os.environ.get('DB_USER', 'jubensha')
DB = os.environ.get('DB_NAME', 'jubensha_store')


def db_env():
    pwd = os.environ.get('MYSQL_PWD')
    if not pwd:
        raise SystemExit('请设置环境变量 MYSQL_PWD（数据库口令）')
    return {**os.environ, 'MYSQL_PWD': pwd}


def esc(v):
    if v is None or v == '':
        return 'NULL'
    s = str(v).replace('\\', '\\\\').replace("'", "''")
    return "'" + s + "'"


def num(v, default):
    return v if isinstance(v, (int, float)) else default


# 站点新模板没有「难度 / 时长」，按题材给合理默认值，避免全部一个数
DUR_BY_CAT = {'EMOTION': 270, 'REASONING': 300, 'HORROR': 240,
              'JOYFUL': 180, 'HEALING': 240, 'MECHANISM': 240, 'HISTORY': 300}
DIFF_BY_CAT = {'REASONING': 4, 'HORROR': 3, 'EMOTION': 2,
               'JOYFUL': 2, 'HEALING': 2, 'MECHANISM': 3, 'HISTORY': 3}


def build(rows):
    L = []
    L.append('-- 165club 采集数据导入（可重复执行）')
    L.append('SET NAMES utf8mb4;')
    L.append('START TRANSACTION;')
    L.append('')
    L.append('-- 说明：source / source_url 两列需预先执行：')
    L.append("--   ALTER TABLE sc_script ADD COLUMN source VARCHAR(32) DEFAULT 'SEED';")
    L.append('--   ALTER TABLE sc_script ADD COLUMN source_url VARCHAR(512) DEFAULT NULL;')
    L.append('')
    L.append('-- 2) 旧种子数据让出推荐位（不删除，订单/场次仍引用）')
    L.append("UPDATE sc_script SET recommended = 0 WHERE source = 'SEED';")
    L.append('')
    L.append('-- 3) 清掉上一次导入的采集数据（幂等）')
    L.append("DELETE FROM sc_script WHERE source = '165CLUB';")
    L.append('')
    L.append('-- 4) 写入采集数据')
    L.append(
        'INSERT INTO sc_script (code, source, source_url, name, category, difficulty, '
        'min_players, max_players, duration_minutes, price, original_price, cover, tags, '
        'author, publisher, intro, background, status, stock, heat, rating, rating_count, '
        'sales_count, recommended, publish_at) VALUES'
    )

    vals = []
    for r in rows:
        price = num(r.get('price'), 158)
        cover = r.get('cover')
        publish_days = (r['source_id'] % 120) + 1
        cat = r.get('category') or 'REASONING'
        vals.append(
            '({code},{source},{url},{name},{cat},{diff},{minp},{maxp},{dur},{price},{oprice},'
            '{cover},{tags},{author},{publisher},{intro},{bg},' "'ON_SHELF'" ',3,{heat},{rating},{rc},'
            '{sc},1,DATE_SUB(NOW(), INTERVAL {days} DAY))'.format(
                code=esc(f"C165-{r['source_id']}"),
                source=esc('165CLUB'),
                url=esc(r.get('source_url')),
                name=esc((r.get('name') or '')[:128]),
                cat=esc(cat),
                diff=num(r.get('difficulty'), DIFF_BY_CAT.get(cat, 3)),
                minp=num(r.get('min_players'), 6),
                maxp=num(r.get('max_players'), num(r.get('min_players'), 6)),
                dur=num(r.get('duration_minutes'), DUR_BY_CAT.get(cat, 240)),
                price=f'{price:.2f}',
                oprice=f'{price * 1.2:.2f}',
                cover=esc(cover),
                tags=esc((r.get('tags') or '')[:255]),
                author=esc(((r.get('author') or r.get('studio') or ''))[:64]),
                publisher=esc((r.get('studio') or '')[:64]),
                intro=esc(r.get('highlight')),
                bg=esc(r.get('background')),
                heat=num(r.get('heat'), 3000),
                rating=f"{float(r.get('rating') or 4.5):.2f}",
                rc=num(r.get('rating_count'), 60),
                sc=num(r.get('sales_count'), 30),
                days=publish_days,
            )
        )
    L.append(',\n'.join(vals) + ';')
    L.append('COMMIT;')
    L.append('')
    L.append('-- 5) 校验')
    L.append("SELECT source, COUNT(*) AS cnt, SUM(cover IS NOT NULL) AS with_cover "
             "FROM sc_script WHERE deleted = 0 GROUP BY source;")
    return '\n'.join(L)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('--apply', action='store_true')
    args = ap.parse_args()

    data = json.load(io.open(os.path.join(OUT_DIR, 'scripts.json'), encoding='utf-8'))
    print(f'读取 {len(data)} 条采集数据')

    # 只要求有剧名；人数/时长缺失由下面的默认值兜底
    ok = [r for r in data if (r.get('name') or '').strip()]
    print(f'有效 {len(ok)} 条（有封面 {sum(1 for r in ok if r.get("cover"))} 条）')

    sql = build(ok)
    io.open(SQL_FILE, 'w', encoding='utf-8', newline='\n').write(sql)
    print(f'SQL 已写入 {SQL_FILE}  ({len(sql)/1024:.0f} KB)')

    if args.apply:
        print('执行中 ...')
        with io.open(SQL_FILE, encoding='utf-8') as f:
            r = subprocess.run(
                [MYSQL, f'-u{DB_USER}', '--default-character-set=utf8mb4', DB],
                stdin=f,
                env=db_env(),
                capture_output=True, text=True, encoding='utf-8', errors='replace',
            )
        print('STDOUT:', (r.stdout or '').strip()[:800])
        if r.returncode != 0:
            print('STDERR:', (r.stderr or '').strip()[:1500])
        else:
            print('导入完成')


if __name__ == '__main__':
    main()
