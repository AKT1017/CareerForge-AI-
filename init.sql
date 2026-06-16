-- ============================================================================
-- CareerForge AI · 完整数据库初始化脚本
-- 适用：MySQL 8.0+ | 引擎：InnoDB | 字符集：utf8mb4
-- ============================================================================

CREATE DATABASE IF NOT EXISTS careerforge
    DEFAULT CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE careerforge;

-- ============================================================================
-- 1. 用户表
-- ============================================================================
-- 主键自增（用户量级可控，单库自增足够）
-- 角色用字符串方便扩展（ADMIN / HR / USER）
DROP TABLE IF EXISTS t_user;
CREATE TABLE t_user (
    id          BIGINT       NOT NULL AUTO_INCREMENT  COMMENT '用户ID（自增主键）',
    username    VARCHAR(64)  NOT NULL                  COMMENT '登录用户名',
    password    VARCHAR(256) NOT NULL                  COMMENT '密码（生产用 BCrypt）',
    role        VARCHAR(32)  NOT NULL DEFAULT 'USER'   COMMENT '角色：ADMIN / HR / USER',
    status      TINYINT      NOT NULL DEFAULT 1        COMMENT '状态：0-禁用 1-启用',
    quota_daily INT          NOT NULL DEFAULT 20        COMMENT '每日 AI 调用配额上限',
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_username (username),
    KEY idx_role (role),
    KEY idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户表 — 认证、角色、配额';

-- ============================================================================
-- 2. 简历表
-- ============================================================================
-- 主键自增，关联 user_id
DROP TABLE IF EXISTS t_resume;
CREATE TABLE t_resume (
    id               BIGINT       NOT NULL AUTO_INCREMENT  COMMENT '简历ID（自增主键）',
    user_id          BIGINT       NOT NULL                  COMMENT '所属用户ID',
    raw_text         MEDIUMTEXT   NULL                      COMMENT '解析后原始文本',
    structured_json  JSON         NULL                      COMMENT '结构化数据：技能、学历、项目经历等',
    file_url         VARCHAR(512) NULL                      COMMENT '原始文件存储路径',
    status           TINYINT      NOT NULL DEFAULT 0        COMMENT '状态：0-待处理 1-处理中 2-完成 3-失败',
    ai_suggestions   JSON         NULL                      COMMENT 'AI 优化建议',
    created_at       TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at       TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_user_id (user_id),
    KEY idx_status (status),
    CONSTRAINT fk_resume_user FOREIGN KEY (user_id) REFERENCES t_user(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='简历表 — 上传、解析、AI 优化';

-- ============================================================================
-- 3. 岗位表
-- ============================================================================
-- 供推荐系统使用的岗位数据
DROP TABLE IF EXISTS t_job;
CREATE TABLE t_job (
    id            BIGINT       NOT NULL AUTO_INCREMENT  COMMENT '岗位ID（自增主键）',
    title         VARCHAR(256) NOT NULL                  COMMENT '岗位名称',
    description   TEXT         NULL                      COMMENT '岗位描述（含 JD）',
    skills_json   JSON         NULL                      COMMENT '技能标签，如 ["Java","Spring","MySQL"]',
    location      VARCHAR(128) NULL                      COMMENT '工作地点',
    salary_range  VARCHAR(64)  NULL                      COMMENT '薪资范围，如 "20K-35K"',
    vector_id     VARCHAR(64)  NULL                      COMMENT 'Milvus 向量 ID（语义搜索用）',
    status        TINYINT      NOT NULL DEFAULT 1        COMMENT '状态：0-下架 1-在招',
    created_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_status (status),
    KEY idx_location (location),
    KEY idx_vector (vector_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='岗位表 — 招聘职位信息、向量索引';

-- ============================================================================
-- 4. 面试会话表
-- ============================================================================
-- 使用雪花算法 ID（分布式环境全局唯一，后续分表方便）
DROP TABLE IF EXISTS t_interview;
CREATE TABLE t_interview (
    id           BIGINT       NOT NULL  COMMENT '面试ID（雪花算法）',
    user_id      BIGINT       NOT NULL                  COMMENT '用户ID',
    jd_text      TEXT         NULL                      COMMENT '岗位 JD 原文（面试上下文）',
    status       VARCHAR(32)  NOT NULL DEFAULT 'PENDING' COMMENT '状态：PENDING/ACTIVE/ENDED/TIMEOUT',
    score_total  DECIMAL(5,2) NULL                      COMMENT '综合评分',
    started_at   TIMESTAMP    NULL                      COMMENT '面试开始时间',
    ended_at     TIMESTAMP    NULL                      COMMENT '面试结束时间',
    created_at   TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    KEY idx_user_id (user_id),
    KEY idx_status (status),
    KEY idx_created_at (created_at),
    CONSTRAINT fk_interview_user FOREIGN KEY (user_id) REFERENCES t_user(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='面试会话表 — 模拟面试主记录';

-- ============================================================================
-- 5. 面试评价明细表（按月分片）
-- ============================================================================
-- 雪花 ID 保证全局唯一；created_at 作为分片键
-- 生产环境按 created_at 月份做分区或分表：t_interview_eval_202601, t_interview_eval_202602 ...
DROP TABLE IF EXISTS t_interview_eval;
CREATE TABLE t_interview_eval (
    id             BIGINT       NOT NULL  COMMENT '评价ID（雪花算法）',
    interview_id   BIGINT       NOT NULL                  COMMENT '面试会话ID',
    question       TEXT         NOT NULL                  COMMENT '面试问题',
    answer_text    TEXT         NULL                      COMMENT '用户回答原文',
    scores_json    JSON         NULL                      COMMENT '三维评分：{"logic":8,"depth":7,"clarity":9}',
    ai_feedback    TEXT         NULL                      COMMENT 'AI 综合评价',
    created_at     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间（分片键）',
    PRIMARY KEY (id, created_at),   -- 分片键作为复合主键一部分
    KEY idx_interview_id (interview_id),
    KEY idx_created_at (created_at),
    CONSTRAINT fk_eval_interview FOREIGN KEY (interview_id) REFERENCES t_interview(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='面试评价明细表 — 每题评价、按月分片';

-- ============================================================================
-- 6. 配额日志表
-- ============================================================================
-- 记录用户每日 AI 功能使用次数
DROP TABLE IF EXISTS t_quota_log;
CREATE TABLE t_quota_log (
    id          BIGINT       NOT NULL AUTO_INCREMENT  COMMENT '日志ID（自增主键）',
    user_id     BIGINT       NOT NULL                  COMMENT '用户ID',
    quota_type  VARCHAR(32)  NOT NULL                  COMMENT '配额类型：resume/interview/rag',
    used_count  INT          NOT NULL DEFAULT 1        COMMENT '本次使用次数',
    date        DATE         NOT NULL                  COMMENT '消费日期',
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '记录时间',
    PRIMARY KEY (id),
    KEY idx_user_date (user_id, date),
    KEY idx_quota_type (quota_type),
    CONSTRAINT fk_quota_user FOREIGN KEY (user_id) REFERENCES t_user(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='配额日志表 — AI 调用次数统计';

-- ============================================================================
-- 7. 对话消息表
-- ============================================================================
-- 保存 AI 面试/问答的完整对话历史
DROP TABLE IF EXISTS t_conversation_message;
CREATE TABLE t_conversation_message (
    id          BIGINT       NOT NULL AUTO_INCREMENT  COMMENT '消息ID（自增主键）',
    session_id  VARCHAR(64)  NOT NULL                  COMMENT '会话标识（关联面试或 RAG 会话）',
    role        VARCHAR(16)  NOT NULL                  COMMENT '角色：user / ai / system',
    content     TEXT         NOT NULL                  COMMENT '消息内容',
    token_count INT          NULL                      COMMENT 'Token 消耗数',
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发送时间',
    PRIMARY KEY (id),
    KEY idx_session_id (session_id),
    KEY idx_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='对话消息表 — 面试 & RAG 历史记录';

-- ============================================================================
-- 8. 知识库分块表
-- ============================================================================
-- 面经/八股文文档经分割后的文本块，关联 Milvus 向量
DROP TABLE IF EXISTS t_knowledge_chunk;
CREATE TABLE t_knowledge_chunk (
    id           BIGINT       NOT NULL AUTO_INCREMENT  COMMENT '分块ID（自增主键）',
    title        VARCHAR(256) NOT NULL                  COMMENT '文档标题',
    chunk_text   MEDIUMTEXT   NOT NULL                  COMMENT '文本块内容',
    vector_id    VARCHAR(64)  NULL                      COMMENT 'Milvus 向量 ID',
    source_file  VARCHAR(512) NULL                      COMMENT '来源文件名',
    chunk_index  INT          NOT NULL DEFAULT 0        COMMENT '块序号（文档内排序）',
    created_at   TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    KEY idx_vector (vector_id),
    KEY idx_source (source_file(128)),
    KEY idx_title (title(64))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='知识库分块表 — RAG 文档检索基础';

-- ============================================================================
-- 9. 测试数据
-- ============================================================================
INSERT INTO t_user (username, password, role, status, quota_daily) VALUES
('admin', 'admin123', 'ADMIN', 1, 100),
('user',  'user123',  'USER',  1, 20);

-- 示例岗位数据
INSERT INTO t_job (title, description, skills_json, location, salary_range) VALUES
('Java 后端开发工程师', '负责微服务架构设计与核心模块开发，参与高并发系统优化',
 '["Java","Spring Boot","MySQL","Redis","RabbitMQ"]', '北京', '25K-45K'),
('前端开发工程师', '负责 Web 端与移动端 H5 页面开发，参与组件库建设',
 '["Vue.js","React","TypeScript","Webpack"]', '上海', '20K-35K'),
('AI 算法工程师', '负责 NLP 模型训练与推理优化，参与 RAG 系统搭建',
 '["Python","PyTorch","LLM","RAG","Milvus"]', '深圳', '30K-55K');
