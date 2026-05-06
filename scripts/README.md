# 🔒 安全修复测试指南

本目录包含Web端Cookie认证安全修复的测试脚本和文档。

---

## 📁 文件清单

### 测试脚本
- `test-security-fixes.sh` - 安全修复快速验证脚本

### 测试代码
- `CookieUtilTest.java` - Cookie安全属性测试
- `SecurityConfigTest.java` - CSRF保护测试
- `CorsConfigurationTest.java` - CORS配置测试
- `AuthControllerWebLoginTest.java` - Web登录功能测试
- `UserServiceWebLoginTest.java` - UserService单元测试

### 文档
- `WEB-LOGIN-SECURITY-FIXES.md` - 安全修复详细报告
- `SECURITY-TEST-SUMMARY.md` - 测试总结报告

---

## 🚀 快速开始

### 1. 准备测试环境

```bash
# 安装依赖（首次运行）
cd ai-companion-backend
mvn clean install

# 运行数据库迁移
psql -U postgres -d ai_companion -f ../../sql/03-add-web-login-fields.sql

# 创建测试用户
psql -U postgres -d ai_companion
INSERT INTO t_user (username, password, nickname, status, created_at, updated_at)
VALUES ('test', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', '测试用户', 1, NOW(), NOW());

# 启动应用
mvn spring-boot:run
```

### 2. 运行自动化测试脚本

```bash
# 从项目根目录运行
./scripts/test-security-fixes.sh
```

**预期输出**:
```
==========================================
🧪 安全修复验证测试
==========================================

1️⃣ Cookie安全属性测试
==========================================
✅ PASSED - Cookie包含HttpOnly属性
✅ PASSED - Cookie包含Secure属性
✅ PASSED - Cookie包含SameSite=Strict
✅ PASSED - Cookie有效期30分钟

2️⃣ CORS配置测试
==========================================
✅ PASSED - 允许的来源正确
✅ PASSED - 允许携带凭证
✅ PASSED - 正确拒绝未授权来源

3️⃣ CSRF保护测试
==========================================
✅ PASSED - 正确拒绝无CSRF Token的请求 (403)
✅ PASSED - 带CSRF Token的请求通过验证

4️⃣ 登录功能测试
==========================================
✅ PASSED - 正确返回错误信息

5️⃣ 登出功能测试
==========================================
✅ PASSED - 登出后清除Cookie

==========================================
📊 测试总结
==========================================
通过: 15
失败: 0

🎉 所有测试通过！安全修复验证成功。
```

---

## 🧪 运行单元测试

### 运行所有测试
```bash
cd ai-companion-backend
mvn test
```

### 运行特定测试
```bash
# Cookie安全属性测试
mvn test -Dtest=CookieUtilTest

# CSRF保护测试
mvn test -Dtest=SecurityConfigTest

# CORS配置测试
mvn test -Dtest=CorsConfigurationTest

# Web登录功能测试
mvn test -Dtest=AuthControllerWebLoginTest

# UserService单元测试
mvn test -Dtest=UserServiceWebLoginTest
```

### 生成测试报告
```bash
mvn test jacoco:report
# 报告位置: ai-companion-backend/target/site/jacoco/index.html
```

---

## ✅ 手动验证清单

### Cookie安全属性验证

```bash
curl -i -X POST http://localhost:8080/api/v1/auth/web-login \
  -H "Content-Type: application/json" \
  -d '{"username":"test","password":"test123"}' \
  -v
```

**检查响应头**:
- ✅ `Set-Cookie: jwt_token=...; HttpOnly`
- ✅ `Set-Cookie: jwt_token=...; Secure`
- ✅ `Set-Cookie: jwt_token=...; SameSite=Strict`
- ✅ `Set-Cookie: jwt_token=...; Max-Age=1800`
- ✅ `Set-Cookie: jwt_token=...; Path=/`

### CSRF保护验证

```bash
# 不带CSRF Token应该失败
curl -X POST http://localhost:8080/api/v1/auth/web-login \
  -H "Content-Type: application/json" \
  -d '{"username":"test","password":"test123"}'

# 预期: 403 Forbidden

# 带CSRF Token应该成功
CSRF_TOKEN=$(curl -i http://localhost:8080/api/v1/actuator/health | grep -oP 'XSRF-TOKEN=\K[^;]+')
curl -X POST http://localhost:8080/api/v1/auth/web-login \
  -H "Content-Type: application/json" \
  -H "X-XSRF-TOKEN: $CSRF_TOKEN" \
  -d '{"username":"test","password":"test123"}'

# 预期: 200 OK 或业务逻辑错误
```

### CORS配置验证

```bash
# 预检请求（允许的来源）
curl -i -X OPTIONS http://localhost:8080/api/v1/auth/web-login \
  -H "Origin: http://localhost:3000" \
  -H "Access-Control-Request-Method: POST"

# 检查响应头:
# ✅ Access-Control-Allow-Origin: http://localhost:3000
# ✅ Access-Control-Allow-Credentials: true
# ✅ Access-Control-Allow-Methods: GET, POST, PUT, DELETE...

# 预检请求（拒绝未授权来源）
curl -i -X OPTIONS http://localhost:8080/api/v1/auth/web-login \
  -H "Origin: http://evil.com" \
  -H "Access-Control-Request-Method: POST"

# 预期: 403 Forbidden 或没有CORS头
```

---

## 📊 测试覆盖率目标

| 模块 | 目标覆盖率 | 实际覆盖率 |
|------|-----------|-----------|
| CookieUtil | 100% | [待测量] |
| SecurityConfig | 90% | [待测量] |
| UserService | 85% | [待测量] |
| AuthController | 80% | [待测量] |

查看覆盖率报告：
```bash
mvn test jacoco:report
open ai-companion-backend/target/site/jacoco/index.html
```

---

## 🔧 故障排查

### 问题1: 无法获取CSRF Token
**原因**: 应用未启动或路径错误
**解决**:
```bash
# 检查应用是否启动
curl http://localhost:8080/api/v1/actuator/health

# 检查日志
tail -f ai-companion-backend/api/logs/application.log
```

### 问题2: 测试用户不存在
**原因**: 数据库未创建测试用户
**解决**:
```bash
psql -U postgres -d ai_companion
INSERT INTO t_user (username, password, nickname, status, created_at, updated_at)
VALUES ('test', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', '测试用户', 1, NOW(), NOW());
```

### 问题3: CORS测试失败
**原因**: 开发环境配置问题
**解决**: 检查`application.yml`中的`app.allowed-origins`配置

---

## 📚 相关文档

- [安全修复详细报告](../docs/security/WEB-LOGIN-SECURITY-FIXES.md)
- [测试总结报告](../docs/security/SECURITY-TEST-SUMMARY.md)
- [OWASP CSRF防护](https://owasp.org/www-community/attacks/csrf)
- [OWASP XSS防护](https://owasp.org/www-project-cheat-sheets/cheatsheets/DOM_based_XSS_Prevention_Cheat_Sheet.html)

---

**测试维护者**: AI Companion Team
**最后更新**: 2026-03-27
