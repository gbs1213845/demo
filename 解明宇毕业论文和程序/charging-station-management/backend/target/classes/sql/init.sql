-- 充电桩管理系统数据库初始化脚本

-- 创建数据库
CREATE DATABASE IF NOT EXISTS charging_station_db DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE charging_station_db;

-- 用户表
DROP TABLE IF EXISTS `user`;
CREATE TABLE `user` (
  `id` int(11) NOT NULL AUTO_INCREMENT COMMENT '用户ID',
  `username` varchar(50) NOT NULL COMMENT '用户名',
  `password` varchar(100) NOT NULL COMMENT '密码',
  `name` varchar(50) DEFAULT NULL COMMENT '姓名',
  `phone` varchar(20) DEFAULT NULL COMMENT '手机号',
  `email` varchar(100) DEFAULT NULL COMMENT '邮箱',
  `user_type` int(11) DEFAULT '1' COMMENT '用户类型：1-普通用户，2-管理员',
  `status` int(11) DEFAULT '1' COMMENT '状态：1-启用，0-禁用',
  `balance` decimal(10,2) DEFAULT '0.00' COMMENT '钱包余额（元）',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- 充电桩表
DROP TABLE IF EXISTS `charging_station`;
CREATE TABLE `charging_station` (
  `id` int(11) NOT NULL AUTO_INCREMENT COMMENT '充电桩ID',
  `station_no` varchar(50) NOT NULL COMMENT '充电桩编号',
  `station_name` varchar(100) NOT NULL COMMENT '充电桩名称',
  `location` varchar(200) DEFAULT NULL COMMENT '充电桩位置',
  `station_type` int(11) DEFAULT '1' COMMENT '充电桩类型：1-慢充，2-快充',
  `power` decimal(10,2) DEFAULT NULL COMMENT '功率（kW）',
  `price` decimal(10,2) DEFAULT NULL COMMENT '单价（元/kWh）',
  `status` int(11) DEFAULT '1' COMMENT '状态：1-启用，0-禁用',
  `current_status` int(11) DEFAULT '1' COMMENT '当前状态：1-空闲，2-充电中，3-故障',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_station_no` (`station_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='充电桩表';

-- 预约记录表
DROP TABLE IF EXISTS `reservation`;
CREATE TABLE `reservation` (
  `id` int(11) NOT NULL AUTO_INCREMENT COMMENT '预约ID',
  `user_id` int(11) NOT NULL COMMENT '用户ID',
  `station_id` int(11) NOT NULL COMMENT '充电桩ID',
  `start_time` datetime NOT NULL COMMENT '预约开始时间',
  `end_time` datetime NOT NULL COMMENT '预约结束时间',
  `status` int(11) DEFAULT '1' COMMENT '状态：1-已预约，2-充电中，3-已完成，4-已取消',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='预约记录表';

-- 充电记录表
DROP TABLE IF EXISTS `charging_record`;
CREATE TABLE `charging_record` (
  `id` int(11) NOT NULL AUTO_INCREMENT COMMENT '记录ID',
  `user_id` int(11) NOT NULL COMMENT '用户ID',
  `station_id` int(11) NOT NULL COMMENT '充电桩ID',
  `reservation_id` int(11) DEFAULT NULL COMMENT '预约ID',
  `start_time` datetime NOT NULL COMMENT '开始时间',
  `end_time` datetime DEFAULT NULL COMMENT '结束时间',
  `duration` int(11) DEFAULT NULL COMMENT '充电时长（分钟）',
  `charging_amount` decimal(10,2) DEFAULT NULL COMMENT '充电量（kWh）',
  `price` decimal(10,2) DEFAULT NULL COMMENT '单价（元/kWh）',
  `total_cost` decimal(10,2) DEFAULT NULL COMMENT '总费用（元）',
  `status` int(11) DEFAULT '1' COMMENT '状态：1-充电中，2-已完成，3-已取消',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='充电记录表';

-- 账单表
DROP TABLE IF EXISTS `bill`;
CREATE TABLE `bill` (
  `id` int(11) NOT NULL AUTO_INCREMENT COMMENT '账单ID',
  `user_id` int(11) NOT NULL COMMENT '用户ID',
  `record_id` int(11) NOT NULL COMMENT '充电记录ID',
  `bill_no` varchar(50) NOT NULL COMMENT '账单编号',
  `amount` decimal(10,2) NOT NULL COMMENT '账单金额（元）',
  `pay_status` int(11) DEFAULT '1' COMMENT '支付状态：1-未支付，2-已支付，3-先付后用（已预支付）',
  `pay_method` int(11) DEFAULT NULL COMMENT '支付方式：1-微信支付，2-支付宝支付，3-余额支付',
  `coupon_id` int(11) DEFAULT NULL COMMENT '优惠券ID',
  `discount_amount` decimal(10,2) DEFAULT '0.00' COMMENT '优惠金额（元）',
  `actual_amount` decimal(10,2) DEFAULT NULL COMMENT '实际支付金额（元，原金额-优惠金额）',
  `pay_time` datetime DEFAULT NULL COMMENT '支付时间',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_bill_no` (`bill_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='账单表';

-- 优惠券表（优惠券模板，管理员发放）
DROP TABLE IF EXISTS `coupon`;
CREATE TABLE `coupon` (
  `id` int(11) NOT NULL AUTO_INCREMENT COMMENT '优惠券ID',
  `coupon_name` varchar(100) NOT NULL COMMENT '优惠券名称',
  `coupon_type` int(11) NOT NULL COMMENT '优惠券类型：1-满减券，2-折扣券',
  `discount_amount` decimal(10,2) DEFAULT NULL COMMENT '优惠金额（元，满减券使用）',
  `discount_rate` decimal(5,2) DEFAULT NULL COMMENT '折扣比例（0-1之间，折扣券使用，如0.1表示9折）',
  `min_amount` decimal(10,2) DEFAULT NULL COMMENT '使用门槛（满多少元可用，null表示无门槛）',
  `total_count` int(11) DEFAULT '-1' COMMENT '发放总数（-1表示不限量）',
  `received_count` int(11) DEFAULT '0' COMMENT '已领取数量',
  `status` int(11) DEFAULT '1' COMMENT '优惠券状态：1-发放中，2-已结束，3-已禁用',
  `start_time` datetime NOT NULL COMMENT '有效期开始时间',
  `end_time` datetime NOT NULL COMMENT '有效期结束时间',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='优惠券表（优惠券模板）';

-- 用户优惠券关联表（用户领取的优惠券）
DROP TABLE IF EXISTS `user_coupon`;
CREATE TABLE `user_coupon` (
  `id` int(11) NOT NULL AUTO_INCREMENT COMMENT 'ID',
  `user_id` int(11) NOT NULL COMMENT '用户ID',
  `coupon_id` int(11) NOT NULL COMMENT '优惠券ID',
  `status` int(11) DEFAULT '1' COMMENT '状态：1-未使用，2-已使用，3-已过期',
  `use_time` datetime DEFAULT NULL COMMENT '使用时间',
  `receive_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '领取时间',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_coupon_id` (`coupon_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户优惠券关联表';

-- 插入测试数据

-- 插入用户数据
INSERT INTO `user` (`username`, `password`, `name`, `phone`, `email`, `user_type`, `status`, `balance`) VALUES
('admin', '123456', '管理员', '13800138000', 'admin@example.com', 2, 1, 0.00),
('user1', '123456', '张三', '13800138001', 'user1@example.com', 1, 1, 500.00),
('user2', '123456', '李四', '13800138002', 'user2@example.com', 1, 1, 300.00),
('user3', '123456', '王五', '13800138003', 'user3@example.com', 1, 1, 200.00),
('user4', '123456', '赵六', '13800138004', 'user4@example.com', 1, 1, 100.00);

-- 插入充电桩数据
INSERT INTO `charging_station` (`station_no`, `station_name`, `location`, `station_type`, `power`, `price`, `status`, `current_status`) VALUES
('CS001', 'A区充电桩1号', 'A区停车场1号位', 1, 7.00, 1.20, 1, 1),
('CS002', 'A区充电桩2号', 'A区停车场2号位', 1, 7.00, 1.20, 1, 1),
('CS003', 'B区充电桩1号', 'B区停车场1号位', 2, 60.00, 1.50, 1, 1),
('CS004', 'B区充电桩2号', 'B区停车场2号位', 2, 60.00, 1.50, 1, 1),
('CS005', 'C区充电桩1号', 'C区停车场1号位', 2, 120.00, 1.80, 1, 1),
('CS006', 'C区充电桩2号', 'C区停车场2号位', 2, 120.00, 1.80, 1, 1),
('CS007', 'D区充电桩1号', 'D区停车场1号位', 1, 7.00, 1.20, 1, 1),
('CS008', 'D区充电桩2号', 'D区停车场2号位', 1, 7.00, 1.20, 1, 1);

-- 插入预约记录数据
INSERT INTO `reservation` (`user_id`, `station_id`, `start_time`, `end_time`, `status`) VALUES
(2, 1, '2024-01-20 10:00:00', '2024-01-20 12:00:00', 3),
(3, 3, '2024-01-20 14:00:00', '2024-01-20 16:00:00', 3),
(4, 5, '2024-01-21 09:00:00', '2024-01-21 11:00:00', 3);

-- 插入充电记录数据
INSERT INTO `charging_record` (`user_id`, `station_id`, `reservation_id`, `start_time`, `end_time`, `duration`, `charging_amount`, `price`, `total_cost`, `status`) VALUES
(2, 1, 1, '2024-01-20 10:00:00', '2024-01-20 11:30:00', 90, 10.50, 1.20, 12.60, 2),
(3, 3, 2, '2024-01-20 14:00:00', '2024-01-20 15:30:00', 90, 90.00, 1.50, 135.00, 2),
(4, 5, 3, '2024-01-21 09:00:00', '2024-01-21 10:30:00', 90, 180.00, 1.80, 324.00, 2);

-- 插入账单数据
INSERT INTO `bill` (`user_id`, `record_id`, `bill_no`, `amount`, `pay_status`, `pay_method`, `actual_amount`, `pay_time`) VALUES
(2, 1, 'BILL2024012000001', 12.60, 2, 3, 12.60, '2024-01-20 11:35:00'),
(3, 2, 'BILL2024012000002', 135.00, 2, 3, 135.00, '2024-01-20 15:35:00'),
(4, 3, 'BILL2024012100003', 324.00, 2, 3, 324.00, '2024-01-21 10:35:00');

-- 插入优惠券数据（优惠券模板）
INSERT INTO `coupon` (`coupon_name`, `coupon_type`, `discount_amount`, `discount_rate`, `min_amount`, `total_count`, `received_count`, `status`, `start_time`, `end_time`) VALUES
('新用户专享券', 1, 10.00, NULL, 50.00, 100, 0, 1, '2024-01-01 00:00:00', '2024-12-31 23:59:59'),
('满100减20', 1, 20.00, NULL, 100.00, -1, 0, 1, '2024-01-01 00:00:00', '2024-12-31 23:59:59'),
('9折优惠券', 2, NULL, 0.10, NULL, 200, 0, 1, '2024-01-01 00:00:00', '2024-12-31 23:59:59');

