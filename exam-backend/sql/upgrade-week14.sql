-- ============================================================
-- 第 14 周升级脚本：给 exam_student 增加切屏次数
-- 适用：已经按第 12/13 周 schema 建过库的环境（新建库直接用 schema.sql 即可）
-- 执行：mysql -uroot -p hxf_exam < sql/upgrade-week14.sql
-- ============================================================
USE `hxf_exam`;

-- 切屏次数：学生端在答题过程中本机累计，交卷时随答卷一次性上报。
-- 允许 NULL：NULL 表示「没有上报过」（第 14 周之前交的卷），与 0（上报了、一次都没切）不同。
-- 已有数据不需要回填。
ALTER TABLE `exam_student`
  ADD COLUMN `switch_count` int DEFAULT NULL
  COMMENT '切屏次数：答题中在本机计数、交卷时上报（第 14 周新增）'
  AFTER `start_time`;
