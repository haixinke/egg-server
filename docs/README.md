# 📚 文档目录结构说明

本项目的文档按照类型进行了分类存储，分为 `docs/` 和 `plans/` 两个主要目录。

---

## 📁 `docs/` - 项目文档库

**定位**: 存储已完成的工作成果、总结报告和参考资料

### 目录结构

```
docs/
├── development/          # 开发过程文档
│   ├── logs/            # 开发日志（按日期记录）
│   └── tdd/             # TDD测试驱动开发记录
│
├── summaries/           # 完成总结报告
│   ├── modules/         # 模块完成总结
│   ├── steps/           # Step完成总结
│   └── weekly/          # 周报和进度报告
│
├── testing/             # 测试相关文档
│   ├── guides/          # 测试指南和教程
│   └── reports/         # 测试报告和结果
│
├── guides/              # 使用指南
├── reference/           # 参考资料
│   └── knowledge/       # 知识库内容文档
│
├── planning/            # 任务规划和清单
│
├── reviews/             # 评审文档（代码、架构）
├── archived/            # 已归档的旧文档
│
└── superpowers/         # 架构设计和规格说明
    └── specs/           # 架构规格文档
```

### 文档类型说明

#### 1. `development/` - 开发过程文档
- **logs/**: 按日期记录的开发进展和完成报告
  - 示例: `2026-03-24-message-service-completion-report.md`
- **tdd/**: TDD开发过程的测试用例和实施记录
  - 示例: `controller-layer-tdd-completion.md`, `memory-retrieval-tdd-summary.md`

#### 2. `summaries/` - 完成总结报告
- **modules/**: 完整模块的实现总结
  - 示例: `memory-module-implementation-complete.md`
- **steps/**: 各个Step的完成总结
  - 示例: `step5-completion-summary.md`, `step-10-completion-summary.md`
- **weekly/**: 周报和阶段性进度报告
  - 示例: `week1-2-completion-summary.md`, `week3-day1-progress.md`

#### 3. `testing/` - 测试相关文档
- **guides/**: 测试运行指南和教程
  - 示例: `test-running-guide.md`
- **reports/**: 测试报告、结果和状态更新
  - 示例: `step-9-integration-test-final-summary.md`

#### 4. `guides/` - 使用指南
- 模块使用指南和教程
- 示例: `knowledge-module-usage.md`, `knowledge-initialization-guide.md`, `llm-config-guide.md`

#### 5. `reference/` - 参考资料
- 静态参考文档和知识库内容
- **knowledge/**: 知识库的详细内容文档
  - 示例: `knowledge-bazi-five-elements.md`, `knowledge-emotional-psychology.md`

#### 6. `planning/` - 任务规划
- 任务清单和规划文档
- 示例: `task-list.md`

#### 7. `reviews/` - 评审文档
- 代码评审记录
- 架构评审和优化建议
- 示例: `ai-companion-mvp-architecture-review.md`

#### 8. `archived/` - 归档文档
- 已过时或被替代的旧文档
- 用于历史参考
- 示例: `knowledge-module/knowledge-module-status.md` (已被 knowledge-module-complete.md 替代)

#### 9. `superpowers/` - 架构文档
- **specs/**: 系统架构规格说明
- 示例: `2026-03-23-ai-companion-mvp-architecture-v2.md`

---

## 📁 `plans/` - 实施计划库

**定位**: 存储正在执行的计划、任务分解和实施指南

### 目录结构

```
plans/
├── active/              # 正在执行的实施计划
└── archived/            # 已完成的计划归档（预留）
```

### 文档类型说明

#### 1. `active/` - 活跃的实施计划
- 当前正在执行的实施计划
- 详细的步骤分解和任务清单
- 示例: `memory-module-implementation.md`

#### 2. `archived/` - 计划归档（预留）
- 已完成的实施计划归档
- 用于历史参考

---

## 🔄 文档流转规则

### 生命周期流程

```
1. 计划阶段
   plans/active/xxx-implementation.md
   ↓
2. 执行阶段
   plans/active/xxx-implementation.md（持续更新）
   + docs/development/tdd/xxx-tdd-summary.md（TDD记录）
   ↓
3. 完成阶段
   docs/summaries/modules/xxx-complete.md（最终总结）
   + 可选: plans/archived/xxx-implementation.md（归档）
```

### 什么时候用哪个目录？

| 场景 | 目录 | 示例 |
|-----|------|------|
| 制定新的功能模块计划 | `plans/active/` | `memory-module-implementation.md` |
| 执行TDD开发 | `docs/development/tdd/` | `controller-layer-tdd-completion.md` |
| 记录开发进展（按日期） | `docs/development/logs/` | `2026-03-24-message-service-completion-report.md` |
| 完成一个Step | `docs/summaries/steps/` | `step5-completion-summary.md` |
| 完成一个模块 | `docs/summaries/modules/` | `memory-module-implementation-complete.md` |
| 写周报/进度报告 | `docs/summaries/weekly/` | `week1-2-completion-summary.md` |
| 写测试指南 | `docs/testing/guides/` | `test-running-guide.md` |
| 写测试报告 | `docs/testing/reports/` | `step-9-integration-test-results.md` |
| 写模块使用指南 | `docs/guides/` | `knowledge-module-usage.md` |
| 写参考文档 | `docs/reference/` | `knowledge/knowledge-bazi-five-elements.md` |
| 进行架构评审 | `docs/reviews/` | `ai-companion-mvp-architecture-review.md` |
| 归档旧文档 | `docs/archived/` | `knowledge-module/knowledge-module-status.md` |

---

## 📋 快速导航

### 想了解项目整体进展？
→ 查看 `docs/summaries/modules/` 和 `docs/summaries/weekly/`

### 想了解某个Step的完成情况？
→ 查看 `docs/summaries/steps/`

### 想了解测试情况？
→ 查看 `docs/testing/guides/` 和 `docs/testing/reports/`

### 想了解架构设计？
→ 查看 `docs/superpowers/specs/` 和 `docs/reviews/`

### 想了解开发过程？
→ 查看 `docs/development/logs/` 和 `docs/development/tdd/`

### 想查看参考资料？
→ 查看 `docs/reference/knowledge/` 等参考文档

### 想查找旧文档？
→ 查看 `docs/archived/` 归档目录

### 想开始新的开发任务？
→ 先在 `plans/active/` 创建实施计划

---

## 📌 维护建议

1. **定期归档**: 当计划完成后，可选择性将 `plans/active/` 中的计划移动到 `plans/archived/`
2. **命名规范**: 使用日期前缀（如 `2026-03-24-`）便于排序和查找
3. **及时更新**: 在执行过程中，定期更新相关文档，保持信息同步
4. **清理冗余**: 定期检查并清理过时或重复的文档

---

**简单记忆**:
- `plans/active/` = 🔄 **正在做**的计划
- `docs/summaries/` = ✅ **已完成**的总结
- `docs/development/` = 📝 **执行中**的记录
- `docs/testing/` = 🧪 **测试相关**的一切
