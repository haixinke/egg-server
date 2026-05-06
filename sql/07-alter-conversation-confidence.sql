-- 为conversation表添加情绪置信度字段
-- 用于存储异步LLM情绪分析的原始置信度，确保AI成长计算准确

ALTER TABLE t_conversation
ADD COLUMN IF NOT EXISTS latest_emotion_confidence DECIMAL(4,3);

-- 为已有数据设置默认值（基于历史数据质量预估）
UPDATE t_conversation
SET latest_emotion_confidence = 0.7
WHERE latest_emotion_confidence IS NULL
  AND latest_emotion_type IS NOT NULL;
