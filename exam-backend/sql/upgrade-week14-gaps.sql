-- ============================================================
-- 第 14 周剩余缺口补完：
--   1. operation_log 操作日志表（阅卷留痕、关键管理动作审计）
--   2. exam_paper_snapshot 试卷快照表（发布时冻结试卷内容）
-- 适用：已经按第 12/13 周 schema 建过库、且已执行 upgrade-week14.sql 的环境。
-- 执行：mysql -uroot -p hxf_exam < sql/upgrade-week14-gaps.sql
-- 新建库直接使用 schema.sql 即可，无需再执行本文件。
-- ============================================================
USE `hxf_exam`;

CREATE TABLE IF NOT EXISTS `operation_log` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `operator_id` bigint DEFAULT NULL COMMENT '操作人ID',
  `operator_name` varchar(50) DEFAULT NULL COMMENT '操作人姓名/账号',
  `module` varchar(50) NOT NULL COMMENT '功能模块',
  `action` varchar(80) NOT NULL COMMENT '操作动作',
  `target` varchar(300) DEFAULT NULL COMMENT '操作对象/接口',
  `detail` text COMMENT '详情，例如阅卷前后分值变化',
  `ip` varchar(64) DEFAULT NULL COMMENT '来源IP',
  `created_at` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
  PRIMARY KEY (`id`),
  KEY `idx_created_at` (`created_at`),
  KEY `idx_operator` (`operator_id`),
  KEY `idx_module` (`module`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='操作日志/审计表';

CREATE TABLE IF NOT EXISTS `exam_paper_snapshot` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键',
  `exam_id` bigint NOT NULL COMMENT '考试ID',
  `paper_id` bigint NOT NULL COMMENT '来源试卷ID',
  `paper_name` varchar(100) NOT NULL COMMENT '冻结时的试卷名称',
  `total_score` int NOT NULL DEFAULT '0' COMMENT '冻结时总分',
  `question_count` int NOT NULL DEFAULT '0' COMMENT '冻结题目数',
  `questions_json` longtext NOT NULL COMMENT '冻结题目 JSON：题干、选项、答案、解析、分值、顺序',
  `created_at` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '冻结时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_exam_snapshot` (`exam_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='试卷快照表：发布考试时冻结试卷内容';
