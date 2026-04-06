USE `rental_system`;

ALTER TABLE `room`
  ADD COLUMN `contact_phone` VARCHAR(32) NULL COMMENT '房东联系电话' AFTER `cover_image_url`;

DROP TABLE IF EXISTS `room_viewing_appointment`;
