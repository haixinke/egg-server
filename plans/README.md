# 📋 实施计划库

本目录存放项目的实施计划和任务分解文档。

---

## 📁 目录结构

```
plans/
├── archived/                              # 已完成的实施计划（用于参考）
├── ai-growth-engine-implementation.md    # 🚀 活跃：AI 成长引擎
└── README.md                              # 本文件
```

---

## 🚀 活跃计划

| 模块 | 计划文件 | 状态 | 预计完成 |
|-----|---------|------|---------|
| AI 成长引擎 | [ai-growth-engine-implementation.md](./ai-growth-engine-implementation.md) | 🚧 进行中 | 2026-03-26 |

---

## 📖 计划生命周期

### 1. 活跃阶段（Active）
当需要开发新功能模块时，在项目根目录的 `plans/` 下创建实施计划：
- 命名格式：`{module-name}-implementation.md`
- 示例：`knowledge-module-implementation.md`

### 2. 执行阶段
- 按照计划中的步骤进行开发
- 使用 Branch-per-Step 工作流
- 定期更新计划进度

### 3. 完成阶段（Archived）
当功能模块开发完成后：
- ✅ 在 `docs/summaries/modules/` 创建完成总结
- ✅ 将实施计划移动到 `plans/archived/`
- ✅ 在本文件的"归档索引"中记录

---

## 📦 归档索引

### 已完成的实施计划

| 模块 | 计划文件 | 完成总结 | 完成日期 |
|-----|---------|---------|---------|
| 记忆模块 | `archived/memory-module-implementation.md` | [memory-module-implementation-complete.md](../docs/summaries/modules/memory-module-implementation-complete.md) | 2026-03-24 |
| 知识库模块 | `archived/knowledge-module-implementation.md` | [knowledge-module-complete.md](../docs/summaries/modules/knowledge-module-complete.md) | 2026-03-25 |

---

## 🔄 如何使用

### 创建新的实施计划

1. **参考模板**：查看 `archived/` 中的现有计划
2. **编写计划**：包含目标、技术栈、步骤、依赖关系
3. **开始执行**：使用 Branch-per-Step 工作流

### 查看已完成模块

- **实施细节**：查看 `plans/archived/{module-name}-implementation.md`
- **完成总结**：查看 `docs/summaries/modules/{module-name}-complete.md`

---

## 📝 计划文档结构建议

每个实施计划应包含：

```markdown
# {Module Name} Implementation Plan

## Overview
- 目标和范围
- 预计工期
- 实施模式

## Architecture Context
- 模块依赖关系
- 技术栈

## Implementation Steps
### Step 1: {Step Name}
- 目标
- 实施细节
- 验收标准

## Success Metrics
- 成功指标
- 测试要求

## Anti-Patterns to Avoid
- 需要避免的反模式
```

---

**最后更新**: 2026-03-25
