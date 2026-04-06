USE `rental_system`;

DROP TABLE IF EXISTS `utility_price`;

CREATE TABLE `utility_price` (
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
