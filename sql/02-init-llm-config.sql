-- LLM模型配置表初始化脚本
-- 注意：生产环境部署时需要修改API Key

-- 插入智谱AI配置（降为备用配置）
INSERT INTO t_llm_config (
    provider,
    model_name,
    api_key,
    api_url,
    priority,
    max_tokens,
    temperature,
    is_primary,
    is_active,
    created_at,
    updated_at
) VALUES (
    'zhipu',
    'glm-4',
    'your_zhipu_api_key_here',  -- 生产环境需要替换为真实的API Key
    'https://open.bigmodel.cn/api/paas/v4/chat/completions',
    10,  -- 优先级10
    4096,
    0.7,
    false,  -- 降为备用（豆包为主配置）
    true,  -- 激活
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP
);

-- 插入Kimi配置（月之暗面，作为备用）
INSERT INTO t_llm_config (
    provider,
    model_name,
    api_key,
    api_url,
    priority,
    max_tokens,
    temperature,
    is_primary,
    is_active,
    created_at,
    updated_at
) VALUES (
    'kimi',
    'moonshot-v1-8k',
    'your_kimi_api_key_here',  -- 生产环境需要替换为真实的API Key
    'https://api.moonshot.cn/v1/chat/completions',
    20,  -- 优先级20（备用1）
    4096,
    0.7,
    false,  -- 非主配置
    true,   -- 激活
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP
);

-- 插入通义千问配置（阿里云，作为备用）
INSERT INTO t_llm_config (
    provider,
    model_name,
    api_key,
    api_url,
    priority,
    max_tokens,
    temperature,
    is_primary,
    is_active,
    created_at,
    updated_at
) VALUES (
    'qwen',
    'qwen-turbo',
    'your_qwen_api_key_here',  -- 生产环境需要替换为真实的API Key
    'https://dashscope.aliyuncs.com/api/v1/services/aigc/text-generation/generation',
    30,  -- 优先级30（备用2，兜底）
    6144,
    0.7,
    false,  -- 非主配置
    true,   -- 激活
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP
);

-- 插入豆包配置（字节跳动火山方舟，作为主配置）
INSERT INTO t_llm_config (
    provider,
    model_name,
    api_key,
    api_url,
    priority,
    max_tokens,
    temperature,
    is_primary,
    is_active,
    created_at,
    updated_at
) VALUES (
    'doubao',
    'doubao-pro-32k',
    'your_doubao_api_key_here',  -- 生产环境需要替换为真实的API Key
    'https://ark.cn-beijing.volces.com/api/v3/chat/completions',
    5,  -- 优先级5（最高优先级，主配置）
    4096,
    0.7,
    true,  -- 设为主配置
    true,  -- 激活
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP
);

-- 插入豆包Lite配置（用于情绪分析等轻量场景）
INSERT INTO t_llm_config (
    provider,
    model_name,
    api_key,
    api_url,
    priority,
    max_tokens,
    temperature,
    is_primary,
    is_active,
    created_at,
    updated_at
) VALUES (
    'doubao',
    'doubao-lite-32k',
    'your_doubao_api_key_here',  -- 生产环境需要替换为真实的API Key
    'https://ark.cn-beijing.volces.com/api/v3/chat/completions',
    15,  -- 优先级15（情绪分析专用）
    200,
    0.1,
    false,  -- 非主配置
    true,   -- 激活
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP
);
