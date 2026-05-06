# Claude Code 技能对比：brainstorming vs blueprint

> 创建时间：2026-03-26
> 目的：对比 Superpowers 的 `/brainstorming` 和 Everything-claude-code 的 `/blueprint` 两个技能的区别和使用场景

## 🎯 核心区别对比

| 维度 | **/brainstorming** (Superpowers) | **/blueprint** (Everything-claude-code) |
|------|-----------------------------------|----------------------------------------|
| **阶段** | 🎨 **设计阶段**（前期） | 🔧 **执行计划阶段**（后期） |
| **目标** | 探索需求、设计解决方案 | 生成可执行的构建步骤 |
| **输出** | 设计文档（`.md` 规格） | 构建计划（`plans/` 目录） |
| **交互** | 高度互动、逐步澄清 | 一次性生成 5 阶段流程 |
| **思维模式** | 探索性、发散性 | 结构化、收敛性 |

## 📋 详细对比

### **/brainstorming** - 创意探索技能

**来源：** `claude-plugins-official/superpowers/5.0.6/skills/brainstorming/`

**用途：**
```
用户想法 → 澄清需求 → 设计方案 → 用户批准 → 设计文档
```

**核心流程：**
1. **探索项目上下文** - 检查文件、文档、最近提交
2. **问澄清性问题** - 一次一个问题，理解目的/约束/成功标准
3. **提出 2-3 种方法** - 包括权衡和推荐
4. **展示设计** - 逐段展示，获得批准
5. **编写设计文档** - 保存到 `docs/superpowers/specs/`
6. **规格自审** - 检查占位符、矛盾、范围、歧义
7. **用户审查** - 用户批准后才进入下一步
8. **转换到实现** - 调用 `writing-plans` 技能

**关键特征：**
- ✅ **高互动性** - 对话式探索，一次一个问题
- ✅ **多选问题** - 降低用户思考负担（首选多选，开放问题也可以）
- ✅ **YAGNI 原则** - 剔除不必要功能
- ✅ **视觉辅助** - 可选浏览器伴侣（用于 UI 原型、架构图）
- ✅ **迭代验证** - 逐步获得用户批准
- ✅ **反模式** - "这太简单了，不需要设计"（每个项目都需要）

**适用场景：**
- 新功能设计
- 架构决策
- 技术选型
- UI/UX 设计
- 任何**未明确**的需求

**不适用场景：**
- 需求已经非常明确
- 只是简单的实现细节
- 用户说"just do it"

---

### **/blueprint** - 构建计划生成器

**来源：** `everything-claude-code/everything-claude-code/1.8.0/skills/blueprint/`

**用途：**
```
单行目标 → 5阶段自动处理 → 分步构建计划（可直接执行）
```

**核心流程（自动化）：**
1. **Research** - 预检（git/gh/auth）、读取项目结构和内存
2. **Design** - 分解为 3-12 个单 PR 大小的步骤，分配依赖关系
3. **Draft** - 编写自包含 Markdown 计划（每个步骤独立可执行）
4. **Review** - 对抗性审查（使用 Opus 子代理）
5. **Register** - 保存计划到 `plans/`，更新内存索引

**关键特征：**
- ✅ **冷启动执行** - 每步包含完整上下文，新代理可直接执行
- ✅ **对抗性审查** - 最强模型子代理检查完整性
- ✅ **分支/PR/CI 工作流** - 每步内置 Git 工作流
- ✅ **并行步骤检测** - 依赖图识别可并行步骤
- ✅ **计划变异协议** - 支持拆分/插入/跳过/重排序步骤
- ⚠️ **零运行时风险** - 纯 Markdown，无脚本
- ✅ **自动检测** - git/gh 可用性检测，无工具时切换到直接模式

**适用场景：**
- 大型功能分解（多个 PR）
- 多会话重构/迁移
- 多代理协作
- 上下文会丢失的复杂任务
- 需要明确依赖顺序的任务

**不适用场景：**
- 单 PR 可完成的任务
- 少于 3 个工具调用的简单任务
- 用户说"just do it" 时

---

## 🔄 实际使用流程

### **典型工作流：**

```
1. /brainstorming
   ↓（探索需求、设计方案）
   输出：设计文档
   ↓
2. /writing-plans (Superpowers)
   ↓（创建实现计划）
   输出：实现计划
   ↓
3. /blueprint (可选，针对超大型项目)
   ↓（细化到可执行步骤）
   输出：构建计划（plans/ 目录）
   ↓
4. 执行实现
```

### **简单示例：**

**场景：添加用户认证功能**

```
用户：我想添加用户认证

使用 /brainstorming：
"这是一个设计任务，让我先理解需求..."
- 问问题：本地登录还是 OAuth？支持哪些提供商？...
- 提出方案：方案 A（本地）、方案 B（OAuth）、方案 C（混合）
- 用户批准方案 B
- 生成设计文档：docs/superpowers/specs/2026-03-26-auth-design.md

使用 /blueprint：
（在设计文档明确后）
"基于设计文档，生成构建计划..."
- 步骤 1：安装 OAuth 依赖
- 步骤 2：配置环境变量
- 步骤 3：实现 OAuth 回调端点
- 步骤 4：添加 JWT token 生成
- 步骤 5：实现中间件
- 步骤 6：编写集成测试
输出：plans/auth-implementation.md
```

---

## 💡 选择指南

### 决策树

```
是否有明确需求？
├─ 否 → 使用 /brainstorming（探索需求）
└─ 是 → 是否需要多个 PR？
    ├─ 是 → 使用 /blueprint（生成构建计划）
    └─ 否 → 直接实现（不需要这两个技能）
```

### 场景对照表

| 情况 | 使用技能 | 原因 |
|------|---------|------|
| 需求模糊、不确定 | `/brainstorming` | 需要探索和澄清 |
| 技术选型未定 | `/brainstorming` | 需要评估方案 |
| UI/UX 设计 | `/brainstorming` | 可用视觉伴侣 |
| 需要架构设计 | `/brainstorming` | 需要讨论和权衡 |
| 明确需求的大型功能 | `/blueprint` | 需要可执行步骤 |
| 多 PR 重构 | `/blueprint` | 需要依赖管理 |
| 多代理协作 | `/blueprint` | 需要冷启动执行 |
| 简单任务（<3个工具调用） | 两者都不用 | 直接实现 |
| 用户说"just do it" | 两者都不用 | 直接实现 |

---

## ⚡ 快速总结

### Brainstorming = 设计师
> "让我理解你想做什么，我们一起设计出来"

- **思维方式**：发散、探索
- **关键动作**：提问、提案、验证
- **输出产物**：设计文档（规格说明）
- **典型问题**："这个功能的目的是什么？"、"我们可以用 A、B、C 三种方案..."

### Blueprint = 项目经理
> "目标明确，让我制定详细的执行计划"

- **思维方式**：收敛、结构化
- **关键动作**：分解、排序、审查
- **输出产物**：构建计划（可执行步骤）
- **典型输出**："步骤 1-3 可并行，步骤 4 依赖步骤 2..."

---

## 🔍 技术细节

### brainstorming 检查清单

1. ✅ 探索项目上下文
2. ✅ 提供视觉伴侣（如涉及 UI）
3. ✅ 问澄清性问题（一次一个）
4. ✅ 提出 2-3 种方法
5. ✅ 展示设计（分段展示，分段批准）
6. ✅ 编写设计文档
7. ✅ 规格自审（占位符、矛盾、范围、歧义）
8. ✅ 用户审查
9. ✅ 转换到实现（调用 writing-plans）

### blueprint 5 阶段流程

1. **Research** - 预检 + 上下文收集
2. **Design** - 步骤分解（3-12 步）+ 依赖分配
3. **Draft** - 编写自包含 Markdown 计划
4. **Review** - 对抗性审查（Opus 子代理）
5. **Register** - 保存计划 + 内存索引更新

---

## 📚 参考资料

### 技能来源

- **brainstorming**:
  - 插件：`claude-plugins-official/superpowers@5.0.6`
  - 路径：`~/.claude/plugins/cache/claude-plugins-official/superpowers/5.0.6/skills/brainstorming/SKILL.md`

- **blueprint**:
  - 插件：`everything-claude-code@1.8.0`
  - 路径：`~/.claude/plugins/cache/everything-claude-code/everything-claude-code/1.8.0/skills/blueprint/SKILL.md`
  - 灵感来源：antbotlab/blueprint

### 相关技能

- **writing-plans** (Superpowers): brainstorming 的下游技能，创建实现计划
- **executing-plans** (Superpowers): 执行实现计划
- **planner** (Agent): 复杂功能的实现规划代理

---

## 📝 使用建议

### 最佳实践

1. **先 brainstorming，后 blueprint**
   - 不要跳过设计阶段直接生成计划
   - 明确的设计是高质量计划的基础

2. **判断任务规模**
   - 小任务（单 PR）：brainstorming → 直接实现
   - 中型任务（2-3 PR）：brainstorming → blueprint（可选）
   - 大型任务（多 PR、多会话）：brainstorming → blueprint（推荐）

3. **结合项目特点**
   - 新项目、新团队：多用 brainstorming 建立共识
   - 成熟项目、明确流程：直接 blueprint 提高效率

4. **避免过度规划**
   - 简单任务不要强行使用这些技能
   - 用户明确说"just do it"时直接执行

### 常见误区

❌ **误区 1**："任务很简单，不需要 brainstorming"
- 即使简单任务，也需要确认理解正确
- brainstorming 可以很简短，但不能跳过

❌ **误区 2**："直接用 blueprint，不需要设计"
- blueprint 需要明确的目标才能生成好的计划
- 模糊需求会导致计划质量下降

❌ **误区 3**："用了 blueprint 就不需要执行"
- blueprint 只是生成计划，还需要执行
- 执行时可以用 executing-plans 或其他技能

---

## 🎓 总结

**核心区别：**
- **brainstorming** 解决"**做什么**"和"**为什么做**"
- **blueprint** 解决"**怎么做**"和"**什么顺序做**"

**最佳时机：**
- 需求探索 → brainstorming
- 执行规划 → blueprint
- 简单实现 → 直接执行

**记住：**
> "好的设计来自对话，好的计划来自结构"
> —— 先 brainstorming 探索设计，再 blueprint 生成计划
