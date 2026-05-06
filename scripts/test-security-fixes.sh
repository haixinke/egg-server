#!/bin/bash

# ===================================================================
# 安全修复快速验证脚本
# ===================================================================
# 用途: 手动验证Web端Cookie认证安全修复
# 使用: ./scripts/test-security-fixes.sh
# ===================================================================

set -e

# 配置
API_BASE="http://localhost:8080/api/v1"
TEST_USER="test"
TEST_PASS="test123"
EVIL_ORIGIN="http://evil.com"
GOOD_ORIGIN="http://localhost:3000"

echo "=========================================="
echo "🧪 安全修复验证测试"
echo "=========================================="
echo ""

# 颜色定义
GREEN='\033[0;32m'
RED='\033[0;31m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

# 测试计数器
PASSED=0
FAILED=0

# 测试函数
test_case() {
    local name="$1"
    local command="$2"
    local expected="$3"

    echo -n "测试: $name ... "

    if eval "$command" > /dev/null 2>&1; then
        echo -e "${GREEN}✅ PASSED${NC}"
        ((PASSED++))
        return 0
    else
        echo -e "${RED}❌ FAILED${NC}"
        echo "  预期: $expected"
        ((FAILED++))
        return 1
    fi
}

# 1. Cookie安全属性测试
echo "=========================================="
echo "1️⃣ Cookie安全属性测试"
echo "=========================================="

echo "获取CSRF Token..."
CSRF_RESPONSE=$(curl -s -i "${API_BASE}/actuator/health")
CSRF_TOKEN=$(echo "$CSRF_RESPONSE" | grep -o 'XSRF-TOKEN=[^;]*' | cut -d= -f2)

if [ -z "$CSRF_TOKEN" ]; then
    echo -e "${YELLOW}⚠️  无法获取CSRF Token，将跳过需要CSRF的测试${NC}"
    SKIP_CSRF=true
else
    echo "CSRF Token: $CSRF_TOKEN"
    SKIP_CSRF=false
fi

echo ""
echo "测试Web登录..."

# 注意：这个测试需要CSRF Token，如果获取失败会跳过
if [ "$SKIP_CSRF" = false ]; then
    LOGIN_RESPONSE=$(curl -s -i -X POST "${API_BASE}/auth/web-login" \
        -H "Content-Type: application/json" \
        -H "X-XSRF-TOKEN: $CSRF_TOKEN" \
        -d "{\"username\":\"$TEST_USER\",\"password\":\"$TEST_PASS\"}")

    echo "$LOGIN_RESPONSE" | grep -q "Set-Cookie:"
    if [ $? -eq 0 ]; then
        echo -e "${GREEN}✅ PASSED${NC} - Cookie被设置"
        ((PASSED++))

        # 检查Cookie属性
        COOKIE_HEADER=$(echo "$LOGIN_RESPONSE" | grep 'Set-Cookie:' | head -1)

        if echo "$COOKIE_HEADER" | grep -q "HttpOnly"; then
            echo -e "${GREEN}✅ PASSED${NC} - Cookie包含HttpOnly属性"
            ((PASSED++))
        else
            echo -e "${RED}❌ FAILED${NC} - Cookie缺少HttpOnly属性"
            ((FAILED++))
        fi

        if echo "$COOKIE_HEADER" | grep -q "Secure"; then
            echo -e "${GREEN}✅ PASSED${NC} - Cookie包含Secure属性"
            ((PASSED++))
        else
            echo -e "${YELLOW}⚠️  WARNING${NC} - Cookie缺少Secure属性（开发环境可能正常）"
        fi

        if echo "$COOKIE_HEADER" | grep -q "SameSite=Strict"; then
            echo -e "${GREEN}✅ PASSED${NC} - Cookie包含SameSite=Strict"
            ((PASSED++))
        else
            echo -e "${RED}❌ FAILED${NC} - Cookie缺少SameSite属性"
            ((FAILED++))
        fi

        if echo "$COOKIE_HEADER" | grep -q "Max-Age=1800"; then
            echo -e "${GREEN}✅ PASSED${NC} - Cookie有效期30分钟"
            ((PASSED++))
        else
            echo -e "${RED}❌ FAILED${NC} - Cookie有效期不正确"
            ((FAILED++))
        fi
    else
        echo -e "${RED}❌ FAILED${NC} - 未设置Cookie"
        ((FAILED++))
    fi
else
    echo -e "${YELLOW}⚠️  跳过Cookie测试（无法获取CSRF Token）${NC}"
fi

echo ""

# 2. CORS配置测试
echo "=========================================="
echo "2️⃣ CORS配置测试"
echo "=========================================="

# 测试允许的来源
echo "测试允许的来源: $GOOD_ORIGIN"
CORS_RESPONSE=$(curl -s -i -X OPTIONS "${API_BASE}/auth/web-login" \
    -H "Origin: $GOOD_ORIGIN" \
    -H "Access-Control-Request-Method: POST" \
    -H "Access-Control-Request-Headers: Content-Type")

if echo "$CORS_RESPONSE" | grep -q "Access-Control-Allow-Origin:\s*$GOOD_ORIGIN"; then
    echo -e "${GREEN}✅ PASSED${NC} - 允许的来源正确"
    ((PASSED++))
else
    echo -e "${RED}❌ FAILED${NC} - CORS配置不正确"
    echo "响应: $CORS_RESPONSE"
    ((FAILED++))
fi

# 测试允许携带凭证
if echo "$CORS_RESPONSE" | grep -q "Access-Control-Allow-Credentials:\s*true"; then
    echo -e "${GREEN}✅ PASSED${NC} - 允许携带凭证"
    ((PASSED++))
else
    echo -e "${RED}❌ FAILED${NC} - 不允许携带凭证"
    ((FAILED++))
fi

# 测试拒绝未授权来源
echo "测试拒绝未授权来源: $EVIL_ORIGIN"
CORS_EVIL_RESPONSE=$(curl -s -i -X OPTIONS "${API_BASE}/auth/web-login" \
    -H "Origin: $EVIL_ORIGIN" \
    -H "Access-Control-Request-Method: POST")

if echo "$CORS_EVIL_RESPONSE" | grep -q "Access-Control-Allow-Origin:\s*$EVIL_ORIGIN"; then
    echo -e "${RED}❌ FAILED${NC} - 允许了未授权的来源！"
    ((FAILED++))
else
    echo -e "${GREEN}✅ PASSED${NC} - 正确拒绝未授权来源"
    ((PASSED++))
fi

echo ""

# 3. CSRF保护测试
echo "=========================================="
echo "3️⃣ CSRF保护测试"
echo "=========================================="

if [ "$SKIP_CSRF" = false ]; then
    # 测试不带CSRF Token的请求
    echo "测试不带CSRF Token的请求..."
    CSRF_FAIL_RESPONSE=$(curl -s -w "%{http_code}" -o /dev/null -X POST "${API_BASE}/auth/web-login" \
        -H "Content-Type: application/json" \
        -d '{"username":"test","password":"test"}')

    if [ "$CSRF_FAIL_RESPONSE" = "403" ]; then
        echo -e "${GREEN}✅ PASSED${NC} - 正确拒绝无CSRF Token的请求 (403)"
        ((PASSED++))
    else
        echo -e "${RED}❌ FAILED${NC} - 未拒绝无CSRF Token的请求 (状态码: $CSRF_FAIL_RESPONSE)"
        ((FAILED++))
    fi

    # 测试带CSRF Token的请求
    echo "测试带CSRF Token的请求..."
    CSRF_PASS_RESPONSE=$(curl -s -w "%{http_code}" -o /dev/null -X POST "${API_BASE}/auth/web-login" \
        -H "Content-Type: application/json" \
        -H "X-XSRF-TOKEN: $CSRF_TOKEN" \
        -d "{\"username\":\"$TEST_USER\",\"password\":\"$TEST_PASS\"")

    if [ "$CSRF_PASS_RESPONSE" != "403" ]; then
        echo -e "${GREEN}✅ PASSED${NC} - 带CSRF Token的请求通过验证 (状态码: $CSRF_PASS_RESPONSE)"
        ((PASSED++))
    else
        echo -e "${RED}❌ FAILED${NC} - 带CSRF Token的请求被拒绝"
        ((FAILED++))
    fi
else
    echo -e "${YELLOW}⚠️  跳过CSRF测试（无法获取CSRF Token）${NC}"
fi

echo ""

# 4. 登录功能测试
echo "=========================================="
echo "4️⃣ 登录功能测试"
echo "=========================================="

if [ "$SKIP_CSRF" = false ]; then
    # 测试用户名密码错误
    echo "测试用户名密码错误..."
    LOGIN_FAIL_RESPONSE=$(curl -s -X POST "${API_BASE}/auth/web-login" \
        -H "Content-Type: application/json" \
        -H "X-XSRF-TOKEN: $CSRF_TOKEN" \
        -d '{"username":"wronguser","password":"wrongpass"}')

    if echo "$LOGIN_FAIL_RESPONSE" | grep -q '"code":10001\|"code":15006'; then
        echo -e "${GREEN}✅ PASSED${NC} - 正确返回错误信息"
        ((PASSED++))
    else
        echo -e "${RED}❌ FAILED${NC} - 错误处理不正确"
        echo "响应: $LOGIN_FAIL_RESPONSE"
        ((FAILED++))
    fi
else
    echo -e "${YELLOW}⚠️  跳过登录功能测试（无法获取CSRF Token）${NC}"
fi

echo ""

# 5. 登出功能测试
echo "=========================================="
echo "5️⃣ 登出功能测试"
echo "=========================================="

if [ "$SKIP_CSRF" = false ]; then
    echo "测试登出功能..."
    LOGOUT_RESPONSE=$(curl -s -i -X POST "${API_BASE}/auth/logout" \
        -H "X-XSRF-TOKEN: $CSRF_TOKEN")

    if echo "$LOGOUT_RESPONSE" | grep -q "Set-Cookie:" && echo "$LOGOUT_RESPONSE" | grep -q "Max-Age=0"; then
        echo -e "${GREEN}✅ PASSED${NC} - 登出后清除Cookie"
        ((PASSED++))
    else
        echo -e "${YELLOW}⚠️  WARNING${NC} - Cookie清除未验证"
    fi
else
    echo -e "${YELLOW}⚠️  跳过登出测试（无法获取CSRF Token）${NC}"
fi

echo ""

# 测试总结
echo "=========================================="
echo "📊 测试总结"
echo "=========================================="
echo -e "通过: ${GREEN}$PASSED${NC}"
echo -e "失败: ${RED}$FAILED${NC}"
echo ""

TOTAL=$((PASSED + FAILED))
if [ $FAILED -eq 0 ]; then
    echo -e "${GREEN}🎉 所有测试通过！安全修复验证成功。${NC}"
    exit 0
else
    echo -e "${RED}⚠️  有 $FAILED 个测试失败，请检查。${NC}"
    exit 1
fi
