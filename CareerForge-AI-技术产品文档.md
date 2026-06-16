# CareerForge AI 智能求职赋能平台

# 综合技术设计与产品文档

---

| 文档版本 | 日期 | 作者 | 变更说明 |
|----------|------|------|----------|
| v1.0 | 2025-06-14 | —— | 初始版本 |
| v2.0 | 2025-06-14 | —— | 补充 ER 图、时序图、API 设计、数据库表结构、技术选型理由、代码示例、SSE 方案、成本控制 |

---

## 目录

1. [引言](#1-引言)
2. [产品方案](#2-产品方案)
3. [总体架构](#3-总体架构)
    3.1 [为什么选择微服务架构](#31-为什么选择微服务架构)
    3.2 [架构分层图](#32-架构分层图)
    3.3 [Spring Cloud 组件集成关系](#33-spring-cloud-组件集成关系)
    3.4 [服务划分](#34-服务划分)
    3.5 [Spring Cloud 分布式架构详解](#35-spring-cloud-分布式架构详解)
        3.5.1 [版本选型与生态全景](#351-版本选型与生态全景)
        3.5.2 [组件选型矩阵（16 个分布式关注点）](#352-组件选型矩阵16-个分布式关注点)
        3.5.3 [Nacos 服务注册与配置中心实战](#353-nacos-服务注册与配置中心实战)
        3.5.4 [Spring Cloud Gateway —— 统一网关横切能力](#354-spring-cloud-gateway--统一网关横切能力)
        3.5.5 [OpenFeign —— 声明式服务间调用](#355-openfeign--声明式服务间调用)
        3.5.6 [Seata 分布式事务 —— AT 模式实战](#356-seata-分布式事务--at-模式实战)
        3.5.7 [全链路追踪 —— Micrometer Tracing + Tempo](#357-全链路追踪--micrometer-tracing--tempo)
        3.5.8 [Redisson 分布式锁 —— 秒杀级并发控制](#358-redisson-分布式锁--秒杀级并发控制)
        3.5.9 [Spring Cloud 最新趋势与项目结合](#359-spring-cloud-最新趋势与项目结合)
        3.5.10 [分布式架构中的设计取舍与反模式规避](#3510-分布式架构中的设计取舍与反模式规避)
4. [技术栈矩阵](#4-技术栈矩阵)
5. [关键技术决策与选型理由](#5-关键技术决策与选型理由)
6. [核心模块详细设计](#6-核心模块详细设计)
7. [API 接口设计](#7-api-接口设计)
8. [数据架构](#8-数据架构)
9. [核心业务流程时序图](#9-核心业务流程时序图)
10. [安全设计](#10-安全设计)
11. [流式响应与 SSE 处理方案](#11-流式响应与-sse-处理方案)
12. [AI 成本控制策略](#12-ai-成本控制策略)
13. [可观测性与运维](#13-可观测性与运维)
14. [部署与持续交付](#14-部署与持续交付)
15. [设计模式应用总结](#15-设计模式应用总结)
16. [总结](#16-总结)

---

## 1. 引言

### 1.1 项目背景

CareerForge AI 是一个面向校园招聘与实习求职场景的一站式智能平台。当前求职市场存在三大痛点：

- **简历同质化严重**：大量学生简历缺乏针对性优化，HR 平均浏览时间不足 10 秒
- **面试准备低效**：缺乏真实模拟环境，多数人靠背题而非理解
- **信息过载**：海量岗位与面经信息难以高效匹配个人需求

系统围绕 **简历优化、岗位推荐、模拟面试、知识库问答、面试复盘** 五大核心业务，以大规模语言模型为驱动，融合经典 Java 企业级技术栈，构建高可用、可观测、易扩展的微服务系统。

### 1.2 设计目标

| 目标 | 说明 |
|------|------|
| AI 驱动效率提升 | 利用 LLM + RAG 技术覆盖求职全链路，提升简历质量与面试能力 |
| 工程能力体现 | 构建生产级 Java 后端，体现扎实的设计模式、并发、分布式能力 |
| 技术融合 | 实现现代技术（虚拟线程、RAG、向量数据库）与传统技术（MyBatis、AOP、分布式锁）的深度结合 |
| 可观测与弹性 | 完整的指标监控、链路追踪、告警体系与弹性策略 |
| 成本可控 | 多级模型路由、配额管理、预算告警，确保 AI 调用成本可预测 |

### 1.3 适用范围

本文档面向技术评审、毕业答辩、项目展示等场景，涵盖产品方案、技术架构、数据设计、运维方案的全方位说明。

---

## 2. 产品方案

### 2.1 用户角色

| 角色 | 核心需求 | 核心功能 |
|------|----------|----------|
| 求职者（学生） | 找实习/校招、优化简历、模拟面试 | 简历优化、岗位推荐、AI 模拟面试、面经搜索 |
| HR / 面试官 | 发布岗位、筛选候选人 | 岗位管理、简历筛选（扩展） |
| 管理员 | 系统运维、成本管控 | 配额管理、模型路由、数据看板 |

### 2.2 核心功能地图

```
┌───────────────────────────────────────────────────────┐
│                   CareerForge AI                       │
├───────────────┬───────────────┬───────────────────────┤
│  简历优化      │  岗位推荐      │  模拟面试              │
│  · 上传解析    │  · 语义搜索    │  · 出题引擎            │
│  · 结构化抽取  │  · 混合排序    │  · 实时对话            │
│  · AI 建议     │  · 匹配分析    │  · 多维评价            │
│  · PDF 导出    │  · 个性化推荐  │  · 语音交互（扩展）     │
├───────────────┼───────────────┼───────────────────────┤
│  知识库问答    │  用户中心      │  面试复盘              │
│  · 文档上传    │  · 认证授权    │  · 录音回放            │
│  · RAG 检索    │  · 配额管理    │  · 分析报告            │
│  · 引用溯源    │  · 角色权限    │  · 进步追踪            │
└───────────────┴───────────────┴───────────────────────┘
```

---

## 3. 总体架构

### 3.1 为什么选择微服务架构

作为个人项目选择微服务架构的核心原因：

| 考量点 | 说明 |
|--------|------|
| **展示分布式能力** | 服务治理、远程调用、配置中心、链路追踪是后端核心能力，模块化单体无法体现 |
| **技术验证** | 各服务使用不同的 AI 集成模式（RAG / Function Calling / Streaming），独立部署便于独立验证 |
| **可演进的拆分** | 从项目开始即设计清晰的边界，后续可平滑演进为真分布式部署 |
| **实用主义降级** | 本地开发阶段所有服务可合并在同一 JVM 运行（Spring Modulith 风格），生产再独立部署 |

### 3.2 架构分层图

```text
┌─────────────────────────────────────────────────────────────────────────────┐
│                        客户端层 (Client Layer)                                │
│              Next.js 14 (Web) · 微信小程序 (扩展) · Postman (调试)            │
└───────────────────────────────────┬─────────────────────────────────────────┘
                                    │ HTTPS / WSS / SSE
┌───────────────────────────────────▼─────────────────────────────────────────┐
│                    API 网关层 (Gateway Layer)                                 │
│  Spring Cloud Gateway 4.x                                                   │
│  · 路由转发（基于 Path 谓词） · JWT 验签（GatewayAuthFilter）                  │
│  · 网关级限流（Redis Token Bucket）· 熔断降级（CircuitBreaker Filter）         │
│  · 统一 CORS · 请求日志 + TraceId 注入                                       │
│  · 配置热更新（Nacos Config Listener → 路由表动态刷新）                       │
└──────┬──────────┬──────────┬──────────┬──────────────────┬──────────────────┘
       │          │          │          │                  │
┌──────▼──┐ ┌─────▼─────┐ ┌─▼────────┐ ┌▼──────────┐ ┌───▼────────────┐
│  简历    │ │  推荐      │ │  面试     │ │  知识库    │ │  用户           │
│  服务    │ │  服务      │ │  服务     │ │  服务      │ │  服务           │
│ resume- │ │recommend- │ │interview-│ │knowledge- │ │ user-service   │
│ service │ │service    │ │service   │ │service    │ │                │
├─────────┤ ├───────────┤ ├──────────┤ ├───────────┤ ├────────────────┤
│ Spring  │ │ Spring AI │ │ Spring AI│ │ LangChain4j│ │ Spring         │
│ AI 主线  │ │ Embedding │ │ Chat     │ │ 文档分割   │ │ Security       │
│ · 结构化 │ │ · 向量化  │ │ · 出题   │ │ · RAG     │ │ · JWT          │
│ · 优化   │ │ · 重排序  │ │ · 评价   │ │ · 混合检索│ │ · RBAC         │
└────┬─────┘ └─────┬─────┘ └────┬─────┘ └─────┬─────┘ └───────┬────────┘
     │             │            │             │               │
┌────▼─────────────▼────────────▼─────────────▼───────────────▼────────────┐
│                      服务治理中间件层 (Middleware Layer)                    │
│                                                                           │
│  Nacos 2.4.x               Spring Cloud LoadBalancer      Resilience4j   │
│  · 服务注册与发现            · 加权轮询负载均衡            · 熔断降级       │
│  · 配置中心 + 热更新         · 服务实例缓存 30s            · 滑动窗口限流   │
│  · 命名空间隔离               · 健康检测联动                · 超时隔离      │
│                                                                           │
│  Seata 2.x (AT)            Micrometer Tracing           OpenFeign 4.x    │
│  · 分布式事务                · 全链路追踪                  · 声明式调用     │
│  · 二阶段提交                · Tempo + Grafana            · Fallback 降级  │
│  · 自动回滚补偿              · W3C Trace Context          · 请求拦截器     │
└───────────────────────────────────────────────────────────────────────────┘
                                    │
┌───────────────────────────────────▼─────────────────────────────────────────┐
│                       数据与中间件层 (Data Layer)                             │
│                                                                             │
│  ┌──────────┐ ┌──────────┐ ┌──────────┐ ┌──────────┐ ┌──────────────────┐  │
│  │  消息队列  │ │ 定时任务  │ │ 向量数据库 │ │ 关系型   │ │  搜索引擎        │  │
│  │ RabbitMQ │ │ XXL-JOB │ │ Milvus   │ │ 数据库   │ │ Elasticsearch   │  │
│  │ 3.13     │ │ 2.4.x   │ │ 2.4.x    │ │ PG 16   │ │ 8.x             │  │
│  │ · 死信   │ │ · 离线  │ │ · 语义   │ │ · 分库  │ │ · 全文检索      │  │
│  │ · 延迟   │ │ · 报表  │ │ · 召回   │ │ · 分表  │ │ · IK 分词       │  │
│  │ · 惰性   │ │ · 清理  │ │ · KNN    │ │ · 读写  │ │ · 聚合查询      │  │
│  └──────────┘ └──────────┘ └──────────┘ └──────────┘ └──────────────────┘  │
│  ┌──────────┐ ┌──────────┐ ┌───────────────────────────────────────────┐  │
│  │  缓存     │ │ 分布式锁  │ │   可观测性                                │  │
│  │  Redis 7 │ │ Redisson │ │   Prometheus + Grafana + Loki + Tempo     │  │
│  │ · 会话   │ │ · Lock   │ │   · 6 项 AI 自定义指标                     │  │
│  │ · 配额   │ │ · RLock  │ │   · 全链路追踪 + OpenTelemetry            │  │
│  │ · 热点   │ │ · 信号量 │ │   · 5 级告警规则                          │  │
│  └──────────┘ └──────────┘ └───────────────────────────────────────────┘  │
└───────────────────────────────────────────────────────────────────────────┘
```

### 3.3 Spring Cloud 组件集成关系

```text
┌─────────────────────────────────────────────────────────────────┐
│                   Spring Cloud 组件调用链路                        │
├─────────────────────────────────────────────────────────────────┤
│                                                                   │
│  请求入口                                                          │
│     │                                                             │
│     ▼                                                             │
│  Spring Cloud Gateway ───→ Nacos（路由动态刷新）                    │
│     │                                                             │
│     │  JWT 校验通过 → 负载均衡                                     │
│     │  (Spring Cloud LoadBalancer ← Nacos 实例列表)                │
│     │                                                             │
│     ▼                                                             │
│  OpenFeign 声明式调用 (服务间)                                      │
│     │                                                             │
│     ├── Resilience4j 熔断降级 ← 失败率阈值                          │
│     ├── Micrometer Tracing 链路追踪 ← TraceId 传播                 │
│     ├── Seata 分布式事务 ← 跨服务写操作                              │
│     └── Nacos Config ← 配置热更新                                  │
│                                                                   │
│  数据层调用                                                        │
│     ├── Redis/Redisson 分布式缓存 + 锁                              │
│     ├── RabbitMQ 消息异步解耦                                      │
│     └── ShardingSphere 分库分表 ← 读写分离                          │
│                                                                   │
└─────────────────────────────────────────────────────────────────┘
```

### 3.4 服务划分

| 微服务名称 | 主要职责 | 关键 AI 结合点 |
|------------|----------|----------------|
| `resume-service` | 简历上传解析、结构化提取、AI 优化建议、PDF 生成 | LLM 简历分析、责任链解析流水线 |
| `recommend-service` | 岗位向量搜索、混合排序、个性化推荐 | 向量相似度 + LLM 重排序 |
| `interview-service` | 模拟面试会话管理、AI 出题、回答评价、语音交互 | LLM 对话管理、Function Calling |
| `knowledge-service` | 面经/八股文知识库管理、RAG 问答 | 文档分割、嵌入、混合检索 |
| `user-service` | 用户认证、角色权限、配额管理 | 资源控制 |

### 3.5 Spring Cloud 分布式架构详解

#### 3.5.1 版本选型与生态全景

| 版本代 | 代号 | Spring Boot 基线 | 关键特性 | 本项目选择 |
|--------|------|------------------|----------|-----------|
| 2024.0.x | — | 3.4.x | 虚拟线程深度集成、Spring AI 原生支持、GraalVM Native Image 优化 | ✅ **主线** |
| 2023.0.x | Leyton | 3.2.x | 观察性 API 增强、HTTP Interface 声明式客户端、AOT 编译 | 兼容参考 |
| 2022.0.x | Kilburn | 3.0.x | OAuth2 重构、@AutoObservation 注解 | 已归档 |

> **选型决策**：采用 Spring Cloud 2024.x 主线版本，该版本与 Java 21 虚拟线程深度适配，同时提供 Spring AI 的原生集成支持。项目中的每个 Spring Cloud 组件都基于此版本确定。

**Spring Cloud 组件依赖管理**：
```xml
<!-- 统一 BOM 管理，避免版本冲突 -->
<dependencyManagement>
    <dependencies>
        <dependency>
            <groupId>org.springframework.cloud</groupId>
            <artifactId>spring-cloud-dependencies</artifactId>
            <version>2024.0.0</version>
            <type>pom</type>
            <scope>import</scope>
        </dependency>
        <!-- 国产组件独立管理 -->
        <dependency>
            <groupId>com.alibaba.cloud</groupId>
            <artifactId>spring-cloud-alibaba-dependencies</artifactId>
            <version>2023.0.1.0</version>
            <type>pom</type>
            <scope>import</scope>
        </dependency>
    </dependencies>
</dependencyManagement>
```

#### 3.5.2 组件选型矩阵（16 个分布式关注点）

| 分布式关注点 | 选型组件 | 替代方案 | 核心配置/类 | 选型理由 |
|-------------|----------|----------|-------------|----------|
| **服务注册与发现** | Nacos 2.4.x | Eureka / Consul / Zookeeper | `@EnableDiscoveryClient` | 注册中心 + 配置中心二合一，降低运维复杂度；支持 CP+AP 混合模式 |
| **配置中心** | Nacos Config | Spring Cloud Config / Apollo | `@RefreshScope` + `bootstrap.yml` | 与注册中心统一管控；支持配置热更新、灰度发布、版本回滚 |
| **API 网关** | Spring Cloud Gateway 4.x | Zuul / Kong / APISIX | `RouteLocator` + `GatewayFilter` | 非阻塞响应式（WebFlux），与虚拟线程完美配合；内置限流/熔断/重试过滤器 |
| **负载均衡** | Spring Cloud LoadBalancer | Ribbon（维护模式） | `@LoadBalanced` + `ServiceInstanceListSupplier` | Spring Cloud 官方维护，支持响应式、缓存、健康检测联动 |
| **服务容错** | Resilience4j 2.x + Sentinel 1.8 | Hystrix（已停更） | `@CircuitBreaker` + `@RateLimiter` | 滑动窗口限流 + 熔断降级；Sentinel 提供可视化控制台（实时监控 + 规则推送） |
| **远程调用** | OpenFeign 4.x + HTTP Interface | Dubbo / gRPC | `@FeignClient` + `FallbackFactory` | 声明式 REST 调用，开发效率高；集成 Resilience4j 实现熔断降级 |
| **分布式事务** | Seata 2.x（AT 模式） | TCC / Saga / 本地消息表 | `@GlobalTransactional` | 对业务代码侵入最小，自动二阶段提交 + 回滚补偿，面试展示加分 |
| **链路追踪** | Micrometer Tracing + Grafana Tempo | SkyWalking / Zipkin | `ObservationRegistry` + `Tracer` | Micrometer 统一指标模型，与 Grafana 全家桶串联；W3C Trace Context 标准 |
| **分布式锁** | Redisson 3.x | ZooKeeper Curator / Redis SETNX | `RedissonClient.getLock()` | 支持可重入锁、公平锁、读写锁、信号量；WatchDog 自动续期 |
| **消息异步** | RabbitMQ 3.13 | RocketMQ / Kafka | `RabbitTemplate` + `@RabbitListener` | 死信队列 + 延迟消息 + 惰性队列，成熟稳定，与 Spring Cloud Bus 集成 |
| **分库分表** | ShardingSphere 5.x | MyCat / Vitess | `@ShardingTableRule` | 读写分离 + 水平分片，面试涉及率高的中间件 |
| **服务网关安全** | Spring Security OAuth2 Resource Server | Shiro / 自研 | `SecurityWebFilterChain` + JWT | 响应式安全模型（WebFlux），网关统一下发认证 |
| **配置管理** | Nacos Config + Spring Cloud Bus | Apollo / Consul | `@RefreshScope` + `@RabbitListener` | 配置变更 → Bus 广播 → 各实例热更新，无需重启 |
| **定时调度** | XXL-JOB 2.4.x | Quartz / Elastic-Job | `@XxlJob("jobName")` | 分布式调度器 + 任务分片 + 失败告警，UI 管理界面完善 |
| **健康检查** | Spring Boot Actuator + K8s Probes | 自定义 | `/actuator/health` + `livenessProbe` | 标准健康端点 + 自定义 Indicator；K8s 存活/就绪探测 |
| **容器编排** | Docker + Kubernetes + Istio | 原生 Docker | Helm Chart + Istio VirtualService | 灰度发布、流量镜像、服务网格安全策略 |

#### 3.5.3 Nacos 服务注册与配置中心实战

**双角色统一管控 —— 注册中心 + 配置中心**：

```yaml
# bootstrap.yml —— 每个微服务的统一配置
spring:
  application:
    name: resume-service                  # 服务名 → Nacos 服务名 + 配置 data-id 前缀
  cloud:
    nacos:
      discovery:
        server-addr: nacos:8848            # 注册中心地址
        namespace: careerforge-dev         # 命名空间隔离环境
        group: CAREERFORGE_GROUP           # 服务分组
        heart-beat-interval: 5             # 心跳间隔（秒）—— 快速感知实例变化
        heart-beat-timeout: 15             # 心跳超时（秒）—— 超过则标记不健康
        weight: 1.0                        # 负载权重 —— 灰度场景可按权重分流
      config:
        server-addr: nacos:8848            # 配置中心地址（与注册中心共用）
        namespace: careerforge-dev
        file-extension: yaml
        refresh-enabled: true              # 配置变更 → 自动热注入 @RefreshScope
        group: CAREERFORGE_GROUP
        shared-configs:                    # 共享配置（多个服务复用）
          - data-id: common-datasource.yaml   # 数据库连接池公共配置
            refresh: true
          - data-id: common-ai.yaml           # AI 模型参数公共配置
            refresh: true
          - data-id: common-redis.yaml        # Redis 连接公共配置
            refresh: true
```

**配置热更新工作流**：
```text
运维修改 Nacos 配置
        ↓
Nacos Config Server 推送变更事件
        ↓
Spring Cloud Bus (RabbitMQ) 广播到所有实例
        ↓
各服务 @RefreshScope Bean 自动销毁 → 重新注入新配置
        ↓
服务无需重启 → 零停机配置变更
```

**配置优先级规则**（从高到低）：
| 优先级 | 配置来源 | 示例 | 场景 |
|--------|----------|------|------|
| 1（最高） | JVM 启动参数 | `-Dai.model.tier=premium` | 调试/紧急热修复 |
| 2 | Nacos 服务级配置 | `resume-service-dev.yaml` | 服务独有配置（数据源、Key） |
| 3 | Nacos 共享配置 | `common-datasource.yaml` | 多个服务共用（连接池参数） |
| 4 | Git 本地 `application.yaml` | `application-dev.yaml` | 开发环境默认值 |

#### 3.5.4 Spring Cloud Gateway —— 统一网关横切能力

**网关职责全景**：
```text
┌─────────────────────────────────────────────────────────────────────────┐
│                        Spring Cloud Gateway 4.x                          │
│                                                                           │
│  请求到达 ─→ ① JWT 白名单校验 ─→ ② 全局限流 ─→ ③ 路由匹配 ─→ ④ 过滤器链    │
│                                                                           │
│  ┌─────────────────────────────────────────────────────────────────────┐  │
│  │  预过滤器链 (Pre-Filter Chain)                                       │  │
│  │  ┌──────────────┐  ┌──────────────┐  ┌──────────────────────────┐   │  │
│  │  │ AuthFilter   │  │ RateLimit    │  │ RequestLoggingFilter     │   │  │
│  │  │ · JWT 验签   │  │ · 令牌桶     │  │ · TraceId 注入 MDC       │   │  │
│  │  │ · 白名单放行  │  │ · Redis 存储 │  │ · 记录请求路径/参数      │   │  │
│  │  │ · RBAC 角色  │  │ · 自定义配速  │  │ · 耗时统计              │   │  │
│  │  └──────────────┘  └──────────────┘  └──────────────────────────┘   │  │
│  └─────────────────────────────────────────────────────────────────────┘  │
│                                    ↓                                      │
│                      路由表 + 负载均衡（动态刷新）                          │
│                                    ↓                                      │
│  ┌─────────────────────────────────────────────────────────────────────┐  │
│  │  后过滤器链 (Post-Filter Chain)                                      │  │
│  │  ┌──────────────┐  ┌──────────────┐  ┌──────────────────────────┐   │  │
│  │  │ Circuit      │  │ RetryFilter  │  │ ResponseWrapper          │   │  │
│  │  │ Breaker      │  │ · 下游失败   │  │ · 统一响应包装            │   │  │
│  │  │ · 熔断降级    │  │ · 重试3次    │  │ · 错误码统一格式化        │   │  │
│  │  │ · 降级返回    │  │ · 指数退避   │  │ · CORS Header 注入       │   │  │
│  │  └──────────────┘  └──────────────┘  └──────────────────────────┘   │  │
│  └─────────────────────────────────────────────────────────────────────┘  │
└─────────────────────────────────────────────────────────────────────────┘
```

**核心配置源码**：
```yaml
spring:
  cloud:
    gateway:
      # 路由表 —— 支持从 Nacos 动态刷新
      routes:
        - id: resume-service
          uri: lb://resume-service                        # lb:// → LoadBalancer 解析
          predicates:
            - Path=/v1/resumes/**                         # 路径匹配
            - Header=X-Request-Source, \d+                # 请求头校验
          filters:
            - StripPrefix=1                               # 去除前缀转发
            - name: RequestRateLimiter                    # 网关级限流
              args:
                key-resolver: "#{@userKeyResolver}"       # 限流 Key（用户ID）
                redis-rate-limiter:
                  replenishRate: 100                       # 令牌填充速率（个/秒）
                  burstCapacity: 200                       # 令牌桶容量
            - name: CircuitBreaker                        # 熔断降级
              args:
                name: resumeServiceCB
                fallbackUri: forward:/fallback/resume     # 降级返回路径
            - name: Retry                                 # 重试策略
              args:
                retries: 3
                statuses: BAD_GATEWAY, SERVICE_UNAVAILABLE
                methods: GET, POST
                backoff:
                  firstBackoff: 500ms
                  maxBackoff: 5s
                  factor: 2

      # 全局过滤器 —— 对路由表所有路由生效
      default-filters:
        - AddRequestHeader=X-Gateway-Requested, true     # 标记网关已处理
        - DedupeResponseHeader=Access-Control-Allow-Origin # 去重 CORS Header

      # HTTP 客户端配置 —— 影响 LLM 流式响应
      httpclient:
        pool:
          max-connections: 200                            # 连接池上限
          max-pending-acquire: 1000                        # 等待队列
        connect-timeout: 5000                              # 连接超时（ms）
        response-timeout: 30s                              # 响应超时（非 SSE 路由）
```

**自定义网关过滤器 —— JWT 认证**：
```java
@Component
@Slf4j
public class GatewayAuthFilter implements GlobalFilter, Ordered {

    private static final List<String> WHITE_LIST = List.of(
        "/v1/auth/login", "/v1/auth/refresh", "/actuator/health"
    );

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();

        // 白名单放行
        if (WHITE_LIST.stream().anyMatch(path::startsWith)) {
            return chain.filter(exchange);
        }

        // JWT 验签
        String token = extractToken(request);
        if (token == null) {
            return unauthorized(exchange, "Missing token");
        }
        try {
            Claims claims = Jwts.parser()
                .verifyWith(SECRET_KEY)
                .build()
                .parseSignedClaims(token)
                .getPayload();
            // 注入用户信息到请求头 → 下游微服务直接读取
            ServerHttpRequest mutated = request.mutate()
                .header("X-User-Id", claims.getSubject())
                .header("X-User-Role", claims.get("role", String.class))
                .build();
            return chain.filter(exchange.mutate().request(mutated).build());
        } catch (JwtException e) {
            log.warn("JWT verification failed: {}", e.getMessage());
            return unauthorized(exchange, "Invalid token");
        }
    }
}
```

#### 3.5.5 OpenFeign —— 声明式服务间调用

```java
// ===== 接口定义 =====
@FeignClient(
    name = "recommend-service",                    // 目标服务名（Nacos 服务发现）
    path = "/v1/recommend",                        // 请求路径前缀
    fallbackFactory = RecommendFallbackFactory.class,  // 熔断降级工厂
    configuration = FeignMultipartConfig.class      // 多类型序列化配置
)
public interface RecommendClient {

    @PostMapping("/search")
    Result<RecommendResponse> hybridSearch(@RequestBody RecommendRequest request);

    @GetMapping("/jobs/{id}")
    Result<JobDetail> getJobDetail(@PathVariable("id") Long jobId);

    @PostMapping("/match/batch")
    Result<List<MatchResult>> batchMatch(@RequestBody BatchMatchRequest request);
}

// ===== 熔断降级工厂 =====
@Slf4j
@Component
public class RecommendFallbackFactory implements FallbackFactory<RecommendClient> {

    @Override
    public RecommendClient create(Throwable cause) {
        return new RecommendClient() {
            @Override
            public Result<RecommendResponse> hybridSearch(RecommendRequest request) {
                log.error("推荐服务调用失败，触发熔断降级。原因：", cause);
                return Result.error(503, "推荐服务暂时不可用，请稍后重试");
            }

            @Override
            public Result<JobDetail> getJobDetail(Long jobId) {
                // 兜底：从本地缓存获取（如果存在）
                JobDetail cached = LocalCache.get("job:" + jobId);
                return cached != null ? Result.ok(cached) : Result.error(503, "岗位详情暂不可用");
            }
        };
    }
}

// ===== Resilience4j 熔断配置 =====
// application.yaml
resilience4j:
  circuitbreaker:
    instances:
      recommend-service:
        sliding-window-size: 10                    # 滑动窗口大小
        minimum-number-of-calls: 5                  # 最少调用次数（超过才开始计算）
        failure-rate-threshold: 50                  # 失败率阈值（%）
        wait-duration-in-open-state: 30s            # 开启状态持续时间
        permitted-number-of-calls-in-half-open-state: 3  # 半开状态允许探活次数
        automatic-transition-from-open-to-half-open-enabled: true
  timelimiter:
    instances:
      recommend-service:
        timeout-duration: 5s                       # 调用超时

// ===== 注册 @FeignClient 开启 =====
@SpringBootApplication
@EnableDiscoveryClient
@EnableFeignClients(basePackages = "com.careerforge.client")
public class ResumeServiceApplication { ... }
```

#### 3.5.6 Seata 分布式事务 —— AT 模式实战

**适用场景边界**：
| 场景 | 是否使用 Seata | 理由 |
|------|---------------|------|
| 简历优化全链路（保存简历 + 扣配额 + 记日志） | ✅ 使用 AT | 跨服务写操作，任一失败需全部回滚 |
| AI 调用 + 配额扣除 | ❌ 不使用 | AI 调用不可回滚，采用"最终一致性 + 对账" |
| 面试评价写入 + 历史记录 | ✅ 使用 AT | 强一致性要求，评价数据不可部分写入 |
| RAG 文档摄入（向量 + 原文） | ❌ 不使用 | 向量与原文松耦合，允许最终一致 |

**Seata AT 模式原理**：
```text
TM (事务发起方)                     TC (事务协调器 Seata Server)
     │                                      │
     │  @GlobalTransactional                  │
     ┌──────────────────────────────────────────────────┐
     │  Phase 1: 执行本地 SQL                            │
     │  ① 解析 SQL，生成 BEFORE/AFTER 镜像               │
     │  ② 执行本地事务（业务 SQL + undo_log 表）          │
     │  ③ 立即提交本地事务 ──→ 释放数据库锁                │
     └──────────┬───────────────────────────────────────┘
                │ Branch Commit 请求
                ▼
     ┌──────────────────────────────────────────────────┐
     │  Phase 2: 全局提交 或 全局回滚                     │
     │  ① 提交：异步删除 undo_log（最终清理）              │
     │  ② 回滚：根据 undo_log 镜像生成反向 SQL             │
     │     ┌─── BEFORE 镜像 → 恢复原始数据                 │
     │     │   对比 AFTER 镜像 → 检测脏写                  │
     │     └─── 脏写检测通过 → 补偿成功                    │
     └──────────────────────────────────────────────────┘
```

**本项目 Seata 配置**：
```yaml
seata:
  enabled: true
  application-id: resume-service              # 微服务标识
  tx-service-group: careerforge_tx_group      # 事务分组
  service:
    vgroup-mapping:
      careerforge_tx_group: default           # 分组 → Seata 集群映射
    grouplist:
      default: seata-server:8091              # TC Server 地址
  config:
    type: nacos                                # 配置中心使用 Nacos
    nacos:
      server-addr: nacos:8848
      data-id: seata-config.yaml
  registry:
    type: nacos                                # 注册到 Nacos 进行服务发现
    nacos:
      application: seata-server
      server-addr: nacos:8848
```

```java
// AT 模式 —— 全局事务入口
@Service
public class ResumeOptimizeService {

    @GlobalTransactional(
        name = "resume-optimize-full-chain",   // 事务名（用于监控）
        rollbackFor = Exception.class,          // 所有异常触发回滚
        timeoutMills = 30000                     // 全局超时 30s
    )
    public void optimizeResumeFullChain(Long userId, String fileKey) {
        // Step 1: 简历解析与优化（resume-service 本地事务）
        ResumeRecord record = resumeProcessService.process(fileKey);
        resumeMapper.insert(record);

        // Step 2: 扣除用户配额（user-service 远程调用 —— RM 1）
        quotaClient.deductQuota(userId, "resume", 1);

        // Step 3: 记录操作日志（knowledge-service 远程调用 —— RM 2）
        logClient.recordOperation(userId, "resume_optimize", record.getId());

        // Step 4: 发送异步通知（与事务无关，MQ 发送在事务外）
        rabbitTemplate.convertAndSend("notification.exchange",
            "resume.optimized", new NotificationEvent(userId, record.getId()));

        // 所有 RM 二阶段 Prepare 成功 → TC 下发 Global Commit
        // 任意 RM Prepare 失败 → TC 下发 Global Rollback
    }
}
```

#### 3.5.7 全链路追踪 —— Micrometer Tracing + Tempo

**追踪传播路径**：
```text
                         [Trace ID: 0af7651916cd43dd8448eb211c80319c]
                                   │
                ┌──────────────────▼───────────────────┐
                │   Gateway: auth + rate-limit          │
                │   Span: gateway.filter.auth           │
                │   Span: gateway.filter.ratelimit      │
                └──────────────────┬───────────────────┘
                                   │ HTTP Header: traceparent
                ┌──────────────────▼───────────────────┐
                │   resume-service: resume pipeline     │
                │   Span: resume.parse                  │
                │   Span: resume.desensitize            │
                │   Span: resume.extract ───────────────┼──── AI LLM API
                │   Span: resume.optimize ──────────────┼──── AI LLM API
                └──────────────────┬───────────────────┘
                                   │ HTTP Header: traceparent
                ┌──────────────────▼───────────────────┐
                │   user-service: quota deduction       │
                │   Span: quota.deduct                  │
                │   Span: quota.redis                   │
                └──────────────────┬───────────────────┘
                                   │
                                   ▼
              ┌──────────────────────────────────────────┐
              │  Tempo: Trace 持久化 + 检索              │
              │  Grafana: Trace 可视化 + 服务拓扑图      │
              └──────────────────────────────────────────┘
```

**关键配置与代码**：
```yaml
# 统一追踪配置（每个微服务）
management:
  tracing:
    sampling:
      probability: 1.0               # 开发环境全采样，生产建议 0.1～0.5
    propagation:
      type: W3C                       # W3C Trace Context 标准（兼容 OpenTelemetry）
  zipkin:
    tracing:
      endpoint: http://tempo:4318/v1/traces  # OTLP over HTTP 导出
  observations:
    key-values:
      application: ${spring.application.name}  # 附加服务名标签
```

```java
// 自定义 AI 调用追踪
@Aspect
@Component
public class AiCallTracingAspect {
    private final Tracer tracer;
    private final MeterRegistry meterRegistry;

    @Around("@annotation(com.careerforge.annotation.TraceAiCall)")
    public Object traceAiCall(ProceedingJoinPoint pjp) throws Throwable {
        Span span = tracer.spanBuilder("ai.call")
            .setAttribute("ai.model", resolveModelName(pjp))
            .setAttribute("ai.operation", pjp.getSignature().getName())
            .setSpanKind(SpanKind.CLIENT)              // 标记为客户端出口
            .startSpan();

        long start = System.nanoTime();
        boolean isError = false;
        try (Scope scope = span.makeCurrent()) {
            Object result = pjp.proceed();
            long tokens = extractTokenUsage(result);
            span.setAttribute("ai.tokens.total", tokens);
            return result;
        } catch (Exception e) {
            isError = true;
            span.setAttribute("ai.error", e.getMessage());
            span.recordException(e);
            throw e;
        } finally {
            span.end();
            // 记录自定义指标
            Timer.Sample sample = Timer.start(meterRegistry);
            sample.stop(Timer.builder("ai.call.duration")
                .tag("model", span.getAttribute("ai.model"))
                .tag("status", isError ? "error" : "success")
                .register(meterRegistry));
        }
    }
}
```

#### 3.5.8 Redisson 分布式锁 —— 秒杀级并发控制

```java
@Configuration
public class RedissonConfig {
    @Bean
    public RedissonClient redissonClient() {
        Config config = new Config();
        config.useSingleServer()
            .setAddress("redis://redis:6379")
            .setConnectionPoolSize(64)
            .setConnectionMinimumIdleSize(16);
        // 支持编解码 —— LZ4 压缩大对象
        config.setCodec(new Lz4CompressionCodec());
        return Redisson.create(config);
    }
}

// 简历处理 —— 分布式锁防止重复提交
@Service
public class ResumeProcessService {

    @Async  // Java 21 虚拟线程执行
    public void processResume(Long userId, String fileKey) {
        // 锁 Key = 业务维度 + 用户 ID，粒度最细
        RLock lock = redissonClient.getLock("resume:process:" + userId);

        try {
            // tryLock 非阻塞等待 —— 失败立即返回不排队
            if (!lock.tryLock(5, 60, TimeUnit.SECONDS)) {
                log.warn("用户 {} 简历正在处理中，跳过重复提交", userId);
                return;
            }
            resumePipeline.execute(fileKey);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("简历处理被中断", e);
        } finally {
            // WatchDog 自动续期 —— 默认 30s，业务未完成自动延长
            if (lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }
}

// 多锁模式 —— 面试会话创建 + 配额扣减（需要两把锁）
public InterviewSession createInterviewSafe(Long userId, String jdId) {
    RLock userLock = redissonClient.getLock("interview:user:" + userId);
    RLock quotaLock = redissonClient.getLock("quota:interview:" + userId);

    // 同时获取两把锁（原子操作，避免死锁）
    RedissonMultiLock multiLock = new RedissonMultiLock(userLock, quotaLock);
    try {
        multiLock.lock(10, TimeUnit.SECONDS);
        // 扣配额 + 创建会话（两把锁保护两个资源）
        quotaService.deductQuota(userId, "interview");
        return interviewService.createSession(userId, jdId);
    } finally {
        multiLock.unlock();
    }
}
```

#### 3.5.9 Spring Cloud 最新趋势与项目结合

**趋势 1：Spring AI 与 Spring Cloud 原生集成**
- Spring AI 1.0.x 的 `ChatClient` / `EmbeddingClient` 自动注入 Micrometer 指标
- LLM 调用默认加入链路追踪（span name = `ai.call`，属性包含 model / tokens）
- `FunctionCallback` 与 `@Bean` 机制结合，Spring 容器管理 AI 工具函数生命周期
- **本项目**：所有 LLM 调用统一走 Spring AI，天然获得可观测性

**趋势 2：GraalVM Native Image + AOT 编译**
- Spring Boot 3.x + `spring-aot` 插件，提前编译消除反射开销
- 微服务镜像从 200MB (JRE) → 40MB (Native)，启动 5s → 0.3s
- **本项目应用**：`gateway` + `user-service` 两个无 AI 依赖的服务优先 Native Image 编译
- 注意：Spring AI 的 `@FunctionBean` 暂不支持 Native Image（有 Issue），含 AI 的服务暂缓

**趋势 3：虚拟线程（Project Loom）深度优化**
- Spring Cloud Gateway 4.x + Spring Boot 3.4 默认支持虚拟线程
- `spring.threads.virtual.enabled=true` — 全局开启，Servlet 容器 + `@Async` 自动虚拟化
- OpenFeign 调用使用虚拟线程包装：IO 密集型远程调用不阻塞 Carrier 线程
- **性能提升**：模拟高并发场景（100 并发简历解析），虚拟线程吞吐量提升 3-5 倍
- 限制：同步锁（`synchronized`）和 JNI 调用在虚拟线程中需谨慎（pinned 问题）

**趋势 4：Kubernetes Native + Istio 服务网格**
- 服务发现双层治理：Nacos (应用层) + K8s Service (基础设施层)
- `spring.cloud.kubernetes.discovery` — 当 Nacos 不可用时，降级到 K8s API 发现
- Istio 接管：东西向流量（mTLS 服务间加密）+ 南北向流量（Ingress Gateway）
- **灰度发布**：Istio VirtualService + DestinationRule 按 Header 分流
- **流量镜像**：新版本上线前镜像 10% 流量到影子 Pod，对比行为差异

**趋势 5：OpenTelemetry 可观测性标准化**
- Spring Cloud 2024.x 默认通过 Micrometer + OTLP 协议导出
- 三大信号统一：Metrics (Prometheus) + Traces (Tempo) + Logs (Loki)
- 自定义 `ObservationHandler` — AI 调用的 Token 消耗、模型延迟、配额拒绝一键接入
- **本项目**：Grafana AI Overview Dashboard 汇总所有信号

**趋势 6：响应式编程 + 虚拟线程融合**
- WebFlux (Gateway) 与虚拟线程 (业务服务) 最佳分工：
  - 网关层：WebFlux 非阻塞（高吞吐连接管理）
  - 业务层：虚拟线程（简化编程模型，不必写 Flux/Mono）
- SSE 流式响应：Gateway 配置 `response-timeout=0` + WebFlux 零拷贝转发，LLM Token 直达前端

**趋势 7：配置灰度发布与变更审计**
- Nacos Config Listener + Spring Cloud Bus → 配置变更全链路可追溯
- 配置变更记录：`who changed what at when` → 写入审计日志表
- 变更影响面分析：配置 `data-id` → 哪些微服务引用了该配置 → 自动通知相关负责人

#### 3.5.10 分布式架构中的设计取舍与反模式规避

| 决策点 | 我们的选择 | 反模式 | 原因 |
|--------|-----------|--------|------|
| 分布式事务粒度 | 仅跨服务写操作使用 Seata AT | 所有远程调用都加 `@GlobalTransactional` | AT 事务有性能开销，AI 调用不可回滚 |
| 服务间调用方式 | 同步 OpenFeign + 异步 MQ 混合 | 全同步 / 全异步 | 实时查询走同步(岗位详情)，最终一致走异步(通知) |
| 网关职责边界 | 路由 + 认证 + 限流，不处理业务逻辑 | 网关内写业务代码 | 网关应保持轻量，业务逻辑下沉到微服务 |
| 配置中心粒度 | 共享配置(公共) + 服务配置(独有) | 所有配置放一个 data-id | 耦合度高，变更影响面不可控 |
| 缓存一致性 | Redis + 本地缓存双删（Cache-Aside） | 只缓存不失效 / 缓存穿透 | 岗位数据变更频率低，Cache-Aside 足够 |
| 服务拆分粒度 | 业务功能聚合（5 个服务） | 过度拆分（每个 CRUD 一个服务） | 个人项目 5 服务是最优平衡点 |
| 分布式锁范围 | 业务 Key 粒度（`resume:process:123`） | 粗粒度全局锁 | 细粒度锁提高并发度 |
| 链路追踪采样 | 开发 100%，生产 10% | 全采样 / 全不采样 | 全采样成本高，10% 足以定位 99% 问题 |

---

## 4. 技术栈矩阵

| 层次 | 技术选型 | 版本 | 说明 |
|------|----------|------|------|
| **开发语言** | Java | 21 LTS | 虚拟线程、记录模式、密封类、模式匹配 |
| **微服务底座** | Spring Cloud | 2024.x | 服务治理、配置管理、网关路由、负载均衡（详见 §3.5） |
| **基础框架** | Spring Boot | 3.4.x | AI 集成、自动配置、Actuator 健康检查 |
| **AI 框架** | Spring AI（主线）+ LangChain4j（文档处理） | 1.0.x / 0.36.x | 见 §5.1 分工说明 |
| **服务注册与配置** | Nacos | 2.4.x | 服务发现 + 配置中心统一管控，支持命名空间隔离与配置热更新 |
| **API 网关** | Spring Cloud Gateway | 4.x | 响应式网关、JWT 鉴权、限流熔断、路由动态刷新 |
| **远程调用** | OpenFeign + HTTP Interface | 4.x | 声明式服务间调用，集成 Resilience4j 熔断降级 |
| **负载均衡** | Spring Cloud LoadBalancer | 4.x | 加权轮询、服务实例缓存、健康检测联动 |
| **服务容错** | Resilience4j + Sentinel | 2.x / 1.8 | 滑动窗口限流、熔断降级、舱壁隔离 |
| **分布式事务** | Seata | 2.x | AT 模式，二阶段提交 + 自动回滚补偿 |
| **链路追踪** | Micrometer Tracing + Grafana Tempo | Latest | W3C Trace Context 标准，全链路可视化 |
| **安全** | Spring Security + JWT + RBAC | 6.x | 无状态认证、动态权限、API 资源配额 |
| **持久层** | MyBatis-Plus + JdbcTemplate | 3.5.x | 复杂业务 SQL、批量操作 |
| **分库分表** | ShardingSphere | 5.x | 读写分离、水平分片 |
| **缓存与分布式锁** | Redis + Redisson | 7.x / 3.x | 分布式锁、计数器、热点缓存、WatchDog 自动续期 |
| **消息队列** | RabbitMQ | 3.13.x | 死信队列、延迟消息、惰性队列，与 Spring Cloud Bus 集成 |
| **任务调度** | XXL-JOB | 2.4.x | 离线向量重建、报表生成、数据清理、任务分片 |
| **搜索引擎** | Elasticsearch | 8.x | 全文检索、岗位关键词搜索、IK 分词器 |
| **向量存储** | Milvus（主）+ pgvector（辅） | 2.4.x / 0.7.x | 语义向量搜索、混合检索 |
| **文档处理** | Apache POI + iText/OpenPDF + Freemarker | Latest | Word 简历解析、PDF 生成 |
| **可观测性** | Micrometer + Prometheus + Grafana + Loki + Tempo | Latest | 指标采集、可视化、链路追踪、日志聚合 |
| **容器化** | Docker + Kubernetes + Helm + Istio | Latest | 编排部署、服务网格、灰度发布 |
| **CI/CD** | GitHub Actions | Latest | 自动构建、镜像推送、Helm 部署 |

---

## 5. 关键技术决策与选型理由

### 5.1 Spring AI 与 LangChain4j 分工设计

> **决策**：Spring AI 作为主线 AI 框架，LangChain4j 仅在文档处理场景使用。

| 框架 | 负责范围 | 理由 |
|------|----------|------|
| **Spring AI** | ChatClient 对话、Embedding 向量化、Function Calling、结构化输出 | Spring 生态原生集成，与 Security/Micrometer 无缝协作 |
| **LangChain4j** | DocumentSplitter 文档分割、ChatMemory 对话记忆 | 文档分割器和 ChatMemory 实现更成熟，API 更简洁 |

**避免重复**：不将同一能力在两组 API 间重复实现。所有对话调用走 Spring AI，只有 `knowledge-service` 的文档分割和记忆管理引用 LangChain4j。

### 5.2 向量数据库：Milvus vs pgvector

| 维度 | Milvus | pgvector |
|------|--------|----------|
| 百万级向量检索性能 | ★★★★★ | ★★★ |
| Java SDK 成熟度 | ★★★ | ★★★★★ |
| 部署复杂度 | 高（独立服务） | 低（PG 插件） |
| 事务支持 | 不支持 | 完全支持 |

> **决策**：Milvus 做主力（语义搜索需要高性能），pgvector 做辅助（用户收藏等需事务场景）。

### 5.3 Elasticsearch 的必要性

> **决策**：保留 ES，未来可降级为 PostgreSQL 全文搜索。

保留理由：岗位搜索涉及多维过滤（技能标签 + 地点 + 学历 + 薪资范围），ES 的倒排索引 + 聚合查询优于 PG 的 `tsvector`，且在面经全文搜索场景中 ES 的 IK Analyzer 分词器生态更成熟。

### 5.4 Java 21 虚拟线程应用策略

| 场景 | 传统线程池 | 虚拟线程 |
|------|-----------|----------|
| LLM API 调用（IO 密集） | ❌ 占线程等待 | ✅ 轻量，无阻塞 |
| Milvus 向量检索（IO 密集） | ❌ 同上 | ✅ 同上 |
| CPU 密集计算（向量化） | ✅ 线程池复用 | ❌ 不适合 |
| 定时任务（XXL-JOB） | ✅ 固定线程 | 不参与 |

**实现方式**：Spring Boot 3.x 配置 `spring.threads.virtual.enabled=true`，`@Async` 方法自动使用虚拟线程。

### 5.5 LLM 模型调用方式

> **决策**：采用"API 中转 + 统一模型抽象"双层架构。

```
调用链路：
业务服务 → Spring AI ChatClient（统一 API）
                    ↓
            ModelRouter（模型路由层）
           /        |         \
     GPT-4o    GPT-4o-mini  Claude-3.5
        ↓           ↓           ↓
   [API 中转站]（自建 Nginx 反代或开源方案）
```

- **API 中转站**：本地 Nginx 反代 + 统一 Key 管理，解决国内网络问题
- **模型路由**：根据用户等级/任务复杂度自动降级（详见 §12 成本控制）

---

## 6. 核心模块详细设计

### 6.1 简历服务 (resume-service)

#### 6.1.1 简历解析流水线（责任链模式）

```
上传文件 → [文件解析] → [敏感信息脱敏] → [结构化抽取] → [AI 优化建议] → 存储 + 通知
                ↓ 失败
           死信队列 → 人工处理
```

- **步骤 1：文件解析** — Apache POI 提取 `.docx` 段落与表格，PDF 使用 PDFBox + Tika；工厂模式创建解析器：`DocumentParserFactory.create(fileType)`
- **步骤 2：敏感信息脱敏** — 正则过滤手机号、身份证、邮箱（可配置规则），按字段名匹配做二次校验
- **步骤 3：结构化抽取** — 调用 Spring AI ChatClient，Prompt 工程提取技能、学历、工作年限、项目经历，结构化输出

```java
// 结构化抽取 —— 利用 Java 21 Record
public record ResumeStructured(
    String name,
    List<String> skills,
    String education,
    int workYears,
    List<ProjectExperience> projects
) {}

ResumeStructured extract(String resumeText) {
    return chatClient.prompt()
        .user(u -> u.text("""
            从以下简历文本提取结构化信息：
            1. 姓名、学历、工作年限
            2. 技能标签（5-10个）
            3. 项目经历（项目名、职责、技术栈）
            文本：{text}
            """).param("text", resumeText))
        .call()
        .entity(ResumeStructured.class);
}
```

- **步骤 4：AI 优化建议** — 结合目标岗位 JD，由 LLM 生成亮点强化、缺失技能、措辞优化建议，异步执行，结果通过 WebSocket / 轮询返回前端

#### 6.1.2 PDF 简历生成

```java
// Freemarker + iText 生成 PDF
public byte[] generatePdf(ResumeOptimized data) {
    String html = freeMarkerTemplate.process(data);
    try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
        PdfWriter writer = new PdfWriter(baos);
        PdfDocument pdf = new PdfDocument(writer);
        HtmlConverter.convertToPdf(html, pdf);
        return baos.toByteArray();
    }
}
```

#### 6.1.3 并发控制

```java
// Redisson 分布式锁 + 虚拟线程
@Service
public class ResumeProcessService {
    @Async  // spring.threads.virtual.enabled=true → 虚拟线程
    public void processResume(Long userId, String fileKey) {
        RLock lock = redisson.getLock("user:" + userId + ":resume:lock");
        try {
            if (lock.tryLock(10, 30, TimeUnit.SECONDS)) {
                resumePipeline.execute(fileKey);
            }
        } finally {
            if (lock.isHeldByCurrentThread()) lock.unlock();
        }
    }
}
```

### 6.2 推荐服务 (recommend-service)

#### 6.2.1 推荐流程

```
用户简历向量 → Milvus 向量检索（Top-K=50）
                    ↓
         Elasticsearch 关键词过滤（技能、地点、学历）
                    ↓
              混合排序（向量相似度 ×0.6 + BM25 ×0.4）
                    ↓
           LLM 重排序（Top-20 → Top-10 并生成匹配理由）
                    ↓
                 返回推荐结果
```

#### 6.2.2 离线向量构建

```java
@XxlJob("rebuildJobVectors")
public void rebuildJobVectors() {
    List<Job> jobs = jobMapper.selectUpdatedSince(LocalDateTime.now().minusDays(1));
    List<Document> docs = jobs.stream()
        .map(j -> new Document(
            j.getId().toString(),
            j.getTitle() + " " + j.getDescription() + " " + String.join(" ", j.getSkills()),
            Map.of("company", j.getCompany(), "location", j.getLocation())))
        .toList();
    embeddingService.embedAndUpsert("job_vectors", docs);
}
```

#### 6.2.3 混合排序核心代码

```java
public List<JobRecommendation> hybridSearch(String embedding, SearchFilters filters) {
    // Milvus 向量召回 top-50
    List<MilvusHit> vectorHits = milvusClient.search(
        SearchVectors.builder().collection("job_vectors").vector(embedding).topK(50).build());
    // ES 关键词召回
    List<EsHit> esHits = elasticsearchClient.search(s -> s
        .index("jobs").query(q -> q.bool(b -> b
            .must(m -> m.match(mm -> mm.field("skills").query(filters.skills())))
            .filter(f -> f.term(t -> t.field("location").value(filters.location()))))));
    // 加权融合（0.6 语义 + 0.4 关键词）
    return mergeAndRank(vectorHits, esHits);
}
```

### 6.3 面试服务 (interview-service)

#### 6.3.1 会话管理

```java
public InterviewSession createSession(Long userId, String jdId) {
    InterviewSession session = interviewMapper.insert(new InterviewSession(userId, jdId));
    // 30 分钟超时延迟消息
    rabbitTemplate.convertAndSend("interview.delay.exchange", "interview.timeout",
        new TimeoutMessage(session.getId()),
        msg -> { msg.getMessageProperties().setDelay(30 * 60 * 1000); return msg; });
    return session;
}
```

#### 6.3.2 AI 出题（Function Calling）

```java
@RequiredArgsConstructor
public class QuestionGenerator {
    private final ChatClient chatClient;

    public List<Question> generateQuestions(String jdText, String resumeJson) {
        return chatClient.prompt()
            .user("根据岗位 JD 和候选人简历，生成 5 道个性化面试题")
            .functions("getSkillTags", "getHotQuestions")  // Function Calling
            .call()
            .entity(new ParameterizedTypeReference<List<Question>>() {});
    }

    @Description("根据岗位类别获取热门技能标签")
    public List<String> getSkillTags(@Description("岗位类别，如 Java后端") String category) {
        return skillTagService.getByCategory(category);
    }
}
```

#### 6.3.3 回答评价（策略模式）

```java
// 策略接口
public interface EvaluationStrategy { EvaluationScore evaluate(String question, String answer); }
// 三个维度独立评分
@Component public class LogicEvaluation   implements EvaluationStrategy { /* 逻辑性 */ }
@Component public class DepthEvaluation   implements EvaluationStrategy { /* 技术深度 */ }
@Component public class ClarityEvaluation implements EvaluationStrategy { /* 表达清晰度 */ }

// 模板方法组装
@Service
public class EvaluationService {
    private final List<EvaluationStrategy> strategies;
    public EvaluationReport evaluate(String question, String answer) {
        List<EvaluationScore> scores = strategies.stream()
            .map(s -> retryableEvaluate(s, question, answer))  // 失败重试
            .toList();
        return EvaluationReport.aggregate(scores);  // 加权汇总
    }
}
```

### 6.4 知识库服务 (knowledge-service)

#### 6.4.1 RAG 问答完整流程

```
[用户上传 PDF/Word] → [LangChain4j DocumentSplitter 分割成 Chunk]
                              ↓
              [嵌入模型生成向量] → [存入 Milvus] + [原文存入 PostgreSQL]
                              ↓
              [用户提问] → [向量化]
                              ↓
         ┌────────────────────┼────────────────────┐
         ↓                    ↓                    ↓
   [Milvus 召回 top-5]  [ES 关键词召回 top-5]  [历史对话]
         └────────────────────┼────────────────────┘
                              ↓
                    [去重融合 + 拼接 Context]
                              ↓
                   [LLM 生成带引用的答案]
```

#### 6.4.2 核心代码

```java
// 文档摄入
public void ingestDocument(MultipartFile file) {
    String text = documentParser.parse(file);
    List<TextSegment> segments = DocumentSplitter.recursive(500, 50).split(text);
    List<Document> docs = segments.stream()
        .map(seg -> new Document(UUID.randomUUID().toString(),
            embeddingClient.embed(seg.text()),
            Map.of("source", file.getOriginalFilename(), "chunk_idx", seg.index())))
        .toList();
    milvusClient.insert("knowledge_chunks", docs);
}

// RAG 问答
public AnswerWithRefs ask(String question, String sessionId) {
    List<Chunk> candidates = hybridRetriever.retrieve(question, 10);
    String context = candidates.stream()
        .map(c -> "[来源: " + c.source() + "]\n" + c.text())
        .collect(Collectors.joining("\n\n"));
    return chatClient.prompt()
        .system("基于以下资料回答问题，标注引用来源。如果资料不足以回答，请说明。")
        .user("资料：{context}\n\n问题：{question}")
        .advisors(new MessageChatMemoryAdvisor(chatMemory))
        .call()
        .entity(AnswerWithRefs.class);
}
```

### 6.5 用户服务 (user-service)

- **认证授权**：Spring Security + JWT 无状态认证。网关全局拦截，服务内部 `@PreAuthorize`
- **权限模型**：RBAC + ACL 扩展表控制敏感资源
- **配额管理**：Redis INCR + TTL 实现每日次数限制，配合 Resilience4j 限流兜底

```java
// 配额检查 AOP
@Aspect @Component
public class QuotaAspect {
    private final RedisTemplate<String, String> redis;

    @Before("@annotation(aiQuota)")
    public void checkQuota(AiQuota aiQuota) {
        String key = "quota:" + CurrentUser.id() + ":" + aiQuota.type();
        Long count = redis.opsForValue().increment(key);
        if (count == 1) redis.expire(key, Duration.ofDays(1));
        if (count > aiQuota.limit()) throw new QuotaExceededException();
    }
}

// 使用
@AiQuota(type = "interview", limit = 10)  // 每日 10 次
@PostMapping("/interview/start")
public InterviewSession startInterview(@RequestBody StartRequest req) { ... }
```

---

## 7. API 接口设计

### 7.1 通用规范

| 规范项 | 约定 |
|--------|------|
| Base URL | `https://api.careerforge.dev/v1` |
| 认证方式 | `Authorization: Bearer <JWT>` |
| 请求格式 | `application/json` |
| 流式响应 | `text/event-stream` (SSE) |
| 错误格式 | `{ "code": 40001, "message": "...", "detail": "..." }` |
| 分页格式 | `{ "page": 1, "size": 20, "total": 156, "data": [...] }` |

### 7.2 核心 API 列表

#### 简历服务

```
POST   /v1/resumes/upload         上传并解析简历（multipart/form-data）
GET    /v1/resumes/{id}           获取简历详情
GET    /v1/resumes/{id}/feedback  获取 AI 优化建议
GET    /v1/resumes/{id}/pdf       下载优化后 PDF
```

#### 推荐服务

```
POST   /v1/recommend/search       语义搜索岗位（含混合排序）
GET    /v1/recommend/feed          个性化推荐流（分页）
GET    /v1/jobs/{id}              岗位详情
GET    /v1/jobs                    岗位列表（含关键词筛选）
```

#### 面试服务

```
POST   /v1/interviews/start           创建面试会话
POST   /v1/interviews/{id}/answer     提交回答（流式返回评价）
GET    /v1/interviews/{id}/stream     SSE 面试对话流
GET    /v1/interviews/{id}/report     获取面试报告
POST   /v1/interviews/{id}/end        主动结束面试
```

#### 知识库服务

```
POST   /v1/knowledge/upload      上传面经文档
POST   /v1/knowledge/ask         RAG 问答（支持流式）
GET    /v1/knowledge/search       关键词搜索面经
DELETE /v1/knowledge/{id}         删除文档
```

#### 用户服务

```
POST   /v1/auth/login             登录获取 JWT
POST   /v1/auth/refresh           刷新 Token
GET    /v1/users/me               当前用户信息
GET    /v1/users/me/quota         查询剩余配额
```

### 7.3 接口示例

**请求示例 —— RAG 问答**：
```json
POST /v1/knowledge/ask
Authorization: Bearer eyJhbG...

{
  "question": "Java 中 HashMap 的底层实现原理是什么？",
  "sessionId": "sess_abc123"
}
```

**响应示例**：
```json
{
  "code": 0,
  "data": {
    "answer": "HashMap 基于数组+链表+红黑树实现...",
    "references": [
      { "source": "Java面试八股文.pdf", "chunk": 12, "snippet": "JDK 1.8 中 HashMap 采用..." },
      { "source": "大厂面试题汇总.docx", "chunk": 5, "snippet": "当链表长度超过 8 且数组长度 >= 64 时..." }
    ],
    "sessionId": "sess_abc123"
  }
}
```

---

## 8. 数据架构

### 8.1 核心 ER 图

```text
┌──────────────┐       ┌──────────────────┐       ┌──────────────────┐
│   t_user     │       │   t_resume       │       │   t_job          │
├──────────────┤       ├──────────────────┤       ├──────────────────┤
│ id        PK │──┐    │ id            PK │       │ id            PK │
│ username     │  │    │ user_id      FK │───────│ title           │
│ password     │  │    │ raw_text        │       │ description     │
│ role         │  │    │ structured_json │       │ skills_json     │
│ quota_daily  │  │    │ file_url        │       │ location        │
│ created_at   │  │    │ status          │       │ salary_range    │
└──────────────┘  │    │ ai_suggestions  │       │ vector_id       │──┐
                  │    │ created_at      │       │ created_at      │  │
                  │    └──────────────────┘       └──────────────────┘  │
                  │                                                      │
┌──────────────────┐    ┌──────────────────┐                            │
│ t_interview      │    │ t_interview_eval │                            │
├──────────────────┤    ├──────────────────┤                            │
│ id            PK │─┐  │ id            PK │                            │
│ user_id      FK  │ │  │ interview_id FK │                            │
│ jd_text          │ │  │ question        │                            │
│ status           │ │  │ answer_text     │                            │
│ score_total      │ │  │ scores_json     │                            │
│ started_at       │ └──│ ai_feedback     │                            │
│ ended_at         │    │ created_at      │  (按月分片)                  │
└──────────────────┘    └──────────────────┘                            │
                                                                        │
┌──────────────────┐    ┌──────────────────┐    ┌────────────────────┐  │
│ t_quota_log      │    │ t_conversation   │    │ t_knowledge_chunk  │  │
├──────────────────┤    │   _message       │    ├────────────────────┤  │
│ id            PK │    ├──────────────────┤    │ id              PK │  │
│ user_id      FK  │    │ id            PK │    │ title               │  │
│ quota_type       │    │ session_id       │    │ chunk_text          │  │
│ used_count       │    │ role (user/ai)   │    │ vector_id           │──┘
│ date             │    │ content          │    │ source_file         │
│ created_at       │    │ created_at       │    │ chunk_index         │
└──────────────────┘    └──────────────────┘    │ created_at          │
                                                └────────────────────┘
```

### 8.2 核心表设计

**t_resume（简历表）**：

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT PK | 自增主键 |
| user_id | BIGINT FK | 用户 ID |
| raw_text | TEXT | 解析后原始文本 |
| structured_json | JSONB | 结构化数据（技能、学历、项目等） |
| file_url | VARCHAR(512) | 原始文件 OSS 地址 |
| status | TINYINT | 0-待处理 1-处理中 2-完成 3-失败 |
| ai_suggestions | JSONB | AI 优化建议 |
| created_at | TIMESTAMP | 创建时间 |

**t_interview_eval（面试评价表 —— 按月分片）**：

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT PK | 雪花 ID |
| interview_id | BIGINT FK | 面试会话 ID |
| question | TEXT | 面试问题 |
| answer_text | TEXT | 用户回答 |
| scores_json | JSONB | `{ "logic": 8, "depth": 7, "clarity": 9 }` |
| ai_feedback | TEXT | AI 综合评价 |
| created_at | TIMESTAMP | 分片键 |

**t_job（岗位表）**：

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT PK | 自增主键 |
| title | VARCHAR(256) | 岗位名称 |
| description | TEXT | 岗位描述（含 JD） |
| skills_json | JSONB | 技能标签 `["Java", "Spring", "MySQL"]` |
| location | VARCHAR(128) | 工作地点 |
| salary_range | VARCHAR(64) | 薪资范围 |
| vector_id | VARCHAR(64) | Milvus 向量 ID |
| status | TINYINT | 0-下架 1-在招 |
| created_at | TIMESTAMP | 创建时间 |

### 8.3 存储矩阵

| 存储类型 | 技术 | 存储内容 | 容量规划 |
|----------|------|----------|----------|
| PostgreSQL（主库） | PG 16 + ShardingSphere | 所有业务表 | 100GB SSD |
| PostgreSQL（从库） | PG 16 只读 | 岗位查询、面经列表 | 100GB SSD |
| Milvus | 2.4.x | 简历/岗位/知识库 chunk 向量 | 根据维度与数量 |
| pgvector | 0.7.x PG 插件 | 用户收藏向量（需事务） | 与 PG 共享 |
| Redis | 7.x | 会话、缓存、计数器、分布式锁 | 16GB |
| Elasticsearch | 8.x | 岗位索引、面经全文索引 | 50GB |

### 8.4 缓存策略

| 数据 | 缓存策略 | TTL | 更新策略 |
|------|----------|-----|----------|
| 用户会话 | Redis | 30 min | 每次交互刷新 TTL |
| 热门岗位详情 | Redis `@Cacheable` | 30 min | 岗位更新时主动失效 |
| API 配额计数 | Redis INCR | 24 h（每日重置） | 自然过期 |
| Milvus 向量 | 不缓存 | — | 实时查询（P99 < 10ms） |

---

## 9. 核心业务流程时序图

### 9.1 简历优化全链路

```text
用户          前端          网关         resume-service    RabbitMQ     LLM API
 │             │             │              │               │            │
 │  上传简历   │             │              │               │            │
 ├────────────>│             │              │               │            │
 │             │  POST /resume/upload       │               │            │
 │             ├────────────>│              │               │            │
 │             │             │ ──转发──────>│               │            │
 │             │             │              │  保存文件     │            │
 │             │             │              │  发送消息     │            │
 │             │             │              ├──────────────>│            │
 │             │             │              │               │            │
 │             │  <── 202 Accepted ────────│               │            │
 │             │<────────────│              │               │            │
 │  <── 已提交 │             │              │               │            │
 │             │             │              │               │            │
 │             │             │              │  [异步消费]   │            │
 │             │             │              │<──────────────│            │
 │             │             │              │  文件解析     │            │
 │             │             │              │  脱敏处理     │            │
 │             │             │              │               │            │
 │             │             │              │  Chat API ───────────────>│
 │             │             │              │<────── 结构化 JSON ────────│
 │             │             │              │               │            │
 │             │             │              │  Chat API ───────────────>│
 │             │             │              │<────── 优化建议 ───────────│
 │             │             │              │               │            │
 │             │             │              │  更新 DB      │            │
 │             │             │              │  推送 WebSocket 通知      │
 │             │  SSE 通知   │              │               │            │
 │             │<─────────── │              │               │            │
 │  <── 结果   │             │              │               │            │
```

### 9.2 模拟面试流程

```text
用户          前端（WebSocket）          interview-service        LLM API
 │                │                           │                     │
 │  开始面试      │                           │                     │
 ├───────────────>│  POST /interview/start    │                     │
 │                ├──────────────────────────>│                     │
 │                │                           │  创建会话 + 延迟消息  │
 │                │                           │  Function Calling ──>│
 │                │                           │<──── 技能标签 ───────│
 │                │                           │  生成个性题 ────────>│
 │                │                           │<──── 5 道题目 ──────│
 │                │<──── 第1题 ───────────────│                     │
 │  <── 开始答题  │                           │                     │
 │                │                           │                     │
 │  输入回答      │                           │                     │
 ├───────────────>│  POST /interview/{id}/answer                    │
 │                ├──────────────────────────>│                     │
 │                │                           │  评价 Prompt ──────>│
 │                │                           │<──── 评分+反馈 ─────│
 │                │<──── SSE 流式反馈 ────────│                     │
 │  <── 看到评语  │                           │                     │
 │                │                           │  下一题             │
 │                │<──── 第2题 ───────────────│                     │
 │  ...循环 5 题  │                           │                     │
 │                │                           │                     │
 │                │                           │  [30min 超时/主动结束]│
 │                │                           │  汇总报告 ──────────>│
 │                │                           │<──── 综合报告 ──────│
 │                │<──── 面试报告 ────────────│                     │
 │  <── 查看报告  │                           │                     │
```

### 9.3 RAG 知识库问答流程

```text
用户           knowledge-service      Milvus       Elasticsearch      LLM API
 │                   │                  │               │               │
 │  上传面经文档     │                  │               │               │
 ├──────────────────>│                  │               │               │
 │                   │ 解析 + 分割      │               │               │
 │                   │ 向量化 ─────────>│               │               │
 │                   │ (Embedding API)  │               │               │
 │                   │ 插入向量 ───────>│               │               │
 │                   │ 原文存 PG        │               │               │
 │  <── 上传成功 ────│                  │               │               │
 │                   │                  │               │               │
 │  提问             │                  │               │               │
 ├──────────────────>│                  │               │               │
 │                   │ 向量化问题       │               │               │
 │                   │ 语义检索 ───────>│               │               │
 │                   │<─── top-5 chunk──│               │               │
 │                   │ 关键词检索 ─────────────────────>│               │
 │                   │<──── top-5 段落───────────────────│               │
 │                   │ 去重融合 + 拼接 Context          │               │
 │                   │ Chat API（带 Context） ────────────────────────>│
 │                   │<──────── SSE 流式答案 ──────────────────────────│
 │  <── SSE 流式 ────│                  │               │               │
 │    （含引用来源）  │                  │               │               │
```

---

## 10. 安全设计

### 10.1 多层防护体系

```text
┌────────────────────────────────────────────┐
│  第一层：传输安全                            │
│  HTTPS/TLS 1.3，网关终止 TLS                │
├────────────────────────────────────────────┤
│  第二层：认证鉴权                            │
│  JWT（Access 15min + Refresh 7d）           │
│  网关层：JWT 验签 + 角色校验                  │
├────────────────────────────────────────────┤
│  第三层：接口级权限                           │
│  @PreAuthorize + RBAC + ACL                 │
├────────────────────────────────────────────┤
│  第四层：流量控制                             │
│  Resilience4j 限流 + Redis 配额 + 滑动窗口    │
├────────────────────────────────────────────┤
│  第五层：数据安全                             │
│  敏感信息脱敏 + 日志脱敏 + PII 过滤           │
└────────────────────────────────────────────┘
```

### 10.2 滑动窗口限流

```java
@Component
public class SlidingWindowRateLimiter {
    private final RedisTemplate<String, String> redis;

    public boolean isAllowed(String userId, int maxRequests, int windowSeconds) {
        String key = "rate:" + userId;
        long now = System.currentTimeMillis();
        long windowStart = now - windowSeconds * 1000L;

        redis.opsForZSet().removeRangeByScore(key, 0, windowStart);
        Long count = redis.opsForZSet().zCard(key);

        if (count != null && count < maxRequests) {
            redis.opsForZSet().add(key, UUID.randomUUID().toString(), now);
            redis.expire(key, Duration.ofSeconds(windowSeconds));
            return true;
        }
        return false;
    }
}
```

---

## 11. 流式响应与 SSE 处理方案

### 11.1 为什么需要 SSE

LLM 生成的响应通常需要 5-30 秒，期间逐 token 返回。传统 HTTP 请求-响应模式导致用户长时间白屏等待。SSE（Server-Sent Events）实现服务端推送，用户实时看到生成内容，体验类似 ChatGPT。

### 11.2 端到端架构

```
前端（EventSource）
    ↓ SSE (text/event-stream)
API Gateway（Spring Cloud Gateway）
    ↓ 配置 response-timeout=0，禁止缓冲
微服务
    ↓ Spring AI StreamingChatClient
LLM API（OpenAI / 中转站）
    ↓ Server-Sent Events (data: { "choices": [...] })
```

### 11.3 核心实现

**网关配置 —— 禁止缓冲**：
```yaml
spring:
  cloud:
    gateway:
      routes:
        - id: interview-stream
          uri: lb://interview-service
          predicates:
            - Path=/v1/interviews/*/stream
          metadata:
            response-timeout: 0
            connect-timeout: 60000
```

**后端 —— Spring AI 流式输出**：
```java
@GetMapping(value = "/interviews/{id}/stream",
            produces = MediaType.TEXT_EVENT_STREAM_VALUE)
public Flux<ServerSentEvent<String>> streamInterview(@PathVariable String id) {
    return chatClient.prompt()
        .user("根据之前的对话继续面试，提出下一个问题")
        .stream()
        .content()
        .map(token -> ServerSentEvent.<String>builder().data(token).build());
}
```

**前端 —— EventSource 接收**：
```typescript
const eventSource = new EventSource(
  `${API_BASE}/v1/interviews/${sessionId}/stream`,
  { headers: { Authorization: `Bearer ${token}` } }
);
eventSource.onmessage = (event) => { appendText(event.data); };
eventSource.onerror = () => { eventSource.close(); };
```

### 11.4 SSE 异常处理矩阵

| 异常场景 | 处理策略 |
|----------|----------|
| LLM 调用超时 | 发送 `event: error\ndata: {"code": 504}`，前端展示已生成内容 |
| 用户断连 | `eventSource.close()` 触发后端 `onCancel` 回调保存当前进度 |
| 网关连接池耗尽 | `spring.cloud.gateway.httpclient.pool.max-connections=200` |
| Token 中途过期 | SSE 握手阶段返回 401，前端自动 refresh → 重连 |

---

## 12. AI 成本控制策略

### 12.1 成本模型

| 模型 | 输入价格（/1M tokens） | 输出价格（/1M tokens） | 适用场景 |
|------|------------------------|------------------------|----------|
| GPT-4o | $2.50 | $10.00 | 复杂评价、结构化抽取 |
| GPT-4o-mini | $0.15 | $0.60 | 简单问答、初次过滤 |
| text-embedding-3-small | $0.02 | — | 向量化 |

### 12.2 多级路由策略

```java
@Component
public class ModelRouter {
    public ChatModel resolve(AiTask task, UserTier tier) {
        return switch (tier) {
            case PREMIUM -> ChatModel.GPT_4O;              // 付费用户：全功能
            case FREE -> switch (task) {
                case RESUME_PARSE, INTERVIEW_EVAL -> ChatModel.GPT_4O;     // 核心任务不降级
                case JOB_SUMMARY, CHAT_REPLY -> ChatModel.GPT_4O_MINI;     // 次要任务降级
            };
            case GUEST -> ChatModel.GPT_4O_MINI;            // 游客：全部降级
        };
    }
}
```

### 12.3 预算管控清单

| 策略 | 实现方式 |
|------|----------|
| 每日配额 | Redis INCR + `@AiQuota` 注解，普通用户每日 10 次面试、20 次 RAG |
| 预算告警 | 日消耗 > $5 → Grafana Alert → 飞书/钉钉通知 |
| Token 预估 | 请求前 `JTokkit` 估算 token 数，超过阈值拒绝并提示"请精简输入" |
| 缓存复用 | 相同问题 5 分钟内返回 Redis 缓存（key = `sha256(question)`） |

```java
// Token 预估拦截
public boolean preCheck(String input, int maxTokens) {
    int estimated = tokenEstimator.estimate(input);
    if (estimated > maxTokens) {
        throw new TokenLimitExceededException(
            "输入过长（约 " + estimated + " token），请精简至 " + maxTokens + " 以内");
    }
    return true;
}
```

### 12.4 成本预估（MVP 阶段，百人规模）

| 项目 | 日均调用 | 日均成本 | 月均成本 |
|------|----------|----------|----------|
| 简历解析 + 优化 | 200 次 | ~$1.00 | ~$30 |
| 岗位推荐重排序 | 500 次 | ~$0.50 | ~$15 |
| 模拟面试 | 100 次 | ~$2.00 | ~$60 |
| RAG 问答 | 500 次 | ~$0.50 | ~$15 |
| 向量化 | 2000 次 | ~$0.04 | ~$1.20 |
| **合计** | — | **~$4.04/天** | **~$121/月** |

---

## 13. 可观测性与运维

### 13.1 自定义指标

| 指标名称 | 类型 | 标签 | 说明 |
|----------|------|------|------|
| `ai_calls_total` | Counter | model, status | 按模型、结果统计调用次数 |
| `ai_tokens_used` | Counter | model, type(input/output) | Token 消耗 |
| `ai_latency_seconds` | Timer | model, operation | LLM 调用延迟分布 |
| `virtual_threads_active` | Gauge | — | 活跃虚拟线程数 |
| `rag_retrieval_hits` | Histogram | source(milvus/es) | 检索命中数分布 |
| `quota_rejected_total` | Counter | quota_type | 配额拒绝次数 |

### 13.2 链路追踪增强

```java
@Around("@annotation(aiQuota)")
public Object traceAiCall(ProceedingJoinPoint pjp) {
    Span span = tracer.spanBuilder("ai.call").startSpan();
    try (var scope = span.makeCurrent()) {
        span.setAttribute("model", resolvedModel);
        span.setAttribute("prompt.hash", DigestUtils.sha256Hex(prompt));
        Object result = pjp.proceed();
        span.setAttribute("tokens.used", extractTokens(result));
        span.setAttribute("status", "success");
        return result;
    } catch (Exception e) {
        span.setAttribute("status", "error");
        span.setAttribute("error.message", e.getMessage());
        throw e;
    } finally {
        span.end();
    }
}
```

### 13.3 告警规则

| 告警规则 | 触发条件 | 通知渠道 |
|----------|----------|----------|
| AI 调用失败率过高 | `rate(ai_calls_total{status="error"}[5m]) > 0.05` | 飞书 / 钉钉 |
| Token 日消耗超预算 | `ai_tokens_used_daily > threshold` | 飞书 / 钉钉 |
| 服务实例 DOWN | `up == 0` | 飞书 + PagerDuty |
| LLM P99 延迟过高 | `histogram_quantile(0.99, ai_latency_seconds) > 30` | 飞书 |
| 配额拒绝激增 | `rate(quota_rejected_total[5m]) > 100` | 飞书 |

### 13.4 Grafana 看板规划

```text
┌──────────────────────────────────────────────────────────┐
│  AI Overview Dashboard                                    │
├─────────────────────┬─────────────────────┬──────────────┤
│  总调用次数 (24h)    │  成功率 %            │  日均成本      │
│  12,500              │  98.7%              │  ¥28.50       │
├─────────────────────┴─────────────────────┴──────────────┤
│  [调用趋势折线图]   按模型分类: GPT-4o / GPT-4o-mini       │
│  [P50/P99 延迟]     按操作分类: chat / embedding           │
│  [Token 消耗柱状图]  按类型: input / output                 │
│  [配额拒绝计数]     按类型: interview / rag / resume        │
└──────────────────────────────────────────────────────────┘
```

---

## 14. 部署与持续交付

### 14.1 本地开发 —— Docker Compose 一键启动

```yaml
version: "3.9"
services:
  postgres:
    image: postgres:16
    environment:
      POSTGRES_DB: careerforge
      POSTGRES_PASSWORD: dev123
    ports: ["5432:5432"]

  redis:
    image: redis:7-alpine
    ports: ["6379:6379"]

  rabbitmq:
    image: rabbitmq:3.13-management
    ports: ["5672:5672", "15672:15672"]

  elasticsearch:
    image: elasticsearch:8.12.0
    environment:
      - "discovery.type=single-node"
      - "xpack.security.enabled=false"
    ports: ["9200:9200"]

  milvus:
    image: milvusdb/milvus:v2.4.0
    ports: ["19530:19530", "9091:9091"]

  nacos:
    image: nacos/nacos-server:v2.3.0
    environment:
      MODE: standalone
    ports: ["8848:8848"]
```

```bash
# 一键启动所有中间件
docker compose up -d

# 启动所有微服务
mvn spring-boot:run -pl gateway,resume-service,recommend-service,\
                        interview-service,knowledge-service,user-service
```

### 14.2 CI/CD 流水线

```text
Git Push → GitHub Actions
                ├── mvn test（单元测试）
                ├── mvn verify（集成测试 + Testcontainers）
                ├── docker build（构建镜像）
                ├── docker push（推送 Harbor / ACR）
                ├── helm upgrade（更新 K8s 部署）
                └── 通知（飞书 / Slack）
```

### 14.3 生产环境部署拓扑

| 组件 | 部署方式 |
|------|----------|
| 微服务 | K8s Deployment（每服务 2 副本起步，HPA 自动扩缩） |
| 网关 | K8s + Istio Ingress Gateway |
| 中间件 | 云厂商托管（RDS PG、Redis、RabbitMQ），Milvus 独立部署 |
| 灰度发布 | Istio VirtualService + DestinationRule（按 Header 分流） |

---

## 15. 设计模式应用总结

| 设计模式 | 应用场景 | 收益 |
|----------|----------|------|
| **策略模式** | 多模型路由、面试评分维度（逻辑/深度/清晰） | 消除 if-else，易于扩展新模型/新维度 |
| **责任链模式** | 简历解析流水线（解析→脱敏→抽取→优化） | 流程解耦，灵活插拔处理器 |
| **模板方法** | AI 评价流程骨架（前置检查→调用模型→解析→重试） | 固定流程，子类只关注差异 |
| **工厂模式** | 文档解析器创建（`DocumentParserFactory.create(fileType)`） | 封装创建逻辑，支持新增文件格式 |
| **代理模式** | AOP 实现 AI 调用日志、配额拦截、权限校验 | 非侵入式增强，业务代码无感知 |
| **观察者模式** | 简历处理完成后 WebSocket 通知前端 | 解耦处理流程与通知机制 |
| **装饰器模式** | 流式响应包装（SSE 格式化 + 错误处理 + 心跳） | 功能叠加不修改核心逻辑 |

---

## 16. 总结

CareerForge AI 通过将 Java 传统企业级技术栈与现代 AI 工程实践有机结合，构建了一套高内聚、低耦合、可观测的智能求职系统。

### 16.1 技术亮点一览

| 维度 | 亮点 |
|------|------|
| 🧠 AI 集成 | RAG 混合检索、Function Calling 动态出题、多模型路由降级 |
| 🔧 工程架构 | 微服务拆分明确、消息驱动异步解耦、7 种设计模式落地 |
| ⚡ 并发性能 | Java 21 虚拟线程、分布式锁、SSE 流式响应 |
| 📊 可观测性 | 6 项自定义 AI 指标、链路追踪附加 prompt hash、5 级告警 |
| 💰 成本控制 | 模型分级路由、Token 预估拦截、每日配额 + 缓存复用 |
| 🛡 安全防护 | 5 层防护体系、滑动窗口限流、敏感信息脱敏 |
| 🚀 交付体系 | Docker Compose 本地一键启动、GitHub Actions → K8s CI/CD |

### 16.2 项目定位

| 场景 | 定位 |
|------|------|
| **校招 / 实习求职** | 个人简历优化与面试模拟的一站式工具 |
| **技术面试准备** | RAG 驱动的八股文知识库问答系统 |
| **毕业设计 / 答辩** | 综合性 Java 后端项目，体现分布式 + AI 集成 + 工程化能力 |
| **技术方案展示** | 可作为简历附件，展示全栈技术视野 |

---

> 📅 **文档版本**: v2.0  |  📝 **最后更新**: 2025-06-14
> 本文档配套源码地址: `https://github.com/yourname/careerforge-ai`（示例）
