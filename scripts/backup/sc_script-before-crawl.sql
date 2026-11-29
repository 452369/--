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
-- Table structure for table `sc_script`
--

DROP TABLE IF EXISTS `sc_script`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `sc_script` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `code` varchar(64) NOT NULL COMMENT '剧本编号',
  `name` varchar(128) NOT NULL COMMENT '剧本名称',
  `category` varchar(32) NOT NULL COMMENT '题材 EMOTION/HORROR/REASONING/JOYFUL/HEALING/MECHANISM/HISTORY',
  `difficulty` tinyint(4) NOT NULL DEFAULT '3' COMMENT '难度 1-5',
  `min_players` int(11) NOT NULL COMMENT '最少人数',
  `max_players` int(11) NOT NULL COMMENT '最多人数',
  `duration_minutes` int(11) NOT NULL COMMENT '时长（分钟）',
  `price` decimal(10,2) NOT NULL COMMENT '单人价格',
  `original_price` decimal(10,2) DEFAULT NULL COMMENT '划线价',
  `cover` varchar(255) DEFAULT NULL COMMENT '封面图',
  `images` varchar(1000) DEFAULT NULL COMMENT '轮播图，逗号分隔',
  `tags` varchar(255) DEFAULT NULL COMMENT '标签，逗号分隔',
  `author` varchar(64) DEFAULT NULL COMMENT '作者',
  `publisher` varchar(64) DEFAULT NULL COMMENT '发行',
  `intro` text COMMENT '简介（列表页展示）',
  `background` text COMMENT '故事背景',
  `status` varchar(32) NOT NULL DEFAULT 'DRAFT' COMMENT 'DRAFT/OFF_SHELF/ON_SHELF/MAINTAINING',
  `stock` int(11) NOT NULL DEFAULT '1' COMMENT '库存套数',
  `heat` int(11) NOT NULL DEFAULT '0' COMMENT '热度值',
  `rating` decimal(3,2) NOT NULL DEFAULT '0.00' COMMENT '平均评分',
  `rating_count` int(11) NOT NULL DEFAULT '0' COMMENT '评价数',
  `sales_count` int(11) NOT NULL DEFAULT '0' COMMENT '累计场次',
  `player_count` int(11) NOT NULL DEFAULT '0' COMMENT '累计人次',
  `recommended` tinyint(4) NOT NULL DEFAULT '0' COMMENT '是否推荐位',
  `publish_at` datetime DEFAULT NULL COMMENT '上架时间',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  `created_by` bigint(20) DEFAULT NULL,
  `updated_by` bigint(20) DEFAULT NULL,
  `deleted` tinyint(4) NOT NULL DEFAULT '0',
  `version` int(11) NOT NULL DEFAULT '0',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_script_code` (`code`,`deleted`),
  KEY `idx_script_status` (`status`,`deleted`),
  KEY `idx_script_category` (`category`),
  KEY `idx_script_price` (`price`)
) ENGINE=InnoDB AUTO_INCREMENT=15 DEFAULT CHARSET=utf8mb4 COMMENT='剧本';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sc_script`
--

LOCK TABLES `sc_script` WRITE;
/*!40000 ALTER TABLE `sc_script` DISABLE KEYS */;
INSERT INTO `sc_script` VALUES (1,'SC001','年轮','EMOTION',3,6,6,300,168.00,198.00,NULL,NULL,'情感,沉浸,新手友好','任天堂','惊人院','一场跨越百年的记忆追寻，六段尘封的往事。','你在一间老宅醒来，手里握着一枚不属于这个时代的戒指……','ON_SHELF',2,986,4.80,126,88,528,1,'2025-12-23 18:57:42','2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,NULL,0,0),(2,'SC002','古木吟','HEALING',2,6,6,270,158.00,188.00,NULL,NULL,'治愈,校园,催泪','Lily','惊人院','青春是一场无人缺席的葬礼。','回到那所山脚下的中学，有些人永远留在了十七岁。','ON_SHELF',2,1320,4.90,208,132,792,1,'2026-01-12 18:57:42','2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,NULL,0,0),(3,'SC003','七个密室','REASONING',5,5,6,330,188.00,218.00,NULL,NULL,'硬核,推理,烧脑','小7','K的游戏','七间密室，七重真相。','当第七扇门打开时，谁是凶手已经不重要了。','ON_SHELF',1,764,4.60,98,64,352,0,'2026-02-21 18:57:42','2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,NULL,0,0),(4,'SC004','青川旧事','HORROR',4,5,6,300,178.00,208.00,NULL,NULL,'恐怖,中式,恐怖氛围','阿青','FB发行','青川县的雨，已经下了四十年。','村口的石碑又多了一道刻痕，那是今年的第七个名字。','ON_SHELF',1,890,4.70,112,76,418,1,'2026-04-02 18:57:42','2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,NULL,0,0),(5,'SC005','室息','HORROR',4,5,5,240,148.00,178.00,NULL,NULL,'恐怖,封闭空间,心理','Neko','FB发行','一间没有出口的房间，和五个说谎的人。','氧气正在减少，而你身边的每一个人都在隐瞒。','ON_SHELF',1,542,4.40,66,41,205,0,'2026-04-22 18:57:42','2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,NULL,0,0),(6,'SC006','欢乐茶馆','JOYFUL',1,6,8,210,128.00,158.00,NULL,NULL,'欢乐,撕逼,新手','老王','泡泡发行','老茶馆里没有秘密，只有更多秘密。','说书人惊堂木一拍，故事就变了味道。','ON_SHELF',3,1150,4.50,142,106,742,1,'2026-02-01 18:57:42','2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,NULL,0,0),(7,'SC007','迷雾山庄','REASONING',4,6,7,300,168.00,198.00,NULL,NULL,'推理,暴风雪山庄,经典','Clue','K的游戏','暴风雪封山的第三个夜晚，第十三位客人死了。','十三个人，十二个房间，一个凶手。','ON_SHELF',2,986,4.65,134,92,598,0,'2025-12-23 18:57:42','2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,NULL,0,0),(8,'SC008','大明劫','HISTORY',3,6,7,300,178.00,208.00,NULL,NULL,'历史,阵营,权谋','墨白','惊人院','崇祯十七年三月十九日，北京城破。','你手中的那封密信，可以救一个人，也可以杀一个人。','ON_SHELF',1,612,4.55,78,52,340,0,'2026-05-22 18:57:42','2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,NULL,0,0),(9,'SC009','雾鸦馆','HORROR',5,6,6,330,198.00,228.00,NULL,NULL,'恐怖,日式,高难','鸦','FB发行','雾鸦馆的钟声每响一次，就少一个人。','规则第一条：天黑之后，不要回头。','ON_SHELF',1,720,4.75,96,58,348,1,'2026-06-21 18:57:42','2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,NULL,0,0),(10,'SC010','山河故人','EMOTION',3,6,6,300,188.00,218.00,NULL,NULL,'情感,家国,沉浸','星河','泡泡发行','山河破碎风飘絮，身世浮沉雨打萍。','纸短情长，这封信寄了整整三十年。','ON_SHELF',1,430,4.85,52,30,180,0,'2026-08-20 18:57:42','2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,NULL,0,0),(11,'SC011','机械之心','MECHANISM',4,6,6,300,178.00,208.00,NULL,NULL,'机制,阵营,策略','齿轮','K的游戏','蒸汽与齿轮的时代，人心是最精密的机械。','你的筹码不多了，而赌局才刚刚开始。','ON_SHELF',2,380,4.50,44,26,156,0,'2026-09-09 18:57:42','2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,NULL,0,0),(12,'SC012','雨夜访客','REASONING',3,5,6,270,158.00,188.00,NULL,NULL,'推理,本格,新手','雨人','泡泡发行','雨夜，一位不速之客敲响了你的门。','他带来了一个消息，也带来了一个凶手。','MAINTAINING',1,0,0.00,0,0,0,0,NULL,'2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,NULL,0,0),(13,'SC013','未命名·民国篇','EMOTION',3,6,6,300,168.00,NULL,NULL,NULL,'情感,待上架','待定','待定','剧本正在创作中，尚未上架。','暂无','DRAFT',1,0,0.00,0,0,0,0,NULL,'2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,NULL,0,0),(14,'SC014','孤岛谜案','REASONING',4,6,6,300,168.00,198.00,NULL,NULL,'推理,孤岛,经典','Clue','K的游戏','停售整理中。','孤岛上的六个人，只有一个能活着离开。','OFF_SHELF',1,210,4.20,30,18,108,0,'2025-09-14 18:57:42','2026-10-19 18:57:42','2026-10-19 18:57:42',NULL,NULL,0,0);
/*!40000 ALTER TABLE `sc_script` ENABLE KEYS */;
UNLOCK TABLES;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-10-20 13:00:17
