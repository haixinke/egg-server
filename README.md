# AI情感陪伴产品

> 结合中国周易八字和现代AI技术的智能情感陪伴平台

[![Java](https://img.shields.io/badge/Java-17-orange.svg)](https://openjdk.org/projects/jdk/17/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.1-green.svg)](https://spring.io/projects/spring-boot)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-15-blue.svg)](https://www.postgresql.org/)
[![License](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

## 🌟 项目简介

AI情感陪伴产品是一个创新的智能陪伴平台，每个用户拥有专属的AI伙伴。该AI根据激活时的八字五行形成独特的初始性格，并在长期陪伴中根据用户的性格和聊天内容自我学习和成长。

**核心理念**：像一个非常懂你的睿智老朋友 - 既有深度思考，又温暖幽默

**架构选型**：模块化单体（MVP阶段快速交付，预留微服务拆分空间）

## ✨ 核心特色

### 🎯 八字五行性格系统
- 根据AI激活时间计算八字五行（金木水火土）
- 每个AI有独立的性格参数（理性、共情、幽默）
- 不同五行有不同的说话风格和特质

### 🌱 AI成长机制
- **隐式成长**：AI性格随对话动态变化（持久化存储）
- **成长引擎**：每次对话后微调性格参数
- **成长记录**：记录AI成长的里程碑

### 🧠 双层记忆系统
- **结构化记忆**：提取实体-关系三元组，支持快速检索
- **向量搜索**：pgvector + hnsw索引（高精度，无需数据量门槛）
- **全量对话历史**：用于深度理解和未来模型蒸馏
- **冷热分离**：最近3个月热数据，历史数据使用PostgreSQL原生分区表（按季度）

### 💡 智能提示词构建
- 动态组合：系统提示词 + AI性格 + 记忆上下文 + 知识库 + 对话历史
- 情绪适配：根据用户情绪动态调整AI回复风格
- 知识注入：融合情感心理学、生活哲学、八字知识

## 🛠 技术栈

### 后端
- **Java 17** - 编程语言
- **Spring Boot 3.1** - 应用框架
- **PostgreSQL 15** - 主数据库（支持pgvector向量扩展）
- **Redis 7.0** - 缓存和会话存储
- **Spring Security** - 安全认证
- **MyBatis-Plus** - 数据访问层

### 前端
- **Vue.js 3** - Web前端框架
- **微信小程序** - 移动端（原生开发）

### AI/ML
- **多模型适配** - 支持Claude、OpenAI、智谱AI等（配置在数据库，支持动态切换）
- **向量服务** - 智谱AI Embedding（数据不出境）
- **向量搜索** - pgvector + hnsw索引 + 余弦相似度
- **情绪识别** - 基于LLM的情绪分析

## 📁 项目结构

```
ai-companion/
├── ai-companion-api/              # 表现层
│   ├── controller/                # REST API控制器
│   ├── websocket/                 # WebSocket处理器
│   └── dto/                      # 数据传输对象
├── ai-companion-application/      # 应用层
│   ├── service/                   # 业务服务
│   └── facade/                    # 门面服务
├── ai-companion-domain/           # 领域层
│   ├── model/                     # 领域实体
│   ├── repository/                # 仓储接口
│   └── service/                   # 领域服务
├── ai-companion-infrastructure/   # 基础设施层
│   ├── repository/                # 数据访问实现
│   ├── config/                    # 配置类
│   ├── adapter/                   # 外部适配器（LLM、微信等）
│   └── util/                      # 工具类
├── docs/                          # 项目文档
│   ├── superpowers/specs/         # 架构设计文档
│   └── ai-companion-architecture/ # 技术架构文档
└── CLAUDE.md                      # 项目上下文文件
```

## 🚀 快速开始

### 环境要求

- JDK 17+
- Maven 3.6+
- PostgreSQL 15+
- Redis 7.0+
- Node.js 16+ (前端开发)

### 后端启动

```bash
# 1. 克隆项目
git clone https://github.com/haixinke/ai-companion.git
cd ai-companion

# 2. 配置数据库
createdb ai_companion
psql ai_companion < sql/schema.sql  # 见SQL脚本

# 3. 配置Redis
redis-server

# 4. 配置环境变量
cp .env.example .env
# 编辑.env文件，配置数据库、微信、LLM API密钥等

# 5. 启动应用
mvn spring-boot:run
```

### 前端启动

```bash
# Web端
cd web-frontend
npm install
npm run dev

# 微信小程序
# 使用微信开发者工具打开 mini-program 目录
```

## 📖 文档

- [完整架构设计文档 v2.0](docs/superpowers/specs/2026-03-23-ai-companion-mvp-architecture-v2.md) - 详细的架构设计和技术方案
- [项目上下文](CLAUDE.md) - 开发时的重要参考信息
- [Java技术栈架构](ai-companion-architecture/phase4-final/final-solution-java.md) - 云端架构技术方案

## ⚡ 性能指标

### 对话响应时间
- **P50**: <1.5秒
- **P95**: <2.5秒
- **P99**: <3秒（异步化设计）

### 架构优化
- 对话主链路异步化（同步：情绪分析→检索→LLM，异步：记忆提取→AI成长）
- AI性格存储：数据库为主，Redis为缓存（数据一致性优先）
- 消息存储：PostgreSQL原生分区表（按季度自动路由）

### 架构演进路径
- **MVP阶段**：模块化单体（快速交付，便于迭代）
- **增长阶段**（用户数>5万）：按业务域拆分微服务
  - chat-service（对话核心）
  - ai-service（AI成长和性格）
  - memory-service（记忆系统）
  - user-service（用户管理）
- **大规模阶段**（向量数据>10万）：迁移到Milvus专用向量数据库

## 🎯 MVP功能范围

### ✅ 已包含
- 文字聊天（实时 + 流式）
- AI八字性格初始化
- AI自我学习和成长
- 对话历史查询
- 结构化记忆 + 全量对话历史
- 微信小程序 + Web端
- 微信登录

### 🔄 后续迭代
- 语音消息/通话（接口已预留）
- 多个AI宠物
- AI社交功能
- 付费订阅
- LLM成本控制和配额管理（MVP阶段免费使用）

## 📅 开发计划

| 阶段 | 时间 | 内容 |
|------|------|------|
| 第1-2周 | 基础搭建 | 项目初始化、数据库设计 |
| 第3-4周 | 核心功能 | 用户、AI宠物、对话模块、LLM适配 |
| 第5-6周 | 高级功能 | 记忆系统、知识库、提示词构建、AI成长 |
| 第7周 | 前后端联调 | API联调、WebSocket实时通信 |
| 第8周 | 测试优化 | 单元测试、性能优化、MVP上线 |

## 🔒 安全与合规

### 数据安全
- ✅ 数据存储在中国境内
- ✅ 内容审核（阿里云内容安全）
- ✅ API密钥加密（AES-256-GCM）
- ✅ 传输加密（HTTPS/WSS）
- ✅ 用户数据匿名化处理

### 认证授权
- ✅ JWT双端适配
  - Web端：HttpOnly Cookie（防止XSS）
  - 小程序端：Authorization Bearer
- ✅ 微信登录（小程序一键 + Web扫码）

### 消息可靠性
- ✅ 消息幂等性设计（客户端生成唯一messageId）
- ✅ 用户输入内容审核

## 🤝 贡献

欢迎贡献代码、提出建议或报告问题！

1. Fork 本仓库
2. 创建特性分支 (`git checkout -b feature/AmazingFeature`)
3. 提交更改 (`git commit -m 'Add some AmazingFeature'`)
4. 推送到分支 (`git push origin feature/AmazingFeature`)
5. 开启 Pull Request

## 📄 许可证

本项目采用 MIT 许可证 - 详见 [LICENSE](LICENSE) 文件

## 📮 联系方式

如有问题或建议，请通过以下方式联系：

- 提交 Issue
- 发送邮件至项目维护者

---

⭐ 如果这个项目对您有帮助，请给我们一个Star！
