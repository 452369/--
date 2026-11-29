-- MySQL dump 10.13  Distrib 5.7.30, for Win64 (x86_64)
--
-- Host: localhost    Database: jubensha_store
-- ------------------------------------------------------
-- Server version	5.7.30-log

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!40101 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

--
-- Table structure for table `sys_user`
--

DROP TABLE IF EXISTS `sys_user`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `sys_user` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT COMMENT '主键',
  `username` varchar(64) NOT NULL COMMENT '登录账号',
  `password` varchar(100) NOT NULL COMMENT 'BCrypt 密码',
  `nickname` varchar(64) NOT NULL COMMENT '昵称',
  `real_name` varchar(64) DEFAULT NULL COMMENT '真实姓名',
  `phone` varchar(20) DEFAULT NULL COMMENT '手机号',
  `email` varchar(128) DEFAULT NULL COMMENT '邮箱',
  `avatar` varchar(255) DEFAULT NULL COMMENT '头像',
  `gender` tinyint(4) NOT NULL DEFAULT '0' COMMENT '性别 0未知 1男 2女',
  `status` tinyint(4) NOT NULL DEFAULT '1' COMMENT '状态 0禁用 1启用',
  `last_login_at` datetime DEFAULT NULL COMMENT '最近登录时间',
  `last_login_ip` varchar(64) DEFAULT NULL COMMENT '最近登录IP',
  `remark` varchar(255) DEFAULT NULL COMMENT '备注',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `created_by` bigint(20) DEFAULT NULL,
  `updated_by` bigint(20) DEFAULT NULL,
  `deleted` tinyint(4) NOT NULL DEFAULT '0',
  `version` int(11) NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_username` (`username`,`deleted`),
  KEY `idx_user_phone` (`phone`)
) ENGINE=InnoDB AUTO_INCREMENT=28 DEFAULT CHARSET=utf8mb4 COMMENT='系统用户（玩家/DM/店员/管理员统一账号）';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_user`
--

LOCK TABLES `sys_user` WRITE;
/*!40000 ALTER TABLE `sys_user` DISABLE KEYS */;
INSERT INTO `sys_user` VALUES (1,'admin','$2a$10$OpawOJ.33LcALzbsMi4lauBKLlcBM5U/zAx5UfmbKdwNesPlWxAJS','超级管理员','张老板','13800000001','admin@jubensha.com',NULL,1,1,'2026-10-20 10:54:48','127.0.0.1',NULL,'2026-10-19 18:57:42','2026-10-20 10:54:48',NULL,NULL,0,0),(2,'manager','$2a$10$OpawOJ.33LcALzbsMi4lauBKLlcBM5U/zAx5UfmbKdwNesPlWxAJS','店长-小美','李美','13800000002','manager@jubensha.com',NULL,2,1,NULL,NULL,NULL,'2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,NULL,0,0),(3,'staff01','$2a$10$OpawOJ.33LcALzbsMi4lauBKLlcBM5U/zAx5UfmbKdwNesPlWxAJS','前台-阿强','王强','13800000003','staff@jubensha.com',NULL,1,1,'2026-10-20 12:04:51','127.0.0.1',NULL,'2026-10-19 18:57:42','2026-10-20 12:04:51',NULL,NULL,0,0),(11,'dm_chen','$2a$10$OpawOJ.33LcALzbsMi4lauBKLlcBM5U/zAx5UfmbKdwNesPlWxAJS','DM-陈墨','陈墨','13900000011',NULL,NULL,1,1,NULL,NULL,NULL,'2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,NULL,0,0),(12,'dm_lin','$2a$10$OpawOJ.33LcALzbsMi4lauBKLlcBM5U/zAx5UfmbKdwNesPlWxAJS','DM-林夏','林夏','13900000012',NULL,NULL,2,1,NULL,NULL,NULL,'2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,NULL,0,0),(13,'dm_zhou','$2a$10$OpawOJ.33LcALzbsMi4lauBKLlcBM5U/zAx5UfmbKdwNesPlWxAJS','DM-周野','周野','13900000013',NULL,NULL,1,1,NULL,NULL,NULL,'2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,NULL,0,0),(14,'dm_su','$2a$10$OpawOJ.33LcALzbsMi4lauBKLlcBM5U/zAx5UfmbKdwNesPlWxAJS','DM-苏晚','苏晚','13900000014',NULL,NULL,2,1,NULL,NULL,NULL,'2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,NULL,0,0),(21,'player01','$2a$10$OpawOJ.33LcALzbsMi4lauBKLlcBM5U/zAx5UfmbKdwNesPlWxAJS','推理狂魔','赵一','13700000021',NULL,NULL,1,1,'2026-10-20 11:01:12','127.0.0.1',NULL,'2026-10-19 18:57:42','2026-10-20 11:01:12',NULL,NULL,0,0),(22,'player02','$2a$10$OpawOJ.33LcALzbsMi4lauBKLlcBM5U/zAx5UfmbKdwNesPlWxAJS','本本选手','钱二','13700000022',NULL,NULL,2,1,NULL,NULL,NULL,'2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,NULL,0,0),(23,'player03','$2a$10$OpawOJ.33LcALzbsMi4lauBKLlcBM5U/zAx5UfmbKdwNesPlWxAJS','情感收割机','孙三','13700000023',NULL,NULL,2,1,NULL,NULL,NULL,'2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,NULL,0,0),(24,'player04','$2a$10$OpawOJ.33LcALzbsMi4lauBKLlcBM5U/zAx5UfmbKdwNesPlWxAJS','胆小勿入','李四','13700000024',NULL,NULL,1,1,NULL,NULL,NULL,'2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,NULL,0,0),(25,'player05','$2a$10$OpawOJ.33LcALzbsMi4lauBKLlcBM5U/zAx5UfmbKdwNesPlWxAJS','拼车专业户','周五','13700000025',NULL,NULL,1,1,NULL,NULL,NULL,'2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,NULL,0,0),(26,'player06','$2a$10$OpawOJ.33LcALzbsMi4lauBKLlcBM5U/zAx5UfmbKdwNesPlWxAJS','萌新小白','吴六','13700000026',NULL,NULL,2,1,NULL,NULL,NULL,'2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,NULL,0,0),(27,'player1','$2a$10$/mZd.5pS60avbENf81JaKOqM5a/oG7i1QlwDIrVOF8h5889uyZZHu','11',NULL,'13110241671',NULL,NULL,0,1,'2026-10-20 11:41:29','127.0.0.1',NULL,'2026-10-20 11:41:24','2026-10-20 11:41:29',NULL,NULL,0,0);
/*!40000 ALTER TABLE `sys_user` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_user_role`
--

DROP TABLE IF EXISTS `sys_user_role`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `sys_user_role` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `user_id` bigint(20) NOT NULL,
  `role_id` bigint(20) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_role` (`user_id`,`role_id`),
  KEY `idx_ur_role` (`role_id`)
) ENGINE=InnoDB AUTO_INCREMENT=15 DEFAULT CHARSET=utf8mb4 COMMENT='用户-角色关联';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_user_role`
--

LOCK TABLES `sys_user_role` WRITE;
/*!40000 ALTER TABLE `sys_user_role` DISABLE KEYS */;
INSERT INTO `sys_user_role` VALUES (1,1,1),(2,2,2),(3,3,3),(4,11,4),(5,12,4),(6,13,4),(7,14,4),(8,21,5),(9,22,5),(10,23,5),(11,24,5),(12,25,5),(13,26,5),(14,27,5);
/*!40000 ALTER TABLE `sys_user_role` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `mm_member`
--

DROP TABLE IF EXISTS `mm_member`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `mm_member` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `user_id` bigint(20) NOT NULL COMMENT '关联 sys_user',
  `member_no` varchar(32) NOT NULL COMMENT '会员卡号',
  `level_id` bigint(20) NOT NULL COMMENT '当前等级',
  `balance` decimal(10,2) NOT NULL DEFAULT '0.00' COMMENT '储值余额（本金）',
  `gift_balance` decimal(10,2) NOT NULL DEFAULT '0.00' COMMENT '赠送余额',
  `points` int(11) NOT NULL DEFAULT '0' COMMENT '可用积分',
  `total_recharge` decimal(10,2) NOT NULL DEFAULT '0.00' COMMENT '累计充值',
  `total_consume` decimal(10,2) NOT NULL DEFAULT '0.00' COMMENT '累计消费（实付）',
  `total_sessions` int(11) NOT NULL DEFAULT '0' COMMENT '累计到店场次（复购率口径）',
  `status` tinyint(4) NOT NULL DEFAULT '1' COMMENT '0冻结 1正常',
  `join_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '入会时间',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `created_by` bigint(20) DEFAULT NULL,
  `updated_by` bigint(20) DEFAULT NULL,
  `deleted` tinyint(4) NOT NULL DEFAULT '0',
  `version` int(11) NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_member_user` (`user_id`,`deleted`),
  UNIQUE KEY `uk_member_no` (`member_no`,`deleted`),
  KEY `idx_member_level` (`level_id`)
) ENGINE=InnoDB AUTO_INCREMENT=8 DEFAULT CHARSET=utf8mb4 COMMENT='会员';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `mm_member`
--

LOCK TABLES `mm_member` WRITE;
/*!40000 ALTER TABLE `mm_member` DISABLE KEYS */;
INSERT INTO `mm_member` VALUES (1,21,'M20240001',3,620.00,120.00,1860,1000.00,1280.00,9,1,'2026-04-02 18:57:42','2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,NULL,0,0),(2,22,'M20240002',2,180.00,30.00,640,500.00,760.00,5,1,'2026-05-22 18:57:42','2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,NULL,0,0),(3,23,'M20240003',3,300.00,80.00,1200,800.00,1080.00,7,1,'2026-06-21 18:57:42','2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,NULL,0,0),(4,24,'M20240004',1,0.00,0.00,120,0.00,240.00,2,1,'2026-08-20 18:57:42','2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,NULL,0,0),(5,25,'M20240005',2,450.00,80.00,980,500.00,900.00,6,1,'2026-07-21 18:57:42','2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,NULL,0,0),(6,26,'M20240006',1,50.00,30.00,60,300.00,120.00,1,1,'2026-10-09 18:57:42','2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,NULL,0,0),(7,27,'M20261020114124001801',1,0.00,0.00,0,0.00,0.00,0,1,'2026-10-20 11:41:24','2026-10-20 11:41:24','2026-10-20 11:41:24',NULL,NULL,0,0);
/*!40000 ALTER TABLE `mm_member` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `mm_balance_flow`
--

DROP TABLE IF EXISTS `mm_balance_flow`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `mm_balance_flow` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `member_id` bigint(20) NOT NULL,
  `flow_no` varchar(64) NOT NULL COMMENT '流水号',
  `flow_type` varchar(32) NOT NULL COMMENT 'RECHARGE/GIFT/CONSUME/REFUND/ADJUST/TRANSFER',
  `amount` decimal(10,2) NOT NULL COMMENT '本金变动（正增负减）',
  `gift_amount` decimal(10,2) NOT NULL DEFAULT '0.00' COMMENT '赠送金变动',
  `before_balance` decimal(10,2) NOT NULL,
  `after_balance` decimal(10,2) NOT NULL,
  `biz_type` varchar(32) DEFAULT NULL COMMENT '业务类型 ORDER/RECHARGE/MANUAL',
  `biz_id` bigint(20) DEFAULT NULL COMMENT '业务主键',
  `remark` varchar(255) DEFAULT NULL,
  `operator_id` bigint(20) DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted` tinyint(4) NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_balance_flow_no` (`flow_no`),
  KEY `idx_balance_member` (`member_id`,`created_at`)
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb4 COMMENT='储值流水';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `mm_balance_flow`
--

LOCK TABLES `mm_balance_flow` WRITE;
/*!40000 ALTER TABLE `mm_balance_flow` DISABLE KEYS */;
INSERT INTO `mm_balance_flow` VALUES (1,1,'BF20240001','RECHARGE',1000.00,200.00,0.00,1000.00,'RECHARGE',NULL,'充1000送200',NULL,'2026-10-19 18:57:42','2026-10-19 18:57:42',0),(2,1,'BF20240002','CONSUME',-180.00,0.00,1000.00,820.00,'ORDER',NULL,'订单消费扣款',NULL,'2026-10-19 18:57:42','2026-10-19 18:57:42',0),(3,1,'BF20240003','CONSUME',-200.00,0.00,820.00,620.00,'ORDER',NULL,'订单消费扣款',NULL,'2026-10-19 18:57:42','2026-10-19 18:57:42',0),(4,2,'BF20240004','RECHARGE',500.00,80.00,0.00,500.00,'RECHARGE',NULL,'充500送80',NULL,'2026-10-19 18:57:42','2026-10-19 18:57:42',0),(5,2,'BF20240005','CONSUME',-320.00,0.00,500.00,180.00,'ORDER',NULL,'订单消费扣款',NULL,'2026-10-19 18:57:42','2026-10-19 18:57:42',0);
/*!40000 ALTER TABLE `mm_balance_flow` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `mm_points_flow`
--

DROP TABLE IF EXISTS `mm_points_flow`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `mm_points_flow` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `member_id` bigint(20) NOT NULL,
  `flow_no` varchar(64) NOT NULL,
  `flow_type` varchar(32) NOT NULL COMMENT 'EARN/USE/EXPIRE/REFUND/ADJUST',
  `points` int(11) NOT NULL COMMENT '积分变动（正增负减）',
  `before_points` int(11) NOT NULL,
  `after_points` int(11) NOT NULL,
  `biz_type` varchar(32) DEFAULT NULL,
  `biz_id` bigint(20) DEFAULT NULL,
  `remark` varchar(255) DEFAULT NULL,
  `operator_id` bigint(20) DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted` tinyint(4) NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_points_flow_no` (`flow_no`),
  KEY `idx_points_member` (`member_id`,`created_at`)
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COMMENT='积分流水';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `mm_points_flow`
--

LOCK TABLES `mm_points_flow` WRITE;
/*!40000 ALTER TABLE `mm_points_flow` DISABLE KEYS */;
INSERT INTO `mm_points_flow` VALUES (1,1,'PF20240001','EARN',1280,580,1860,'ORDER',NULL,'订单消费赠送积分',NULL,'2026-10-19 18:57:42','2026-10-19 18:57:42',0),(2,2,'PF20240002','EARN',760,0,760,'ORDER',NULL,'订单消费赠送积分',NULL,'2026-10-19 18:57:42','2026-10-19 18:57:42',0),(3,2,'PF20240003','USE',-120,760,640,'ORDER',NULL,'积分抵扣12元',NULL,'2026-10-19 18:57:42','2026-10-19 18:57:42',0),(4,3,'PF20240004','EARN',1200,0,1200,'ORDER',NULL,'订单消费赠送积分',NULL,'2026-10-19 18:57:42','2026-10-19 18:57:42',0);
/*!40000 ALTER TABLE `mm_points_flow` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `gp_group_member`
--

DROP TABLE IF EXISTS `gp_group_member`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `gp_group_member` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `group_id` bigint(20) NOT NULL,
  `user_id` bigint(20) NOT NULL,
  `member_role` varchar(16) NOT NULL DEFAULT 'MEMBER' COMMENT 'LEADER/MEMBER',
  `status` varchar(16) NOT NULL DEFAULT 'JOINED' COMMENT 'JOINED/QUIT/PAID/REFUNDED',
  `order_id` bigint(20) DEFAULT NULL,
  `seats` int(11) NOT NULL DEFAULT '1',
  `joined_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `quit_at` datetime DEFAULT NULL,
  `remark` varchar(255) DEFAULT NULL,
  `version` int(11) NOT NULL DEFAULT '0',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `created_by` bigint(20) DEFAULT NULL,
  `deleted` tinyint(4) NOT NULL DEFAULT '0',
  `updated_by` bigint(20) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_group_member` (`group_id`,`user_id`,`deleted`),
  KEY `idx_gm_user` (`user_id`,`status`)
) ENGINE=InnoDB AUTO_INCREMENT=13 DEFAULT CHARSET=utf8mb4 COMMENT='拼局成员';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `gp_group_member`
--

LOCK TABLES `gp_group_member` WRITE;
/*!40000 ALTER TABLE `gp_group_member` DISABLE KEYS */;
INSERT INTO `gp_group_member` VALUES (1,1,21,'LEADER','JOINED',NULL,1,'2026-10-17 18:57:42',NULL,NULL,0,'2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,0,NULL),(2,1,22,'MEMBER','JOINED',NULL,1,'2026-10-18 18:57:42',NULL,NULL,0,'2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,0,NULL),(3,1,23,'MEMBER','JOINED',NULL,1,'2026-10-18 18:57:42',NULL,NULL,0,'2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,0,NULL),(4,2,25,'LEADER','PAID',4,1,'2026-10-16 18:57:42',NULL,NULL,0,'2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,0,NULL),(5,2,26,'MEMBER','PAID',4,1,'2026-10-16 18:57:42',NULL,NULL,0,'2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,0,NULL),(6,3,22,'LEADER','JOINED',NULL,1,'2026-10-16 18:57:42',NULL,NULL,0,'2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,0,NULL),(7,3,21,'MEMBER','JOINED',NULL,1,'2026-10-17 18:57:42',NULL,NULL,0,'2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,0,NULL),(8,3,24,'MEMBER','JOINED',NULL,1,'2026-10-18 18:57:42',NULL,NULL,0,'2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,0,NULL),(9,5,24,'LEADER','JOINED',NULL,1,'2026-10-18 18:57:42',NULL,NULL,0,'2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,0,NULL),(10,6,21,'LEADER','PAID',3,1,'2026-10-17 18:57:42',NULL,NULL,0,'2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,0,NULL),(11,6,23,'MEMBER','PAID',3,1,'2026-10-17 18:57:42',NULL,NULL,0,'2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,0,NULL),(12,1,27,'MEMBER','QUIT',NULL,1,'2026-10-20 11:55:49','2026-10-20 11:55:54',NULL,1,'2026-10-20 11:55:49','2026-10-20 11:55:49',27,0,27);
/*!40000 ALTER TABLE `gp_group_member` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `gp_group`
--

DROP TABLE IF EXISTS `gp_group`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `gp_group` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `group_no` varchar(64) NOT NULL COMMENT '拼局编号',
  `script_id` bigint(20) NOT NULL,
  `initiator_id` bigint(20) NOT NULL COMMENT '发起人 user_id',
  `group_date` date NOT NULL COMMENT '开局日期',
  `time_slot_id` bigint(20) NOT NULL,
  `start_time` datetime NOT NULL COMMENT '计划开始',
  `end_time` datetime NOT NULL COMMENT '计划结束',
  `room_id` bigint(20) DEFAULT NULL,
  `need_players` int(11) NOT NULL COMMENT '目标人数（=剧本人数）',
  `min_players` int(11) NOT NULL COMMENT '最低成团人数',
  `current_players` int(11) NOT NULL DEFAULT '1' COMMENT '当前已报名',
  `price_per_person` decimal(10,2) NOT NULL COMMENT '单人价格（下单时快照）',
  `status` varchar(32) NOT NULL DEFAULT 'WAITING_FORMING' COMMENT 'WAITING_FORMING待成团/FORMED已成团/PENDING_PAY待支付/LOCKED已锁定/CANCELLED已取消/DISSOLVED已解散/COMPLETED已完成',
  `auto_full_car` tinyint(4) NOT NULL DEFAULT '1' COMMENT '未成团是否按配置转整车预约',
  `deadline_at` datetime NOT NULL COMMENT '拼局截止时间',
  `formed_at` datetime DEFAULT NULL COMMENT '成团时间',
  `locked_at` datetime DEFAULT NULL COMMENT '锁局时间',
  `cancelled_at` datetime DEFAULT NULL,
  `cancel_reason` varchar(255) DEFAULT NULL,
  `session_id` bigint(20) DEFAULT NULL COMMENT '成局后生成的场次',
  `order_id` bigint(20) DEFAULT NULL COMMENT '整车/主订单',
  `remark` varchar(255) DEFAULT NULL,
  `version` int(11) NOT NULL DEFAULT '0',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `created_by` bigint(20) DEFAULT NULL,
  `updated_by` bigint(20) DEFAULT NULL,
  `deleted` tinyint(4) NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_group_no` (`group_no`),
  KEY `idx_group_status` (`status`,`deadline_at`),
  KEY `idx_group_script` (`script_id`,`group_date`),
  KEY `idx_group_initiator` (`initiator_id`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COMMENT='拼局';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `gp_group`
--

LOCK TABLES `gp_group` WRITE;
/*!40000 ALTER TABLE `gp_group` DISABLE KEYS */;
INSERT INTO `gp_group` VALUES (1,'PG20240001',1,21,'2026-10-21',2,'2026-10-21 19:00:00','2026-10-21 23:30:00',1,6,4,3,168.00,'WAITING_FORMING',1,'2026-10-20 18:57:42',NULL,NULL,NULL,NULL,NULL,NULL,'老玩家局，欢迎新人',2,'2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,27,0),(2,'PG20240002',6,25,'2026-10-19',1,'2026-10-19 14:00:00','2026-10-19 17:30:00',4,8,6,8,128.00,'LOCKED',1,'2026-10-18 18:57:42','2026-10-17 18:57:42','2026-10-17 18:57:42',NULL,NULL,3,NULL,'欢乐本整车',0,'2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,NULL,0),(3,'PG20240003',3,22,'2026-10-20',1,'2026-10-20 14:00:00','2026-10-20 18:30:00',2,5,5,5,188.00,'FORMED',1,'2026-10-19 12:57:42','2026-10-19 18:57:42',NULL,NULL,NULL,NULL,NULL,'满员待支付',0,'2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,NULL,0),(4,'PG20240004',2,23,'2026-10-16',2,'2026-10-16 19:00:00','2026-10-16 23:30:00',1,6,6,6,158.00,'DISSOLVED',1,'2026-10-15 18:57:42',NULL,NULL,NULL,NULL,NULL,NULL,'未在截止时间前满员，自动解散',0,'2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,NULL,0),(5,'PG20240005',9,24,'2026-10-22',3,'2026-10-22 23:30:00','2026-10-23 04:00:00',3,6,5,4,198.00,'WAITING_FORMING',1,'2026-10-21 18:57:42',NULL,NULL,NULL,NULL,NULL,NULL,'恐怖本，胆小的别来',0,'2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,NULL,0),(6,'PG20240006',4,21,'2026-10-20',1,'2026-10-20 14:00:00','2026-10-20 19:00:00',3,6,5,5,178.00,'LOCKED',0,'2026-10-19 16:57:42','2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,NULL,NULL,NULL,'店长手动锁局',0,'2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,NULL,0);
/*!40000 ALTER TABLE `gp_group` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `od_order`
--

DROP TABLE IF EXISTS `od_order`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `od_order` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `order_no` varchar(64) NOT NULL COMMENT '订单号',
  `user_id` bigint(20) NOT NULL,
  `member_id` bigint(20) DEFAULT NULL,
  `order_type` varchar(16) NOT NULL DEFAULT 'GROUP' COMMENT 'GROUP拼局/FULL_CAR整车/WALK_IN散客',
  `group_id` bigint(20) DEFAULT NULL,
  `script_id` bigint(20) NOT NULL,
  `session_id` bigint(20) DEFAULT NULL,
  `contact_name` varchar(64) NOT NULL COMMENT '联系人',
  `contact_phone` varchar(20) NOT NULL COMMENT '联系电话',
  `player_count` int(11) NOT NULL COMMENT '人数',
  `unit_price` decimal(10,2) NOT NULL COMMENT '单价快照',
  `total_amount` decimal(10,2) NOT NULL COMMENT '原价金额',
  `level_discount` decimal(10,2) NOT NULL DEFAULT '0.00' COMMENT '会员等级优惠',
  `coupon_amount` decimal(10,2) NOT NULL DEFAULT '0.00' COMMENT '优惠券优惠',
  `points_deduct` decimal(10,2) NOT NULL DEFAULT '0.00' COMMENT '积分抵扣',
  `promotion_amount` decimal(10,2) NOT NULL DEFAULT '0.00' COMMENT '优惠合计',
  `pay_amount` decimal(10,2) NOT NULL COMMENT '应付金额',
  `paid_amount` decimal(10,2) NOT NULL DEFAULT '0.00' COMMENT '实付金额',
  `refund_amount` decimal(10,2) NOT NULL DEFAULT '0.00' COMMENT '已退款金额',
  `member_coupon_id` bigint(20) DEFAULT NULL COMMENT '使用的券',
  `points_used` int(11) NOT NULL DEFAULT '0' COMMENT '使用积分',
  `points_earned` int(11) NOT NULL DEFAULT '0' COMMENT '获得积分',
  `status` varchar(32) NOT NULL DEFAULT 'PENDING_PAY' COMMENT 'PENDING_PAY待支付/PAID已支付/CANCELLED已取消/REFUNDED已退款/COMPLETED已完成',
  `pay_type` varchar(16) DEFAULT NULL COMMENT 'BALANCE/WECHAT/ALIPAY/CASH/MOCK',
  `pay_time` datetime DEFAULT NULL,
  `expire_at` datetime NOT NULL COMMENT '支付超时时间',
  `session_start_time` datetime DEFAULT NULL COMMENT '场次开始时间快照（退款规则用）',
  `cancel_reason` varchar(255) DEFAULT NULL,
  `cancelled_at` datetime DEFAULT NULL,
  `finished_at` datetime DEFAULT NULL,
  `remark` varchar(255) DEFAULT NULL,
  `version` int(11) NOT NULL DEFAULT '0',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `created_by` bigint(20) DEFAULT NULL,
  `updated_by` bigint(20) DEFAULT NULL,
  `deleted` tinyint(4) NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_no` (`order_no`),
  KEY `idx_order_user` (`user_id`,`status`),
  KEY `idx_order_status` (`status`,`expire_at`),
  KEY `idx_order_session` (`session_id`),
  KEY `idx_order_group` (`group_id`)
) ENGINE=InnoDB AUTO_INCREMENT=13 DEFAULT CHARSET=utf8mb4 COMMENT='订单';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `od_order`
--

LOCK TABLES `od_order` WRITE;
/*!40000 ALTER TABLE `od_order` DISABLE KEYS */;
INSERT INTO `od_order` VALUES (1,'OD20240001',21,1,'GROUP',NULL,1,1,'赵一','13700000021',6,168.00,1008.00,100.80,0.00,0.00,100.80,907.20,907.20,0.00,NULL,0,1360,'PAID','WECHAT','2026-10-17 18:57:42','2026-10-16 18:57:42','2026-10-19 19:00:00',NULL,NULL,NULL,'整车包场',0,'2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,NULL,0),(2,'OD20240002',22,2,'GROUP',NULL,3,2,'钱二','13700000022',4,188.00,752.00,37.60,30.00,0.00,67.60,684.40,684.40,0.00,3,0,1026,'PAID','BALANCE','2026-10-18 18:57:42','2026-10-17 18:57:42','2026-10-19 14:00:00',NULL,NULL,NULL,'拼局成团',0,'2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,NULL,0),(3,'OD20240003',21,1,'FULL_CAR',6,4,4,'赵一','13700000021',5,178.00,890.00,89.00,0.00,0.00,89.00,801.00,801.00,0.00,NULL,0,1201,'PAID','WECHAT','2026-10-19 15:57:42','2026-10-18 18:57:42','2026-10-20 14:00:00',NULL,NULL,NULL,'店长手动锁局',0,'2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,NULL,0),(4,'OD20240004',25,5,'GROUP',2,6,3,'周五','13700000025',8,128.00,1024.00,51.20,80.00,0.00,131.20,892.80,892.80,0.00,8,0,1339,'PAID','BALANCE','2026-10-18 18:57:42','2026-10-17 18:57:42','2026-10-19 14:00:00',NULL,NULL,NULL,'满员自动锁局',0,'2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,NULL,0),(5,'OD20240005',23,3,'GROUP',NULL,2,6,'孙三','13700000023',6,158.00,948.00,94.80,0.00,0.00,94.80,853.20,853.20,0.00,NULL,0,1279,'COMPLETED','WECHAT','2026-10-17 18:57:42','2026-10-16 18:57:42','2026-10-18 19:00:00',NULL,NULL,'2026-10-18 23:40:00','已完成可评价',0,'2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,NULL,0),(6,'OD20240006',24,4,'GROUP',NULL,9,8,'李四','13700000024',4,198.00,792.00,0.00,0.00,0.00,0.00,792.00,792.00,0.00,NULL,0,792,'COMPLETED','ALIPAY','2026-10-15 18:57:42','2026-10-14 18:57:42','2026-10-16 23:30:00',NULL,NULL,'2026-10-17 04:10:00','已完成',0,'2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,NULL,0),(7,'OD20240007',21,1,'GROUP',NULL,3,7,'赵一','13700000021',6,188.00,1128.00,112.80,0.00,0.00,112.80,1015.20,1015.20,0.00,NULL,0,1522,'COMPLETED','WECHAT','2026-10-16 18:57:42','2026-10-15 18:57:42','2026-10-17 14:00:00',NULL,NULL,'2026-10-17 18:40:00','硬核本',0,'2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,NULL,0),(8,'OD20240008',26,6,'GROUP',NULL,2,9,'吴六','13700000026',2,158.00,316.00,0.00,20.00,0.00,20.00,296.00,296.00,0.00,1,0,296,'COMPLETED','WECHAT','2026-10-18 18:57:42','2026-10-17 18:57:42','2026-10-15 19:00:00',NULL,NULL,'2026-10-15 23:40:00','新客首单券',0,'2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,NULL,0),(9,'OD20240009',22,2,'GROUP',NULL,7,NULL,'钱二','13700000022',5,168.00,840.00,0.00,0.00,0.00,0.00,840.00,0.00,0.00,NULL,0,0,'CANCELLED',NULL,NULL,'2026-10-19 19:09:42','2026-10-21 19:00:00','支付超时自动关闭','2026-10-20 10:26:21',NULL,'待支付，超时自动取消示例',1,'2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,1,0),(10,'OD20240010',23,3,'WALK_IN',NULL,6,11,'孙三','13700000023',8,128.00,1024.00,51.20,0.00,0.00,51.20,972.80,972.80,0.00,NULL,0,1459,'COMPLETED','CASH','2026-10-13 18:57:42','2026-10-12 18:57:42','2026-10-13 14:00:00',NULL,NULL,'2026-10-13 17:40:00','散客现场开台',0,'2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,NULL,0),(11,'OD20240011',24,4,'GROUP',NULL,5,NULL,'李四','13700000024',5,148.00,740.00,0.00,0.00,0.00,0.00,740.00,0.00,0.00,NULL,0,0,'CANCELLED',NULL,NULL,'2026-10-11 18:57:42','2026-10-09 19:00:00',NULL,NULL,NULL,'人数不足已取消',0,'2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,NULL,0),(12,'OD20240012',21,1,'FULL_CAR',NULL,8,13,'赵一','13700000021',4,178.00,712.00,71.20,0.00,0.00,71.20,640.80,640.80,640.80,NULL,0,961,'REFUNDED','WECHAT','2026-10-10 18:57:42','2026-10-09 18:57:42','2026-10-10 19:00:00',NULL,NULL,NULL,'场次取消已退款',0,'2026-10-19 18:57:42','2026-10-20 12:08:28',NULL,NULL,0);
/*!40000 ALTER TABLE `od_order` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `op_session`
--

DROP TABLE IF EXISTS `op_session`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `op_session` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `session_no` varchar(64) NOT NULL COMMENT '场次编号',
  `script_id` bigint(20) NOT NULL,
  `group_id` bigint(20) DEFAULT NULL,
  `room_id` bigint(20) DEFAULT NULL,
  `dm_id` bigint(20) DEFAULT NULL COMMENT '关联 DM',
  `session_date` date NOT NULL,
  `time_slot_id` bigint(20) NOT NULL,
  `start_time` datetime NOT NULL,
  `end_time` datetime NOT NULL,
  `seat_total` int(11) NOT NULL COMMENT '总座位',
  `seat_sold` int(11) NOT NULL DEFAULT '0' COMMENT '已售座位',
  `status` varchar(32) NOT NULL DEFAULT 'CONFIRMED' COMMENT 'CONFIRMED已确认/PLAYING进行中/FINISHED已完成/CANCELLED已取消',
  `revenue_amount` decimal(10,2) NOT NULL DEFAULT '0.00' COMMENT '本场营业额（实付合计）',
  `checked_in_at` datetime DEFAULT NULL,
  `finished_at` datetime DEFAULT NULL,
  `remark` varchar(255) DEFAULT NULL,
  `version` int(11) NOT NULL DEFAULT '0',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `created_by` bigint(20) DEFAULT NULL,
  `updated_by` bigint(20) DEFAULT NULL,
  `deleted` tinyint(4) NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_session_no` (`session_no`),
  KEY `idx_session_date` (`session_date`,`status`),
  KEY `idx_session_dm` (`dm_id`,`session_date`),
  KEY `idx_session_script` (`script_id`)
) ENGINE=InnoDB AUTO_INCREMENT=16 DEFAULT CHARSET=utf8mb4 COMMENT='场次';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `op_session`
--

LOCK TABLES `op_session` WRITE;
/*!40000 ALTER TABLE `op_session` DISABLE KEYS */;
INSERT INTO `op_session` VALUES (1,'SS001',1,NULL,1,1,'2026-10-19',2,'2026-10-19 19:00:00','2026-10-19 23:30:00',6,6,'CONFIRMED',1008.00,NULL,NULL,'整车包场',0,'2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,NULL,0),(2,'SS002',3,NULL,2,2,'2026-10-19',1,'2026-10-19 14:00:00','2026-10-19 18:30:00',6,4,'CONFIRMED',752.00,NULL,NULL,NULL,0,'2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,NULL,0),(3,'SS003',6,NULL,4,4,'2026-10-19',1,'2026-10-19 14:00:00','2026-10-19 17:30:00',8,6,'CONFIRMED',768.00,NULL,NULL,NULL,0,'2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,NULL,0),(4,'SS004',4,NULL,3,3,'2026-10-20',1,'2026-10-20 14:00:00','2026-10-20 19:00:00',6,5,'CONFIRMED',890.00,NULL,NULL,NULL,0,'2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,NULL,0),(5,'SS005',2,NULL,1,2,'2026-10-20',2,'2026-10-20 19:00:00','2026-10-20 00:00:00',6,6,'CONFIRMED',948.00,NULL,NULL,NULL,0,'2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,NULL,0),(6,'SS006',1,NULL,1,1,'2026-10-18',2,'2026-10-18 19:00:00','2026-10-18 23:30:00',6,6,'FINISHED',1008.00,NULL,'2026-10-18 23:40:00',NULL,0,'2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,NULL,0),(7,'SS007',3,NULL,2,2,'2026-10-17',1,'2026-10-17 14:00:00','2026-10-17 18:30:00',6,6,'FINISHED',1128.00,NULL,'2026-10-17 18:40:00',NULL,0,'2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,NULL,0),(8,'SS008',9,NULL,3,3,'2026-10-16',3,'2026-10-16 23:30:00','2026-10-17 04:00:00',6,4,'FINISHED',792.00,NULL,'2026-10-17 04:10:00',NULL,0,'2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,NULL,0),(9,'SS009',2,NULL,1,1,'2026-10-15',2,'2026-10-15 19:00:00','2026-10-15 23:30:00',6,6,'FINISHED',948.00,NULL,'2026-10-15 23:40:00',NULL,0,'2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,NULL,0),(10,'SS010',7,NULL,2,2,'2026-10-14',2,'2026-10-14 19:00:00','2026-10-14 23:30:00',7,5,'FINISHED',840.00,NULL,'2026-10-14 23:40:00',NULL,0,'2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,NULL,0),(11,'SS011',6,NULL,4,4,'2026-10-13',1,'2026-10-13 14:00:00','2026-10-13 17:30:00',8,8,'FINISHED',1024.00,NULL,'2026-10-13 17:40:00',NULL,0,'2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,NULL,0),(12,'SS012',1,NULL,1,1,'2026-10-12',2,'2026-10-12 19:00:00','2026-10-12 23:30:00',6,5,'FINISHED',840.00,NULL,'2026-10-12 23:40:00',NULL,0,'2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,NULL,0),(13,'SS013',8,NULL,5,3,'2026-10-10',2,'2026-10-10 19:00:00','2026-10-10 23:30:00',7,4,'FINISHED',712.00,NULL,'2026-10-10 23:40:00',NULL,0,'2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,NULL,0),(14,'SS014',3,NULL,2,2,'2026-10-08',1,'2026-10-08 14:00:00','2026-10-08 18:30:00',6,6,'FINISHED',1128.00,NULL,'2026-10-08 18:40:00',NULL,0,'2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,NULL,0),(15,'SS015',4,NULL,3,3,'2026-10-06',3,'2026-10-06 23:30:00','2026-10-07 04:00:00',6,3,'CANCELLED',0.00,NULL,NULL,'玩家临时有事，人数不足取消',0,'2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,NULL,0);
/*!40000 ALTER TABLE `op_session` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_message`
--

DROP TABLE IF EXISTS `sys_message`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `sys_message` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `user_id` bigint(20) NOT NULL COMMENT '接收人',
  `msg_type` varchar(32) NOT NULL COMMENT 'GROUP_FORMED/GROUP_DISSOLVED/ORDER_PAID/SESSION_REMIND/COUPON_EXPIRE',
  `title` varchar(128) NOT NULL,
  `content` varchar(500) NOT NULL,
  `biz_id` bigint(20) DEFAULT NULL,
  `read_flag` tinyint(4) NOT NULL DEFAULT '0',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `deleted` tinyint(4) NOT NULL DEFAULT '0',
  `created_by` bigint(20) DEFAULT NULL,
  `updated_by` bigint(20) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_msg_user` (`user_id`,`read_flag`,`created_at`)
) ENGINE=InnoDB AUTO_INCREMENT=7 DEFAULT CHARSET=utf8mb4 COMMENT='站内消息';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_message`
--

LOCK TABLES `sys_message` WRITE;
/*!40000 ALTER TABLE `sys_message` DISABLE KEYS */;
INSERT INTO `sys_message` VALUES (1,21,'GROUP_FORMED','你的拼局已满员','《年轮》拼局已满员，请尽快完成支付以锁定场次。',1,0,'2026-10-19 18:57:42','2026-10-19 18:57:42',0,NULL,NULL),(2,22,'ORDER_PAID','订单支付成功','订单 OD20240002 已支付成功，记得准时到场哦。',2,1,'2026-10-19 18:57:42','2026-10-19 18:57:42',0,NULL,NULL),(3,24,'SESSION_REMIND','开场提醒','你的场次将在 1 天后开始，请提前 15 分钟到店。',4,0,'2026-10-19 18:57:42','2026-10-19 18:57:42',0,NULL,NULL),(4,26,'COUPON_EXPIRE','优惠券即将过期','你有一张\"新客首单立减20\"将在 3 天后过期。',1,0,'2026-10-19 18:57:42','2026-10-19 18:57:42',0,NULL,NULL),(5,27,'SYSTEM','欢迎加入迷雾剧场','完成首单即可获得积分，会员储值最高赠 25%，祝你玩得开心！',NULL,1,'2026-10-20 11:41:24','2026-10-20 11:41:24',0,NULL,27),(6,21,'GROUP_FORMED','有玩家加入了你的拼局','拼局 PG20240001 当前 4/6 人。',1,0,'2026-10-20 11:55:49','2026-10-20 11:55:49',0,NULL,NULL);
/*!40000 ALTER TABLE `sys_message` ENABLE KEYS */;
UNLOCK TABLES;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-10-20 12:16:07
