USE `rental_system`;

-- P0: 应收项防重加固
ALTER TABLE `receivable_item`
  ADD UNIQUE KEY `uk_receivable_lease_type_period_void` (`lease_id`, `item_type`, `period_start_date`, `period_end_date`, `is_void`),
  ADD UNIQUE KEY `uk_receivable_source_item_void` (`source_type`, `source_id`, `item_type`, `is_void`);

-- P0: 说明
-- 1. 租约 status / checkout_date 一致性已经在应用层校验，新的全量 DDL 也已同步 CHECK 约束。
-- 2. utility_price 的按房东模型迁移请继续使用：
--    backend/src/main/resources/db/rental-system-mysql-schema-sync-2026-04-04-landlord-utility-price.sql
