# AI Companion Documentation Index

> **Last Updated**: 2026-03-26
> **Status**: Active documentation for AI Companion MVP development

---

## 📋 Quick Navigation

- [Current Architecture](#current-architecture) - Latest design documents
- [API Documentation](#api-documentation) - API specs and endpoints
- [Active Development](#active-development) - Task lists and guides
- [Reference Materials](#reference-materials) - Tools, skills, and knowledge
- [Archived Documents](#archived-documents) - Historical docs

---

## Current Architecture

**🎯 Primary Sources** (OpenSpec Standard)

1. **[Architecture Design Document](../openspec/changes/ai-companion-mvp-docs/design.md)**
   - System architecture and module design
   - Database schema and indexing strategies
   - Security and performance optimization
   - Deployment architecture

2. **[API Specification](../openspec/changes/ai-companion-mvp-docs/api-spec.md)**
   - REST API endpoints and request/response formats
   - WebSocket protocol
   - Authentication and authorization
   - Error codes and data models

3. **[Product Requirements (PRD)](../openspec/changes/ai-companion-mvp-docs/proposal.md)**
   - Product vision and core features
   - Technical capabilities
   - Impact analysis and timeline

---

## API Documentation

### Core Modules

- **[User Module](../openspec/changes/ai-companion-mvp-docs/api-spec.md#2-用户模块)**
  - Authentication (WeChat login)
  - User profile management

- **[AI Pet Module](../openspec/changes/ai-companion-mvp-docs/api-spec.md#3-ai宠物模块)**
  - AI creation and personality
  - Growth tracking

- **[Chat Module](../openspec/changes/ai-companion-mvp-docs/api-spec.md#4-对话模块)**
  - Real-time messaging
  - Conversation history

- **[Memory Module](../openspec/changes/ai-companion-mvp-docs/api-spec.md#5-记忆模块)**
  - Memory search and graph

### API Reference

- Base URL: `http://localhost:8080/api/v1`
- WebSocket: `ws://localhost:8080/ws`
- Authentication: JWT Bearer Token

---

## Active Development

### Planning

- **[Task List](planning/task-list.md)** - Current sprint tasks and progress
- **[Development Roadmap](#)** - MVP timeline (8 weeks)

### Testing

- **[Test Running Guide](testing/guides/test-running-guide.md)** - How to run tests
- **[Test Reports](testing/reports/)** - Latest test results

### Module Guides

- **[Knowledge Module Usage](guides/knowledge-module-usage.md)** - Knowledge base integration
- **[TDD Controller Layer](development/tdd/controller-layer-tdd-completion.md)** - Test-driven development guide

---

## Reference Materials

### Technical Guides

- **[Tools Integration Guide](tools-integration-guide.md)** - Development tools setup
- **[Skills Comparison](skills-comparison.md)** - AI model comparisons

### Knowledge Base

- **[Emotional Psychology](reference/knowledge/knowledge-emotional-psychology.md)**
- **[Life Philosophy](reference/knowledge/knowledge-life-philosophy.md)**
- **[Bazi Five Elements](reference/knowledge/knowledge-bazi-five-elements.md)**

---

## Archived Documents

### Historical Architecture

- **[Architecture v1 (archived)](archived/architecture-v1.md)** - Previous architecture document
- **[Architecture Optimization Summary](archived/reviews/ai-companion-mvp-architecture-optimization-summary.md)** - Optimization recommendations

### Completed Sprints

- **[AI Growth Engine Completion](completion-summaries/2026-03-25-ai-growth-engine-completion.md)** - Step 5.4 completion
- **[Step 10 Completion](summaries/steps/step10-completion-summary.md)** - Latest milestone

### Old Reviews

- See [archived/reviews/](archived/reviews/) for historical architecture reviews

---

## Document Maintenance

### Adding New Documentation

1. Place in appropriate directory under `docs/`
2. Add link to this INDEX.md
3. Update "Last Updated" date

### Archiving Process

1. Move outdated docs to `docs/archived/`
2. Add pointer to archived location
3. Update relevant sections

### Review Schedule

- **Monthly**: Remove duplicates, archive old summaries
- **Quarterly**: Review CLAUDE.md relevance, update architecture
- **Per Release**: Archive completed sprint documents

---

## Quick Links

- **[Project CLAUDE.md](../CLAUDE.md)** - Primary project context
- **[Backend Code](../ai-companion-backend/)** - Source code
- **[OpenSpec Changes](../openspec/changes/)** - Specification documents

---

**Maintained by**: AI Companion Development Team
**Questions?**: Check CLAUDE.md for project context
