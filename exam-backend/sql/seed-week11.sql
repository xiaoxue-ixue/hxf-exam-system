-- ============================================================
-- 第 11 周联调种子数据（可重复执行）
--
-- 用途：为「我的考试」与「进入答题」两条链路提供固定测试数据，
--       让 scripts/verify-api.mjs 的 U1~U12 可以一键复验。
--
-- 执行：
--   mysql -uroot -p --default-character-set=utf8mb4 hxf_exam < seed-week11.sql
--   或在 MySQL 客户端中： source exam-backend01/sql/seed-week11.sql
--
-- 说明：
--   1. 会先删除同名旧数据（含答案记录、成绩、考生关联），再重新插入；
--      同时清理上一版以「W11 」开头的测试数据，避免重复；
--   2. 考试时间使用 NOW() 相对时间，任何一天执行都能得到
--      「已结束 / 进行中 / 待考」三种状态；
--   3. 学生账号：student1 / 123456（STUDENT 角色）。
-- ============================================================
USE `hxf_exam`;
SET NAMES utf8mb4;

-- ------------------------------------------------------------
-- 0. 清理同名旧数据（保证脚本可重复执行）
-- ------------------------------------------------------------
DELETE ar FROM `answer_record` ar
  JOIN `exam` e ON ar.exam_id = e.id
 WHERE e.name LIKE 'W11 %'
    OR e.name IN (
   'Java 基础月考（已结束）',
   'Java 基础月考（进行中）',
   'Java 基础月考（待考）',
   'Java 基础月考（未发布）',
   'Java 基础月考（未分配）'
);

DELETE er FROM `exam_result` er
  JOIN `exam` e ON er.exam_id = e.id
 WHERE e.name LIKE 'W11 %'
    OR e.name IN (
   'Java 基础月考（已结束）',
   'Java 基础月考（进行中）',
   'Java 基础月考（待考）',
   'Java 基础月考（未发布）',
   'Java 基础月考（未分配）'
);

DELETE es FROM `exam_student` es
  JOIN `exam` e ON es.exam_id = e.id
 WHERE e.name LIKE 'W11 %'
    OR e.name IN (
   'Java 基础月考（已结束）',
   'Java 基础月考（进行中）',
   'Java 基础月考（待考）',
   'Java 基础月考（未发布）',
   'Java 基础月考（未分配）'
);

DELETE FROM `exam`
 WHERE name LIKE 'W11 %'
    OR name IN (
   'Java 基础月考（已结束）',
   'Java 基础月考（进行中）',
   'Java 基础月考（待考）',
   'Java 基础月考（未发布）',
   'Java 基础月考（未分配）'
 );

DELETE pq FROM `paper_question` pq
  JOIN `paper` p ON pq.paper_id = p.id
 WHERE p.name LIKE 'W11 %'
    OR p.name = '第11周联调测试卷';

DELETE FROM `paper`
 WHERE name LIKE 'W11 %'
    OR name = '第11周联调测试卷';

DELETE FROM `question`
 WHERE category_id IN (
   SELECT id FROM `question_category` WHERE name = '第11周联调测试分类'
 );

DELETE FROM `question_category` WHERE name = '第11周联调测试分类';

-- ------------------------------------------------------------
-- 1. 测试学生 student1（密码 123456，角色 STUDENT=3）
-- ------------------------------------------------------------
INSERT INTO `sys_user` (`username`, `password`, `real_name`, `status`, `deleted`)
VALUES ('student1', '123456', '测试学生一', 1, 0)
ON DUPLICATE KEY UPDATE
  `password`  = '123456',
  `real_name` = '测试学生一',
  `status`    = 1,
  `deleted`   = 0;

SET @student_id = (SELECT id FROM `sys_user` WHERE username = 'student1');

-- 一个用户只保留学生角色，避免 resolveRole 查到多条角色记录
DELETE FROM `sys_user_role` WHERE user_id = @student_id;
INSERT INTO `sys_user_role` (user_id, role_id) VALUES (@student_id, 3);

-- ------------------------------------------------------------
-- 2. 题目分类 + 6 道题（覆盖 5 种题型，分值合计 40）
-- ------------------------------------------------------------
INSERT INTO `question_category` (`name`, `parent_id`, `sort`)
VALUES ('第11周联调测试分类', 0, 1);
SET @cat_id = LAST_INSERT_ID();

-- 2.1 单选题（5 分）
INSERT INTO `question`
  (`type`, `category_id`, `content`, `options`, `answer`, `analysis`, `difficulty`, `score`, `creator_id`, `deleted`)
VALUES
  (1, @cat_id, 'Java 中用于定义常量的关键字是？',
   '[{"label":"A","text":"const"},{"label":"B","text":"final"},{"label":"C","text":"static"},{"label":"D","text":"readonly"}]',
   'B', 'final 用于声明常量（不可重新赋值）。', 1, 5, 1, 0);
SET @q1 = LAST_INSERT_ID();

-- 2.2 多选题（10 分）
INSERT INTO `question`
  (`type`, `category_id`, `content`, `options`, `answer`, `analysis`, `difficulty`, `score`, `creator_id`, `deleted`)
VALUES
  (2, @cat_id, '以下哪些是 Java 的访问修饰符？',
   '[{"label":"A","text":"public"},{"label":"B","text":"private"},{"label":"C","text":"protected"},{"label":"D","text":"default"}]',
   'A,B,C', 'public / private / protected 是访问修饰符；default 不是关键字。', 1, 10, 1, 0);
SET @q2 = LAST_INSERT_ID();

-- 2.3 判断题（5 分，options 为空，答案 A=对 / B=错）
INSERT INTO `question`
  (`type`, `category_id`, `content`, `options`, `answer`, `analysis`, `difficulty`, `score`, `creator_id`, `deleted`)
VALUES
  (3, @cat_id, 'Java 中 String 是不可变对象。',
   NULL, 'A', 'String 内部字符数组被 final 修饰，内容不可变。', 1, 5, 1, 0);
SET @q3 = LAST_INSERT_ID();

-- 2.4 填空题（5 分）
INSERT INTO `question`
  (`type`, `category_id`, `content`, `options`, `answer`, `analysis`, `difficulty`, `score`, `creator_id`, `deleted`)
VALUES
  (4, @cat_id, 'Java 中用于继承父类的关键字是 ______。',
   NULL, 'extends', '类继承使用 extends。', 1, 5, 1, 0);
SET @q4 = LAST_INSERT_ID();

-- 2.5 简答题（10 分）
INSERT INTO `question`
  (`type`, `category_id`, `content`, `options`, `answer`, `analysis`, `difficulty`, `score`, `creator_id`, `deleted`)
VALUES
  (5, @cat_id, '简述面向对象的三大特征。',
   NULL, '封装、继承、多态。', '封装隐藏实现细节；继承复用父类；多态同一调用表现不同行为。', 2, 10, 1, 0);
SET @q5 = LAST_INSERT_ID();

-- 2.6 单选题（5 分，凑满 6 题 / 40 分）
INSERT INTO `question`
  (`type`, `category_id`, `content`, `options`, `answer`, `analysis`, `difficulty`, `score`, `creator_id`, `deleted`)
VALUES
  (1, @cat_id, 'Java 中 int 类型占用多少个字节？',
   '[{"label":"A","text":"2"},{"label":"B","text":"4"},{"label":"C","text":"8"},{"label":"D","text":"16"}]',
   'B', 'Java 的 int 固定为 4 字节（32 位）。', 1, 5, 1, 0);
SET @q6 = LAST_INSERT_ID();

-- ------------------------------------------------------------
-- 3. 试卷「第11周联调测试卷」（总分 40 / 时长 60）
-- ------------------------------------------------------------
INSERT INTO `paper` (`name`, `total_score`, `duration`, `creator_id`, `deleted`)
VALUES ('第11周联调测试卷', 40, 60, 1, 0);
SET @paper_id = LAST_INSERT_ID();

INSERT INTO `paper_question` (`paper_id`, `question_id`, `seq`, `score`) VALUES
  (@paper_id, @q1, 1, 5),
  (@paper_id, @q2, 2, 10),
  (@paper_id, @q3, 3, 5),
  (@paper_id, @q4, 4, 5),
  (@paper_id, @q5, 5, 10),
  (@paper_id, @q6, 6, 5);

-- ------------------------------------------------------------
-- 4. 5 场考试：3 场已发布（已结束 / 进行中 / 待考）
--              + 1 场未发布 + 1 场已发布但未分配给 student1
-- ------------------------------------------------------------
INSERT INTO `exam`
  (`paper_id`, `name`, `start_time`, `end_time`, `duration`, `pass_score`, `status`, `creator_id`)
VALUES
  (@paper_id, 'Java 基础月考（已结束）',
   DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY), 60, 24, 1, 1),
  (@paper_id, 'Java 基础月考（进行中）',
   DATE_SUB(NOW(), INTERVAL 30 MINUTE), DATE_ADD(NOW(), INTERVAL 30 MINUTE), 60, 24, 1, 1),
  (@paper_id, 'Java 基础月考（待考）',
   DATE_ADD(NOW(), INTERVAL 1 DAY), DATE_ADD(NOW(), INTERVAL 2 DAY), 60, 24, 1, 1),
  (@paper_id, 'Java 基础月考（未发布）',
   DATE_ADD(NOW(), INTERVAL 3 DAY), DATE_ADD(NOW(), INTERVAL 4 DAY), 60, 24, 0, 1),
  (@paper_id, 'Java 基础月考（未分配）',
   DATE_SUB(NOW(), INTERVAL 30 MINUTE), DATE_ADD(NOW(), INTERVAL 60 MINUTE), 60, 24, 1, 1);

-- ------------------------------------------------------------
-- 5. 把 3 场已发布考试分配给 student1（未发布 / 未分配两场不分配）
-- ------------------------------------------------------------
INSERT INTO `exam_student` (`exam_id`, `student_id`)
SELECT e.id, @student_id
  FROM `exam` e
 WHERE e.name IN (
   'Java 基础月考（已结束）',
   'Java 基础月考（进行中）',
   'Java 基础月考（待考）'
 );

-- ------------------------------------------------------------
-- 6. 自检：执行完应看到这些结果
-- ------------------------------------------------------------
SELECT 'student1' AS item, @student_id AS value, 'STUDENT 角色' AS note;

SELECT type, COUNT(*) AS cnt
  FROM `question`
 WHERE category_id = @cat_id
 GROUP BY type
 ORDER BY type;

SELECT p.id, p.name, p.total_score, COUNT(pq.id) AS questions
  FROM `paper` p
  LEFT JOIN `paper_question` pq ON pq.paper_id = p.id
 WHERE p.name = '第11周联调测试卷'
 GROUP BY p.id, p.name, p.total_score;

SELECT e.id, e.name, e.status, e.start_time, e.end_time,
       CASE WHEN NOW() < e.start_time THEN '待考'
            WHEN NOW() > e.end_time   THEN '已结束'
            ELSE '进行中' END AS expect_status
  FROM `exam` e
 WHERE e.name LIKE 'Java 基础月考%'
 ORDER BY e.start_time;

SELECT student_id, COUNT(*) AS assigned_exams
  FROM `exam_student`
 WHERE student_id = @student_id
 GROUP BY student_id;