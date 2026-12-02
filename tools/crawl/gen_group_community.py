# -*- coding: utf-8 -*-
"""
生成拼局与社区（拼车）演示数据，并清理旧的种子数据。

数据来源：sc_script 里爬取的真实剧本 + sys_user 里的种子用户，
保证剧名、人数区间、价格都是真实值，不再是「雾鸦馆 / 年轮」那几条写死的假数据。

用法：
  python gen_group_community.py            # 生成 SQL 到 out/
  python gen_group_community.py --apply    # 生成并导入
"""
import argparse
import io
import os
import random
import shutil
import subprocess
from datetime import date, datetime, timedelta

HERE = os.path.dirname(os.path.abspath(__file__))
OUT_DIR = os.path.join(HERE, 'out')
SQL_FILE = os.path.join(OUT_DIR, 'seed_group_community.sql')
MYSQL = os.environ.get('MYSQL_CLIENT') or shutil.which('mysql') or 'mysql'
DB_USER = os.environ.get('DB_USER', 'jubensha')
DB = os.environ.get('DB_NAME', 'jubensha_store')


def db_env():
    pwd = os.environ.get('MYSQL_PWD')
    if not pwd:
        raise SystemExit('请设置环境变量 MYSQL_PWD（数据库口令）')
    return {**os.environ, 'MYSQL_PWD': pwd}

GROUP_COUNT = 32
POST_COUNT = 26
SEED = 20261020
# 主演示账号 player01 的用户 id，生成数据时只在固定几个拼局里出现
MAIN_USER = 21
# player01 参与的拼局序号（1 起），保证「我的拼局」有内容，又不至于全站都显示已报名
MAIN_PARTICIPATION = {3, 9, 16, 23, 30}

# 时段：id -> (名称, 开始, 结束, 跨天)
SLOTS = {
    1: ('下午场', '14:00:00', '18:00:00', False),
    2: ('晚场', '19:00:00', '23:00:00', False),
    3: ('午夜场', '23:30:00', '03:30:00', True),
}
# 房间：id -> 容量
ROOMS = {1: 8, 2: 6, 3: 6, 4: 10, 5: 12}


def esc(v):
    if v is None or v == '':
        return 'NULL'
    return "'" + str(v).replace('\\', '\\\\').replace("'", "''") + "'"


def run_sql(sql_text):
    """执行查询并返回 TSV 文本（只读用途）"""
    args = [MYSQL, f'-u{DB_USER}', '--default-character-set=utf8mb4',
            DB, '-N', '-B', '-e', sql_text]
    r = subprocess.run(args, env=db_env(), capture_output=True, text=True,
                       encoding='utf-8', errors='replace')
    return r.stdout


def load_scripts():
    out = run_sql("SELECT id, name, min_players, max_players, price, category "
                  "FROM sc_script WHERE deleted=0 AND status='ON_SHELF' ORDER BY id;")
    rows = []
    for line in out.strip().split('\n'):
        if not line.strip():
            continue
        parts = line.split('\t')
        if len(parts) < 6:
            continue
        rows.append({
            'id': int(parts[0]),
            'name': parts[1],
            'min': int(float(parts[2])),
            'max': int(float(parts[3])),
            'price': float(parts[4]),
            'category': parts[5],
        })
    return rows


def load_users():
    out = run_sql("SELECT u.id, u.nickname FROM sys_user u "
                  "JOIN sys_user_role r ON r.user_id = u.id "
                  "WHERE u.deleted=0 AND r.role_id=5 AND u.username LIKE 'player%' ORDER BY u.id;")
    rows = []
    for line in out.strip().split('\n'):
        if not line.strip():
            continue
        parts = line.split('\t')
        if len(parts) < 2:
            continue
        rows.append({'id': int(parts[0]), 'nickname': parts[1]})
    return rows


POST_TITLES = [
    '找{n}个小伙伴拼《{name}》',
    '周末《{name}》，还缺{n}人',
    '《{name}》新手友好，差{n}个',
    '今晚《{name}》走一个，缺{n}',
    '《{name}》硬核本求队友，缺{n}人',
    '《{name}》拼车，{slot}场，缺{n}',
]
POST_CONTENTS = [
    '已经组好 {have} 人，氛围不错，就差你了。带上饮料，我们准时开本。',
    '朋友临时有事来不了，空出一个位置，有意向的速联。',
    '第一次玩这个本，听说评分不错，找几个同好一起盘。',
    '老玩家带队，会带节奏不剧透，新手也完全没问题。',
    '本人已二刷，想看看不同视角的演绎，缺 {n} 位。',
    '公司团建剩下的名额，价格好谈，速来。',
    '选的{slot}场，时间合适的话直接留言，我拉群。',
]
REPLY_CONTENTS = [
    '还有位置吗？我想报名',
    '已私信，等回复',
    '新手可以吗？',
    '这个本我玩过，很顶，帮顶一个',
    '时间刚好合适，算我一个',
    '请问是整车还是拼局？',
]


def pick_slot_time(base_date, slot_id, rng):
    name, start, end, cross = SLOTS[slot_id]
    start_dt = datetime.strptime(f'{base_date} {start}', '%Y-%m-%d %H:%M:%S')
    end_dt = datetime.strptime(f'{base_date} {end}', '%Y-%m-%d %H:%M:%S')
    if cross:
        end_dt += timedelta(days=1)
    # 分钟抖动，让时间看起来更自然
    jitter = rng.choice([0, 0, 0, 15, 30])
    return start_dt + timedelta(minutes=jitter), end_dt + timedelta(minutes=jitter)


def build():
    rng = random.Random(SEED)
    scripts = load_scripts()
    users = load_users()
    if not scripts or not users:
        raise SystemExit('剧本或用户数据为空，先确认 sc_script / sys_user 有数据')

    today = date.today()
    now = datetime.now()

    L = []
    L.append('-- 拼局 / 社区演示数据（由 gen_group_community.py 生成）')
    L.append('SET NAMES utf8mb4;')
    L.append('START TRANSACTION;')
    L.append('')
    L.append('-- 1) 清理上一轮演示数据（只删本脚本生成的订单，真实订单仅解绑）')
    L.append("DELETE FROM od_order WHERE remark LIKE '演示数据：拼局订单%';")
    L.append('UPDATE od_order SET group_id = NULL WHERE group_id IS NOT NULL;')
    L.append('DELETE FROM gp_group_member;')
    L.append('DELETE FROM gp_group;')
    L.append('')
    L.append('-- 2) 清空旧社区数据')
    L.append('DELETE FROM cm_carpool_reply;')
    L.append('DELETE FROM cm_carpool_post;')
    L.append('')

    # ---------------- 拼局 ----------------
    group_rows = []
    member_rows = []
    locked_specs = []
    idx = 0
    used = set()
    # 状态配比固定：招募中 20 / 已成团 7 / 已锁定 5，保证每个筛选 Tab 都有内容
    plan = ['WAITING_FORMING'] * 20 + ['FORMED'] * 7 + ['LOCKED'] * 5
    rng.shuffle(plan)
    while idx < GROUP_COUNT:
        script = rng.choice(scripts)
        day_offset = rng.randint(1, 7)
        slot_id = rng.choice([1, 2, 2, 2, 3])
        gdate = today + timedelta(days=day_offset)
        key = (script['id'], gdate, slot_id)
        if key in used:
            continue
        used.add(key)

        start_dt, end_dt = pick_slot_time(gdate.isoformat(), slot_id, rng)
        low = min(script['min'], script['max'])
        high = max(script['min'], script['max'])
        # need 落在剧本自身的可玩人数区间内，至少 4 人
        need = rng.randint(max(low, 4), max(high, max(low, 4)))
        status = plan[idx]
        idx += 1
        if status == 'WAITING_FORMING':
            current = rng.randint(1, max(1, need - 1))
        else:
            current = need
        # 主演示账号要进的那几局，至少留 1 个非发起人的位置
        if idx in MAIN_PARTICIPATION:
            current = max(current, 2)
        room_id = next((rid for rid, cap in ROOMS.items() if cap >= need), 5)
        # 截止时间必须在 now 之后、开场之前
        latest = start_dt - timedelta(minutes=30)
        if latest <= now:
            latest = start_dt
        earliest = now + timedelta(minutes=30)
        if earliest >= latest:
            deadline = latest
        else:
            deadline = earliest + timedelta(
                seconds=rng.randint(0, max(1, int((latest - earliest).total_seconds()))))
        created = now - timedelta(hours=rng.randint(2, 72))
        formed_at = created + timedelta(minutes=rng.randint(30, 900)) if status != 'WAITING_FORMING' else None
        locked_at = formed_at + timedelta(minutes=rng.randint(5, 120)) if status == 'LOCKED' else None

        gno = f'PG{today.strftime("%Y%m%d")}{idx:03d}'
        if status == 'LOCKED':
            locked_specs.append({
                'gno': gno, 'sid': script['id'], 'room': room_id, 'slot': slot_id,
                'gdate': gdate.isoformat(), 'st': start_dt.strftime('%Y-%m-%d %H:%M:%S'),
                'et': end_dt.strftime('%Y-%m-%d %H:%M:%S'), 'need': need,
                'price': script['price'], 'dm': rng.choice([1, 2, 3, 4]),
                'locked': locked_at.strftime('%Y-%m-%d %H:%M:%S') if locked_at else None,
            })
        # 演示口径：报名即付。招募中/锁定局成员全部已付；满员待支付局留 1 个未付
        paid = current if status != 'FORMED' else max(current - 1, 0)
        group_rows.append(
            '({no},{sid},{init},{gdate},{slot},{st},{et},{room},{need},{minp},{cur},{paid},{price},'
            '{status},{auto},{dl},{formed},{locked},{created})'.format(
                no=esc(gno), sid=script['id'], init=rng.choice(users)['id'],
                gdate=esc(gdate.isoformat()), slot=slot_id,
                st=esc(start_dt.strftime('%Y-%m-%d %H:%M:%S')),
                et=esc(end_dt.strftime('%Y-%m-%d %H:%M:%S')),
                room=room_id, need=need, minp=low, cur=current, paid=paid,
                price=f"{script['price']:.2f}", status=esc(status),
                auto=rng.choice([1, 1, 0]),
                dl=esc(deadline.strftime('%Y-%m-%d %H:%M:%S')),
                formed=esc(formed_at.strftime('%Y-%m-%d %H:%M:%S')) if formed_at else 'NULL',
                locked=esc(locked_at.strftime('%Y-%m-%d %H:%M:%S')) if locked_at else 'NULL',
                created=esc(created.strftime('%Y-%m-%d %H:%M:%S')),
            ))

        # 成员：发起人固定在第一位，其余随机补齐，保证不重复
        # 主演示账号（player01）只在指定的几个局里出现，否则拼局广场会对它全显示「已加入」
        pool = [u['id'] for u in users]
        rng.shuffle(pool)
        leader = rng.choices(users, weights=[0.5 if u['id'] == MAIN_USER else 3 for u in users])[0]['id']
        others = [u for u in pool if u != leader]
        if leader != MAIN_USER:
            others = [u for u in others if u != MAIN_USER]
            if idx in MAIN_PARTICIPATION and others and current >= 2:
                # 必须插在前 current-1 个里，否则会被后面切片丢掉
                limit = max(0, min(len(others), current - 2))
                others.insert(rng.randint(0, limit), MAIN_USER)
        chosen = [leader] + others[:max(0, current - 1)]
        for i, uid in enumerate(chosen):
            role = 'LEADER' if i == 0 else 'MEMBER'
            if status == 'FORMED' and i == len(chosen) - 1:
                mstatus = 'RESERVED'   # 满员但最后一位还没付款
            else:
                mstatus = 'PAID'       # 报名即付：其余成员都已支付
            joined = created + timedelta(minutes=rng.randint(5, 600))
            member_rows.append((gno, uid, role, mstatus, joined))

    L.append('INSERT INTO gp_group (group_no, script_id, initiator_id, group_date, time_slot_id,'
             ' start_time, end_time, room_id, need_players, min_players, current_players, paid_players,'
             ' price_per_person, status, auto_full_car, deadline_at, formed_at, locked_at,'
             ' created_at) VALUES')
    L.append(',\n'.join(group_rows) + ';')
    L.append('')

    # 成员按 group_no 回查 id
    L.append('INSERT INTO gp_group_member (group_id, user_id, member_role, status, seats, joined_at, version)')
    L.append('SELECT g.id, m.uid, m.role, m.status, 1, m.joined_at, 0 FROM (')
    union = ' UNION ALL '.join(
        f"SELECT {esc(gno)} AS gno, {uid} AS uid, {esc(role)} AS role, {esc(st)} AS status, "
        f"{esc(joined.strftime('%Y-%m-%d %H:%M:%S'))} AS joined_at"
        for gno, uid, role, st, joined in member_rows
    )
    L.append(union)
    L.append(') m JOIN gp_group g ON g.group_no = m.gno;')
    L.append('')

    # ---------------- 场次与订单（仅已锁定局，管理端场次/订单页才有内容） ----------------
    if locked_specs:
        L.append('-- 3) 已锁定局生成场次（含 DM）')
        L.append('INSERT INTO op_session (session_no, script_id, group_id, room_id, dm_id, session_date,'
                 ' time_slot_id, start_time, end_time, seat_total, seat_sold, status, revenue_amount)')
        L.append("SELECT s.sno, s.sid, g.id, s.room, s.dm, s.gdate, s.slot, s.st, s.et,"
                 " s.need, s.need, 'SCHEDULED', s.rev FROM (")
        rows = []
        for i, spec in enumerate(locked_specs, start=1):
            rows.append(
                "SELECT {sno} AS sno, {sid} AS sid, {gno} AS gno, {room} AS room, {dm} AS dm,"
                " {gdate} AS gdate, {slot} AS slot, {st} AS st, {et} AS et, {need} AS need,"
                " {rev} AS rev".format(
                    sno=esc(f'SN{today.strftime("%Y%m%d")}{i:03d}'), sid=spec['sid'],
                    gno=esc(spec['gno']), room=spec['room'], dm=spec['dm'],
                    gdate=esc(spec['gdate']), slot=spec['slot'],
                    st=esc(spec['st']), et=esc(spec['et']), need=spec['need'],
                    rev=f"{spec['price'] * spec['need']:.2f}"))
        L.append(' UNION ALL '.join(rows))
        L.append(') s JOIN gp_group g ON g.group_no = s.gno;')
        L.append('')
        L.append('UPDATE gp_group g JOIN op_session s ON s.group_id = g.id'
                 ' SET g.session_id = s.id WHERE g.session_id IS NULL;')
        L.append('')

        L.append('-- 4) 已锁定局生成已支付订单（每人一单，含核销码）')
        L.append('INSERT INTO od_order (order_no, user_id, order_type, group_id, script_id, session_id,'
                 ' contact_name, contact_phone, player_count, unit_price, total_amount, pay_amount,'
                 ' paid_amount, status, pay_type, pay_time, expire_at, session_start_time, checkin_code,'
                 ' remark, created_at)')
        L.append("SELECT CONCAT('OD', DATE_FORMAT(NOW(), '%Y%m'), LPAD(m.id, 8, '0')),"
                 " m.user_id, 'GROUP', g.id, g.script_id, g.session_id,"
                 " COALESCE(u.nickname, '玩家'), '', 1, g.price_per_person, g.price_per_person,"
                 " g.price_per_person, g.price_per_person, 'PAID', 'BALANCE', g.locked_at, g.start_time,"
                 " g.start_time, UPPER(SUBSTRING(MD5(CONCAT(g.group_no, m.user_id)), 1, 8)),"
                 " '演示数据：拼局订单', g.created_at")
        L.append('FROM gp_group g')
        L.append("JOIN gp_group_member m ON m.group_id = g.id AND m.status = 'PAID'")
        L.append('JOIN sys_user u ON u.id = m.user_id')
        L.append("WHERE g.status = 'LOCKED';")
        L.append('')

    # ---------------- 社区 ----------------
    post_rows = []
    reply_plan = []
    post_plan = ['RECRUITING'] * 16 + ['FULL'] * 6 + ['CLOSED'] * 4
    rng.shuffle(post_plan)
    for i in range(1, POST_COUNT + 1):
        script = rng.choice(scripts)
        user = rng.choice(users)
        slot_id = rng.choice([1, 2, 2, 3])
        low = min(script['min'], script['max'])
        need = rng.randint(1, max(1, min(4, low)))
        have = rng.randint(max(1, low - need), max(1, low - 1))
        slot_name = SLOTS[slot_id][0]
        status = post_plan[i - 1]
        if status == 'RECRUITING':
            title = rng.choice(POST_TITLES).format(name=script['name'], n=need, slot=slot_name)
            content = rng.choice(POST_CONTENTS).format(have=have, n=need, slot=slot_name)
        elif status == 'FULL':
            # 满员帖不再展示缺口，避免出现「已满员 / 还缺 2 人」的自相矛盾
            need = 0
            title = rng.choice([
                '《{name}》已满员，谢谢各位',
                '《{name}》{slot}场已凑齐',
                '《{name}》车位满了，下次再约',
            ]).format(name=script['name'], slot=slot_name)
            content = rng.choice([
                '感谢各位报名，人已经凑齐了，我们准时开场。',
                '车位已满，就不再单独回复啦，祝大家玩得开心。',
                '已满员，想玩同款的朋友可以自己发个帖组队。',
            ])
        else:
            title = rng.choice([
                '《{name}》拼车（已结束）',
                '《{name}》这车不开了',
            ]).format(name=script['name'])
            content = rng.choice([
                '临时有事，这车先取消了，抱歉打扰。',
                '人数一直没凑够，先关掉帖子，之后再看。',
            ])
        pdate = today + timedelta(days=rng.randint(1, 9))
        created = now - timedelta(hours=rng.randint(1, 96))
        expire = datetime.combine(pdate, datetime.min.time()) + timedelta(hours=20)
        replies = rng.randint(0, 3) if status == 'RECRUITING' else rng.randint(0, 2)

        pno = f'CP{today.strftime("%Y%m%d")}{i:03d}'
        post_rows.append(
            '({no},{uid},{title},{content},{sid},{pdate},{slot},{need},{contact},{status},'
            '{exp},{views},{reply_count},{top},{created})'.format(
                no=esc(pno), uid=user['id'], title=esc(title), content=esc(content),
                sid=script['id'], pdate=esc(pdate.isoformat()), slot=slot_id, need=need,
                contact=esc(f"微信：{user['nickname']}"),
                status=esc(status),
                exp=esc(expire.strftime('%Y-%m-%d %H:%M:%S')),
                views=rng.randint(20, 480), reply_count=replies,
                top=1 if i <= 2 else 0,
                created=esc(created.strftime('%Y-%m-%d %H:%M:%S')),
            ))
        others = [u for u in users if u['id'] != user['id']]
        for _ in range(replies):
            reply_plan.append((pno, rng.choice(others)['id'],
                               rng.choice(REPLY_CONTENTS),
                               created + timedelta(minutes=rng.randint(10, 900))))

    L.append('INSERT INTO cm_carpool_post (post_no, user_id, title, content, script_id, play_date,'
             ' time_slot_id, need_players, contact, status, expire_at, view_count, reply_count,'
             ' top_flag, created_at) VALUES')
    L.append(',\n'.join(post_rows) + ';')
    L.append('')

    if reply_plan:
        L.append('INSERT INTO cm_carpool_reply (post_id, user_id, content, created_at)')
        L.append('SELECT p.id, r.uid, r.content, r.created_at FROM (')
        union2 = ' UNION ALL '.join(
            f"SELECT {esc(pno)} AS pno, {uid} AS uid, {esc(content)} AS content, "
            f"{esc(ct.strftime('%Y-%m-%d %H:%M:%S'))} AS created_at"
            for pno, uid, content, ct in reply_plan
        )
        L.append(union2)
        L.append(') r JOIN cm_carpool_post p ON p.post_no = r.pno;')
        L.append('')

    L.append('COMMIT;')
    L.append('')
    L.append("SELECT '拼局' AS kind, COUNT(*) AS cnt FROM gp_group "
             "UNION ALL SELECT '拼局成员', COUNT(*) FROM gp_group_member "
             "UNION ALL SELECT '社区帖', COUNT(*) FROM cm_carpool_post "
             "UNION ALL SELECT '社区回复', COUNT(*) FROM cm_carpool_reply;")
    return '\n'.join(L)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('--apply', action='store_true')
    args = ap.parse_args()

    if not os.path.isdir(OUT_DIR):
        os.makedirs(OUT_DIR, exist_ok=True)

    sql = build()
    io.open(SQL_FILE, 'w', encoding='utf-8', newline='\n').write(sql)
    print(f'SQL 已生成 {SQL_FILE}  ({len(sql)/1024:.0f} KB)')

    if args.apply:
        print('执行中 ...')
        with io.open(SQL_FILE, encoding='utf-8') as f:
            r = subprocess.run(
                [MYSQL, f'-u{DB_USER}', '--default-character-set=utf8mb4', DB],
                stdin=f,
                env=db_env(),
                capture_output=True, text=True, encoding='utf-8', errors='replace',
            )
        print('STDOUT:\n' + (r.stdout or '').strip()[:600])
        if r.returncode != 0:
            print('STDERR:\n' + (r.stderr or '').strip()[:1500])
        else:
            print('导入完成')


if __name__ == '__main__':
    main()
