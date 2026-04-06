-- Sync local MySQL schema from the pre-2026-04-04 version
-- to the current auth / landlord ownership / room audit version.

USE `rental_system`;

ALTER TABLE `user`
  ADD COLUMN `phone` VARCHAR(32) NULL COMMENT '手机号' AFTER `username`,
  ADD UNIQUE KEY `uk_user_phone` (`phone`);

ALTER TABLE `user`
  MODIFY COLUMN `role` VARCHAR(20) NOT NULL COMMENT 'ADMIN/LANDLORD/TENANT';

ALTER TABLE `property`
  ADD COLUMN `owner_user_id` BIGINT UNSIGNED NULL COMMENT '归属房东 user.id' AFTER `id`,
  ADD UNIQUE KEY `uk_property_owner_user_id` (`owner_user_id`),
  ADD CONSTRAINT `fk_property_owner_user_id`
    FOREIGN KEY (`owner_user_id`) REFERENCES `user` (`id`) ON DELETE SET NULL ON UPDATE RESTRICT;

ALTER TABLE `room`
  ADD COLUMN `audit_status` VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/APPROVED/REJECTED' AFTER `status`,
  ADD COLUMN `audit_remark` VARCHAR(500) NULL COMMENT '审核备注' AFTER `audit_status`,
  ADD COLUMN `reviewed_by` BIGINT UNSIGNED NULL COMMENT '审核人 user.id' AFTER `audit_remark`,
  ADD COLUMN `reviewed_at` DATETIME NULL COMMENT '审核时间' AFTER `reviewed_by`,
  ADD KEY `idx_room_audit_status` (`audit_status`),
  ADD CONSTRAINT `fk_room_reviewed_by`
    FOREIGN KEY (`reviewed_by`) REFERENCES `user` (`id`) ON DELETE SET NULL ON UPDATE RESTRICT;

-- Normalize the legacy bootstrap account to the current ADMIN role.
UPDATE `user`
SET `role` = 'ADMIN'
WHERE `username` = 'admin' AND `role` = 'LANDLORD';

-- Backfill legacy user.phone from the linked tenant record first.
UPDATE `user` u
JOIN `tenant` t ON t.`user_id` = u.`id`
SET u.`phone` = t.`phone`
WHERE u.`phone` IS NULL;

-- For older landlord / tenant accounts that already used a numeric username,
-- keep the login path usable by copying username into phone when safe.
UPDATE `user`
SET `phone` = `username`
WHERE `phone` IS NULL
  AND `role` IN ('LANDLORD', 'TENANT')
  AND `username` REGEXP '^[0-9]{6,32}$';

SET @admin_user_id := (
  SELECT `id`
  FROM `user`
  WHERE `username` = 'admin'
  ORDER BY `id`
  LIMIT 1
);

-- Historical rooms predate the audit workflow; initialize them as approved.
UPDATE `room`
SET
  `audit_status` = 'APPROVED',
  `audit_remark` = NULL,
  `reviewed_by` = @admin_user_id,
  `reviewed_at` = NOW()
WHERE `audit_status` = 'PENDING';
