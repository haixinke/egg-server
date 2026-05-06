# OpenSpec + Superpowers + Everything-claude-code 协同工作指南

**文档版本**: v1.0
**创建日期**: 2026-03-26
**适用项目**: AI情感陪伴产品

---

## 目录

1. [概述](#1-概述)
2. [三者定位与关系](#2-三者定位与关系)
3. [协同工作流程](#3-协同工作流程)
4. [实际使用示例](#4-实际使用示例)
5. [目录结构整合](#5-目录结构整合)
6. [配置说明](#6-配置说明)
7. [最佳实践](#7-最佳实践)
8. [常用命令](#8-常用命令)
9. [故障排查](#9-故障排查)

---

## 1. 概述

本项目使用三个强大的工具来提升 AI 辅助开发的效率和质量：

| 工具 | 类型 | 核心价值 |
|------|------|---------|
| **OpenSpec** | 规范驱动开发工具 | 确保 AI 和你对"做什么"达成一致 |
| **Superpowers** | 开发流程技能集 | 提供标准化的开发工作流和最佳实践 |
| **Everything-claude-code** | 技术栈知识库 | 提供具体技术栈的深度知识和代码模式 |

三者协同工作，形成 **规范 → 流程 → 知识** 的完整开发闭环。

---

## 2. 三者定位与关系

### 2.1 核心定位

```
┌─────────────────────────────────────────────────────────────┐
│  OpenSpec (规范管理层)                                       │
│  ─────────────────────                                       │
│  - 管理 specs/ (产品需求、架构设计、API 规范)               │
│  - 管理 changes/ (变更提案、实施记录)                       │
│  - 确保项目规格清晰、可追溯                                 │
│  - 让 AI 理解项目目标和约束                                 │
└──────────────────┬──────────────────────────────────────────┘
                   ↓ 确定了要做什么
┌─────────────────────────────────────────────────────────────┐
│  Superpowers (开发流程层)                                    │
│  ────────────────────                                        │
│  - brainstorming: 头脑风暴、方案选择                         │
│  - writing-plans: 编写实现计划                              │
│  - tdd: 测试驱动开发                                        │
│  - code-review: 代码审查                                    │
│  - systematic-debugging: 系统化调试                         │
└──────────────────┬──────────────────────────────────────────┘
                   ↓ 需要具体实现
┌─────────────────────────────────────────────────────────────┐
│  Everything-claude-code (技术知识层)                         │
│  ─────────────────────────────────                          │
│  - springboot-patterns: Spring Boot 最佳实践               │
│  - postgres-patterns: PostgreSQL 优化                      │
│  - jpa-patterns: JPA/Hibernate 模式                         │
│  - coding-standards: 通用编码规范                           │
│  - tdd-workflow: TDD 工作流                                 │
└─────────────────────────────────────────────────────────────┘
```

### 2.2 关键区别

| 维度 | OpenSpec | Superpowers | Everything-claude-code |
|------|----------|-------------|------------------------|
| **作用域** | 项目级规范 | 开发流程 | 技术栈知识 |
| **关注点** | 做什么 (What) | 怎么做 (How) | 用什么做 (What tools) |
| **输出物** | specs/*.md | 任务计划、测试 | 代码实现 |
| **使用时机** | 功能规划阶段 | 开发执行阶段 | 编码阶段 |
| **持久化** | 文档目录 | .claude/skills/ | .claude/.agents/skills/ |

### 2.3 协同关系

```
                    用户需求
                       ↓
        ┌──────────────┴──────────────┐
        │                             │
   OpenSpec 管理需求              Superpowers 执行流程
   (specs/prd.md)                 (brainstorming → planning)
        │                             │
        └──────────────┬──────────────┘
                       ↓
            Everything-claude-code 提供技术知识
            (springboot-patterns, postgres-patterns, ...)
                       ↓
                    高质量代码实现
```

---

## 3. 协同工作流程

### 3.1 完整开发流程

#### 阶段 1: 规划阶段 (OpenSpec 为主)

```
1. 创建/更新需求文档
   ├─ specs/prd.md (产品需求文档)
   ├─ specs/architecture.md (架构设计文档)
   └─ specs/api-design.md (API 规范文档)

2. 创建变更提案
   └─ changes/2026-03-26-ai-growth-engine.md
```

**AI 理解的内容**：
- 项目目标是什么
- 技术选型是什么
- 有哪些约束条件
- 当前要实现什么功能

#### 阶段 2: 设计阶段 (Superpowers 为主)

```
1. 头脑风暴 (superpowers:brainstorming)
   └─ AI 分析需求、评估方案、考虑架构影响

2. 编写实现计划 (superpowers:writing-plans)
   └─ 创建详细的实施计划和任务清单
```

**AI 执行的动作**：
- 分析技术可行性
- 识别潜在风险
- 制定实施方案
- 创建任务列表

#### 阶段 3: 实施阶段 (Everything-claude-code 为主)

```
1. TDD 开发 (superpowers:tdd-workflow)
   ├─ 编写测试
   ├─ 实现功能
   └─ 验证覆盖率

2. 技术栈指导 (everything-claude-code)
   ├─ springboot-patterns (Service 层设计)
   ├─ postgres-patterns (数据库优化)
   ├─ coding-standards (代码风格)
   └─ jpa-patterns (实体持久化)
```

**AI 生成的代码**：
- 符合技术栈最佳实践
- 遵循项目编码规范
- 包含完整的测试覆盖
- 具备良好的可维护性

#### 阶段 4: 审查阶段 (Code Review)

```
1. 代码审查 (superpowers:code-review)
   └─ 检查代码质量、安全性、性能

2. 更新文档 (OpenSpec)
   └─ 记录实施结果到 changes/
```

### 3.2 工作流程图

```
┌──────────────────────────────────────────────────────────────┐
│ 1. OpenSpec: 创建规格文档                                     │
│    specs/prd.md → specs/architecture.md → specs/api-design.md│
└────────────────────────┬─────────────────────────────────────┘
                         ↓
┌──────────────────────────────────────────────────────────────┐
│ 2. Superpowers: 执行开发流程                                  │
│    brainstorming → writing-plans → tdd-workflow              │
└────────────────────────┬─────────────────────────────────────┘
                         ↓
┌──────────────────────────────────────────────────────────────┐
│ 3. Everything-claude-code: 提供技术深度                       │
│    springboot-patterns + postgres-patterns + coding-standards │
└────────────────────────┬─────────────────────────────────────┘
                         ↓
                    高质量代码实现
                         ↓
┌──────────────────────────────────────────────────────────────┐
│ 4. Code Review + 文档更新                                     │
│    code-review → changes/2026-03-26-feature.md               │
└──────────────────────────────────────────────────────────────┘
```

---

## 4. 实际使用示例

### 4.1 示例 1: 实现新功能

**场景**: 实现 AI 成长引擎功能

#### 步骤 1: 使用 OpenSpec 定义规格

```bash
# 创建规格文档
cat > specs/ai-growth-engine.md << 'EOF'
# AI 成长引擎功能规格

## 功能目标
让 AI 性格随对话动态成长并持久化到数据库

## 核心需求
1. 事件驱动架构，不阻塞主对话流程
2. 基于用户情绪和对话内容动态调整性格参数
3. 性格变化持久化到数据库
4. 支持 Cache-Aside 缓存模式

## 技术约束
- P99 < 3秒
- 性格参数范围 0-1
- 每次调整幅度 0.01-0.02
EOF
```

#### 步骤 2: 与 AI 对话开始开发

```
你: "实现 AI 成长引擎功能，包括性格参数动态调整"

Claude 的执行流程：

1. 自动检测到这是新功能实现
   → 调用 superpowers:brainstorming 头脑风暴

2. 分析需求和方案
   → 调用 superpowers:writing-plans 编写实现计划

3. 开始编码
   → 调用 superpowers:tdd-workflow 执行 TDD 开发
   → 自动参考:
     * springboot-patterns (Service 层设计)
     * postgres-patterns (数据存储优化)
     * coding-standards (代码风格)
     * jpa-patterns (实体持久化)

4. 完成后自动审查
   → 调用 code-review 检查代码质量
```

#### 步骤 3: 记录变更

```bash
# 创建变更记录
cat > changes/2026-03-26-ai-growth-engine.md << 'EOF'
# AI 成长引擎实施记录

## 变更类型
feat: 新增功能

## 实施内容
- 创建 DialogueCompletedEvent 事件
- 实现 GrowthEngine 核心逻辑
- 配置异步事件监听器
- 添加乐观锁并发控制

## 技术要点
- 使用 @Async 异步处理
- 使用 @TransactionalEventListener 保证事务
- Cache-Aside 缓存模式
- Clamp 机制约束参数范围

## 测试覆盖
- 单元测试: 11 个测试用例
- 集成测试: 6 个测试场景

## 验收结果
✅ P99 < 3秒
✅ 性格参数正确持久化
✅ 缓存一致性验证通过
EOF
```

### 4.2 示例 2: 调试问题

**场景**: AI 性格参数更新后没有持久化到数据库

```
你: "AI 性格参数更新后没有持久化到数据库"

Claude 的执行流程：

1. 使用 superpowers:systematic-debugging
   ├─ 定位问题根因 (缓存未失效?)
   ├─ 分析调用链路 (Service → Repository → DB)
   └─ 验证假设 (检查 Redis 缓存)

2. 参考 Everything-claude-code:
   ├─ jpa-patterns (实体持久化)
   ├─ springboot-patterns (事务管理)
   └─ coding-standards (错误处理)

3. 提供解决方案
   └─ 代码修复 + 测试验证
```

### 4.3 示例 3: 架构设计

**场景**: 设计记忆系统架构

```
你: "设计记忆系统的数据库架构，支持向量搜索"

Claude 的执行流程：

1. 调用 superpowers:brainstorming
   ├─ 分析需求 (语义搜索 + 关键词搜索)
   ├─ 评估方案 (pgvector vs Milvus)
   └─ 考虑演进路径 (MVP → 大规模)

2. 参考 Everything-claude-code:
   ├─ postgres-patterns (pgvector 扩展)
   ├─ database-migrations (分区表设计)
   └─ coding-standards (数据访问层设计)

3. 输出设计文档
   └─ specs/memory-system-architecture.md
```

---

## 5. 目录结构整合

### 5.1 完整项目结构

```
ai-companion/
├── specs/                                    # OpenSpec 管理的规格文档
│   ├── prd.md                                # 产品需求文档
│   ├── architecture.md                       # 架构设计文档
│   ├── api-design.md                         # API 规范文档
│   ├── ai-growth-engine.md                   # AI 成长引擎规格
│   └── memory-system.md                      # 记忆系统规格
│
├── changes/                                  # OpenSpec 管理的变更记录
│   ├── 2026-03-26-ai-growth-engine.md        # AI 成长引擎实施记录
│   ├── 2026-03-25-emotion-analysis.md        # 情绪分析实施记录
│   └── 2026-03-24-message-service.md         # 消息服务实施记录
│
├── docs/                                     # 项目文档 (保留现有结构)
│   ├── superpowers/specs/                    # 已有的架构规格文档
│   │   └── 2026-03-23-ai-companion-mvp-architecture-v2.md
│   ├── planning/                             # 项目规划
│   │   └── task-list.md
│   ├── completion-summaries/                 # 完成总结
│   │   └── 2026-03-25-ai-growth-engine-completion.md
│   └── tools-integration-guide.md            # 本文档
│
├── ai-companion-backend/                     # 后端代码
│   ├── api/                                  # API 模块
│   ├── application/                          # 应用层
│   ├── domain/                               # 领域层
│   └── infrastructure/                       # 基础设施层
│
└── .claude/                                  # Claude Code 配置
    ├── skills/                               # 用户自定义 skills
    │   └── (symlinks to .agents/skills)
    │
    └── .agents/skills/                       # Superpowers + Everything-claude-code
        ├── superpowers/                      # Superpowers skills
        │   ├── brainstorming.md              # 头脑风暴
        │   ├── writing-plans.md              # 编写计划
        │   ├── tdd-workflow.md               # TDD 工作流
        │   ├── code-review.md                # 代码审查
        │   ├── systematic-debugging.md       # 系统化调试
        │   └── ...
        │
        └── everything-claude-code/           # Everything-claude-code skills
            ├── springboot-patterns.md        # Spring Boot 最佳实践
            ├── postgres-patterns.md          # PostgreSQL 优化
            ├── jpa-patterns.md               # JPA/Hibernate 模式
            ├── coding-standards.md           # 通用编码规范
            ├── tdd-workflow.md               # TDD 工作流
            └── ...
```

### 5.2 文档层次关系

```
OpenSpec 规格文档 (specs/)
    ↓ 确定需求和架构
    ↓
详细设计文档 (docs/superpowers/specs/)
    ↓ 详细的技术设计
    ↓
实施记录 (changes/)
    ↓ 记录实施过程
    ↓
完成总结 (docs/completion-summaries/)
    ↓ 总结和回顾
    ↓
代码实现 (ai-companion-backend/)
```

---

## 6. 配置说明

### 6.1 OpenSpec 配置

#### 安装
```bash
# 全局安装 OpenSpec
npm install -g @fission-ai/openspec@latest

# 验证安装
openspec --version
```

#### 初始化项目
```bash
# 在项目根目录
cd ai-companion
openspec init
```

#### 目录结构
```bash
specs/          # 规格文档目录
changes/        # 变更记录目录
```

### 6.2 Superpowers 配置

#### 插件配置 (`~/.claude/settings.json`)

```json
{
  "enabledPlugins": {
    "superpowers@claude-plugins-official": true
  },
  "extraKnownMarketplaces": {
    "superpowers-marketplace": {
      "source": {
        "source": "github",
        "repo": "obra/superpowers-marketplace"
      }
    }
  }
}
```

#### Skills 位置
```
~/.claude/.agents/skills/superpowers/
├── brainstorming.md
├── writing-plans.md
├── tdd-workflow.md
├── code-review.md
├── systematic-debugging.md
└── ...
```

### 6.3 Everything-claude-code 配置

#### 插件配置 (`~/.claude/settings.json`)

```json
{
  "enabledPlugins": {
    "everything-claude-code@everything-claude-code": true
  },
  "extraKnownMarketplaces": {
    "everything-claude-code": {
      "source": {
        "source": "github",
        "repo": "affaan-m/everything-claude-code"
      }
    }
  }
}
```

#### Skills 位置
```
~/.claude/.agents/skills/everything-claude-code/
├── springboot-patterns.md
├── postgres-patterns.md
├── jpa-patterns.md
├── coding-standards.md
└── ...
```

### 6.4 完整配置示例

```json
{
  "enabledPlugins": {
    "superpowers@claude-plugins-official": true,
    "everything-claude-code@everything-claude-code": true,
    "claude-hud@claude-hud": true
  },
  "extraKnownMarketplaces": {
    "superpowers-marketplace": {
      "source": {
        "source": "github",
        "repo": "obra/superpowers-marketplace"
      }
    },
    "everything-claude-code": {
      "source": {
        "source": "github",
        "repo": "affaan-m/everything-claude-code"
      }
    },
    "claude-hud": {
      "source": {
        "source": "github",
        "repo": "jarrodwatts/claude-hud"
      }
    }
  },
  "tool_permissions": {
    "agent_management": {
      "spawn_teammates": "auto_approve",
      "allowed_subagent_types": [
        "general-purpose",
        "weixin-frontend-dev",
        "weixin-cloud-backend"
      ]
    }
  }
}
```

---

## 7. 最佳实践

### 7.1 规划阶段 (OpenSpec)

#### ✅ 推荐做法

1. **在 specs/ 中创建详细的规格文档**
   ```bash
   specs/
   ├── prd.md                    # 产品需求
   ├── architecture.md           # 架构设计
   ├── api-design.md             # API 规范
   ├── ai-growth-engine.md       # 功能规格
   └── memory-system.md          # 功能规格
   ```

2. **规格文档包含核心内容**
   - 功能目标
   - 核心需求
   - 技术约束
   - 验收标准

3. **维护变更历史**
   ```bash
   changes/
   ├── 2026-03-26-ai-growth-engine.md
   ├── 2026-03-25-emotion-analysis.md
   └── 2026-03-24-message-service.md
   ```

#### ❌ 避免做法

- 不要跳过规格文档直接编码
- 不要让规格文档与实际代码脱节
- 不要忘记记录变更历史

### 7.2 开发阶段 (Superpowers)

#### ✅ 推荐做法

1. **新功能实现**
   ```
   开始 → brainstorming → writing-plans → tdd-workflow → code-review
   ```

2. **Bug 修复**
   ```
   开始 → systematic-debugging → tdd-workflow → code-review
   ```

3. **架构设计**
   ```
   开始 → brainstorming → writing-plans → (可选：architect skill)
   ```

#### ❌ 避免做法

- 不要跳过规划直接编码 (除非是极小的修改)
- 不要忽略测试驱动开发
- 不要跳过代码审查环节

### 7.3 编码阶段 (Everything-claude-code)

#### ✅ 推荐做法

1. **Spring Boot 开发**
   - 参考 `springboot-patterns.md`
   - 使用标准分层架构
   - 遵循 Service 最佳实践

2. **数据库操作**
   - 参考 `postgres-patterns.md`
   - 参考 `jpa-patterns.md`
   - 使用事务和连接池

3. **通用编码**
   - 参考 `coding-standards.md`
   - 遵循不可变性原则
   - 保持小文件、高内聚

#### ❌ 避免做法

- 不要硬编码配置
- 不要忽略错误处理
- 不要编写过大的文件 (>800 行)

### 7.4 协同工作建议

1. **保持文档同步**
   - 规格文档 (specs/) 反映最新需求
   - 变更记录 (changes/) 记录实施细节
   - 完成总结 (docs/completion-summaries/) 回顾成果

2. **使用 AI 技能自动触发**
   - Claude 会自动检测任务类型
   - 自动调用合适的 skill
   - 无需手动指定

3. **信任但验证**
   - AI 生成的代码需要 code-review
   - 测试覆盖率需要验证
   - 性能指标需要监控

---

## 8. 常用命令

### 8.1 OpenSpec 命令

```bash
# 初始化项目
openspec init

# 查看版本
openspec --version

# 查看帮助
openspec --help

# 创建变更提案
openspec propose "变更描述"

# 查看项目状态
openspec status
```

### 8.2 Claude Code 命令

```bash
# 查看已安装的插件
ls ~/.claude/plugins/

# 更新插件
claude-code plugin update

# 查看已安装的 skills
ls ~/.claude/.agents/skills/

# 查看配置
cat ~/.claude/settings.json
```

### 8.3 项目管理命令

```bash
# 查看规格文档
ls specs/

# 查看变更记录
ls changes/

# 创建新的规格文档
cat > specs/new-feature.md << 'EOF'
# 新功能规格
...
EOF

# 创建新的变更记录
cat > changes/$(date +%Y-%m-%d)-feature-name.md << 'EOF'
# 功能实施记录
...
EOF
```

---

## 9. 故障排查

### 9.1 OpenSpec 相关问题

#### 问题 1: openspec init 失败

**症状**: 权限错误或目录创建失败

**解决方案**:
```bash
# 手动创建目录
mkdir -p specs changes

# 验证目录权限
ls -la | grep -E "specs|changes"
```

#### 问题 2: specs/ 或 changes/ 目录为空

**症状**: 初始化后目录为空

**解决方案**:
```bash
# 手动创建规格文档模板
cat > specs/prd.md << 'EOF'
# 产品需求文档

## 功能目标

## 核心需求

## 技术约束

## 验收标准
EOF
```

### 9.2 Superpowers 相关问题

#### 问题 1: Skills 没有自动触发

**症状**: Claude 没有自动调用相关 skill

**解决方案**:
```bash
# 检查插件配置
cat ~/.claude/settings.json | grep -A 5 "enabledPlugins"

# 确认 superpowers 已启用
"superpowers@claude-plugins-official": true
```

#### 问题 2: 找不到特定 skill

**症状**: "I don't have access to a skill called xxx"

**解决方案**:
```bash
# 检查 skill 是否存在
ls ~/.claude/.agents/skills/superpowers/

# 更新插件
claude-code plugin update
```

### 9.3 Everything-claude-code 相关问题

#### 问题 1: 技术栈模式不准确

**症状**: AI 生成的代码不符合项目规范

**解决方案**:
1. 在 CLAUDE.md 中明确定义技术栈
2. 在 specs/architecture.md 中详细说明技术选型
3. 提供具体的代码示例

#### 问题 2: 缺少特定技术栈的 skill

**症状**: 项目使用的技术栈没有对应的 skill

**解决方案**:
```bash
# 查看可用的 skills
ls ~/.claude/.agents/skills/everything-claude-code/

# 或者使用 docs-lookup skill 获取最新文档
```

### 9.4 性能问题

#### 问题 1: AI 响应慢

**可能原因**:
- 上下文太长
- Skills 加载时间
- 网络延迟

**解决方案**:
```bash
# 清理会话历史
/clear

# 查看上下文预算
/context-budget

# 使用更简洁的提示词
```

#### 问题 2: 内存占用高

**可能原因**:
- Skills 文件太多
- 会话历史太长

**解决方案**:
```bash
# 定期清理旧会话
rm -rf ~/.claude/sessions/old-*

# 压缩上下文
# 在 settings.json 中设置
"CLAUDE_AUTOCOMPACT_PCT_OVERRIDE": "80"
```

---

## 附录

### A. 参考资源

- [OpenSpec GitHub](https://github.com/Fission-AI/OpenSpec)
- [OpenSpec 使用手册](https://github.com/ForceInjection/OpenSpec-practise/blob/main/docs/OpenSpec%E4%BD%BF%E7%94%A8%E6%89%8B%E5%86%8C.md)
- [Superpowers Marketplace](https://github.com/obra/superpowers-marketplace)
- [Everything-claude-code](https://github.com/affaan-m/everything-claude-code)

### B. 相关文档

- [项目架构设计文档 v2.0](../superpowers/specs/2026-03-23-ai-companion-mvp-architecture-v2.md)
- [项目任务列表](../planning/task-list.md)
- [CLAUDE.md 项目上下文](../../CLAUDE.md)

### C. 术语表

| 术语 | 说明 |
|------|------|
| **OpenSpec** | 规范驱动开发工具，管理项目规格和变更 |
| **Superpowers** | 开发流程技能集，提供工作流指导 |
| **Everything-claude-code** | 技术栈知识库，提供最佳实践 |
| **Skill** | Claude Code 的技能包，包含特定领域的知识 |
| **Spec** | 规格文档，定义功能需求和技术约束 |
| **Change** | 变更记录，记录功能实施过程 |
| **TDD** | 测试驱动开发，先写测试再写代码 |

---

**文档结束**

如有问题或建议，请更新本文档或提交 Issue。
