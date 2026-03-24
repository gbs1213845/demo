-- 数据库迁移脚本：添加支付方式和优惠券相关字段
-- 执行此脚本前请先备份数据库

USE charging_station_db;

-- 修改账单表，添加支付方式和优惠券相关字段
ALTER TABLE `bill` 
ADD COLUMN `pay_method` int(11) DEFAULT NULL COMMENT '支付方式：1-微信支付，2-支付宝支付，3-余额支付' AFTER `pay_status`,
ADD COLUMN `coupon_id` int(11) DEFAULT NULL COMMENT '优惠券ID' AFTER `pay_method`,
ADD COLUMN `discount_amount` decimal(10,2) DEFAULT '0.00' COMMENT '优惠金额（元）' AFTER `coupon_id`,
ADD COLUMN `actual_amount` decimal(10,2) DEFAULT NULL COMMENT '实际支付金额（元，原金额-优惠金额）' AFTER `discount_amount`;

-- 更新pay_status字段的注释，添加先付后用状态
ALTER TABLE `bill` MODIFY COLUMN `pay_status` int(11) DEFAULT '1' COMMENT '支付状态：1-未支付，2-已支付，3-先付后用（已预支付）';

-- 对于已存在的账单，设置actual_amount为amount（兼容旧数据）
UPDATE `bill` SET `actual_amount` = `amount` WHERE `actual_amount` IS NULL;

-- 修改优惠券表结构（如果已存在）
ALTER TABLE `coupon` 
DROP COLUMN IF EXISTS `user_id`,
ADD COLUMN IF NOT EXISTS `total_count` int(11) DEFAULT '-1' COMMENT '发放总数（-1表示不限量）' AFTER `min_amount`,
ADD COLUMN IF NOT EXISTS `received_count` int(11) DEFAULT '0' COMMENT '已领取数量' AFTER `total_count`,
MODIFY COLUMN `status` int(11) DEFAULT '1' COMMENT '优惠券状态：1-发放中，2-已结束，3-已禁用',
DROP COLUMN IF EXISTS `use_time`;

-- 创建优惠券表（如果不存在）
CREATE TABLE IF NOT EXISTS `coupon` (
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

-- 创建用户优惠券关联表
CREATE TABLE IF NOT EXISTS `user_coupon` (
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

-- 插入示例优惠券数据
INSERT INTO `coupon` (`coupon_name`, `coupon_type`, `discount_amount`, `discount_rate`, `min_amount`, `total_count`, `received_count`, `status`, `start_time`, `end_time`) VALUES
('新用户专享券', 1, 10.00, NULL, 50.00, 100, 0, 1, '2024-01-01 00:00:00', '2024-12-31 23:59:59'),
('满100减20', 1, 20.00, NULL, 100.00, -1, 0, 1, '2024-01-01 00:00:00', '2024-12-31 23:59:59'),
('9折优惠券', 2, NULL, 0.10, NULL, 200, 0, 1, '2024-01-01 00:00:00', '2024-12-31 23:59:59')
ON DUPLICATE KEY UPDATE `coupon_name` = `coupon_name`;

