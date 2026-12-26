-- =====================================================================
-- 迁移脚本：为多用户并发使用同一功能添加数据库唯一约束（防止并发双写）
-- 适用场景：lesson（预约抢时段）、exam_enrollment（重复报名/超额）、
--           check_in（重复签到）、registration（重复提交报名）
-- 说明：
--   1. 首次部署可直接执行 schema.sql（已内置全部约束），无需运行本脚本
--   2. 已有数据库需执行本脚本；执行前请先运行下方"存量数据查重"SQL
--   3. MySQL 需 5.7+（生成列依赖）
-- =====================================================================

-- ---------------------------------------------------------------------
-- 0. 存量数据查重（若有结果，需先冗余清理，否则唯一索引创建会失败）
-- ---------------------------------------------------------------------

-- 同一教练同一天同时段存在多条有效预约（status<>4 且未删除）
-- SELECT coach_id, lesson_date, start_time, end_time, COUNT(*)
-- FROM lesson
-- WHERE status <> 4 AND deleted = 0
-- GROUP BY coach_id, lesson_date, start_time, end_time
-- HAVING COUNT(*) > 1;

-- 同一车辆同一天同时段存在多条有效预约
-- SELECT vehicle_id, lesson_date, start_time, end_time, COUNT(*)
-- FROM lesson
-- WHERE vehicle_id IS NOT NULL AND status <> 4 AND deleted = 0
-- GROUP BY vehicle_id, lesson_date, start_time, end_time
-- HAVING COUNT(*) > 1;

-- 同一学员同一天同时段存在多条有效预约
-- SELECT student_id, lesson_date, start_time, end_time, COUNT(*)
-- FROM lesson
-- WHERE status <> 4 AND deleted = 0
-- GROUP BY student_id, lesson_date, start_time, end_time
-- HAVING COUNT(*) > 1;

-- 同一学员对同一考试存在多条报名记录
-- SELECT student_id, exam_id, COUNT(*)
-- FROM exam_enrollment
-- WHERE deleted = 0
-- GROUP BY student_id, exam_id
-- HAVING COUNT(*) > 1;

-- 同一学员对同一课时存在多条签到记录
-- SELECT lesson_id, student_id, COUNT(*)
-- FROM check_in
-- WHERE deleted = 0
-- GROUP BY lesson_id, student_id
-- HAVING COUNT(*) > 1;

-- 同一手机号存在多条待审核报名（status=0 且未删除）
-- SELECT phone, COUNT(*)
-- FROM registration
-- WHERE status = 0 AND deleted = 0
-- GROUP BY phone
-- HAVING COUNT(*) > 1;

-- ---------------------------------------------------------------------
-- 1. lesson：同教练、同车辆、同学员，分别在"同日期同时段"仅允许一条有效预约
-- 使用生成列（status<>4 且 deleted=0 时才参与唯一约束），
-- 避免取消(status=4)或删除后的记录占位导致无法重新预约。
-- 唯一约束兜底 EXACT 时段冲突；重叠但非完全相同的时间窗由 service 层 checkConflict 处理。
-- ---------------------------------------------------------------------
ALTER TABLE lesson
    ADD COLUMN active_slot_key VARCHAR(120)
        GENERATED ALWAYS AS (
            CASE WHEN status <> 4 AND deleted = 0
                 THEN CONCAT_WS('|', coach_id, lesson_date, start_time, end_time)
                 ELSE NULL END
        ) STORED,
    ADD COLUMN active_vehicle_key VARCHAR(120)
        GENERATED ALWAYS AS (
            CASE WHEN vehicle_id IS NOT NULL AND status <> 4 AND deleted = 0
                 THEN CONCAT_WS('|', vehicle_id, lesson_date, start_time, end_time)
                 ELSE NULL END
        ) STORED,
    ADD COLUMN active_student_key VARCHAR(120)
        GENERATED ALWAYS AS (
            CASE WHEN status <> 4 AND deleted = 0
                 THEN CONCAT_WS('|', student_id, lesson_date, start_time, end_time)
                 ELSE NULL END
        ) STORED,
    ADD UNIQUE KEY uk_active_slot (active_slot_key),
    ADD UNIQUE KEY uk_active_vehicle (active_vehicle_key),
    ADD UNIQUE KEY uk_active_student (active_student_key);

-- ---------------------------------------------------------------------
-- 2. exam_enrollment：同一学员对同一考试只能报名一次
-- ---------------------------------------------------------------------
ALTER TABLE exam_enrollment
    ADD UNIQUE KEY uk_student_exam (student_id, exam_id);

-- ---------------------------------------------------------------------
-- 3. check_in：同一学员对同一课时只能签到一次
-- ---------------------------------------------------------------------
ALTER TABLE check_in
    ADD UNIQUE KEY uk_lesson_student (lesson_id, student_id);

-- ---------------------------------------------------------------------
-- 4. registration：同一手机号仅允许一条待审核报名（status=0 且未删除）
-- 使用生成列：已审核/已驳回的历史记录不阻挡新的报名提交。
-- ---------------------------------------------------------------------
ALTER TABLE registration
    ADD COLUMN pending_phone VARCHAR(20)
        GENERATED ALWAYS AS (
            CASE WHEN status = 0 AND deleted = 0 THEN phone ELSE NULL END
        ) STORED,
    ADD UNIQUE KEY uk_pending_phone (pending_phone);