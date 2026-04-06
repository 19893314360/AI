-- 租房系统 MySQL DDL
-- 适用版本：MySQL 8.x

CREATE DATABASE IF NOT EXISTS `rental_system`
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_0900_ai_ci;

USE `rental_system`;

CREATE TABLE IF NOT EXISTS `user` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `username` VARCHAR(64) NOT NULL COMMENT '登录名',
  `phone` VARCHAR(32) NULL COMMENT '手机号',
  `password_hash` VARCHAR(255) NOT NULL COMMENT '密码哈希',
  `role` VARCHAR(20) NOT NULL COMMENT 'ADMIN/LANDLORD/TENANT',
  `status` VARCHAR(20) NOT NULL DEFAULT 'ENABLED' COMMENT 'ENABLED/DISABLED',
  `last_login_at` DATETIME NULL COMMENT '最后登录时间',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_username` (`username`),
  UNIQUE KEY `uk_user_phone` (`phone`),
  KEY `idx_user_role_status` (`role`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='系统登录账号表';

CREATE TABLE IF NOT EXISTS `invite_code` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `code` VARCHAR(32) NOT NULL COMMENT '邀请码',
  `role` VARCHAR(20) NOT NULL COMMENT 'LANDLORD/TENANT',
  `status` VARCHAR(20) NOT NULL DEFAULT 'UNUSED' COMMENT 'UNUSED/USED',
  `remark` VARCHAR(255) NULL COMMENT '备注',
  `created_by` BIGINT UNSIGNED NULL COMMENT '创建人 user.id',
  `used_by` BIGINT UNSIGNED NULL COMMENT '使用人 user.id',
  `expires_at` DATETIME NULL COMMENT '过期时间',
  `used_at` DATETIME NULL COMMENT '使用时间',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_invite_code_code` (`code`),
  KEY `idx_invite_code_role_status` (`role`, `status`),
  KEY `idx_invite_code_created_by` (`created_by`),
  KEY `idx_invite_code_used_by` (`used_by`),
  CONSTRAINT `fk_invite_code_created_by` FOREIGN KEY (`created_by`) REFERENCES `user` (`id`) ON DELETE SET NULL ON UPDATE RESTRICT,
  CONSTRAINT `fk_invite_code_used_by` FOREIGN KEY (`used_by`) REFERENCES `user` (`id`) ON DELETE SET NULL ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='邀请码表';

CREATE TABLE IF NOT EXISTS `tenant` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id` BIGINT UNSIGNED NULL COMMENT '关联 user.id',
  `name` VARCHAR(64) NOT NULL COMMENT '姓名',
  `phone` VARCHAR(32) NOT NULL COMMENT '手机号',
  `id_card_no` VARCHAR(64) NULL COMMENT '身份证号',
  `emergency_contact` VARCHAR(128) NULL COMMENT '紧急联系人',
  `remark` VARCHAR(500) NULL COMMENT '备注',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_tenant_user_id` (`user_id`),
  KEY `idx_tenant_phone` (`phone`),
  CONSTRAINT `fk_tenant_user_id` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE SET NULL ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='租客信息表';

CREATE TABLE IF NOT EXISTS `property` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `owner_user_id` BIGINT UNSIGNED NULL COMMENT '归属房东 user.id',
  `name` VARCHAR(128) NOT NULL COMMENT '房源名称',
  `address` VARCHAR(255) NOT NULL COMMENT '地址',
  `remark` VARCHAR(500) NULL COMMENT '备注',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_property_owner_user_id` (`owner_user_id`),
  KEY `idx_property_name` (`name`),
  CONSTRAINT `fk_property_owner_user_id` FOREIGN KEY (`owner_user_id`) REFERENCES `user` (`id`) ON DELETE SET NULL ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='房源表';

CREATE TABLE IF NOT EXISTS `room` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `property_id` BIGINT UNSIGNED NOT NULL COMMENT '关联 property.id',
  `room_no` VARCHAR(64) NOT NULL COMMENT '房号',
  `floor_no` INT NULL COMMENT '楼层',
  `area` DECIMAL(12,2) NULL COMMENT '面积',
  `room_type` VARCHAR(64) NOT NULL COMMENT '房型',
  `status` VARCHAR(20) NOT NULL DEFAULT 'VACANT' COMMENT 'VACANT/RESERVED/OCCUPIED',
  `audit_status` VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/APPROVED/REJECTED',
  `audit_remark` VARCHAR(500) NULL COMMENT '审核备注',
  `reviewed_by` BIGINT UNSIGNED NULL COMMENT '审核人 user.id',
  `reviewed_at` DATETIME NULL COMMENT '审核时间',
  `cover_image_url` VARCHAR(255) NULL COMMENT '封面图',
  `contact_phone` VARCHAR(32) NULL COMMENT '房东联系电话',
  `remark` VARCHAR(500) NULL COMMENT '备注',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_room_property_room_no` (`property_id`, `room_no`),
  KEY `idx_room_property_status` (`property_id`, `status`),
  KEY `idx_room_audit_status` (`audit_status`),
  KEY `idx_room_type` (`room_type`),
  CONSTRAINT `fk_room_property_id` FOREIGN KEY (`property_id`) REFERENCES `property` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `fk_room_reviewed_by` FOREIGN KEY (`reviewed_by`) REFERENCES `user` (`id`) ON DELETE SET NULL ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='房间表';

CREATE TABLE IF NOT EXISTS `room_image` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `room_id` BIGINT UNSIGNED NOT NULL COMMENT '关联 room.id',
  `file_url` VARCHAR(255) NOT NULL COMMENT '图片地址',
  `sort_no` INT NOT NULL DEFAULT 0 COMMENT '排序值',
  `is_cover` TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否封面图',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_room_image_room_sort` (`room_id`, `sort_no`),
  CONSTRAINT `fk_room_image_room_id` FOREIGN KEY (`room_id`) REFERENCES `room` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='房间图片表';

CREATE TABLE IF NOT EXISTS `room_offer_price` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `room_id` BIGINT UNSIGNED NOT NULL COMMENT '关联 room.id',
  `rent_mode` VARCHAR(20) NOT NULL COMMENT 'YEAR/MONTH/DAY',
  `min_price` DECIMAL(12,2) NOT NULL COMMENT '最低展示价',
  `max_price` DECIMAL(12,2) NOT NULL COMMENT '最高展示价',
  `is_default_display` TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否默认展示',
  `status` VARCHAR(20) NOT NULL DEFAULT 'ENABLED' COMMENT 'ENABLED/DISABLED',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_room_offer_price_room_mode` (`room_id`, `rent_mode`),
  KEY `idx_room_offer_price_display` (`room_id`, `rent_mode`, `is_default_display`),
  CONSTRAINT `chk_room_offer_price_range` CHECK (`min_price` <= `max_price`),
  CONSTRAINT `fk_room_offer_price_room_id` FOREIGN KEY (`room_id`) REFERENCES `room` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='展示价表';

CREATE TABLE IF NOT EXISTS `lease` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `room_id` BIGINT UNSIGNED NOT NULL COMMENT '关联 room.id',
  `tenant_id` BIGINT UNSIGNED NOT NULL COMMENT '关联 tenant.id',
  `lease_start_date` DATE NOT NULL COMMENT '起租日期',
  `lease_end_date` DATE NOT NULL COMMENT '到期日期',
  `agreed_rent_mode` VARCHAR(20) NOT NULL COMMENT 'YEAR/MONTH/DAY',
  `agreed_rent_amount` DECIMAL(12,2) NOT NULL COMMENT '成交租金',
  `deposit_amount` DECIMAL(12,2) NOT NULL DEFAULT 0.00 COMMENT '押金',
  `rent_due_day` INT NULL COMMENT '常规缴费日',
  `status` VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/ACTIVE/ENDED/TERMINATED',
  `checkout_date` DATE NULL COMMENT '实际退租日期',
  `remark` VARCHAR(500) NULL COMMENT '备注',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_lease_room_tenant_status` (`room_id`, `tenant_id`, `status`),
  KEY `idx_lease_tenant_status` (`tenant_id`, `status`),
  KEY `idx_lease_date_range` (`lease_start_date`, `lease_end_date`),
  CONSTRAINT `chk_lease_date_range` CHECK (`lease_start_date` <= `lease_end_date`),
  CONSTRAINT `chk_lease_status_checkout_date` CHECK (
    (`status` IN ('PENDING', 'ACTIVE') AND `checkout_date` IS NULL)
    OR (`status` IN ('ENDED', 'TERMINATED') AND `checkout_date` IS NOT NULL)
  ),
  CONSTRAINT `fk_lease_room_id` FOREIGN KEY (`room_id`) REFERENCES `room` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `fk_lease_tenant_id` FOREIGN KEY (`tenant_id`) REFERENCES `tenant` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='租约表';

CREATE TABLE IF NOT EXISTS `utility_price` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `owner_user_id` BIGINT UNSIGNED NOT NULL COMMENT '归属房东 user.id',
  `type` VARCHAR(20) NOT NULL COMMENT 'WATER/ELECTRIC',
  `unit_price` DECIMAL(12,4) NOT NULL COMMENT '单价',
  `remark` VARCHAR(500) NULL COMMENT '备注',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_utility_price_owner_type` (`owner_user_id`, `type`),
  KEY `idx_utility_price_owner_user_id` (`owner_user_id`),
  CONSTRAINT `fk_utility_price_owner_user_id` FOREIGN KEY (`owner_user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='按房东维护的水电价格表';

CREATE TABLE IF NOT EXISTS `meter_reading` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `room_id` BIGINT UNSIGNED NOT NULL COMMENT '关联 room.id',
  `lease_id` BIGINT UNSIGNED NOT NULL COMMENT '关联 lease.id',
  `type` VARCHAR(20) NOT NULL COMMENT 'WATER/ELECTRIC',
  `reading_date` DATE NOT NULL COMMENT '抄表日期',
  `current_reading` DECIMAL(12,2) NOT NULL COMMENT '当前刻度',
  `previous_reading` DECIMAL(12,2) NOT NULL COMMENT '上次刻度',
  `usage_amount` DECIMAL(12,2) NOT NULL COMMENT '用量',
  `unit_price` DECIMAL(12,4) NOT NULL COMMENT '当次单价',
  `total_amount` DECIMAL(12,2) NOT NULL COMMENT '当次费用',
  `last_paid_at` DATETIME NULL COMMENT '上次缴费时间',
  `remark` VARCHAR(500) NULL COMMENT '备注',
  `photo_url` VARCHAR(255) NULL COMMENT '凭证图',
  `created_by` BIGINT UNSIGNED NULL COMMENT '操作人',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_meter_reading_lease_type_date` (`lease_id`, `type`, `reading_date`),
  KEY `idx_meter_reading_room_lease_type_date` (`room_id`, `lease_id`, `type`, `reading_date`),
  CONSTRAINT `chk_meter_reading_value` CHECK (`current_reading` >= `previous_reading`),
  CONSTRAINT `fk_meter_reading_room_id` FOREIGN KEY (`room_id`) REFERENCES `room` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `fk_meter_reading_lease_id` FOREIGN KEY (`lease_id`) REFERENCES `lease` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `fk_meter_reading_created_by` FOREIGN KEY (`created_by`) REFERENCES `user` (`id`) ON DELETE SET NULL ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='水电抄表表';

CREATE TABLE IF NOT EXISTS `receivable_item` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `lease_id` BIGINT UNSIGNED NOT NULL COMMENT '关联 lease.id',
  `tenant_id` BIGINT UNSIGNED NOT NULL COMMENT '关联 tenant.id',
  `room_id` BIGINT UNSIGNED NOT NULL COMMENT '关联 room.id',
  `item_type` VARCHAR(20) NOT NULL COMMENT 'RENT/WATER/ELECTRIC',
  `period_start_date` DATE NOT NULL COMMENT '费用开始日期',
  `period_end_date` DATE NOT NULL COMMENT '费用结束日期',
  `due_date` DATE NOT NULL COMMENT '应缴日期',
  `amount_due` DECIMAL(12,2) NOT NULL COMMENT '应缴金额',
  `amount_paid` DECIMAL(12,2) NOT NULL DEFAULT 0.00 COMMENT '已缴金额',
  `status` VARCHAR(20) NOT NULL DEFAULT 'UNPAID' COMMENT 'UNPAID/PARTIAL/PAID',
  `is_void` TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否作废',
  `voided_at` DATETIME NULL COMMENT '作废时间',
  `void_reason` VARCHAR(255) NULL COMMENT '作废原因',
  `source_type` VARCHAR(20) NOT NULL DEFAULT 'MANUAL' COMMENT 'SYSTEM/MANUAL/CHECKOUT',
  `source_id` BIGINT UNSIGNED NULL COMMENT '来源业务ID',
  `remark` VARCHAR(500) NULL COMMENT '备注',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_receivable_tenant_lease_type_due_status` (`tenant_id`, `lease_id`, `item_type`, `due_date`, `status`, `is_void`),
  KEY `idx_receivable_room_due_status` (`room_id`, `due_date`, `status`, `is_void`),
  KEY `idx_receivable_source` (`source_type`, `source_id`),
  UNIQUE KEY `uk_receivable_lease_type_period_void` (`lease_id`, `item_type`, `period_start_date`, `period_end_date`, `is_void`),
  UNIQUE KEY `uk_receivable_source_item_void` (`source_type`, `source_id`, `item_type`, `is_void`),
  CONSTRAINT `chk_receivable_period` CHECK (`period_start_date` <= `period_end_date`),
  CONSTRAINT `chk_receivable_amounts` CHECK (`amount_due` >= 0 AND `amount_paid` >= 0),
  CONSTRAINT `fk_receivable_lease_id` FOREIGN KEY (`lease_id`) REFERENCES `lease` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `fk_receivable_tenant_id` FOREIGN KEY (`tenant_id`) REFERENCES `tenant` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `fk_receivable_room_id` FOREIGN KEY (`room_id`) REFERENCES `room` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='独立应收项表';

CREATE TABLE IF NOT EXISTS `payment_record` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `receivable_item_id` BIGINT UNSIGNED NOT NULL COMMENT '关联 receivable_item.id',
  `pay_date` DATETIME NOT NULL COMMENT '收款时间',
  `pay_amount` DECIMAL(12,2) NOT NULL COMMENT '收款金额',
  `pay_method` VARCHAR(20) NOT NULL COMMENT 'CASH/WECHAT_TRANSFER/BANK_TRANSFER/OTHER',
  `remark` VARCHAR(500) NULL COMMENT '备注',
  `voucher_url` VARCHAR(255) NULL COMMENT '凭证图片',
  `created_by` BIGINT UNSIGNED NULL COMMENT '登记人',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_payment_receivable_pay_date` (`receivable_item_id`, `pay_date`),
  KEY `idx_payment_method_pay_date` (`pay_method`, `pay_date`),
  CONSTRAINT `chk_payment_amount` CHECK (`pay_amount` > 0),
  CONSTRAINT `fk_payment_receivable_item_id` FOREIGN KEY (`receivable_item_id`) REFERENCES `receivable_item` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `fk_payment_created_by` FOREIGN KEY (`created_by`) REFERENCES `user` (`id`) ON DELETE SET NULL ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='收款登记表';

CREATE TABLE IF NOT EXISTS `lease_checkout_settlement` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `lease_id` BIGINT UNSIGNED NOT NULL COMMENT '关联 lease.id',
  `checkout_date` DATE NOT NULL COMMENT '退租日期',
  `actual_stay_days` INT NOT NULL COMMENT '实际入住天数',
  `rent_amount` DECIMAL(12,2) NOT NULL DEFAULT 0.00 COMMENT '租金结算金额',
  `water_amount` DECIMAL(12,2) NOT NULL DEFAULT 0.00 COMMENT '水费结算金额',
  `electric_amount` DECIMAL(12,2) NOT NULL DEFAULT 0.00 COMMENT '电费结算金额',
  `deposit_amount` DECIMAL(12,2) NOT NULL DEFAULT 0.00 COMMENT '押金',
  `deposit_deduct_amount` DECIMAL(12,2) NOT NULL DEFAULT 0.00 COMMENT '押金扣减',
  `final_amount` DECIMAL(12,2) NOT NULL DEFAULT 0.00 COMMENT '最终应结金额',
  `remark` VARCHAR(500) NULL COMMENT '备注',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_lease_checkout_settlement_lease_id` (`lease_id`),
  KEY `idx_lease_checkout_date` (`checkout_date`),
  CONSTRAINT `chk_lease_checkout_days` CHECK (`actual_stay_days` >= 0),
  CONSTRAINT `fk_lease_checkout_settlement_lease_id` FOREIGN KEY (`lease_id`) REFERENCES `lease` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='退租结算表';

CREATE TABLE IF NOT EXISTS `operation_log` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `operator_user_id` BIGINT UNSIGNED NULL COMMENT '操作人',
  `biz_type` VARCHAR(50) NOT NULL COMMENT '业务类型',
  `biz_id` BIGINT UNSIGNED NULL COMMENT '业务ID',
  `action` VARCHAR(50) NOT NULL COMMENT '操作动作',
  `before_json` JSON NULL COMMENT '修改前',
  `after_json` JSON NULL COMMENT '修改后',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_operation_log_biz` (`biz_type`, `biz_id`, `created_at`),
  KEY `idx_operation_log_operator` (`operator_user_id`, `created_at`),
  CONSTRAINT `fk_operation_log_operator_user_id` FOREIGN KEY (`operator_user_id`) REFERENCES `user` (`id`) ON DELETE SET NULL ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='操作日志表';
