# 微信云托管部署方案（Spring Boot + PostgreSQL）

## 部署架构

```
微信小程序
    ↓ HTTPS
微信云托管（Spring Boot 容器，按量付费）
    ↓ 内网通信（同一 VPC）
腾讯云 PostgreSQL（自购，pgvector 扩展）
```

> 微信云托管本身只自带 MySQL，不支持 PostgreSQL。本方案通过腾讯云自购 PostgreSQL 实例，利用同一 VPC 内网互通。

---

## 一、开通微信云托管

1. 登录 [微信云托管控制台](https://cloud.weixin.qq.com/)
2. 创建环境，关联腾讯云账号
3. 记下分配的 **VPC 网络**（PostgreSQL 必须在同一 VPC 下）
4. 首个环境赠送 **3个月免费额度**（720核·小时 CPU + 1440GB·小时内存）

---

## 二、开通腾讯云 PostgreSQL

1. 进入 [腾讯云控制台](https://console.cloud.tencent.com/) → 云数据库 PostgreSQL
2. 购买实例，**选择与微信云托管相同的 VPC 和子网**
3. 获取连接信息：
   - **内网地址**（如 `10.0.0.x:5432`）
   - 用户名、密码
   - 数据库名
4. 执行 `sql/01-init-database.sql` 初始化表结构
5. 安装 pgvector 扩展：`CREATE EXTENSION IF NOT EXISTS vector;`

---

## 三、配置安全组

在腾讯云 PostgreSQL 实例的安全组中，放行微信云托管所在子网的 IP 段访问 **5432 端口**。

---

## 四、编写 Dockerfile

在 `ai-companion-backend/` 根目录创建：

```dockerfile
# 多阶段构建
FROM maven:3.9-eclipse-temurin-17 AS builder
WORKDIR /app
COPY pom.xml .
COPY api/pom.xml api/
COPY application/pom.xml application/
COPY domain/pom.xml domain/
COPY infrastructure/pom.xml infrastructure/
# 先下载依赖（利用 Docker 缓存层）
RUN mvn dependency:go-offline -B || true
COPY . .
RUN mvn package -DskipTests -pl api -am

# 运行阶段
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY --from=builder /app/api/target/api-*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
```

---

## 五、创建云托管服务

1. 微信云托管控制台 → 新建服务
2. 代码来源：GitHub/Gitee 仓库授权 或 上传代码包
3. **监听端口**：`8080`（与 Spring Boot 配置一致）
4. **环境变量配置**：

| 环境变量 | 值 | 说明 |
|---------|-----|------|
| `SPRING_PROFILES_ACTIVE` | `prod` | 生产环境配置 |
| `DB_HOST` | PostgreSQL 内网地址 | 如 `10.0.0.x` |
| `DB_PORT` | `5432` | |
| `DB_NAME` | `ai_companion` | 数据库名 |
| `DB_USERNAME` | `postgres` | |
| `DB_PASSWORD` | `xxx` | 建议用云托管密钥管理 |
| `WX_APP_ID` | `wx...` | 小程序 AppID |
| `WX_APP_SECRET` | `xxx` | |

---

## 六、Spring Boot 配置适配

`application-prod.yml` 中用环境变量读取数据库连接：

```yaml
spring:
  datasource:
    url: jdbc:postgresql://${DB_HOST}:${DB_PORT}/${DB_NAME}
    username: ${DB_USERNAME}
    password: ${DB_PASSWORD}
    driver-class-name: org.postgresql.Driver
```

---

## 七、部署上线

1. 提交代码到仓库
2. 微信云托管自动触发构建（或手动部署）
3. 查看构建日志，确认启动成功
4. 获取云托管的**公网访问地址**，配置到小程序的 `request` 域名白名单

---

## 八、注意事项

- **内网互通是关键**：微信云托管和 PostgreSQL 必须在同一 VPC 下，否则无法连通
- **敏感信息**：密码、API Key 建议使用微信云托管的「密钥管理」功能，不要硬编码
- **pgvector**：腾讯云 PostgreSQL 默认不带 pgvector，需要在控制台开通插件或手动安装
- **冷启动**：云托管有冷启动时间（无流量时会缩容到0），可设置「最小实例数=1」避免
- **出口固定 IP**：如需调用外部接口（微信支付等），需购买出口固定 IP（49元/月）

---

## 九、月费用估算

### 1. 微信云托管（容器服务）

| 项目 | 刊例价 | MVP 预估月费 |
|------|--------|-------------|
| 1核2G 容器 | 0.119元/小时 | ~86元（7×24h） |
| 公网流量（预估5GB/月） | 0.8元/GB | ~4元 |
| 构建时长（预估20次×10分钟） | 0.05元/分钟 | ~10元 |
| **小计** | | **~100元/月** |

> 最小实例=0 时（无流量自动缩容），实际可能只有 30-50 元/月

### 2. 腾讯云 PostgreSQL（自购）

| 配置 | 预估月费 |
|------|---------|
| 1核2G（基础型，包年包月） | ~100-150元 |
| 2核4G（标准型，包年包月） | ~200-300元 |
| 存储 20GB | 包含在内 |
| 备份空间 | <10元 |

**小计：~150元/月**（1核2G 包月，新用户首购可到 50-80 元）

### 3. LLM API 调用（智谱AI）

| 阶段 | 预估月费 |
|------|---------|
| MVP 免费试用期 | 0元 |
| 小流量（日均100对话） | ~50-100元 |
| Embedding 向量化 | ~10-30元 |

**小计：~0-130元/月**

### 4. 费用汇总

| 阶段 | 月费用 |
|------|--------|
| **MVP 冷启动期**（几乎无用户） | **50-100元/月** |
| **MVP 小流量期**（日均百级用户） | **200-350元/月** |
| **成长期**（日均千级用户） | **500-1000元/月** |

---

## 十、省钱建议

1. **新用户福利**：微信云托管首个环境赠送 3 个月免费额度，MVP 阶段几乎零成本
2. **最小实例=0**：无流量时自动缩容，只按实际调用计费
3. **腾讯云 PostgreSQL**：新用户首购优惠，1核2G 可到 50-80 元/月
4. **LLM**：智谱AI 新用户送免费额度，MVP 阶段基本够用
5. **资源包**：云托管支持购买预付费资源包，用量先抵扣资源包再按量计费

---

## 参考资料

- [微信云托管计费说明](https://developers.weixin.qq.com/minigame/dev/wxcloudrun/src/Billing/price.html)
- [微信云托管配置腾讯云资源](https://developers.weixin.qq.com/minigame/dev/wxcloudrun/src/scene/deploy/otherres.html)
- [腾讯云 PostgreSQL 定价](https://buy.tencentcloud.com/pricing/PostgreSQL)
- [微信云托管价格计算器](https://cloud.weixin.qq.com/cloudbase/price)

---

**创建日期**：2026-04-03
**最后更新**：2026-04-03
