# ECC 插件命令完整指南

> ECC（Enterprise Claude Code）是一套为 Claude Code 设计的增强技能和代理系统。
> 所有命令通过 `/ecc:<command>` 方式调用。

---

## 目录

1. [核心工作流](#1-核心工作流)
2. [PRP 工作流（PR Proposal）](#2-prp-工作流pr-proposal)
3. [构建与错误修复](#3-构建与错误修复)
4. [代码审查](#4-代码审查)
5. [测试](#5-测试)
6. [Git 工作流与会话管理](#6-git-工作流与会话管理)
7. [文档与知识管理](#7-文档与知识管理)
8. [重构与清理](#8-重构与清理)
9. [Hook 系统](#9-hook-系统)
10. [Agent 编排与管理](#10-agent-编排与管理)
11. [技能与规则管理](#11-技能与规则管理)
12. [Prompt 优化与 Token 管理](#12-prompt-优化与-token-管理)
13. [后端开发模式](#13-后端开发模式)
14. [前端开发模式](#14-前端开发模式)
15. [语言特定模式](#15-语言特定模式)
16. [安全](#16-安全)
17. [性能优化](#17-性能优化)
18. [SEO 优化](#18-seo-优化)
19. [研究与分析](#19-研究与分析)
20. [部署与运维](#20-部署与运维)
21. [内容创作](#21-内容创作)
22. [AI/ML 与大模型](#22-aiml-与-大模型)
23. [开源项目处理](#23-开源项目处理)
24. [特定行业/领域](#24-特定行业领域)
25. [项目管理与协作](#25-项目管理与协作)
26. [杂项工具](#26-杂项工具)

---

## 1. 核心工作流

日常开发中最常用的命令，覆盖从规划到实现的完整流程。

| 命令 | 含义 | 使用场景 |
|------|------|----------|
| `/ecc:plan` | 制定实现计划 | 开始复杂功能开发前，先规划实现步骤，分析架构影响 |
| `/ecc:feature-dev` | 功能开发全流程 | 端到端功能开发，自动串联规划→实现→测试→审查 |
| `/ecc:tdd` | 测试驱动开发 | 新功能或 Bug 修复时，强制先写测试再实现 |
| `/ecc:code-review` | 代码审查 | 编写或修改代码后，检查代码质量、安全性和最佳实践 |
| `/ecc:verify` | 验证实现 | 确认实现是否满足需求，检查边界条件和异常处理 |
| `/ecc:orchestrate` | 编排多代理协作 | 复杂任务需要多个代理并行工作时，自动分配和协调 |
| `/ecc:evolve` | 代码演进 | 在保持功能不变的前提下，逐步改进代码质量和架构 |
| `/ecc:aside` | 临时笔记/暂存 | 开发过程中临时记录想法或待办，不干扰主流程 |
| `/ecc:context-budget` | 上下文预算管理 | 长对话中管理上下文窗口使用，防止上下文溢出 |

### 典型工作流

```
/ecc:plan → /ecc:tdd → /ecc:code-review → /ecc:verify
```

---

## 2. PRP 工作流（PR Proposal）

PRP 是一套结构化的 Pull Request 工作流，从需求到合入的完整管理。

| 命令 | 含义 | 使用场景 |
|------|------|----------|
| `/ecc:prp-plan` | PRP 规划阶段 | 新功能或重大变更前，创建实现计划 |
| `/ecc:prp-prd` | 编写 PRD 文档 | 将需求整理为标准化的产品需求文档 |
| `/ecc:prp-implement` | PRP 实现阶段 | 按照计划执行代码实现 |
| `/ecc:prp-pr` | 创建 Pull Request | 实现完成后，自动生成 PR 描述并创建 |
| `/ecc:prp-commit` | PRP 提交 | 规范化提交代码，生成符合规范的 commit message |

### PRP 工作流

```
/ecc:prp-plan → /ecc:prp-prd → /ecc:prp-implement → /ecc:prp-pr → /ecc:prp-commit
```

---

## 3. 构建与错误修复

编译、打包和构建错误的快速修复。

| 命令 | 含义 | 使用场景 |
|------|------|----------|
| `/ecc:build-error-resolver` | 通用构建错误修复 | 任何语言的构建失败，自动分析并修复 |
| `/ecc:gradle-build` | Gradle 构建修复 | Gradle 项目构建失败时 |
| `/ecc:java-build-resolver` | Java/Maven/Gradle 构建修复 | Java 项目编译错误、依赖冲突 |
| `/ecc:cpp-build` | C++ 构建修复 | CMake、编译错误、链接器问题 |
| `/ecc:rust-build` | Rust 构建修复 | cargo build 失败、borrow checker 问题 |
| `/ecc:go-build` | Go 构建修复 | go build 失败、编译错误 |
| `/ecc:kotlin-build` | Kotlin/Gradle 构建修复 | Kotlin 编译错误、Gradle 问题 |
| `/ecc:flutter-build` | Flutter/Dart 构建修复 | Flutter 编译失败、pub 依赖冲突 |
| `/ecc:dart-build-resolver` | Dart/Flutter 分析修复 | dart analyze 错误、Flutter 编译失败 |
| `/ecc:go-build-resolver` | Go 构建/Vet 修复 | go build 失败、go vet 警告 |
| `/ecc:kotlin-build-resolver` | Kotlin 构建修复 | Kotlin 编译错误、Gradle 问题 |
| `/ecc:pytorch-build-resolver` | PyTorch 运行时修复 | CUDA 错误、张量形状不匹配、训练崩溃 |
| `/ecc:rust-build-resolver` | Rust 构建修复 | cargo build 失败、Cargo.toml 问题 |

---

## 4. 代码审查

多语言、多维度的代码审查。

### 通用审查

| 命令 | 含义 | 使用场景 |
|------|------|----------|
| `/ecc:code-review` | 通用代码审查 | 任何语言修改后的质量检查 |
| `/ecc:review-pr` | PR 审查 | 审查 Pull Request，检查变更质量 |
| `/ecc:security-review` | 安全审查 | 涉及认证、用户输入、API 的代码变更 |
| `/ecc:security-scan` | 安全扫描 | 全面扫描代码中的安全漏洞（OWASP Top 10） |
| `/ecc:coding-standards` | 编码规范检查 | 检查代码是否符合编码规范 |

### 语言特定审查

| 命令 | 语言 | 使用场景 |
|------|------|----------|
| `/ecc:java-coding-standards` | Java | Java 代码规范检查 |
| `/ecc:cpp-coding-standards` | C++ | C++ 代码规范检查 |
| `/ecc:python-review` | Python | PEP 8、类型提示、安全性检查 |
| `/ecc:go-review` | Go | 惯用 Go、并发模式、错误处理检查 |
| `/ecc:rust-review` | Rust | 所有权、生命周期、unsafe 使用检查 |
| `/ecc:kotlin-review` | Kotlin | Kotlin 惯用模式、协程安全检查 |
| `/ecc:cpp-review` | C++ | 内存安全、现代 C++ 惯用法检查 |
| `/ecc:flutter-review` | Flutter | Widget 最佳实践、状态管理检查 |
| `/ecc:flutter-dart-code-review` | Flutter/Dart | Flutter 代码深度审查 |
| `/ecc:plankton-code-quality` | 通用 | 代码质量评分和改进建议 |

### 特定领域审查

| 命令 | 含义 | 使用场景 |
|------|------|----------|
| `/ecc:healthcare-reviewer` | 医疗应用审查 | EMR/EHR 应用、临床安全性、PHI 合规 |
| `/ecc:database-reviewer` | 数据库审查 | SQL 优化、Schema 设计、性能检查 |

---

## 5. 测试

覆盖多语言和多类型的测试工具。

### TDD 工作流

| 命令 | 含义 | 使用场景 |
|------|------|----------|
| `/ecc:tdd` | 测试驱动开发 | 先写测试，再实现，确保 80%+ 覆盖率 |
| `/ecc:tdd-workflow` | TDD 工作流管理 | 管理 RED→GREEN→REFACTOR 循环 |
| `/ecc:tdd-guide` | TDD 指导 | TDD 过程中的引导和帮助 |

### 语言特定测试

| 命令 | 语言 | 使用场景 |
|------|------|----------|
| `/ecc:python-testing` | Python | Python 单元/集成测试 |
| `/ecc:golang-testing` | Go | Go 测试编写和运行 |
| `/ecc:kotlin-testing` | Kotlin | Kotlin 测试 |
| `/ecc:rust-testing` | Rust | Rust 测试 |
| `/ecc:cpp-testing` | C++ | C++ 测试 |
| `/ecc:flutter-test` | Flutter | Flutter Widget 测试和集成测试 |
| `/ecc:perl-testing` | Perl | Perl 测试 |
| `/ecc:csharp-testing` | C# | .NET 测试 |

### E2E 和高级测试

| 命令 | 含义 | 使用场景 |
|------|------|----------|
| `/ecc:e2e` | 端到端测试 | 使用 Playwright 生成和运行 E2E 测试 |
| `/ecc:ai-regression-testing` | AI 回归测试 | 确保 AI 功能变更不引入回归问题 |
| `/ecc:eval-harness` | 评估框架 | 自动化评估 AI 应用的输出质量 |
| `/ecc:gan-style-harness` | GAN 评估框架 | Generator-Evaluator 迭代开发模式 |
| `/ecc:healthcare-eval-harness` | 医疗评估框架 | 医疗应用的专门评估框架 |
| `/ecc:verification-loop` | 验证循环 | 持续验证实现正确性 |

### 测试覆盖率与分析

| 命令 | 含义 | 使用场景 |
|------|------|----------|
| `/ecc:test-coverage` | 测试覆盖率检查 | 检查并报告测试覆盖率 |
| `/ecc:pr-test-analyzer` | PR 测试分析 | 分析 PR 的测试覆盖质量 |

---

## 6. Git 工作流与会话管理

| 命令 | 含义 | 使用场景 |
|------|------|----------|
| `/ecc:git-workflow` | Git 工作流管理 | 规范化 Git 操作流程 |
| `/ecc:save-session` | 保存会话 | 保存当前会话状态和上下文，下次继续 |
| `/ecc:resume-session` | 恢复会话 | 恢复之前保存的会话上下文 |
| `/ecc:sessions` | 会话管理 | 查看、管理所有保存的会话 |
| `/ecc:promote` | 代码晋升 | 将代码从开发分支晋升到更高环境 |

---

## 7. 文档与知识管理

| 命令 | 含义 | 使用场景 |
|------|------|----------|
| `/ecc:docs` | 文档生成/更新 | 自动生成或更新项目文档 |
| `/ecc:doc-updater` | 文档更新 | 更新 CODEMAP、README 等文档 |
| `/ecc:architecture-decision-records` | ADR 管理 | 创建和管理架构决策记录 |
| `/ecc:documentation-lookup` | 文档查询 | 查找库/框架的最新文档 |
| `/ecc:learn-eval` | 学习评估 | 评估从文档中学到的知识 |

---

## 8. 重构与清理

| 命令 | 含义 | 使用场景 |
|------|------|----------|
| `/ecc:refactor-clean` | 重构清理 | 删除死代码、合并重复代码、优化结构 |
| `/ecc:prune` | 修剪 | 清理未使用的代码、依赖和文件 |
| `/ecc:evolve` | 代码演进 | 渐进式改进代码质量和架构 |

---

## 9. Hook 系统

管理 Claude Code 的自动化钩子。

| 命令 | 含义 | 使用场景 |
|------|------|----------|
| `/ecc:hookify` | 创建 Hook | 根据描述自动创建 Claude Code hook |
| `/ecc:hookify-list` | 列出 Hook | 查看所有已配置的 hook |
| `/ecc:hookify-help` | Hook 帮助 | 查看 hook 系统使用帮助 |
| `/ecc:hookify-configure` | 配置 Hook | 修改 hook 配置 |
| `/ecc:hookify-rules` | Hook 规则 | 从对话行为中提取 hook 规则 |

### Hook 使用示例

```bash
# 每次编辑文件后自动格式化
/ecc:hookify 编辑文件后运行 prettier 格式化

# 提交前检查是否有 console.log
/ecc:hookify 提交前检查代码中是否有 console.log
```

---

## 10. Agent 编排与管理

| 命令 | 含义 | 使用场景 |
|------|------|----------|
| `/ecc:devfleet` | 开发舰队 | 启动多个代理并行工作 |
| `/ecc:team-builder` | 团队构建 | 创建多代理团队协作完成复杂任务 |
| `/ecc:council` | 顾问委员会 | 多视角分析复杂问题（安全、性能、架构） |
| `/ecc:agent-sort` | 代理分类 | 对代理进行分类和排序 |
| `/ecc:loop-operator` | 循环操作员 | 管理自主代理循环，监控进度 |
| `/ecc:autonomous-loops` | 自主循环 | 设置自主运行的代理循环 |
| `/ecc:continuous-agent-loop` | 持续代理循环 | 持续运行的代理循环 |
| `/ecc:enterprise-agent-ops` | 企业代理运维 | 企业级代理运维管理 |
| `/ecc:agent-eval` | 代理评估 | 评估代理的性能和质量 |
| `/ecc:agent-payment-x402` | 代理支付 | X402 协议的代理间支付 |
| `/ecc:agentic-engineering` | 代理工程 | 构建可靠的 AI 代理系统 |
| `/ecc:agent-harness-construction` | 代理框架构建 | 构建 agent harness 框架 |
| `/ecc:autonomous-agent-harness` | 自主代理框架 | 构建自主运行的代理框架 |
| `/ecc:nanoclaw-repl` | NanoClaw REPL | 轻量级交互式代理环境 |

---

## 11. 技能与规则管理

管理 ECC 自身的技能和规则。

| 命令 | 含义 | 使用场景 |
|------|------|----------|
| `/ecc:skill-create` | 创建技能 | 创建新的自定义技能 |
| `/ecc:skill-health` | 技能健康检查 | 检查技能配置是否正常 |
| `/ecc:skill-stocktake` | 技能盘点 | 查看所有已安装的技能及其状态 |
| `/ecc:skill-comply` | 技能合规检查 | 检查技能是否符合规范 |
| `/ecc:rules-distill` | 规则提炼 | 从代码和对话中提炼编码规则 |
| `/ecc:configure-ecc` | 配置 ECC | 配置 ECC 插件的全局设置 |
| `/ecc:instinct-import` | 导入 Instinct | 导入预定义的行为模式 |
| `/ecc:instinct-export` | 导出 Instinct | 导出当前的行为模式 |
| `/ecc:instinct-status` | Instinct 状态 | 查看当前加载的行为模式 |

---

## 12. Prompt 优化与 Token 管理

| 命令 | 含义 | 使用场景 |
|------|------|----------|
| `/ecc:prompt-optimize` | Prompt 优化 | 优化 LLM 提示词，提高输出质量 |
| `/ecc:context-budget` | 上下文预算 | 管理上下文窗口使用，防止溢出 |
| `/ecc:token-budget-advisor` | Token 预算建议 | 分析 token 消耗，给出优化建议 |
| `/ecc:cost-aware-llm-pipeline` | 成本感知 LLM 管道 | 优化 LLM 调用成本 |
| `/ecc:prompt-optimizer` | Prompt 优化器 | 系统化的提示词优化工具 |
| `/ecc:strategic-compact` | 策略性压缩 | 智能压缩上下文，保留关键信息 |

---

## 13. 后端开发模式

### Spring Boot（Java）

| 命令 | 含义 | 使用场景 |
|------|------|----------|
| `/ecc:springboot-patterns` | Spring Boot 模式 | Spring Boot 开发的最佳实践和设计模式 |
| `/ecc:springboot-tdd` | Spring Boot TDD | Spring Boot 项目的测试驱动开发 |
| `/ecc:springboot-verification` | Spring Boot 验证 | Spring Boot 应用的验证检查 |
| `/ecc:springboot-security` | Spring Boot 安全 | Spring Security 配置和最佳实践 |
| `/ecc:jpa-patterns` | JPA 模式 | JPA/Hibernate 的数据访问模式 |
| `/ecc:java-coding-standards` | Java 编码规范 | Java 代码规范检查 |
| `/ecc:java-reviewer` | Java 代码审查 | Spring Boot 代码的专业审查 |

### 数据库

| 命令 | 含义 | 使用场景 |
|------|------|----------|
| `/ecc:postgres-patterns` | PostgreSQL 模式 | PostgreSQL 查询优化、Schema 设计 |
| `/ecc:database-reviewer` | 数据库审查 | SQL 优化、索引策略、性能分析 |
| `/ecc:database-migrations` | 数据库迁移 | 管理数据库 Schema 迁移 |
| `/ecc:clickhouse-io` | ClickHouse 模式 | ClickHouse 列式数据库使用模式 |

### 其他后端

| 命令 | 含义 | 使用场景 |
|------|------|----------|
| `/ecc:backend-patterns` | 后端通用模式 | 后端开发的通用设计模式 |
| `/ecc:api-design` | API 设计 | RESTful API 设计规范和最佳实践 |
| `/ecc:docker-patterns` | Docker 模式 | 容器化最佳实践 |
| `/ecc:deployment-patterns` | 部署模式 | 应用部署策略和模式 |
| `/ecc:hexagonal-architecture` | 六边形架构 | 领域驱动设计和六边形架构实现 |

### Python 后端框架

| 命令 | 含义 | 使用场景 |
|------|------|----------|
| `/ecc:django-patterns` | Django 模式 | Django 开发的最佳实践 |
| `/ecc:django-tdd` | Django TDD | Django 项目的测试驱动开发 |
| `/ecc:django-verification` | Django 验证 | Django 应用验证 |
| `/ecc:django-security` | Django 安全 | Django 安全配置 |
| `/ecc:laravel-patterns` | Laravel 模式 | Laravel 开发的最佳实践 |
| `/ecc:laravel-tdd` | Laravel TDD | Laravel 项目的测试驱动开发 |
| `/ecc:laravel-verification` | Laravel 验证 | Laravel 应用验证 |
| `/ecc:laravel-security` | Laravel 安全 | Laravel 安全配置 |
| `/ecc:laravel-plugin-discovery` | Laravel 插件发现 | 发现和评估 Laravel 插件 |
| `/ecc:nestjs-patterns` | NestJS 模式 | NestJS 开发的最佳实践 |

---

## 14. 前端开发模式

### 通用前端

| 命令 | 含义 | 使用场景 |
|------|------|----------|
| `/ecc:frontend-design` | 前端设计 | 前端 UI/UX 设计指导 |
| `/ecc:frontend-patterns` | 前端模式 | 前端开发的通用设计模式 |
| `/ecc:design-system` | 设计系统 | 构建和维护设计系统 |
| `/ecc:ui-demo` | UI 演示 | 生成 UI 演示和原型 |
| `/ecc:frontend-slides` | 前端幻灯片 | 创建前端演示幻灯片 |
| `/ecc:liquid-glass-design` | 液态玻璃设计 | Apple 液态玻璃风格 UI 设计 |
| `/ecc:web-design-guidelines` | Web 设计指南 | Web 设计规范和最佳实践 |

### 框架特定

| 命令 | 含义 | 使用场景 |
|------|------|----------|
| `/ecc:nextjs-turbopack` | Next.js Turbopack | Next.js + Turbopack 优化 |
| `/ecc:nuxt4-patterns` | Nuxt 4 模式 | Nuxt 4 开发的最佳实践 |
| `/ecc:multi-frontend` | 多前端 | 管理多个前端项目 |

### Flutter/Dart

| 命令 | 含义 | 使用场景 |
|------|------|----------|
| `/ecc:dart-flutter-patterns` | Flutter 模式 | Flutter 开发的通用模式 |
| `/ecc:compose-multiplatform-patterns` | Compose Multiplatform | Kotlin Compose 多平台开发 |

---

## 15. 语言特定模式

| 命令 | 语言 | 使用场景 |
|------|------|----------|
| `/ecc:golang-patterns` | Go | Go 并发模式、错误处理、项目结构 |
| `/ecc:python-patterns` | Python | Python 设计模式、类型提示、性能 |
| `/ecc:kotlin-patterns` | Kotlin | Kotlin 惯用模式、协程、空安全 |
| `/ecc:kotlin-exposed-patterns` | Kotlin Exposed | Exposed ORM 使用模式 |
| `/ecc:kotlin-coroutines-flows` | Kotlin 协程/Flow | 协程和 Flow 的最佳实践 |
| `/ecc:kotlin-ktor-patterns` | Kotlin Ktor | Ktor 框架开发模式 |
| `/ecc:rust-patterns` | Rust | Rust 所有权、生命周期、并发模式 |
| `/ecc:swiftui-patterns` | SwiftUI | SwiftUI 声明式 UI 模式 |
| `/ecc:swift-concurrency-6-2` | Swift 并发 | Swift 6.2 并发模型 |
| `/ecc:swift-actor-persistence` | Swift Actor 持久化 | Actor 模型的数据持久化 |
| `/ecc:dotnet-patterns` | .NET | .NET/C# 开发模式 |
| `/ecc:perl-patterns` | Perl | Perl 开发模式 |
| `/ecc:perl-security` | Perl 安全 | Perl 安全编码 |
| `/ecc:android-clean-architecture` | Android | Android Clean Architecture 实现 |
| `/ecc:cpp-coding-standards` | C++ | C++ 编码规范 |

---

## 16. 安全

| 命令 | 含义 | 使用场景 |
|------|------|----------|
| `/ecc:security-review` | 安全审查 | 代码安全漏洞检查 |
| `/ecc:security-scan` | 安全扫描 | 全面安全扫描（OWASP Top 10） |
| `/ecc:hipaa-compliance` | HIPAA 合规 | 医疗数据合规检查 |
| `/ecc:healthcare-phi-compliance` | PHI 合规 | 受保护健康信息合规 |
| `/ecc:llm-trading-agent-security` | LLM 交易安全 | AI 交易代理的安全审查 |
| `/ecc:defi-amm-security` | DeFi 安全 | 去中心化交易所安全审查 |
| `/ecc:customs-trade-compliance` | 海关贸易合规 | 海关贸易合规检查 |

---

## 17. 性能优化

| 命令 | 含义 | 使用场景 |
|------|------|----------|
| `/ecc:performance-optimizer` | 性能优化 | 识别性能瓶颈，优化运行时性能 |
| `/ecc:benchmark` | 基准测试 | 运行性能基准测试 |
| `/ecc:bun-runtime` | Bun 运行时 | Bun 运行时优化和使用 |
| `/ecc:clickhouse-io` | ClickHouse | ClickHouse 性能优化 |

---

## 18. SEO 优化

| 命令 | 含义 | 使用场景 |
|------|------|----------|
| `/ecc:seo` | SEO 优化 | 技术 SEO 审计、页面优化、结构化数据 |

---

## 19. 研究与分析

| 命令 | 含义 | 使用场景 |
|------|------|----------|
| `/ecc:deep-research` | 深度研究 | 对复杂主题进行深入研究和分析 |
| `/ecc:search-first` | 搜索优先 | 先搜索再实现，查找现有方案 |
| `/ecc:documentation-lookup` | 文档查询 | 查找库/框架的最新官方文档 |
| `/ecc:exa-search` | Exa 搜索 | 使用 Exa 进行高质量网络搜索 |
| `/ecc:market-research` | 市场研究 | 市场分析和竞品调研 |

---

## 20. 部署与运维

| 命令 | 含义 | 使用场景 |
|------|------|----------|
| `/ecc:deployment-patterns` | 部署模式 | 应用部署策略和模式 |
| `/ecc:docker-patterns` | Docker 模式 | 容器化最佳实践 |
| `/ecc:terminal-ops` | 终端运维 | 终端命令和运维操作 |
| `/ecc:canary-watch` | 金丝雀监控 | 金丝雀发布监控 |
| `/ecc:pm2` | PM2 管理 | Node.js PM2 进程管理 |

---

## 21. 内容创作

| 命令 | 含义 | 使用场景 |
|------|------|----------|
| `/ecc:content-engine` | 内容引擎 | 自动化内容生成和管理 |
| `/ecc:email-ops` | 邮件运营 | 邮件模板和运营 |
| `/ecc:crosspost` | 跨平台发布 | 内容跨平台分发 |
| `/ecc:brand-voice` | 品牌语调 | 建立和维护品牌语调 |
| `/ecc:investor-materials` | 投资者材料 | 创建投资者演示材料 |
| `/ecc:investor-outreach` | 投资者触达 | 投资者沟通策略 |
| `/ecc:manim-video` | 数学动画 | 使用 Manim 创建数学动画视频 |
| `/ecc:remotion-video-creation` | Remotion 视频 | 使用 Remotion 创建程序化视频 |
| `/ecc:fal-ai-media` | Fal AI 媒体 | Fal AI 媒体生成 |
| `/ecc:video-editing` | 视频编辑 | 视频编辑和处理 |
| `/ecc:frontend-slides` | 前端幻灯片 | 创建前端演示幻灯片 |

---

## 22. AI/ML 与大模型

| 命令 | 含义 | 使用场景 |
|------|------|----------|
| `/ecc:claude-api` | Claude API | 使用 Claude API/SDK 构建应用 |
| `/ecc:ai-first-engineering` | AI 优先工程 | AI 驱动的软件工程方法论 |
| `/ecc:cost-aware-llm-pipeline` | 成本感知管道 | 优化 LLM 调用成本 |
| `/ecc:foundation-models-on-device` | 端侧大模型 | 设备端大模型部署和优化 |
| `/ecc:pytorch-patterns` | PyTorch 模式 | PyTorch 深度学习模式 |
| `/ecc:prompt-optimize` | Prompt 优化 | 提示词优化 |
| `/ecc:eval-harness` | 评估框架 | AI 输出质量评估 |
| `/ecc:gan-style-harness` | GAN 框架 | Generator-Evaluator 迭代开发 |
| `/ecc:agentic-engineering` | 代理工程 | 构建可靠的 AI 代理系统 |
| `/ecc:regex-vs-llm-structured-text` | 正则 vs LLM | 结构化文本处理方案选择 |

---

## 23. 开源项目处理

| 命令 | 含义 | 使用场景 |
|------|------|----------|
| `/ecc:opensource-pipeline` | 开源流水线 | 完整的开源项目处理流水线 |
| `/ecc:opensource-forker` | 开源 Fork | Fork 项目并清理内部信息 |
| `/ecc:opensource-sanitizer` | 开源清理 | 验证项目是否已清理敏感信息 |
| `/ecc:opensource-packager` | 开源打包 | 生成开源项目标准文件 |

### 开源流水线

```
/ecc:opensource-forker → /ecc:opensource-sanitizer → /ecc:opensource-packager
```

---

## 24. 特定行业/领域

| 命令 | 领域 | 使用场景 |
|------|------|----------|
| `/ecc:healthcare-emr-patterns` | 医疗 EMR | 电子病历系统开发模式 |
| `/ecc:healthcare-cdss-patterns` | 临床决策支持 | CDSS 系统开发模式 |
| `/ecc:healthcare-reviewer` | 医疗应用审查 | 医疗应用代码审查 |
| `/ecc:returns-reverse-logistics` | 逆向物流 | 退货和逆向物流管理 |
| `/ecc:energy-procurement` | 能源采购 | 能源采购优化 |
| `/ecc:inventory-demand-planning` | 库存需求规划 | 库存管理和需求预测 |
| `/ecc:videodb` | 视频数据库 | 视频数据存储和管理 |
| `/ecc:social-graph-ranker` | 社交图谱排名 | 社交网络关系分析 |
| `/ecc:connections-optimizer` | 连接优化 | 网络连接优化 |
| `/ecc:knowledge-ops` | 知识运营 | 知识库管理和运营 |
| `/ecc:lead-intelligence` | 潜客情报 | 销售线索分析 |
| `/ecc:customer-billing-ops` | 客户计费 | 计费系统运营 |
| `/ecc:unified-notifications-ops` | 统一通知 | 多渠道通知管理 |
| `/ecc:messages-ops` | 消息运营 | 消息系统运营 |
| `/ecc:logistics-exception-management` | 物流异常管理 | 物流异常处理 |
| `/ecc:finance-billing-ops` | 财务计费 | 财务和计费运营 |
| `/ecc:production-scheduling` | 生产排程 | 生产计划排程优化 |
| `/ecc:nodejs-keccak256` | Node.js Keccak256 | Node.js 中 Keccak256 哈希 |
| `/ecc:evm-token-decimals` | EVM Token 精度 | EVM Token 小数位处理 |
| `/ecc:x-api` | X (Twitter) API | X 平台 API 集成 |
| `/ecc:click-path-audit` | 点击路径审计 | 用户行为路径分析 |
| `/ecc:ralphinho-rfc-pipeline` | RFC 流水线 | RFC 文档管理流水线 |
| `/ecc:ck` | CK 框架 | CK 框架使用 |

---

## 25. 项目管理与协作

| 命令 | 含义 | 使用场景 |
|------|------|----------|
| `/ecc:projects` | 项目管理 | 查看和管理项目列表 |
| `/ecc:jira` | Jira 集成 | Jira 问题管理和操作 |
| `/ecc:jira-integration` | Jira 深度集成 | Jira 与开发流程深度集成 |
| `/ecc:project-flow-ops` | 项目流程运营 | 项目流程管理和优化 |
| `/ecc:quality-nonconformance` | 质量不合格管理 | 质量问题跟踪和处理 |
| `/ecc:github-ops` | GitHub 运营 | GitHub 仓库和协作管理 |
| `/ecc:git-workflow` | Git 工作流 | Git 分支和提交规范 |

---

## 26. 杂项工具

| 命令 | 含义 | 使用场景 |
|------|------|----------|
| `/ecc:aside` | 临时笔记 | 暂存想法，不干扰主流程 |
| `/ecc:claw` | Claw 工具 | 通用多功能工具 |
| `/ecc:santa-loop` | Santa 循环 | 自动化循环执行 |
| `/ecc:santa-method` | Santa 方法 | Santa 开发方法论 |
| `/ecc:browser-qa` | 浏览器 QA | 使用浏览器进行质量保证测试 |
| `/ecc:code-tour` | 代码导览 | 引导浏览代码库 |
| `/ecc:codebase-onboarding` | 代码库入职 | 新人快速了解代码库 |
| `/ecc:strategic-compact` | 策略性压缩 | 智能压缩上下文 |
| `/ecc:product-lens` | 产品视角 | 从产品角度审视代码变更 |
| `/ecc:automation-audit-ops` | 自动化审计 | 自动化流程审计 |
| `/ecc:continuous-learning` | 持续学习 | AI 持续学习和改进 |
| `/ecc:continuous-learning-v2` | 持续学习 v2 | 改进版持续学习 |
| `/ecc:ecc-tools-cost-audit` | ECC 成本审计 | ECC 工具使用成本分析 |
| `/ecc:harness-audit` | Harness 审计 | Agent Harness 配置审计 |
| `/ecc:api-connector-builder` | API 连接器构建 | 构建 API 连接器 |
| `/ecc:mcp-server-patterns` | MCP 服务器模式 | MCP 服务器开发模式 |
| `/ecc:search-first` | 搜索优先 | 实现前先搜索现有方案 |

---

## 快速参考：最常用的 20 个命令

如果你是 ECC 新手，建议先掌握以下核心命令：

| 优先级 | 命令 | 用途 |
|--------|------|------|
| ⭐⭐⭐ | `/ecc:plan` | 功能开发前的规划 |
| ⭐⭐⭐ | `/ecc:code-review` | 代码审查 |
| ⭐⭐⭐ | `/ecc:tdd` | 测试驱动开发 |
| ⭐⭐⭐ | `/ecc:build-error-resolver` | 构建错误修复 |
| ⭐⭐ | `/ecc:feature-dev` | 端到端功能开发 |
| ⭐⭐ | `/ecc:refactor-clean` | 代码清理 |
| ⭐⭐ | `/ecc:docs` | 文档更新 |
| ⭐⭐ | `/ecc:hookify` | 创建自动化 Hook |
| ⭐⭐ | `/ecc:save-session` | 保存开发会话 |
| ⭐⭐ | `/ecc:resume-session` | 恢复开发会话 |
| ⭐ | `/ecc:verify` | 实现验证 |
| ⭐ | `/ecc:security-review` | 安全审查 |
| ⭐ | `/ecc:prp-pr` | 创建 PR |
| ⭐ | `/ecc:skill-create` | 创建自定义技能 |
| ⭐ | `/ecc:prompt-optimize` | Prompt 优化 |
| ⭐ | `/ecc:context-budget` | 上下文管理 |
| ⭐ | `/ecc:devfleet` | 多代理并行 |
| ⭐ | `/ecc:deep-research` | 深度研究 |
| ⭐ | `/ecc:performance-optimizer` | 性能优化 |
| ⭐ | `/ecc:codebase-onboarding` | 代码库入门 |

---

*文档生成日期：2026-04-07*
*基于 ECC 插件当前可用命令列表整理*
