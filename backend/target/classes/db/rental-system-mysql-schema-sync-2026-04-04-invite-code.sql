-- Sync local MySQL schema from the SMS auth version
-- to the invite-code registration version.

USE `rental_system`;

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
