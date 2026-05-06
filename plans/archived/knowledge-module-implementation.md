# Knowledge Module Implementation Plan

**Project**: AI Companion - Knowledge Module
**Created**: 2026-03-25
**Objective**: Implement knowledge module for AI emotional companion, including entity design, vector embedding, knowledge base data preparation, retrieval service, and integration with conversation system.

## Overview

This plan implements the knowledge module (5.2) from the task list, enabling the AI to access structured knowledge about emotional psychology, life philosophy, and BaZi Five Elements to enhance conversations.

**Estimated Steps**: 8
**Parallelizable Steps**: 2 (Step 6 and Step 7)
**Model Tier**: Default (Sonnet 4.6) for all steps
**Workflow**: Branch-per-step with PRs (git + gh available)

---

## Architecture Context

### Module Dependencies
```
chat-module (conversation core)
    ↓
knowledge-module (knowledge retrieval and injection)  ← NEW
    ↓
memory-module (existing, reference for patterns)
```

### Technology Stack
- **Database**: PostgreSQL 15 + pgvector (hnsw index)
- **Vector Service**: Zhipu AI Embedding API (existing `EmbeddingService`)
- **ORM**: MyBatis-Plus 3.5+
- **Testing**: JUnit 5 + Mockito + Testcontainers

### Design Patterns (from Memory Module)
- TDD workflow: RED → GREEN → REFACTOR
- Repository pattern for data access
- Service layer for business logic
- DTO mapping at boundaries
- Constructor injection (no field injection)

---

## Step 1: Knowledge Entity and Repository Layer

**Branch**: `feat/knowledge-entity`
**Model**: Default
**Dependencies**: None
**Rollback**: `git checkout main && git branch -D feat/knowledge-entity`

### Context Brief
Create the `Knowledge` entity class in the domain layer and `KnowledgeMapper` interface in the infrastructure layer. The database table `t_knowledge` already exists in the schema with vector embedding support.

**Reference Files**:
- `domain/entity/Memory.java` - entity pattern with MyBatis-Plus annotations
- `infrastructure/mapper/MemoryMapper.java` - mapper interface with vector search SQL

### Tasks
- [ ] Create `Knowledge` entity class in `domain/src/main/java/com/aicompanion/domain/entity/`
  - [ ] Add fields: `id`, `category`, `subcategory`, `title`, `content`, `tags`, `vectorEmbedding`, `reference`, `createdAt`
  - [ ] Add MyBatis-Plus annotations: `@TableName`, `@TableId`, `@TableField`
  - [ ] Add Bean Validation annotations: `@NotBlank`, `@Size`
  - [ ] Add Lombok annotations: `@Data`, `@Builder`, `@NoArgsConstructor`, `@AllArgsConstructor`
  - [ ] Add `toString()` method (exclude `vectorEmbedding` for readability)
- [ ] Create `KnowledgeMapper` interface in `infrastructure/src/main/java/com/aicompanion/infrastructure/mapper/`
  - [ ] Extend `BaseMapper<Knowledge>`
  - [ ] Add method: `List<Knowledge> searchByVector(@Param("embedding") float[] embedding, @Param("limit") int limit)`
  - [ ] Add method: `List<Knowledge> searchByCategory(@Param("category") String category, @Param("limit") int limit)`
  - [ ] Add method: `List<Knowledge> searchByTags(@Param("tags") String[] tags, @Param("limit") int limit)`
  - [ ] Add XML mapper with vector search SQL (using `<=>` operator for cosine similarity)
- [ ] Write unit tests for `Knowledge` entity in `domain/src/test/java/com/aicompanion/domain/entity/KnowledgeTest.java`
  - [ ] Test builder pattern
  - [ ] Test validation constraints
  - [ ] Test edge cases (null values, max length)
- [ ] Write unit tests for `KnowledgeMapper` in `infrastructure/src/test/java/com/aicompanion/infrastructure/mapper/KnowledgeMapperTest.java`
  - [ ] Mock `SqlSession` and test query execution
  - [ ] Test vector search method

### Verification Commands
```bash
# Compile domain and infrastructure modules
cd ai-companion-backend && mvn clean compile -pl domain,infrastructure

# Run entity tests
mvn test -pl domain -Dtest=KnowledgeTest

# Run mapper tests
mvn test -pl infrastructure -Dtest=KnowledgeMapperTest
```

### Exit Criteria
- ✅ `Knowledge` entity compiles with all required fields and annotations
- ✅ `KnowledgeMapper` interface compiles with vector search methods
- ✅ All unit tests pass (4+ test methods)
- ✅ Code follows Java coding standards (immutability, constructor injection, no hardcoded values)

---

## Step 2: Knowledge Retrieval Service Interface and Implementation

**Branch**: `feat/knowledge-retrieval`
**Model**: Default
**Dependencies**: Step 1 (knowledge entity and mapper)
**Rollback**: `git checkout main && git branch -D feat/knowledge-retrieval`

### Context Brief
Implement the `KnowledgeRetrievalService` to search knowledge using vector similarity, category filtering, and tag matching. Follow the TDD pattern from `MemoryRetrievalService`.

**Reference Files**:
- `application/service/memory/retrieval/MemoryRetrievalService.java` - service interface
- `application/service/memory/retrieval/MemoryRetrievalServiceImpl.java` - service implementation with vector search

### Tasks
- [ ] Create `KnowledgeRetrievalService` interface in `application/src/main/java/com/aicompanion/application/service/knowledge/`
  - [ ] Method: `List<Knowledge> searchByVector(float[] embedding, int topK)`
  - [ ] Method: `List<Knowledge> searchByCategory(String category, int topK)`
  - [ ] Method: `List<Knowledge> searchByTags(String[] tags, int topK)`
  - [ ] Method: `List<Knowledge> searchHybrid(String query, String category, int topK)` - combine vector + keyword search
- [ ] Create `KnowledgeRetrievalServiceImpl` in `application/src/main/java/com/aicompanion/application/service/knowledge/`
  - [ ] Inject `KnowledgeMapper` and `EmbeddingService` via constructor
  - [ ] Implement `searchByVector()` - generate embedding, call mapper, return results
  - [ ] Implement `searchByCategory()` - validate category, call mapper
  - [ ] Implement `searchByTags()` - validate tags, call mapper
  - [ ] Implement `searchHybrid()` - combine vector search with keyword filtering
  - [ ] Add error handling with custom exceptions (`KnowledgeRetrievalException`)
  - [ ] Add logging for search operations
- [ ] Create `KnowledgeRetrievalException` in `application/src/main/java/com/aicompanion/application/service/knowledge/`
  - [ ] Extend `RuntimeException`
  - [ ] Add constructor with message and cause
- [ ] Write unit tests in `application/src/test/java/com/aicompanion/application/service/knowledge/KnowledgeRetrievalServiceTest.java`
  - [ ] Test `searchByVector()` with mock embedding and mapper
  - [ ] Test `searchByCategory()` with valid/invalid categories
  - [ ] Test `searchByTags()` with empty/single/multiple tags
  - [ ] Test `searchHybrid()` with combined search
  - [ ] Test error handling (embedding generation failure, database error)

### Verification Commands
```bash
# Compile application module
cd ai-companion-backend && mvn clean compile -pl application

# Run service tests
mvn test -pl application -Dtest=KnowledgeRetrievalServiceTest

# Verify test coverage (target: 80%+)
mvn jacoco:report -pl application
```

### Exit Criteria
- ✅ `KnowledgeRetrievalService` interface compiles with 4 methods
- ✅ `KnowledgeRetrievalServiceImpl` compiles with all methods implemented
- ✅ All unit tests pass (8+ test methods)
- ✅ Test coverage ≥ 80% for service implementation
- ✅ Error handling covers all edge cases

---

## Step 3: Knowledge Base Data Preparation

**Branch**: `feat/knowledge-data`
**Model**: Default
**Dependencies**: None (can run in parallel with Step 1 and 2)
**Rollback**: `git checkout main && git branch -D feat/knowledge-data`

### Context Brief
Prepare structured knowledge data for three categories: emotional psychology, life philosophy, and BaZi Five Elements. Create JSON or CSV files with knowledge entries.

**Data Structure**:
```json
{
  "category": "psychology",
  "subcategory": "emotional_support",
  "title": "Empathetic Listening",
  "content": "Active listening involves...",
  "tags": ["empathy", "communication", "listening"],
  "reference": "Source: Psychology Today"
}
```

### Tasks
- [ ] Create `data/knowledge/` directory in project root
- [ ] Create `emotional-psychology.json` with 20+ knowledge entries
  - [ ] Topics: empathetic listening, emotional validation, stress management, anxiety coping, depression support
  - [ ] Each entry has: category, subcategory, title, content (50-200 words), tags, reference
- [ ] Create `life-philosophy.json` with 20+ knowledge entries
  - [ ] Topics: mindfulness, gratitude, resilience, life meaning, acceptance
  - [ ] Include quotes from philosophers and modern psychology
- [ ] Create `bazi-five-elements.json` with 20+ knowledge entries
  - [ ] Topics: Five Elements personality traits (金木水火土), BaZi basics, element interactions
  - [ ] Include practical guidance for each element type
- [ ] Validate JSON format with schema (optional: create JSON schema file)
- [ ] Write a simple validation script (Python or shell) to check data integrity
  - [ ] Check required fields: category, content, tags
  - [ ] Check content length (50-500 characters recommended)
  - [ ] Check tags array (at least 1 tag)

### Verification Commands
```bash
# Validate JSON syntax
cd data/knowledge
python3 -m json.tool emotional-psychology.json > /dev/null
python3 -m json.tool life-philosophy.json > /dev/null
python3 -m json.tool bazi-five-elements.json > /dev/null

# Run validation script (if created)
./validate_knowledge_data.sh

# Count entries (target: 60+ total)
cat *.json | grep -c '"title"'
```

### Exit Criteria
- ✅ Three JSON files created with valid JSON syntax
- ✅ 60+ total knowledge entries (20+ per category)
- ✅ All entries have required fields (category, content, tags)
- ✅ Content length between 50-500 characters
- ✅ Each entry has at least 1 tag

---

## Step 4: Knowledge Initialization Service

**Branch**: `feat/knowledge-init`
**Model**: Default
**Dependencies**: Step 1 (entity), Step 2 (retrieval service), Step 3 (data files)
**Rollback**: `git checkout main && git branch -D feat/knowledge-init`

### Context Brief
Create `KnowledgeInitService` to load knowledge data from JSON files, generate vector embeddings, and insert into database. This service runs once during application startup or via manual trigger.

**Reference Files**:
- `EmbeddingService` interface and implementation (for vector generation)

### Tasks
- [ ] Add Jackson JSON dependency to `application/pom.xml` (if not already present)
  ```xml
  <dependency>
      <groupId>com.fasterxml.jackson.core</groupId>
      <artifactId>jackson-databind</artifactId>
  </dependency>
  ```
- [ ] Create `KnowledgeDataLoader` utility class in `application/src/main/java/com/aicompanion/application/util/`
  - [ ] Method: `List<KnowledgeData> loadFromJson(String filePath)` - read JSON file
  - [ ] Method: `Knowledge toEntity(KnowledgeData data)` - convert DTO to entity
  - [ ] Add error handling for file reading and JSON parsing
- [ ] Create `KnowledgeInitService` interface in `application/src/main/java/com/aicompanion/application/service/knowledge/`
  - [ ] Method: `void initializeKnowledge()` - load all knowledge from files
  - [ ] Method: `void initializeCategory(String category)` - load specific category
  - [ ] Method: `int getKnowledgeCount()` - count total knowledge entries
- [ ] Create `KnowledgeInitServiceImpl` in `application/src/main/java/com/aicompanion/application/service/knowledge/`
  - [ ] Inject `KnowledgeMapper`, `EmbeddingService`, `KnowledgeDataLoader` via constructor
  - [ ] Implement `initializeKnowledge()`:
    1. Load all JSON files from `data/knowledge/`
    2. For each entry: generate embedding, create `Knowledge` entity, insert via mapper
    3. Log progress (e.g., "Loaded 10/60 knowledge entries")
    4. Handle errors gracefully (skip invalid entries, log errors)
  - [ ] Implement `initializeCategory()` - load specific JSON file
  - [ ] Implement `getKnowledgeCount()` - query database count
  - [ ] Add `@Transactional` annotation for batch insert
  - [ ] Add idempotency check (skip if knowledge already exists)
- [ ] Create `KnowledgeData` DTO in `domain/src/main/java/com/aicompanion/domain/dto/`
  - [ ] Fields: category, subcategory, title, content, tags, reference
  - [ ] Use Java record: `public record KnowledgeData(...) {}`
- [ ] Write unit tests in `application/src/test/java/com/aicompanion/application/service/knowledge/KnowledgeInitServiceTest.java`
  - [ ] Test `loadFromJson()` with sample JSON file
  - [ ] Test `initializeKnowledge()` with mock mapper and embedding service
  - [ ] Test error handling (file not found, invalid JSON, embedding failure)
  - [ ] Test idempotency (skip if already initialized)

### Verification Commands
```bash
# Compile application module
cd ai-companion-backend && mvn clean compile -pl application

# Run service tests
mvn test -pl application -Dtest=KnowledgeInitServiceTest

# Test data loader utility
mvn test -pl application -Dtest=KnowledgeDataLoaderTest
```

### Exit Criteria
- ✅ `KnowledgeDataLoader` compiles and can load JSON files
- ✅ `KnowledgeInitService` compiles with all methods implemented
- ✅ All unit tests pass (6+ test methods)
- ✅ Idempotency check works (won't duplicate data)
- ✅ Error handling covers file not found, invalid JSON, embedding failure

---

## Step 5: Integration with Conversation System (PromptBuilder)

**Branch**: `feat/knowledge-prompt`
**Model**: Default
**Dependencies**: Step 2 (retrieval service)
**Rollback**: `git checkout main && git branch -D feat/knowledge-prompt`

### Context Brief
Integrate knowledge retrieval into the prompt building system. The `SystemPromptBuilder` (existing) will inject relevant knowledge context based on user messages.

**Reference Files**:
- `application/service/ai/prompt/SystemPromptBuilder.java` - existing prompt builder interface
- `application/service/ai/prompt/SystemPromptBuilderImpl.java` - existing implementation

### Tasks
- [ ] Update `SystemPromptBuilder` interface to add knowledge injection method
  - [ ] Method: `String buildKnowledgeContext(String userMessage, int topK)` - retrieve relevant knowledge
- [ ] Update `SystemPromptBuilderImpl` to integrate `KnowledgeRetrievalService`
  - [ ] Inject `KnowledgeRetrievalService` via constructor
  - [ ] Implement `buildKnowledgeContext()`:
    1. Generate embedding for user message
    2. Search knowledge by vector similarity (topK=3 by default)
    3. Format knowledge entries as context string
    4. Example format:
       ```
       [相关知识]
       1. [情感心理学] 同理心倾听: ...
       2. [生活哲学] 正念减压: ...
       3. [八字五行] 水元素特质: ...
       ```
  - [ ] Add null checks and error handling (return empty string if retrieval fails)
- [ ] Update `buildFullPrompt()` method to include knowledge context
  - [ ] Insert knowledge context after memory context, before chat history
  - [ ] Control token count: limit to topK=3, truncate if needed
- [ ] Write unit tests for knowledge context integration
  - [ ] Test `buildKnowledgeContext()` with mock retrieval service
  - [ ] Test knowledge injection into full prompt
  - [ ] Test token control (should limit knowledge entries if token count exceeds threshold)
  - [ ] Test error handling (retrieval failure should not break prompt building)

### Verification Commands
```bash
# Compile application module
cd ai-companion-backend && mvn clean compile -pl application

# Run prompt builder tests
mvn test -pl application -Dtest=SystemPromptBuilderTest

# Run integration test
mvn test -pl application -Dtest=SystemPromptBuilderIntegrationTest
```

### Exit Criteria
- ✅ `buildKnowledgeContext()` method compiles and works
- ✅ Knowledge context is injected into full prompt
- ✅ All unit tests pass (4+ new test methods)
- ✅ Token control works (limits knowledge entries based on token count)
- ✅ Error handling prevents prompt building failures

---

## Step 6: REST API for Knowledge Management

**Branch**: `feat/knowledge-api`
**Model**: Default
**Dependencies**: Step 2 (retrieval service)
**Rollback**: `git checkout main && git branch -D feat/knowledge-api`

### Context Brief
Create REST API endpoints for knowledge search and management. This allows manual testing and future admin interface integration.

**Reference Files**:
- `api/controller/ConversationController.java` - example REST controller
- `api/controller/MessageController.java` - example with JWT authentication

### Tasks
- [ ] Create `KnowledgeController` in `api/src/main/java/com/aicompanion/controller/`
  - [ ] `@RestController`, `@RequestMapping("/api/v1/knowledge")`
  - [ ] Inject `KnowledgeRetrievalService` via constructor
  - [ ] Add `@PreAuthorize("hasRole('USER')")` for authentication
- [ ] Implement `POST /api/v1/knowledge/search` endpoint
  - [ ] Request DTO: `KnowledgeSearchRequest` (query, category, tags, topK)
  - [ ] Response DTO: `KnowledgeSearchResponse` (list of `KnowledgeVO`)
  - [ ] Generate embedding for query, call retrieval service, return results
  - [ ] Add Swagger annotations: `@Operation`, `@ApiResponse`
- [ ] Create `KnowledgeVO` in `domain/src/main/java/com/aicompanion/domain/dto/`
  - [ ] Fields: id, category, subcategory, title, content, tags, reference
  - [ ] Use Java record for immutability
- [ ] Create `KnowledgeSearchRequest` in `domain/src/main/java/com/aicompanion/domain/dto/`
  - [ ] Fields: query (required), category (optional), tags (optional), topK (default: 5)
  - [ ] Add Bean Validation: `@NotBlank` for query, `@Min(1) @Max(20)` for topK
- [ ] Create `KnowledgeSearchResponse` in `domain/src/main/java/com/aicompanion/domain/dto/`
  - [ ] Fields: results (List<KnowledgeVO>), total (int)
  - [ ] Use Java record
- [ ] Write unit tests for `KnowledgeController` using `MockMvc`
  - [ ] Test `/search` endpoint with valid request
  - [ ] Test with missing/invalid parameters
  - [ ] Test authentication (JWT token required)
  - [ ] Test error responses (404, 400, 500)
- [ ] Add Swagger/OpenAPI documentation annotations

### Verification Commands
```bash
# Compile API module
cd ai-companion-backend && mvn clean compile -pl api

# Run controller tests
mvn test -pl api -Dtest=KnowledgeControllerTest

# Start application and test endpoint manually
mvn spring-boot:run -pl api
curl -X POST http://localhost:8080/api/v1/knowledge/search \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{"query": "如何缓解焦虑", "topK": 3}'
```

### Exit Criteria
- ✅ `KnowledgeController` compiles with search endpoint
- ✅ All DTOs (Request, Response, VO) compile with validation
- ✅ All unit tests pass (5+ test methods)
- ✅ Swagger documentation is accessible at `/swagger-ui.html`
- ✅ Manual API test returns expected results

---

## Step 7: Integration Testing

**Branch**: `feat/knowledge-integration-test`
**Model**: Default
**Dependencies**: Step 4 (init service), Step 5 (prompt integration), Step 6 (API)
**Rollback**: `git checkout main && git branch -D feat/knowledge-integration-test`

### Context Brief
Create end-to-end integration tests to verify the complete knowledge system workflow: data initialization → retrieval → prompt injection → API response.

**Reference Files**:
- `application/src/test/java/com/aicompanion/integration/MemoryServiceIntegrationTest.java` - example integration test

### Tasks
- [ ] Create `KnowledgeIntegrationTest` in `application/src/test/java/com/aicompanion/integration/`
  - [ ] Use `@SpringBootTest` for full context loading
  - [ ] Use `@Testcontainers` with PostgreSQL container
  - [ ] Inject `KnowledgeInitService`, `KnowledgeRetrievalService`, `SystemPromptBuilder`
- [ ] Test Case 1: Knowledge Initialization Workflow
  - [ ] Load sample knowledge data (5 entries per category)
  - [ ] Verify all entries are inserted with embeddings
  - [ ] Verify embeddings are non-null and correct dimension (1536)
- [ ] Test Case 2: Knowledge Retrieval Workflow
  - [ ] Search by vector similarity with test query
  - [ ] Verify topK results are returned
  - [ ] Verify results are relevant (manual inspection of test data)
- [ ] Test Case 3: Prompt Building with Knowledge
  - [ ] Build full prompt with knowledge context
  - [ ] Verify knowledge context is included in prompt
  - [ ] Verify prompt structure matches expected format
- [ ] Test Case 4: API Integration
  - [ ] Call `/api/v1/knowledge/search` via `MockMvc`
  - [ ] Verify response contains expected knowledge entries
  - [ ] Verify response format matches DTO structure
- [ ] Add test data cleanup (truncate tables after each test)

### Verification Commands
```bash
# Run integration tests
cd ai-companion-backend && mvn verify -pl application -Dtest=KnowledgeIntegrationTest

# Check test coverage
mvn jacoco:report -pl application
open application/target/site/jacoco/index.html
```

### Exit Criteria
- ✅ All integration tests pass (4 test cases)
- ✅ Knowledge initialization works end-to-end
- ✅ Retrieval returns relevant results
- ✅ Prompt building includes knowledge context
- ✅ API returns expected responses
- ✅ Test coverage ≥ 80% for knowledge module

---

## Step 8: Documentation and Cleanup

**Branch**: `feat/knowledge-docs`
**Model**: Default
**Dependencies**: All previous steps
**Rollback**: `git checkout main && git branch -D feat/knowledge-docs`

### Context Brief
Update project documentation to reflect the new knowledge module, including API documentation, architecture diagrams, and usage examples.

### Tasks
- [ ] Update `CLAUDE.md` with knowledge module information
  - [ ] Add knowledge module to architecture overview
  - [ ] Document knowledge categories and data sources
  - [ ] Add usage examples for knowledge retrieval
- [ ] Update `docs/planning/task-list.md`
  - [ ] Mark all knowledge module tasks as completed
  - [ ] Update completion percentage
- [ ] Create `docs/guides/knowledge-module-usage.md`
  - [ ] Document knowledge initialization process
  - [ ] Document knowledge retrieval API usage
  - [ ] Document how to add new knowledge categories
  - [ ] Include code examples and curl commands
- [ ] Create `docs/summaries/modules/knowledge-module-complete.md`
  - [ ] Summary of implementation
  - [ ] Technical decisions and trade-offs
  - [ ] Performance characteristics
  - [ ] Future enhancements
- [ ] Update API documentation in Swagger
  - [ ] Ensure all endpoints have clear descriptions
  - [ ] Add example requests and responses
- [ ] Run final code quality checks
  - [ ] Remove unused imports
  - [ ] Check for hardcoded values (replace with constants)
  - [ ] Verify all tests pass
  - [ ] Verify test coverage ≥ 80%

### Verification Commands
```bash
# Run all tests
cd ai-companion-backend && mvn clean test

# Check test coverage
mvn jacoco:report
open target/site/jacoco/index.html

# Generate API documentation
mvn spring-boot:run -pl api
open http://localhost:8080/swagger-ui.html

# Check documentation completeness
ls -la docs/guides/knowledge-module-usage.md
ls -la docs/summaries/modules/knowledge-module-complete.md
```

### Exit Criteria
- ✅ All documentation files created and updated
- ✅ Task list updated with completion status
- ✅ All tests pass (unit + integration)
- ✅ Test coverage ≥ 80% for knowledge module
- ✅ No hardcoded values or code quality issues
- ✅ Swagger documentation is complete

---

## Parallelism Summary

**Sequential Path**: Step 1 → Step 2 → Step 4 → Step 5 → Step 7 → Step 8
**Parallel Opportunities**:
- Step 3 (data preparation) can run in parallel with Step 1 and Step 2
- Step 6 (API) can start after Step 2 completes

**Dependency Graph**:
```
Step 1 (Entity) ──→ Step 2 (Service) ──→ Step 4 (Init) ──→ Step 5 (Prompt) ──→ Step 7 (Integration) ──→ Step 8 (Docs)
                          │                                      │
                          └─→ Step 6 (API) ──────────────────────┘

Step 3 (Data) ────────→ Step 4 (Init)
```

---

## Invariants (Verified After Each Step)

- All existing tests continue to pass
- No regression in memory module functionality
- No direct imports from other modules (use interfaces only)
- No hardcoded API keys or credentials
- Test coverage ≥ 80% for all new code
- All code follows Java coding standards (immutability, constructor injection, no mutation)
- All public APIs have Swagger documentation
- All database operations use parameterized queries (no SQL injection)

---

## Risk Mitigation

### Risk 1: Embedding API Rate Limits
**Impact**: Knowledge initialization may fail if API rate limits are hit
**Mitigation**:
- Add retry logic with exponential backoff (max 3 retries)
- Batch insert knowledge entries (10 at a time)
- Log progress to resume from last successful entry

### Risk 2: Vector Search Performance
**Impact**: Slow knowledge retrieval may impact conversation response time
**Mitigation**:
- Use hnsw index (already configured in schema)
- Limit topK to 3-5 entries
- Add Redis caching for frequent queries (future enhancement)
- Monitor query performance (P95 < 100ms target)

### Risk 3: Knowledge Data Quality
**Impact**: Poor quality knowledge may produce irrelevant responses
**Mitigation**:
- Validate knowledge data before insertion (content length, tags)
- Manual review of sample knowledge entries
- Add feedback mechanism to track knowledge relevance (future enhancement)

---

## Anti-Patterns to Avoid

❌ **Direct Module Coupling**: Knowledge module should not directly import from chat module
✅ **Use Interfaces**: Depend on abstractions, not implementations

❌ **Synchronous Initialization on Startup**: Don't block app startup for knowledge loading
✅ **Lazy Initialization**: Load knowledge on first use or via admin trigger

❌ **Unbounded Knowledge Retrieval**: Don't retrieve all knowledge entries
✅ **Limit Results**: Always use topK parameter (default: 3-5)

❌ **Hardcoded Categories**: Don't hardcode category names in multiple places
✅ **Constants**: Define category constants in one place

❌ **No Error Handling**: Don't let knowledge retrieval failures break conversations
✅ **Graceful Degradation**: Return empty context if retrieval fails, log error

---

## Success Metrics

- ✅ 60+ knowledge entries loaded (20+ per category)
- ✅ Knowledge retrieval P95 latency < 100ms
- ✅ Test coverage ≥ 80% for knowledge module
- ✅ All integration tests pass
- ✅ Prompt building includes relevant knowledge context
- ✅ API endpoints return expected results
- ✅ Documentation is complete and up-to-date

---

## Future Enhancements (Out of Scope)

- Knowledge relevance feedback (track which knowledge entries are most useful)
- Knowledge auto-update from external sources
- Knowledge versioning and audit trail
- Redis caching for frequent queries
- Admin UI for knowledge management
- Knowledge quality scoring
- Multi-language knowledge support

---

## References

- Task List: `docs/planning/task-list.md` (Section 5.2)
- Architecture Design: `docs/superpowers/specs/2026-03-23-ai-companion-mvp-architecture-v2.md`
- Memory Module Implementation: `docs/summaries/modules/memory-module-implementation-complete.md`
- Java Coding Standards: `~/.claude/rules/java/coding-style.md`
- TDD Workflow: `~/.claude/rules/java/testing.md`
