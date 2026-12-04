-- ============================================================
-- 第 12 周升级脚本：给 exam_student 增加开考时刻
-- 适用：已经按第 11 周 schema 建过库的环境（新建库直接用 schema.sql 即可）
-- 执行：mysql -uroot -p hxf_exam < sql/upgrade-week12.sql
-- ============================================================
USE `hxf_exam`;

-- 开考时刻：学生首次进入答题页时写入；为空表示还没开始答题。
-- 已有数据不需要回填：老考生没有开考记录，交卷接口会提示"请先进入考试再交卷"。
ALTER TABLE `exam_student`
  ADD COLUMN `start_time` datetime DEFAULT NULL
  COMMENT '开考时间：学生首次进入答题页时写入，为空表示还没开始答题（第 12 周新增）'
  AFTER `student_id`;