-- 增量迁移：t_message 表新增 chat_prompt 字段
-- 用于开发阶段调试，存储调用LLM时拼装的完整提示词（仅role=2 AI消息）
-- 由配置开关 debug.store-chat-prompt 控制是否写入

ALTER TABLE t_message ADD COLUMN IF NOT EXISTS chat_prompt TEXT;
