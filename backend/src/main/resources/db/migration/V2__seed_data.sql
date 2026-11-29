-- =============================================================================
-- 剧本杀门店预约管理系统 - 种子数据 (Flyway V2)
-- 所有账号初始密码：123456  （BCrypt 哈希，上线后请立即修改）
-- 数据基于 CURDATE() 相对生成，保证任何时间导入都有"最近 14 天"的统计样本
-- =============================================================================
SET NAMES utf8mb4;

-- -----------------------------------------------------------------------------
-- 1. 角色 / 权限 / 用户
-- -----------------------------------------------------------------------------
INSERT INTO sys_role (id, code, name, description, data_scope, sort) VALUES
 (1,'ADMIN','超级管理员','系统全部权限',3,1),
 (2,'MANAGER','店长','门店经营管理',2,2),
 (3,'STAFF','店员','前台/场务/核销',2,3),
 (4,'DM','剧本主持人','带本与排班',1,4),
 (5,'PLAYER','玩家','玩家端用户',1,5);

INSERT INTO sys_permission (id, parent_id, code, name, type, module, path, sort) VALUES
 (1,0,'script','剧本库',1,'script',NULL,10),
 (2,1,'script:view','查看剧本',3,'script',NULL,1),
 (3,1,'script:create','新增剧本',3,'script',NULL,2),
 (4,1,'script:update','编辑剧本',3,'script',NULL,3),
 (5,1,'script:delete','删除剧本',3,'script',NULL,4),
 (6,1,'script:publish','上架/下架',3,'script',NULL,5),
 (7,1,'script:damage','损坏维修登记',3,'script',NULL,6),
 (10,0,'group','拼局管理',1,'group',NULL,20),
 (11,10,'group:view','查看拼局',3,'group',NULL,1),
 (12,10,'group:create','发起拼局',3,'group',NULL,2),
 (13,10,'group:join','报名参与',3,'group',NULL,3),
 (14,10,'group:cancel','取消/解散拼局',3,'group',NULL,4),
 (15,10,'group:close','强制锁局',3,'group',NULL,5),
 (20,0,'session','场次管理',1,'order',NULL,30),
 (21,20,'session:view','查看场次',3,'order',NULL,1),
 (22,20,'session:create','开单/建场次',3,'order',NULL,2),
 (23,20,'session:assign','安排DM',3,'order',NULL,3),
 (24,20,'session:checkin','核销/开场',3,'order',NULL,4),
 (30,0,'order','订单管理',1,'order',NULL,40),
 (31,30,'order:view','查看订单',3,'order',NULL,1),
 (32,30,'order:create','创建订单',3,'order',NULL,2),
 (33,30,'order:cancel','取消订单',3,'order',NULL,3),
 (34,30,'order:refund','退款处理',3,'order',NULL,4),
 (35,30,'order:export','导出订单',3,'order',NULL,5),
 (40,0,'dm','DM管理',1,'dm',NULL,50),
 (41,40,'dm:view','查看DM',3,'dm',NULL,1),
 (42,40,'dm:create','新增DM',3,'dm',NULL,2),
 (43,40,'dm:update','编辑DM',3,'dm',NULL,3),
 (44,40,'dm:schedule','排班管理',3,'dm',NULL,4),
 (45,40,'dm:performance','绩效查看',3,'dm',NULL,5),
 (50,0,'member','会员管理',1,'member',NULL,60),
 (51,50,'member:view','查看会员',3,'member',NULL,1),
 (52,50,'member:recharge','储值操作',3,'member',NULL,2),
 (53,50,'member:points','积分调整',3,'member',NULL,3),
 (54,50,'member:level','等级配置',3,'member',NULL,4),
 (60,0,'coupon','营销中心',1,'marketing',NULL,70),
 (61,60,'coupon:view','查看优惠券',3,'marketing',NULL,1),
 (62,60,'coupon:create','创建优惠券',3,'marketing',NULL,2),
 (63,60,'coupon:issue','发放优惠券',3,'marketing',NULL,3),
 (64,60,'coupon:verify','核销优惠券',3,'marketing',NULL,4),
 (70,0,'community','社区管理',1,'community',NULL,80),
 (71,70,'community:view','查看内容',3,'community',NULL,1),
 (72,70,'community:audit','审核内容',3,'community',NULL,2),
 (73,70,'community:delete','删除内容',3,'community',NULL,3),
 (80,0,'statistics','经营统计',1,'statistics',NULL,90),
 (81,80,'statistics:view','查看报表',3,'statistics',NULL,1),
 (82,80,'statistics:export','导出报表',3,'statistics',NULL,2),
 (90,0,'system','系统设置',1,'system',NULL,100),
 (91,90,'system:config','参数配置',3,'system',NULL,1),
 (92,90,'system:user','用户管理',3,'system',NULL,2),
 (93,90,'system:role','角色权限',3,'system',NULL,3),
 (94,90,'system:log','操作日志',3,'system',NULL,4);

-- 超级管理员：全部权限
INSERT INTO sys_role_permission (role_id, permission_id) SELECT 1, id FROM sys_permission;
-- 店长：除系统角色权限外的全部
INSERT INTO sys_role_permission (role_id, permission_id) SELECT 2, id FROM sys_permission WHERE code <> 'system:role';
-- 店员：场务与核销
INSERT INTO sys_role_permission (role_id, permission_id) SELECT 3, id FROM sys_permission
 WHERE code IN ('script:view','group:view','session:view','session:create','session:checkin','session:assign',
                'order:view','order:create','order:cancel','order:refund','dm:view','member:view','member:recharge',
                'coupon:view','coupon:verify','community:view');
-- DM：只看自己的排班与场次
INSERT INTO sys_role_permission (role_id, permission_id) SELECT 4, id FROM sys_permission
 WHERE code IN ('script:view','session:view','session:checkin','order:view','dm:view');
-- 玩家：玩家端能力（多数玩家接口仅需登录，这里保留能力点便于前端指令判断）
INSERT INTO sys_role_permission (role_id, permission_id) SELECT 5, id FROM sys_permission
 WHERE code IN ('script:view','group:create','group:join','order:create','community:view');

INSERT INTO sys_user (id, username, password, nickname, real_name, phone, email, avatar, gender, status) VALUES
 (1,'admin','$2a$10$OpawOJ.33LcALzbsMi4lauBKLlcBM5U/zAx5UfmbKdwNesPlWxAJS','超级管理员','张老板','13800000001','admin@jubensha.com',NULL,1,1),
 (2,'manager','$2a$10$OpawOJ.33LcALzbsMi4lauBKLlcBM5U/zAx5UfmbKdwNesPlWxAJS','店长-小美','李美','13800000002','manager@jubensha.com',NULL,2,1),
 (3,'staff01','$2a$10$OpawOJ.33LcALzbsMi4lauBKLlcBM5U/zAx5UfmbKdwNesPlWxAJS','前台-阿强','王强','13800000003','staff@jubensha.com',NULL,1,1),
 (11,'dm_chen','$2a$10$OpawOJ.33LcALzbsMi4lauBKLlcBM5U/zAx5UfmbKdwNesPlWxAJS','DM-陈墨','陈墨','13900000011',NULL,NULL,1,1),
 (12,'dm_lin','$2a$10$OpawOJ.33LcALzbsMi4lauBKLlcBM5U/zAx5UfmbKdwNesPlWxAJS','DM-林夏','林夏','13900000012',NULL,NULL,2,1),
 (13,'dm_zhou','$2a$10$OpawOJ.33LcALzbsMi4lauBKLlcBM5U/zAx5UfmbKdwNesPlWxAJS','DM-周野','周野','13900000013',NULL,NULL,1,1),
 (14,'dm_su','$2a$10$OpawOJ.33LcALzbsMi4lauBKLlcBM5U/zAx5UfmbKdwNesPlWxAJS','DM-苏晚','苏晚','13900000014',NULL,NULL,2,1),
 (21,'player01','$2a$10$OpawOJ.33LcALzbsMi4lauBKLlcBM5U/zAx5UfmbKdwNesPlWxAJS','推理狂魔','赵一','13700000021',NULL,NULL,1,1),
 (22,'player02','$2a$10$OpawOJ.33LcALzbsMi4lauBKLlcBM5U/zAx5UfmbKdwNesPlWxAJS','本本选手','钱二','13700000022',NULL,NULL,2,1),
 (23,'player03','$2a$10$OpawOJ.33LcALzbsMi4lauBKLlcBM5U/zAx5UfmbKdwNesPlWxAJS','情感收割机','孙三','13700000023',NULL,NULL,2,1),
 (24,'player04','$2a$10$OpawOJ.33LcALzbsMi4lauBKLlcBM5U/zAx5UfmbKdwNesPlWxAJS','胆小勿入','李四','13700000024',NULL,NULL,1,1),
 (25,'player05','$2a$10$OpawOJ.33LcALzbsMi4lauBKLlcBM5U/zAx5UfmbKdwNesPlWxAJS','拼车专业户','周五','13700000025',NULL,NULL,1,1),
 (26,'player06','$2a$10$OpawOJ.33LcALzbsMi4lauBKLlcBM5U/zAx5UfmbKdwNesPlWxAJS','萌新小白','吴六','13700000026',NULL,NULL,2,1);

INSERT INTO sys_user_role (user_id, role_id) VALUES
 (1,1),(2,2),(3,3),(11,4),(12,4),(13,4),(14,4),
 (21,5),(22,5),(23,5),(24,5),(25,5),(26,5);

-- -----------------------------------------------------------------------------
-- 2. 门店资源
-- -----------------------------------------------------------------------------
INSERT INTO op_time_slot (id, code, name, start_time, end_time, cross_day, sort, status) VALUES
 (1,'AFTERNOON','下午场','14:00:00','18:00:00',0,1,1),
 (2,'EVENING','晚场','19:00:00','23:00:00',0,2,1),
 (3,'MIDNIGHT','午夜场','23:30:00','03:30:00',1,3,1);

INSERT INTO op_room (id, name, capacity, room_type, devices, status, remark) VALUES
 (1,'民国公馆',8,'IMMERSIVE','环绕音响,实景灯光,投影',1,'主打沉浸式情感本'),
 (2,'推理密室',6,'NORMAL','白板,计时器,音响',1,'硬核推理专用'),
 (3,'恐怖地下室',6,'IMMERSIVE','低音炮,声光电特效',1,'恐怖本请提前告知玩家'),
 (4,'欢乐派对房',10,'NORMAL','KTV点歌,沙发区',1,'欢乐/机制本'),
 (5,'VIP包厢',12,'VIP','独立卫生间,茶水吧,直播设备',1,'整车包场优先');

-- -----------------------------------------------------------------------------
-- 3. 会员等级 / 储值规则 / 会员
-- -----------------------------------------------------------------------------
INSERT INTO mm_member_level (id, code, name, level_order, discount_rate, upgrade_amount, points_rate, benefits) VALUES
 (1,'NORMAL','普通会员',1,1.00,0,1.00,'消费累计积分，生日月双倍积分'),
 (2,'SILVER','白银会员',2,0.95,500,1.20,'全本95折，优先拼局提醒'),
 (3,'GOLD','黄金会员',3,0.90,2000,1.50,'全本9折，免费果盘，提前1天选本'),
 (4,'DIAMOND','钻石会员',4,0.85,5000,2.00,'全本85折，专属客服，包场免服务费');

INSERT INTO mm_recharge_rule (id, name, recharge_amount, gift_amount, gift_points, status, sort) VALUES
 (1,'充300送30',300,30,300,1,1),
 (2,'充500送80',500,80,500,1,2),
 (3,'充1000送200',1000,200,1000,1,3),
 (4,'充2000送500',2000,500,2000,1,4);

INSERT INTO mm_member (id, user_id, member_no, level_id, balance, gift_balance, points, total_recharge, total_consume, total_sessions, status, join_at) VALUES
 (1,21,'M20240001',3, 620.00, 120.00, 1860, 1000.00, 1280.00, 9, 1, DATE_SUB(NOW(), INTERVAL 200 DAY)),
 (2,22,'M20240002',2, 180.00,  30.00,  640,  500.00,  760.00, 5, 1, DATE_SUB(NOW(), INTERVAL 150 DAY)),
 (3,23,'M20240003',3, 300.00,  80.00, 1200,  800.00, 1080.00, 7, 1, DATE_SUB(NOW(), INTERVAL 120 DAY)),
 (4,24,'M20240004',1,   0.00,   0.00,  120,    0.00,  240.00, 2, 1, DATE_SUB(NOW(), INTERVAL 60 DAY)),
 (5,25,'M20240005',2, 450.00,  80.00,  980,  500.00,  900.00, 6, 1, DATE_SUB(NOW(), INTERVAL 90 DAY)),
 (6,26,'M20240006',1,  50.00,  30.00,   60,  300.00,  120.00, 1, 1, DATE_SUB(NOW(), INTERVAL 10 DAY));

INSERT INTO mm_balance_flow (member_id, flow_no, flow_type, amount, gift_amount, before_balance, after_balance, biz_type, remark) VALUES
 (1,'BF20240001','RECHARGE',1000.00,200.00,  0.00,1000.00,'RECHARGE','充1000送200'),
 (1,'BF20240002','CONSUME',-180.00,  0.00,1000.00, 820.00,'ORDER','订单消费扣款'),
 (1,'BF20240003','CONSUME',-200.00,  0.00, 820.00, 620.00,'ORDER','订单消费扣款'),
 (2,'BF20240004','RECHARGE', 500.00, 80.00,  0.00, 500.00,'RECHARGE','充500送80'),
 (2,'BF20240005','CONSUME',-320.00,  0.00, 500.00, 180.00,'ORDER','订单消费扣款');

INSERT INTO mm_points_flow (member_id, flow_no, flow_type, points, before_points, after_points, biz_type, remark) VALUES
 (1,'PF20240001','EARN', 1280, 580,1860,'ORDER','订单消费赠送积分'),
 (2,'PF20240002','EARN',  760,   0, 760,'ORDER','订单消费赠送积分'),
 (2,'PF20240003','USE',  -120, 760, 640,'ORDER','积分抵扣12元'),
 (3,'PF20240004','EARN', 1200,   0,1200,'ORDER','订单消费赠送积分');

-- -----------------------------------------------------------------------------
-- 4. 优惠券
-- -----------------------------------------------------------------------------
INSERT INTO mk_coupon (id, name, coupon_type, face_value, discount_rate, threshold_amount, max_discount, total_count, issued_count, per_user_limit, valid_type, start_at, end_at, valid_days, scope_type, scope_ids, stackable, description, status) VALUES
 (1,'新客首单立减20',       'NEW_CUSTOMER', 20.00, 1.00,   0.00, NULL, 1000, 12, 1,'RELATIVE',NULL,NULL, 30,'ALL',NULL,0,'新用户注册自动发放，不可与会员折扣叠加',1),
 (2,'满198减30',            'FULL_REDUCE',  30.00, 1.00, 198.00, NULL,  500, 20, 2,'FIXED',DATE_SUB(NOW(), INTERVAL 15 DAY), DATE_ADD(NOW(), INTERVAL 45 DAY),NULL,'ALL',NULL,1,'全场通用满减券',1),
 (3,'硬核推理本9折',        'DISCOUNT',      0.00, 0.90, 100.00, 50.00, 300, 8, 1,'FIXED',DATE_SUB(NOW(), INTERVAL 10 DAY), DATE_ADD(NOW(), INTERVAL 60 DAY),NULL,'CATEGORY','REASONING,MECHANISM',1,'仅限推理/机制类剧本，最高优惠50元',1),
 (4,'周末午夜场满300减80',  'FULL_REDUCE',  80.00, 1.00, 300.00, NULL,  200, 5, 1,'FIXED',DATE_SUB(NOW(), INTERVAL 5 DAY), DATE_ADD(NOW(), INTERVAL 40 DAY),NULL,'SCRIPT','4,7,9',1,'指定恐怖/情感大本可用',1);

INSERT INTO mk_member_coupon (coupon_id, user_id, member_id, coupon_no, status, source, expire_at, used_at) VALUES
 (1,26,6,'MC2024000001','UNUSED','SYSTEM', DATE_ADD(NOW(), INTERVAL 25 DAY), NULL),
 (2,21,1,'MC2024000002','UNUSED','RECEIVE',DATE_ADD(NOW(), INTERVAL 30 DAY), NULL),
 (2,22,2,'MC2024000003','USED',  'RECEIVE',DATE_ADD(NOW(), INTERVAL 20 DAY), DATE_SUB(NOW(), INTERVAL 3 DAY)),
 (3,23,3,'MC2024000004','UNUSED','RECEIVE',DATE_ADD(NOW(), INTERVAL 40 DAY), NULL),
 (3,21,1,'MC2024000005','UNUSED','RECEIVE',DATE_ADD(NOW(), INTERVAL 40 DAY), NULL),
 (4,24,4,'MC2024000006','EXPIRED','RECEIVE',DATE_SUB(NOW(), INTERVAL 2 DAY), NULL),
 (4,25,5,'MC2024000007','UNUSED','RECEIVE',DATE_ADD(NOW(), INTERVAL 35 DAY), NULL),
 (2,25,5,'MC2024000008','USED',  'RECEIVE',DATE_ADD(NOW(), INTERVAL 10 DAY), DATE_SUB(NOW(), INTERVAL 8 DAY));

-- -----------------------------------------------------------------------------
-- 5. 剧本库
-- -----------------------------------------------------------------------------
INSERT INTO sc_script (id, code, name, category, difficulty, min_players, max_players, duration_minutes, price, original_price, cover, tags, author, publisher, intro, background, status, stock, heat, rating, rating_count, sales_count, player_count, recommended, publish_at) VALUES
 (1,'SC001','年轮',    'EMOTION',   3,6,6,300,168.00,198.00,NULL,'情感,沉浸,新手友好','任天堂','惊人院','一场跨越百年的记忆追寻，六段尘封的往事。','你在一间老宅醒来，手里握着一枚不属于这个时代的戒指……','ON_SHELF',2, 986,4.80,126, 88, 528,1, DATE_SUB(NOW(), INTERVAL 300 DAY)),
 (2,'SC002','古木吟',  'HEALING',   2,6,6,270,158.00,188.00,NULL,'治愈,校园,催泪','Lily','惊人院','青春是一场无人缺席的葬礼。','回到那所山脚下的中学，有些人永远留在了十七岁。','ON_SHELF',2, 1320,4.90,208,132, 792,1, DATE_SUB(NOW(), INTERVAL 280 DAY)),
 (3,'SC003','七个密室','REASONING', 5,5,6,330,188.00,218.00,NULL,'硬核,推理,烧脑','小7','K的游戏','七间密室，七重真相。','当第七扇门打开时，谁是凶手已经不重要了。','ON_SHELF',1, 764,4.60,  98, 64, 352,0, DATE_SUB(NOW(), INTERVAL 240 DAY)),
 (4,'SC004','青川旧事','HORROR',    4,5,6,300,178.00,208.00,NULL,'恐怖,中式,恐怖氛围','阿青','FB发行','青川县的雨，已经下了四十年。','村口的石碑又多了一道刻痕，那是今年的第七个名字。','ON_SHELF',1, 890,4.70,112, 76, 418,1, DATE_SUB(NOW(), INTERVAL 200 DAY)),
 (5,'SC005','室息',    'HORROR',    4,5,5,240,148.00,178.00,NULL,'恐怖,封闭空间,心理','Neko','FB发行','一间没有出口的房间，和五个说谎的人。','氧气正在减少，而你身边的每一个人都在隐瞒。','ON_SHELF',1, 542,4.40, 66, 41, 205,0, DATE_SUB(NOW(), INTERVAL 180 DAY)),
 (6,'SC006','欢乐茶馆','JOYFUL',    1,6,8,210,128.00,158.00,NULL,'欢乐,撕逼,新手','老王','泡泡发行','老茶馆里没有秘密，只有更多秘密。','说书人惊堂木一拍，故事就变了味道。','ON_SHELF',3, 1150,4.50,142,106, 742,1, DATE_SUB(NOW(), INTERVAL 260 DAY)),
 (7,'SC007','迷雾山庄','REASONING', 4,6,7,300,168.00,198.00,NULL,'推理,暴风雪山庄,经典','Clue','K的游戏','暴风雪封山的第三个夜晚，第十三位客人死了。','十三个人，十二个房间，一个凶手。','ON_SHELF',2, 986,4.65,134, 92, 598,0, DATE_SUB(NOW(), INTERVAL 300 DAY)),
 (8,'SC008','大明劫',  'HISTORY',   3,6,7,300,178.00,208.00,NULL,'历史,阵营,权谋','墨白','惊人院','崇祯十七年三月十九日，北京城破。','你手中的那封密信，可以救一个人，也可以杀一个人。','ON_SHELF',1, 612,4.55, 78, 52, 340,0, DATE_SUB(NOW(), INTERVAL 150 DAY)),
 (9,'SC009','雾鸦馆',  'HORROR',    5,6,6,330,198.00,228.00,NULL,'恐怖,日式,高难','鸦','FB发行','雾鸦馆的钟声每响一次，就少一个人。','规则第一条：天黑之后，不要回头。','ON_SHELF',1, 720,4.75, 96, 58, 348,1, DATE_SUB(NOW(), INTERVAL 120 DAY)),
 (10,'SC010','山河故人','EMOTION',  3,6,6,300,188.00,218.00,NULL,'情感,家国,沉浸','星河','泡泡发行','山河破碎风飘絮，身世浮沉雨打萍。','纸短情长，这封信寄了整整三十年。','ON_SHELF',1, 430,4.85, 52, 30, 180,0, DATE_SUB(NOW(), INTERVAL 60 DAY)),
 (11,'SC011','机械之心','MECHANISM',4,6,6,300,178.00,208.00,NULL,'机制,阵营,策略','齿轮','K的游戏','蒸汽与齿轮的时代，人心是最精密的机械。','你的筹码不多了，而赌局才刚刚开始。','ON_SHELF',2, 380,4.50, 44, 26, 156,0, DATE_SUB(NOW(), INTERVAL 40 DAY)),
 (12,'SC012','雨夜访客','REASONING',3,5,6,270,158.00,188.00,NULL,'推理,本格,新手','雨人','泡泡发行','雨夜，一位不速之客敲响了你的门。','他带来了一个消息，也带来了一个凶手。','MAINTAINING',1, 0, 0.00, 0, 0, 0,0, NULL),
 (13,'SC013','未命名·民国篇','EMOTION',3,6,6,300,168.00,NULL,NULL,'情感,待上架','待定','待定','剧本正在创作中，尚未上架。','暂无','DRAFT',1, 0, 0.00, 0, 0, 0,0, NULL),
 (14,'SC014','孤岛谜案','REASONING',4,6,6,300,168.00,198.00,NULL,'推理,孤岛,经典','Clue','K的游戏','停售整理中。','孤岛上的六个人，只有一个能活着离开。','OFF_SHELF',1, 210,4.20, 30, 18, 108,0, DATE_SUB(NOW(), INTERVAL 400 DAY));

INSERT INTO sc_script_status_record (script_id, record_type, before_status, after_status, damage_level, quantity, cost, description, handler_id) VALUES
 (12,'DAMAGE','ON_SHELF','MAINTAINING',2,1, NULL,'第二幕线索卡被玩家撕坏 2 张，需重新打印','3'),
 (12,'STOCK_CHANGE',NULL,NULL,NULL,1,NULL,'损坏套数暂不上架，等待补印',3),
 (9,'DAMAGE','ON_SHELF','ON_SHELF',1,1, 45.00,'道具鸟笼掉漆，已联系厂家补件',3),
 (9,'REPAIR',NULL,NULL,NULL,1, 45.00,'补件到货，道具已修复',3),
 (6,'PUBLISH','OFF_SHELF','ON_SHELF',NULL,1,NULL,'完成首轮内测，正式上架',2),
 (14,'UNPUBLISH','ON_SHELF','OFF_SHELF',NULL,1,NULL,'销量下滑，暂时下架整理',2);

-- -----------------------------------------------------------------------------
-- 6. DM 档案与排班
-- -----------------------------------------------------------------------------
INSERT INTO dm_profile (id, user_id, dm_no, stage_name, phone, gender, level, good_genres, intro, session_price, rating, rating_count, total_sessions, total_players, good_rate, rest_minutes, work_status, entry_date) VALUES
 (1,11,'DM001','陈墨','13900000011',1,'MASTER','EMOTION,HISTORY,HEALING','六年带本经验，擅长情感沉浸，被玩家称为"眼泪开关"。',260.00,4.95,186,214,1284,98.50,30,'ON_DUTY', DATE_SUB(CURDATE(), INTERVAL 900 DAY)),
 (2,12,'DM002','林夏','13900000012',2,'EXPERT','REASONING,MECHANISM','硬核推理挂，逻辑链复盘清晰，适合高难度本。',220.00,4.82,142,168,1008,96.20,45,'ON_DUTY', DATE_SUB(CURDATE(), INTERVAL 700 DAY)),
 (3,13,'DM003','周野','13900000013',1,'SENIOR','HORROR,JOYFUL','气氛组天花板，恐怖本吓得恰到好处，欢乐本带得飞起。',200.00,4.70,118,142,852,94.80,30,'ON_DUTY', DATE_SUB(CURDATE(), INTERVAL 500 DAY)),
 (4,14,'DM004','苏晚','13900000014',2,'JUNIOR','EMOTION,JOYFUL,HEALING','新人DM，共情力强，正在快速成长中。',160.00,4.55,52,46,276,92.30,30,'ON_DUTY', DATE_SUB(CURDATE(), INTERVAL 180 DAY));

INSERT INTO dm_schedule (dm_id, schedule_date, time_slot_id, start_time, end_time, status, session_id, source, remark) VALUES
 (1, CURDATE(), 2, CONCAT(CURDATE(),' 19:00:00'), CONCAT(CURDATE(),' 23:30:00'), 'ASSIGNED', 1, 'MANUAL','老玩家整车轮车'),
 (2, CURDATE(), 1, CONCAT(CURDATE(),' 14:00:00'), CONCAT(CURDATE(),' 18:30:00'), 'ASSIGNED', 2, 'AUTO','硬核本，提前20分钟到场'),
 (3, CURDATE(), 3, CONCAT(CURDATE(),' 23:30:00'), CONCAT(CURDATE(),' 04:00:00'), 'FREE', NULL, 'MANUAL','待安排'),
 (4, CURDATE(), 1, CONCAT(CURDATE(),' 14:00:00'), CONCAT(CURDATE(),' 17:30:00'), 'ASSIGNED', 3, 'MANUAL','新人带欢乐本'),
 (1, DATE_ADD(CURDATE(), INTERVAL 1 DAY), 1, CONCAT(DATE_ADD(CURDATE(), INTERVAL 1 DAY),' 14:00:00'), CONCAT(DATE_ADD(CURDATE(), INTERVAL 1 DAY),' 19:00:00'), 'ASSIGNED', 4, 'MANUAL',NULL),
 (2, DATE_ADD(CURDATE(), INTERVAL 1 DAY), 2, CONCAT(DATE_ADD(CURDATE(), INTERVAL 1 DAY),' 19:00:00'), CONCAT(DATE_ADD(CURDATE(), INTERVAL 1 DAY),' 00:00:00'), 'ASSIGNED', 5, 'AUTO',NULL),
 (3, DATE_ADD(CURDATE(), INTERVAL 1 DAY), 2, CONCAT(DATE_ADD(CURDATE(), INTERVAL 1 DAY),' 19:00:00'), CONCAT(DATE_ADD(CURDATE(), INTERVAL 1 DAY),' 23:30:00'), 'FREE', NULL, 'MANUAL','可接恐怖本');

-- -----------------------------------------------------------------------------
-- 7. 场次（含历史数据，支撑统计与榜单）
-- -----------------------------------------------------------------------------
INSERT INTO op_session (id, session_no, script_id, group_id, room_id, dm_id, session_date, time_slot_id, start_time, end_time, seat_total, seat_sold, status, revenue_amount, finished_at, remark) VALUES
 (1,'SS001',1,NULL,1,1,CURDATE(),2,CONCAT(CURDATE(),' 19:00:00'),CONCAT(CURDATE(),' 23:30:00'),6,6,'CONFIRMED',1008.00,NULL,'整车包场'),
 (2,'SS002',3,NULL,2,2,CURDATE(),1,CONCAT(CURDATE(),' 14:00:00'),CONCAT(CURDATE(),' 18:30:00'),6,4,'CONFIRMED', 752.00,NULL,NULL),
 (3,'SS003',6,NULL,4,4,CURDATE(),1,CONCAT(CURDATE(),' 14:00:00'),CONCAT(CURDATE(),' 17:30:00'),8,6,'CONFIRMED', 768.00,NULL,NULL),
 (4,'SS004',4,NULL,3,3,DATE_ADD(CURDATE(), INTERVAL 1 DAY),1,CONCAT(DATE_ADD(CURDATE(), INTERVAL 1 DAY),' 14:00:00'),CONCAT(DATE_ADD(CURDATE(), INTERVAL 1 DAY),' 19:00:00'),6,5,'CONFIRMED', 890.00,NULL,NULL),
 (5,'SS005',2,NULL,1,2,DATE_ADD(CURDATE(), INTERVAL 1 DAY),2,CONCAT(DATE_ADD(CURDATE(), INTERVAL 1 DAY),' 19:00:00'),CONCAT(DATE_ADD(CURDATE(), INTERVAL 1 DAY),' 00:00:00'),6,6,'CONFIRMED', 948.00,NULL,NULL),
 (6,'SS006',1,NULL,1,1,DATE_SUB(CURDATE(), INTERVAL 1 DAY),2,CONCAT(DATE_SUB(CURDATE(), INTERVAL 1 DAY),' 19:00:00'),CONCAT(DATE_SUB(CURDATE(), INTERVAL 1 DAY),' 23:30:00'),6,6,'FINISHED', 1008.00, CONCAT(DATE_SUB(CURDATE(), INTERVAL 1 DAY),' 23:40:00'),NULL),
 (7,'SS007',3,NULL,2,2,DATE_SUB(CURDATE(), INTERVAL 2 DAY),1,CONCAT(DATE_SUB(CURDATE(), INTERVAL 2 DAY),' 14:00:00'),CONCAT(DATE_SUB(CURDATE(), INTERVAL 2 DAY),' 18:30:00'),6,6,'FINISHED', 1128.00, CONCAT(DATE_SUB(CURDATE(), INTERVAL 2 DAY),' 18:40:00'),NULL),
 (8,'SS008',9,NULL,3,3,DATE_SUB(CURDATE(), INTERVAL 3 DAY),3,CONCAT(DATE_SUB(CURDATE(), INTERVAL 3 DAY),' 23:30:00'),CONCAT(DATE_SUB(CURDATE(), INTERVAL 2 DAY),' 04:00:00'),6,4,'FINISHED', 792.00, CONCAT(DATE_SUB(CURDATE(), INTERVAL 2 DAY),' 04:10:00'),NULL),
 (9,'SS009',2,NULL,1,1,DATE_SUB(CURDATE(), INTERVAL 4 DAY),2,CONCAT(DATE_SUB(CURDATE(), INTERVAL 4 DAY),' 19:00:00'),CONCAT(DATE_SUB(CURDATE(), INTERVAL 4 DAY),' 23:30:00'),6,6,'FINISHED', 948.00, CONCAT(DATE_SUB(CURDATE(), INTERVAL 4 DAY),' 23:40:00'),NULL),
 (10,'SS010',7,NULL,2,2,DATE_SUB(CURDATE(), INTERVAL 5 DAY),2,CONCAT(DATE_SUB(CURDATE(), INTERVAL 5 DAY),' 19:00:00'),CONCAT(DATE_SUB(CURDATE(), INTERVAL 5 DAY),' 23:30:00'),7,5,'FINISHED', 840.00, CONCAT(DATE_SUB(CURDATE(), INTERVAL 5 DAY),' 23:40:00'),NULL),
 (11,'SS011',6,NULL,4,4,DATE_SUB(CURDATE(), INTERVAL 6 DAY),1,CONCAT(DATE_SUB(CURDATE(), INTERVAL 6 DAY),' 14:00:00'),CONCAT(DATE_SUB(CURDATE(), INTERVAL 6 DAY),' 17:30:00'),8,8,'FINISHED', 1024.00, CONCAT(DATE_SUB(CURDATE(), INTERVAL 6 DAY),' 17:40:00'),NULL),
 (12,'SS012',1,NULL,1,1,DATE_SUB(CURDATE(), INTERVAL 7 DAY),2,CONCAT(DATE_SUB(CURDATE(), INTERVAL 7 DAY),' 19:00:00'),CONCAT(DATE_SUB(CURDATE(), INTERVAL 7 DAY),' 23:30:00'),6,5,'FINISHED', 840.00, CONCAT(DATE_SUB(CURDATE(), INTERVAL 7 DAY),' 23:40:00'),NULL),
 (13,'SS013',8,NULL,5,3,DATE_SUB(CURDATE(), INTERVAL 9 DAY),2,CONCAT(DATE_SUB(CURDATE(), INTERVAL 9 DAY),' 19:00:00'),CONCAT(DATE_SUB(CURDATE(), INTERVAL 9 DAY),' 23:30:00'),7,4,'FINISHED', 712.00, CONCAT(DATE_SUB(CURDATE(), INTERVAL 9 DAY),' 23:40:00'),NULL),
 (14,'SS014',3,NULL,2,2,DATE_SUB(CURDATE(), INTERVAL 11 DAY),1,CONCAT(DATE_SUB(CURDATE(), INTERVAL 11 DAY),' 14:00:00'),CONCAT(DATE_SUB(CURDATE(), INTERVAL 11 DAY),' 18:30:00'),6,6,'FINISHED', 1128.00, CONCAT(DATE_SUB(CURDATE(), INTERVAL 11 DAY),' 18:40:00'),NULL),
 (15,'SS015',4,NULL,3,3,DATE_SUB(CURDATE(), INTERVAL 13 DAY),3,CONCAT(DATE_SUB(CURDATE(), INTERVAL 13 DAY),' 23:30:00'),CONCAT(DATE_SUB(CURDATE(), INTERVAL 12 DAY),' 04:00:00'),6,3,'CANCELLED', 0.00, NULL,'玩家临时有事，人数不足取消');

-- -----------------------------------------------------------------------------
-- 8. 拼局 + 订单 + 支付（围绕当前时间构造"进行中"与"已完成"数据）
-- -----------------------------------------------------------------------------
INSERT INTO gp_group (id, group_no, script_id, initiator_id, group_date, time_slot_id, start_time, end_time, room_id, need_players, min_players, current_players, price_per_person, status, auto_full_car, deadline_at, formed_at, locked_at, session_id, remark) VALUES
 (1,'PG20240001',1,21,DATE_ADD(CURDATE(), INTERVAL 2 DAY),2,CONCAT(DATE_ADD(CURDATE(), INTERVAL 2 DAY),' 19:00:00'),CONCAT(DATE_ADD(CURDATE(), INTERVAL 2 DAY),' 23:30:00'),1,6,4,3,168.00,'WAITING_FORMING',1,DATE_ADD(NOW(), INTERVAL 1 DAY),NULL,NULL,NULL,'老玩家局，欢迎新人'),
 (2,'PG20240002',6,25,CURDATE(),1,CONCAT(CURDATE(),' 14:00:00'),CONCAT(CURDATE(),' 17:30:00'),4,8,6,8,128.00,'LOCKED',1,DATE_SUB(NOW(), INTERVAL 1 DAY),DATE_SUB(NOW(), INTERVAL 2 DAY),DATE_SUB(NOW(), INTERVAL 2 DAY),3,'欢乐本整车'),
 (3,'PG20240003',3,22,DATE_ADD(CURDATE(), INTERVAL 1 DAY),1,CONCAT(DATE_ADD(CURDATE(), INTERVAL 1 DAY),' 14:00:00'),CONCAT(DATE_ADD(CURDATE(), INTERVAL 1 DAY),' 18:30:00'),2,5,5,5,188.00,'FORMED',1,DATE_SUB(NOW(), INTERVAL 6 HOUR),NOW(),NULL,NULL,'满员待支付'),
 (4,'PG20240004',2,23,DATE_SUB(CURDATE(), INTERVAL 3 DAY),2,CONCAT(DATE_SUB(CURDATE(), INTERVAL 3 DAY),' 19:00:00'),CONCAT(DATE_SUB(CURDATE(), INTERVAL 3 DAY),' 23:30:00'),1,6,6,6,158.00,'DISSOLVED',1,DATE_SUB(NOW(), INTERVAL 4 DAY),NULL,NULL,NULL,'未在截止时间前满员，自动解散'),
 (5,'PG20240005',9,24,DATE_ADD(CURDATE(), INTERVAL 3 DAY),3,CONCAT(DATE_ADD(CURDATE(), INTERVAL 3 DAY),' 23:30:00'),CONCAT(DATE_ADD(CURDATE(), INTERVAL 4 DAY),' 04:00:00'),3,6,5,4,198.00,'WAITING_FORMING',1,DATE_ADD(NOW(), INTERVAL 2 DAY),NULL,NULL,NULL,'恐怖本，胆小的别来'),
 (6,'PG20240006',4,21,DATE_ADD(CURDATE(), INTERVAL 1 DAY),1,CONCAT(DATE_ADD(CURDATE(), INTERVAL 1 DAY),' 14:00:00'),CONCAT(DATE_ADD(CURDATE(), INTERVAL 1 DAY),' 19:00:00'),3,6,5,5,178.00,'LOCKED',0,DATE_SUB(NOW(), INTERVAL 2 HOUR),NOW(),NOW(),NULL,'店长手动锁局');

INSERT INTO gp_group_member (group_id, user_id, member_role, status, order_id, joined_at) VALUES
 (1,21,'LEADER','JOINED',NULL, DATE_SUB(NOW(), INTERVAL 2 DAY)),
 (1,22,'MEMBER','JOINED',NULL, DATE_SUB(NOW(), INTERVAL 1 DAY)),
 (1,23,'MEMBER','JOINED',NULL, DATE_SUB(NOW(), INTERVAL 1 DAY)),
 (2,25,'LEADER','PAID',4, DATE_SUB(NOW(), INTERVAL 3 DAY)),
 (2,26,'MEMBER','PAID',4, DATE_SUB(NOW(), INTERVAL 3 DAY)),
 (3,22,'LEADER','JOINED',NULL, DATE_SUB(NOW(), INTERVAL 3 DAY)),
 (3,21,'MEMBER','JOINED',NULL, DATE_SUB(NOW(), INTERVAL 2 DAY)),
 (3,24,'MEMBER','JOINED',NULL, DATE_SUB(NOW(), INTERVAL 1 DAY)),
 (5,24,'LEADER','JOINED',NULL, DATE_SUB(NOW(), INTERVAL 1 DAY)),
 (6,21,'LEADER','PAID',3, DATE_SUB(NOW(), INTERVAL 2 DAY)),
 (6,23,'MEMBER','PAID',3, DATE_SUB(NOW(), INTERVAL 2 DAY));

INSERT INTO od_order (id, order_no, user_id, member_id, order_type, group_id, script_id, session_id, contact_name, contact_phone, player_count, unit_price, total_amount, level_discount, coupon_amount, points_deduct, promotion_amount, pay_amount, paid_amount, member_coupon_id, points_used, points_earned, status, pay_type, pay_time, expire_at, session_start_time, finished_at, remark) VALUES
 (1,'OD20240001',21,1,'GROUP',NULL,1,1,'赵一','13700000021',6,168.00,1008.00,100.80,0.00,0.00,100.80,907.20,907.20,NULL,0,1360,'PAID','WECHAT', DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_SUB(NOW(), INTERVAL 3 DAY), CONCAT(CURDATE(),' 19:00:00'), NULL,'整车包场'),
 (2,'OD20240002',22,2,'GROUP',NULL,3,2,'钱二','13700000022',4,188.00, 752.00, 37.60,30.00,0.00, 67.60,684.40,684.40,3,0,1026,'PAID','BALANCE', DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY), CONCAT(CURDATE(),' 14:00:00'), NULL,'拼局成团'),
 (3,'OD20240003',21,1,'FULL_CAR',6,4,4,'赵一','13700000021',5,178.00, 890.00, 89.00,0.00,0.00, 89.00,801.00,801.00,NULL,0,1201,'PAID','WECHAT', DATE_SUB(NOW(), INTERVAL 3 HOUR), DATE_SUB(NOW(), INTERVAL 1 DAY), CONCAT(DATE_ADD(CURDATE(), INTERVAL 1 DAY),' 14:00:00'), NULL,'店长手动锁局'),
 (4,'OD20240004',25,5,'GROUP',2,6,3,'周五','13700000025',8,128.00,1024.00, 51.20,80.00,0.00,131.20,892.80,892.80,8,0,1339,'PAID','BALANCE', DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY), CONCAT(CURDATE(),' 14:00:00'), NULL,'满员自动锁局'),
 (5,'OD20240005',23,3,'GROUP',NULL,2,6,'孙三','13700000023',6,158.00, 948.00, 94.80,0.00,0.00, 94.80,853.20,853.20,NULL,0,1279,'COMPLETED','WECHAT', DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_SUB(NOW(), INTERVAL 3 DAY), CONCAT(DATE_SUB(CURDATE(), INTERVAL 1 DAY),' 19:00:00'), CONCAT(DATE_SUB(CURDATE(), INTERVAL 1 DAY),' 23:40:00'),'已完成可评价'),
 (6,'OD20240006',24,4,'GROUP',NULL,9,8,'李四','13700000024',4,198.00, 792.00,  0.00,0.00,0.00,  0.00,792.00,792.00,NULL,0, 792,'COMPLETED','ALIPAY', DATE_SUB(NOW(), INTERVAL 4 DAY), DATE_SUB(NOW(), INTERVAL 5 DAY), CONCAT(DATE_SUB(CURDATE(), INTERVAL 3 DAY),' 23:30:00'), CONCAT(DATE_SUB(CURDATE(), INTERVAL 2 DAY),' 04:10:00'),'已完成'),
 (7,'OD20240007',21,1,'GROUP',NULL,3,7,'赵一','13700000021',6,188.00,1128.00,112.80,0.00,0.00,112.80,1015.20,1015.20,NULL,0,1522,'COMPLETED','WECHAT', DATE_SUB(NOW(), INTERVAL 3 DAY), DATE_SUB(NOW(), INTERVAL 4 DAY), CONCAT(DATE_SUB(CURDATE(), INTERVAL 2 DAY),' 14:00:00'), CONCAT(DATE_SUB(CURDATE(), INTERVAL 2 DAY),' 18:40:00'),'硬核本'),
 (8,'OD20240008',26,6,'GROUP',NULL,2,9,'吴六','13700000026',2,158.00, 316.00,  0.00,20.00,0.00, 20.00,296.00,296.00,1,0, 296,'COMPLETED','WECHAT', DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY), CONCAT(DATE_SUB(CURDATE(), INTERVAL 4 DAY),' 19:00:00'), CONCAT(DATE_SUB(CURDATE(), INTERVAL 4 DAY),' 23:40:00'),'新客首单券'),
 (9,'OD20240009',22,2,'GROUP',NULL,7,NULL,'钱二','13700000022',5,168.00, 840.00,  0.00,0.00,0.00,  0.00,840.00,  0.00,NULL,0,   0,'PENDING_PAY',NULL, NULL, DATE_ADD(NOW(), INTERVAL 12 MINUTE), CONCAT(DATE_ADD(CURDATE(), INTERVAL 2 DAY),' 19:00:00'), NULL,'待支付，超时自动取消示例'),
 (10,'OD20240010',23,3,'WALK_IN',NULL,6,11,'孙三','13700000023',8,128.00,1024.00, 51.20,0.00,0.00, 51.20,972.80,972.80,NULL,0,1459,'COMPLETED','CASH', DATE_SUB(NOW(), INTERVAL 6 DAY), DATE_SUB(NOW(), INTERVAL 7 DAY), CONCAT(DATE_SUB(CURDATE(), INTERVAL 6 DAY),' 14:00:00'), CONCAT(DATE_SUB(CURDATE(), INTERVAL 6 DAY),' 17:40:00'),'散客现场开台'),
 (11,'OD20240011',24,4,'GROUP',NULL,5,NULL,'李四','13700000024',5,148.00, 740.00,  0.00,0.00,0.00,  0.00,740.00,  0.00,NULL,0,   0,'CANCELLED',NULL, NULL, DATE_SUB(NOW(), INTERVAL 8 DAY), CONCAT(DATE_SUB(CURDATE(), INTERVAL 10 DAY),' 19:00:00'), NULL,'人数不足已取消'),
 (12,'OD20240012',21,1,'FULL_CAR',NULL,8,13,'赵一','13700000021',4,178.00, 712.00, 71.20,0.00,0.00, 71.20,640.80,640.80,NULL,0, 961,'REFUNDED','WECHAT', DATE_SUB(NOW(), INTERVAL 9 DAY), DATE_SUB(NOW(), INTERVAL 10 DAY), CONCAT(DATE_SUB(CURDATE(), INTERVAL 9 DAY),' 19:00:00'), NULL,'场次取消已退款');

INSERT INTO od_order_player (order_id, user_id, player_name, phone, seat_no, is_leader) VALUES
 (1,21,'赵一','13700000021','A1',1),(1,22,'钱二','13700000022','A2',0),(1,23,'孙三','13700000023','A3',0),
 (1,24,'李四','13700000024','A4',0),(1,25,'周五','13700000025','A5',0),(1,26,'吴六','13700000026','A6',0),
 (2,22,'钱二','13700000022','B1',1),(2,21,'赵一','13700000021','B2',0),(2,24,'李四','13700000024','B3',0),(2,25,'周五','13700000025','B4',0),
 (3,21,'赵一','13700000021','C1',1),(3,23,'孙三','13700000023','C2',0),(3,24,'李四','13700000024','C3',0),(3,25,'周五','13700000025','C4',0),(3,26,'吴六','13700000026','C5',0),
 (4,25,'周五','13700000025','D1',1),(4,26,'吴六','13700000026','D2',0),(4,21,'赵一','13700000021','D3',0),(4,22,'钱二','13700000022','D4',0),
 (4,23,'孙三','13700000023','D5',0),(4,24,'李四','13700000024','D6',0),(4,11,'陈墨','13900000011','D7',0),(4,12,'林夏','13900000012','D8',0);

INSERT INTO od_payment_record (payment_no, order_id, order_no, channel, amount, status, idempotent_key, third_party_no, callback_at) VALUES
 ('PAY20240001',1,'OD20240001','WECHAT', 907.20,'SUCCESS','WX_CB_20240001','420000123420240001', DATE_SUB(NOW(), INTERVAL 2 DAY)),
 ('PAY20240002',2,'OD20240002','BALANCE',684.40,'SUCCESS','BAL_20240002',NULL, DATE_SUB(NOW(), INTERVAL 1 DAY)),
 ('PAY20240003',3,'OD20240003','WECHAT', 801.00,'SUCCESS','WX_CB_20240003','420000123420240003', DATE_SUB(NOW(), INTERVAL 3 HOUR)),
 ('PAY20240004',4,'OD20240004','BALANCE',892.80,'SUCCESS','BAL_20240004',NULL, DATE_SUB(NOW(), INTERVAL 1 DAY)),
 ('PAY20240005',5,'OD20240005','WECHAT', 853.20,'SUCCESS','WX_CB_20240005','420000123420240005', DATE_SUB(NOW(), INTERVAL 2 DAY)),
 ('PAY20240006',6,'OD20240006','ALIPAY', 792.00,'SUCCESS','ALI_20240006','2024010122001400001', DATE_SUB(NOW(), INTERVAL 4 DAY)),
 ('PAY20240007',7,'OD20240007','WECHAT',1015.20,'SUCCESS','WX_CB_20240007','420000123420240007', DATE_SUB(NOW(), INTERVAL 3 DAY)),
 ('PAY20240008',8,'OD20240008','WECHAT', 296.00,'SUCCESS','WX_CB_20240008','420000123420240008', DATE_SUB(NOW(), INTERVAL 1 DAY)),
 ('PAY20240009',10,'OD20240010','CASH',  972.80,'SUCCESS','CASH_20240010',NULL, DATE_SUB(NOW(), INTERVAL 6 DAY)),
 ('PAY20240010',12,'OD20240012','WECHAT',640.80,'REFUNDED','WX_CB_20240012','420000123420240012', DATE_SUB(NOW(), INTERVAL 9 DAY));

INSERT INTO od_refund_record (refund_no, order_id, payment_id, amount, fee, reason, status, channel, operator_id, refunded_at) VALUES
 ('RF20240001',12,10,640.80,0.00,'场次因DM突发情况取消，全额退款','SUCCESS','WECHAT',2, DATE_SUB(NOW(), INTERVAL 8 DAY));

-- -----------------------------------------------------------------------------
-- 9. 社区数据
-- -----------------------------------------------------------------------------
INSERT INTO cm_review (id, order_id, session_id, script_id, dm_id, user_id, score, dm_score, content, is_spoiler, like_count, status) VALUES
 (1,5,6,2,1,23,5,5,'哭到隐形眼镜都掉了。陈墨DM的控场太稳了，最后那段独白直接把情绪顶上去，全场安静了整整两分钟。古木吟，值得。',0,42,'APPROVED'),
 (2,6,8,9,3,24,5,4,'胆子小的建议白天玩。周野的气氛拉满，中间那一段我全程闭眼。复盘环节讲得很清楚，逻辑没有漏洞。',1,28,'APPROVED'),
 (3,7,7,3,2,21,4,5,'七个密室的第三个案子有点强行，但整体推理密度很高。林夏DM的板书复盘非常专业，硬核玩家推荐。',1,19,'APPROVED'),
 (4,10,11,6,4,23,5,5,'欢乐本天花板！苏晚虽然是新人，但节奏带得很好，我们那桌全程笑到肚子疼。适合团建。',0,33,'APPROVED'),
 (5,1,1,1,1,21,5,5,'年轮的叙事结构是真的强，第二幕的反转我完全没想到。整车包场体验拉满。',1,56,'APPROVED'),
 (6,8,9,2,1,26,5,5,'第一次玩剧本杀，选了治愈本，体验很好，DM很照顾新人。已经准备入坑了。',0,12,'APPROVED');

INSERT INTO cm_review_like (review_id, user_id) VALUES
 (1,21),(1,22),(1,24),(2,21),(2,23),(3,22),(3,25),(5,22),(5,23),(5,25),(5,26);

INSERT INTO cm_carpool_post (id, post_no, user_id, title, content, script_id, play_date, time_slot_id, need_players, contact, status, expire_at, view_count, reply_count) VALUES
 (1,'CP20240001',25,'周六晚场<年轮>缺1女，6人本已到5人','我们5个都是老玩家，缺一个小姐姐补位，情感本，不剧透。人均168，走会员折扣。',1,DATE_ADD(CURDATE(), INTERVAL 2 DAY),2,1,'微信：zhouwu666','RECRUITING',DATE_ADD(NOW(), INTERVAL 2 DAY),286,7),
 (2,'CP20240002',21,'拼一车恐怖本<青川旧事>，怕的别来','5=1，还差一个胆大的。午夜场，玩完可以直接吃夜宵。',4,DATE_ADD(CURDATE(), INTERVAL 3 DAY),3,1,'微信：tuili_king','RECRUITING',DATE_ADD(NOW(), INTERVAL 3 DAY),154,4),
 (3,'CP20240003',26,'新人求带，想玩<欢乐茶馆>','第一次玩，有没有好心人组团带带我，我请奶茶。',6,DATE_ADD(CURDATE(), INTERVAL 1 DAY),1,3,'微信：mengxin_wu','RECRUITING',DATE_ADD(NOW(), INTERVAL 1 DAY),421,15),
 (4,'CP20240004',22,'周日硬核<七个密室>，缺1个逻辑怪','已经有4个硬核选手了，来个能盘得动的。',3,DATE_ADD(CURDATE(), INTERVAL 4 DAY),1,1,'微信：qianer','FULL',DATE_ADD(NOW(), INTERVAL 4 DAY),198,6),
 (5,'CP20240005',23,'找3个小伙伴拼<山河故人>','家国情感本，需要一个能哭的氛围组。',10,DATE_ADD(CURDATE(), INTERVAL 5 DAY),2,3,'微信：sunsan','CLOSED',DATE_ADD(NOW(), INTERVAL 5 DAY),96,2);

INSERT INTO cm_carpool_reply (post_id, user_id, content) VALUES
 (1,21,'我可以！我玩过两次年轮了，可以帮你们带节奏。'),
 (1,24,'带我一个，女生，玩过古木吟，情感本我应该扛得住。'),
 (3,25,'新人没关系，我带过几个新人，周六下午场？'),
 (3,22,'私信你了，我把攻略发你（不剧透版）。');

-- -----------------------------------------------------------------------------
-- 10. 系统配置
-- -----------------------------------------------------------------------------
INSERT INTO sys_config (config_key, config_value, config_name, config_group, value_type, remark) VALUES
 ('order.pay.timeout.minutes','15','订单支付超时时间(分钟)','ORDER','INT','超时未支付自动取消订单'),
 ('order.cancel.free.hours','24','免费取消时间窗(小时)','ORDER','INT','开场前N小时外取消免手续费'),
 ('order.cancel.fee.rate','0.30','超时取消费率','ORDER','DECIMAL','超出免费窗口取消收取的比例'),
 ('order.refund.rule','WINDOW','退款规则模式','ORDER','STRING','WINDOW=按时间窗比例退款,ALWAYS=随时全额'),
 ('group.deadline.hours','24','拼局默认截止时长(小时)','GROUP','INT','发起拼局后多久未满员自动处理'),
 ('group.min.players.rate','0.70','拼局最低成团比例','GROUP','DECIMAL','最低成团人数=目标人数*该比例向上取整'),
 ('group.auto.full.car','true','未成团自动转整车预约','GROUP','BOOL','到截止时间未满员时是否转整车'),
 ('group.lock.advance.hours','2','开场前锁局提前量(小时)','GROUP','INT','开场前N小时不再允许退团'),
 ('dm.conflict.rest.minutes','30','DM场间最小休息间隔(分钟)','DM','INT','排班冲突检测使用，可按DM档案覆盖'),
 ('dm.auto.match.enabled','true','场次自动匹配DM','DM','BOOL','开团后自动推荐无冲突且题材匹配的DM'),
 ('dm.genre.match.weight','0.40','擅长题材匹配权重','DM','DECIMAL','自动匹配排序权重'),
 ('member.points.rate','1.00','消费积分兑换比例','MEMBER','DECIMAL','1元=1积分基础比例'),
 ('member.points.deduct.ratio','100','积分抵扣比例(积分/元)','MEMBER','INT','100积分抵扣1元'),
 ('member.points.deduct.max.rate','0.50','积分最高抵扣比例','MEMBER','DECIMAL','最多抵扣订单金额的50%'),
 ('member.level.upgrade.mode','CONSUME','会员升级口径','MEMBER','STRING','CONSUME=累计消费,RECHARGE=累计充值'),
 ('coupon.stack.enabled','true','允许券与折扣叠加','MARKETING','BOOL','关闭后系统自动取最优方案'),
 ('coupon.issue.on.register','true','注册自动发新客券','MARKETING','BOOL','注册即发放新客券'),
 ('session.remind.before.hours','3','开场提醒提前量(小时)','NOTIFY','INT','站内消息提醒'),
 ('review.spoiler.collapse','true','剧透内容默认折叠','COMMUNITY','BOOL','前端渲染策略'),
 ('review.auto.approve','true','评价自动审核通过','COMMUNITY','BOOL','关闭后需人工审核'),
 ('statistics.repeat.definition','SESSION','复购率口径','STATISTICS','STRING','SESSION=累计到店场次>1,PERIOD=统计周期内>=2单'),
 ('statistics.revenue.definition','PAID_MINUS_REFUND','营业额口径','STATISTICS','STRING','实付金额-已退款金额'),
 ('system.name','迷雾剧场·剧本杀','门店名称','COMMON','STRING','前端展示用'),
 ('system.contact.phone','400-000-0000','门店电话','COMMON','STRING',NULL);

-- -----------------------------------------------------------------------------
-- 11. 每日经营统计快照（近 14 天）
-- -----------------------------------------------------------------------------
INSERT INTO st_daily_stat (stat_date, session_count, finished_count, seat_total, seat_sold, occupancy_rate, order_count, paid_order_count, revenue, refund_amount, new_member_count, consume_members, repeat_members, repeat_rate) VALUES
 (DATE_SUB(CURDATE(), INTERVAL 13 DAY),4,4,26,17,65.38,6,5,2140.00,  0.00,2,11,6,54.55),
 (DATE_SUB(CURDATE(), INTERVAL 12 DAY),3,3,20,15,75.00,5,5,1932.00,  0.00,1, 9,4,44.44),
 (DATE_SUB(CURDATE(), INTERVAL 11 DAY),5,5,32,28,87.50,9,8,3642.00,  0.00,3,15,8,53.33),
 (DATE_SUB(CURDATE(), INTERVAL 10 DAY),4,4,26,19,73.08,6,5,2458.00,640.80,0,12,5,41.67),
 (DATE_SUB(CURDATE(), INTERVAL  9 DAY),3,3,19,13,68.42,5,4,1786.00,  0.00,2,10,5,50.00),
 (DATE_SUB(CURDATE(), INTERVAL  8 DAY),5,5,33,26,78.79,8,7,3120.00,  0.00,1,14,7,50.00),
 (DATE_SUB(CURDATE(), INTERVAL  7 DAY),4,4,25,21,84.00,7,6,2864.00,  0.00,2,13,6,46.15),
 (DATE_SUB(CURDATE(), INTERVAL  6 DAY),6,6,40,34,85.00,11,10,4386.00,  0.00,4,18,10,55.56),
 (DATE_SUB(CURDATE(), INTERVAL  5 DAY),4,4,27,22,81.48,7,6,2974.00,  0.00,1,12,6,50.00),
 (DATE_SUB(CURDATE(), INTERVAL  4 DAY),5,5,32,25,78.13,8,7,3212.00,  0.00,2,15,8,53.33),
 (DATE_SUB(CURDATE(), INTERVAL  3 DAY),4,4,26,23,88.46,7,7,3420.00,  0.00,3,14,9,64.29),
 (DATE_SUB(CURDATE(), INTERVAL  2 DAY),6,6,39,31,79.49,10,9,3866.00,  0.00,2,17,9,52.94),
 (DATE_SUB(CURDATE(), INTERVAL  1 DAY),5,5,33,29,87.88,9,8,3548.00,  0.00,1,16,8,50.00),
 (CURDATE(),3,0,20,16,80.00,5,4,1512.00,  0.00,0, 8,4,50.00);

-- -----------------------------------------------------------------------------
-- 12. 站内消息
-- -----------------------------------------------------------------------------
INSERT INTO sys_message (user_id, msg_type, title, content, biz_id, read_flag) VALUES
 (21,'GROUP_FORMED','你的拼局已满员','《年轮》拼局已满员，请尽快完成支付以锁定场次。',1,0),
 (22,'ORDER_PAID','订单支付成功','订单 OD20240002 已支付成功，记得准时到场哦。',2,1),
 (24,'SESSION_REMIND','开场提醒','你的场次将在 1 天后开始，请提前 15 分钟到店。',4,0),
 (26,'COUPON_EXPIRE','优惠券即将过期','你有一张"新客首单立减20"将在 3 天后过期。',1,0);
