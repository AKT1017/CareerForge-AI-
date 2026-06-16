# CareerForge AI · 项目开发文档

> **写给 Java 新手实习生的完全指南**
> 本文档从零开始，手把手带你理解这个微服务项目的每一行代码、每一个配置。

---

## 目录

1. [项目概览](#1-项目概览)
2. [从 Spring Boot 到 Spring Cloud：为什么要拆？](#2-从-spring-boot-到-spring-cloud为什么要拆)
3. [多模块 Maven 项目](#3-多模块-maven-项目)
4. [项目结构全解析](#4-项目结构全解析)
5. [一步一步：登录流程完整追踪](#5-一步一步登录流程完整追踪)
6. [数据库设计详解](#6-数据库设计详解)
7. [如何运行这个项目](#7-如何运行这个项目)
8. [常见问题与排查技巧](#8-常见问题与排查技巧)
9. [附录：Java 新人必知概念](#9-附录java-新人必知概念)

---

## 1. 项目概览

### 1.1 这是什么项目？

**CareerForge AI** 是一个「智能求职赋能平台」，帮助求职者优化简历、模拟面试、搜索岗位、问答知识库。它使用 **AI（大语言模型）** 驱动核心功能。

但我们目前**只搭好了框架和登录功能**，其他业务功能（简历、面试、知识库）只建了空壳子，等你来填充。

### 1.2 技术栈一句话总结

```
Java 21 + Spring Boot 3.2 + Spring Cloud 2023 + Spring Cloud Alibaba + Nacos + MySQL 8 + MyBatis-Plus
```

### 1.3 项目做到了什么？

```
┌─ 普通人的单体项目 ─────────────────────┐
│  一个 Spring Boot 项目，所有代码写在一起    │
└────────────────────────────────────────┘

┌─ 我们做成的微服务项目 ───────────────────┐
│  拆分成 6 个模块（1 个公共 + 5 个服务）    │
│  网关统一入口，Nacos 管理服务发现          │
│  登录功能完整可用，数据库在 MySQL 里        │
│  其他模块搭好架子，等业务代码填充            │
└────────────────────────────────────────┘
```

---

## 2. 从 Spring Boot 到 Spring Cloud：为什么要拆？

### 2.1 单体项目长什么样

想象你开了一家小店，一开始只有一个柜台（一个 Spring Boot 项目）：

```
一个 Spring Boot 项目 = 一个 JAR 包 = 一个进程
├── 用户登录
├── 简历处理
├── 面试功能
├── 知识库
└── 岗位推荐
```

**好处**：简单，新手友好，开发快。

**坏处**（项目大了以后）：
- 改一行简历的代码，整个项目要重新部署
- 面试模块流量暴增，但你不能只扩面试模块——得扩整个项目
- 一个模块出 bug，整个网站可能崩溃
- 新人入职，光看懂这个项目就要两周

### 2.2 微服务项目长什么样

把一个大店拆成几个专业小店，每个店只管一件事：

```
Gateway（大门） ← 所有顾客先进这里
    │
    ├── user-service（用户柜台）    端口 8081
    ├── resume-service（简历柜台）  端口 8082
    ├── interview-service（面试柜台）端口 8083
    ├── knowledge-service（知识柜台）端口 8084
    └── recommend-service（推荐柜台）端口 8085
```

**每个服务**：
- 是一个独立的 Spring Boot 项目
- 有自己的端口，可以独立启动/停止/扩容
- 只负责自己的那块业务
- 互相通过 HTTP 调用（而不是直接调用 Java 方法）

### 2.3 什么是 Nacos？

Nacos 是微服务的「电话本」。每个服务启动时告诉 Nacos：

> "我是 user-service，我在 192.168.1.5:8081"

网关要调用 user-service 时问 Nacos：

> "user-service 在哪？"

Nacos 回答：

> "在 192.168.1.5:8081"

这就是**服务注册与发现**。没有 Nacos，你要在代码里硬编码 IP 地址，服务一换地址就全得改。

---

## 3. 多模块 Maven 项目

### 3.1 什么是 Maven？

Maven 是 Java 的「包管理器 + 构建工具」。它负责：
- **下载依赖**：比如你要用 MySQL，写几行 XML，Maven 自动从网上下载 jar 包
- **编译打包**：把 Java 源码变成 .class 文件，再打成 .jar 包
- **生命周期管理**：clean（清理）→ compile（编译）→ test（测试）→ package（打包）→ install（安装）

### 3.2 父子 POM 的概念

Maven 项目有一个 `pom.xml` 文件（Project Object Model），描述这个项目用什么依赖、怎么打包。

**多模块项目**有一个父 POM 和多个子 POM：

```
job_ai_platform/pom.xml        ← 父 POM（只管理，不写代码）
├── common/pom.xml              ← 子模块
├── gateway/pom.xml
├── user-service/pom.xml
├── resume-service/pom.xml
└── ...
```

**父 POM** 做的事：
1. 声明所有子模块（`<modules>`）
2. 统一管理依赖版本（`<dependencyManagement>`）
3. 提供公共依赖（比如 Lombok，所有子模块共用）
4. 配置插件（比如 Maven 编译器）

```xml
<!-- 父 POM 的核心结构 -->
<project>
    <packaging>pom</packaging>          <!-- pom 类型 = 父工程，不产出 jar -->

    <modules>
        <module>common</module>         <!-- 有哪些子模块 -->
        <module>gateway</module>
        <module>user-service</module>
    </modules>

    <dependencyManagement>
        <!-- 这里只是声明版本，子模块要用还得自己声明 -->
        <dependencies>
            <dependency>
                <groupId>com.alibaba.cloud</groupId>
                <artifactId>spring-cloud-alibaba-dependencies</artifactId>
                <version>2023.0.1.0</version>
            </dependency>
        </dependencies>
    </dependencyManagement>
</project>
```

**子 POM** 做的事：

```xml
<parent>
    <groupId>com.it</groupId>
    <artifactId>job_ai_platform</artifactId>
    <version>0.0.1-SNAPSHOT</version>
</parent>

<artifactId>user-service</artifactId>   <!-- 子模块自己的名字 -->

<dependencies>
    <!-- 只写自己需要的依赖，版本从父 POM 继承 -->
    <dependency>
        <groupId>com.it</groupId>
        <artifactId>common</artifactId>  <!-- 依赖另一个子模块 -->
    </dependency>
</dependencies>
```

### 3.3 为什么用 Common 模块？

多个服务需要共享一些代码，比如：
- `Result.java`：统一返回值格式，所有服务都用到
- `JwtUtils.java`：JWT 生成和解析，gateway 和 user-service 都用到
- `BusinessException.java`：自定义异常

如果每个服务都自己写一遍，就重复了。**Common 模块就是存放「公共代码」的地方**。

---

## 4. 项目结构全解析

### 4.1 总览

```
job_ai_platform/
├── pom.xml                           ← 父 POM
│
├── common/                           ← 公共模块（工具类、DTO）
│   └── src/main/java/com/it/job_ai_platform/common/
│       ├── constant/                  ← 常量
│       ├── exception/                 ← 异常
│       ├── model/                     ← 数据模型（DTO）
│       └── util/                      ← 工具类
│
├── gateway/                          ← API 网关
│   └── src/main/java/com/it/job_ai_platform/gateway/
│       ├── GatewayApplication.java    ← 启动类
│       ├── config/CorsConfig.java     ← 跨域配置
│       └── filter/GatewayAuthFilter.java ← JWT 鉴权过滤器
│
├── user-service/                     ← 用户服务（唯一有实质业务）
│   └── src/main/java/com/it/job_ai_platform/user/
│       ├── UserApplication.java       ← 启动类
│       ├── config/
│       │   ├── GlobalExceptionHandler.java  ← 全局异常处理
│       │   └── UserContextFilter.java       ← 用户信息过滤器
│       ├── controller/
│       │   ├── AuthController.java    ← 登录/刷新接口
│       │   └── UserController.java    ← 用户信息接口
│       ├── entity/
│       │   └── User.java             ← 用户表映射
│       ├── mapper/
│       │   └── UserMapper.java       ← 数据库操作
│       └── service/
│           └── AuthService.java      ← 登录业务逻辑
│
├── resume-service/                   ← 简历服务（架子）
│   ├── interview-service/             ← 面试服务（架子）
│   ├── knowledge-service/             ← 知识库服务（架子）
│   └── recommend-service/             ← 推荐服务（架子）
│
├── frontend/                         ← 前端页面
│   ├── login.html                    ← 登录页
│   └── dashboard.html                ← 仪表盘
└── init.sql                          ← 数据库初始化脚本
```

### 4.2 每个模块详细解释

---

#### 4.2.1 Common 模块（公共模块）

**Common 模块不自带数据库，没有启动类**，只是一个「工具包」，被其他模块引用。

它包含以下文件：

**Result.java** —— 统一返回值格式

```java
// 所有接口的返回值都长这样
{
    "code": 0,          // 0 表示成功，非 0 表示错误
    "message": "success",
    "data": { ... },    // 真正的数据
    "timestamp": 1700000000000
}
```

代码里的泛型 `<T>` 是什么意思？

```java
public class Result<T> {   // <T> 是个占位符，代表「任意类型」
    private int code;
    private String message;
    private T data;         // 这里 T 就是 data 的类型

    // 调用时指定类型
    public static <T> Result<T> ok(T data) {
        // T 传 String → Result<String>
        // T 传 UserVO → Result<UserVO>
    }
}
```

**BusinessException.java** —— 自定义业务异常

```java
// 为什么不用系统的 Exception？
// 1. 可以带业务错误码（401=未登录，403=无权限）
// 2. 能被全局异常处理器统一拦截，不用每个方法都写 try-catch

throw BusinessException.unauthorized("用户名或密码错误");
// → 前端收到 { "code": 401, "message": "用户名或密码错误" }
```

**JwtUtils.java** —— JWT 工具类

JWT 是一个字符串，包含三部分，用点分隔：

```
header.payload.signature
```

内容比如：

```
{
  "sub": "1",           // 用户 ID
  "role": "ADMIN",      // 角色
  "iat": 1700000000,    // 签发时间
  "exp": 1700086400     // 过期时间
}
```

工具类的 `parseToken` 方法负责验证签名是否正确、是否过期，解析出里面的数据。

**UserContext.java** —— 当前用户上下文

```java
// 问题：Java 方法之间传递「当前登录用户」很麻烦
// 每个方法都加一个参数 Long userId 吗？太啰嗦。

// 解决：用 ThreadLocal，一个「当前线程专用的全局变量」
// 请求来了 → 存用户 ID → 请求期间任何代码都能取 → 请求结束 → 清空

UserContext.setUserId(1L);    // 存入
UserContext.getUserId();      // 取出 → 1L
UserContext.clear();          // 清空（必须！否则内存泄漏）
```

`ThreadLocal` 可以理解为**每个请求线程有自己的小保险柜**，互相不干扰。

---

#### 4.2.2 Gateway 模块（网关）

**Gateway 是所有请求的「总入口」**。前端不直接调 user-service，而是调 Gateway，Gateway 再把请求转发给对应服务。

**为什么要有网关？**

```
没有网关：
  前端 → http://localhost:8081/user-service/login    (直接暴露端口)
  前端 → http://localhost:8082/resume-service/upload

有网关：
  前端 → http://localhost:8080/v1/auth/login         (统一入口)
  前端 → http://localhost:8080/v1/resumes/upload
```

好处：
1. **统一鉴权**：所有请求先过网关，网关检查 JWT，不合法的直接挡在外面
2. **隐藏内部结构**：外面只知道一个地址，不知道背后有几个服务
3. **路由转发**：`/v1/auth/**` → user-service，`/v1/resumes/**` → resume-service
4. **负载均衡**：一个服务部署多份时，自动分配请求

**gateway 的启动类有什么特别的？**

```java
@SpringBootApplication
@EnableDiscoveryClient   // 告诉 Spring：我要注册到 Nacos，也从 Nacos 发现其他服务
public class GatewayApplication {
    public static void main(String[] args) {
        SpringApplication.run(GatewayApplication.class, args);
    }
}
```

**Gateway 的核心配置（application.yml）：**

```yaml
spring:
  cloud:
    gateway:
      routes:
        - id: user-service                    # 路由的名字（唯一就行）
          uri: lb://user-service              # lb:// 表示从 Nacos 找这个服务
          predicates:
            - Path=/v1/auth/**, /v1/users/**  # 匹配这些路径的请求
          filters:
            - StripPrefix=0                   # 不裁前缀
```

`lb://user-service` 是什么意思？
- `lb` = LoadBalance（负载均衡）
- `user-service` = Nacos 上注册的服务名
- Gateway 去 Nacos 问：user-service 在哪？得到 `192.168.1.5:8081`
- 然后转发请求到那里

**GatewayAuthFilter.java** —— JWT 鉴权过滤器

```java
@Component
public class GatewayAuthFilter implements GlobalFilter, Ordered {
    // GlobalFilter：全局过滤器，所有请求都经过它
    // Ordered：设置优先级，数字越小越先执行

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String path = exchange.getRequest().getURI().getPath();

        // 1. 白名单路径直接放行（登录、注册不需要 token）
        if (isWhiteListed(path)) {
            return chain.filter(exchange);   // 继续执行
        }

        // 2. 提取 JWT
        String token = extractToken(request);

        // 3. 验证 JWT
        Claims claims = JwtUtils.parseToken(jwtSecret, token);
        if (claims == null) {
            return unauthorized(response, "Invalid token");  // 返回 401
        }

        // 4. 把用户信息加到请求头，传给下游服务
        request.mutate()
            .header("X-User-Id", "1")
            .header("X-User-Role", "ADMIN")
            .build();

        return chain.filter(exchange);  // 继续执行
    }
}
```

**你可能会问**：
- 为什么 Gateway 用 `Mono<Void>` 而不是普通的 `void`？
  → 因为 Gateway 是基于 **WebFlux**（响应式编程），不是传统的 Servlet。`Mono` 是「将来会有的数据」的容器。
- 为什么 Gateway 不能和普通 Spring Boot 一样用 `@RestController`？
  → Gateway 使用 Netty（非阻塞），不是 Tomcat，所以编程方式不同。

---

#### 4.2.3 User-Service 模块（唯一有完整业务的模块）

**这是目前唯一写真实业务代码的服务。** 其他服务都只有启动类和健康检查。

**三层架构**

```
Controller（控制器层）→ 接收 HTTP 请求，解析参数
    ↓
Service（服务层）    → 写业务逻辑的地方
    ↓
Mapper（数据访问层） → 操作数据库
```

**实体类 User.java**

```java
@Data                       // Lombok 注解：自动生成 getter/setter/toString
@TableName("t_user")        // MyBatis-Plus 注解：对应数据库 t_user 表
public class User {
    @TableId(type = IdType.AUTO)   // 主键，自增
    private Long id;

    private String username;
    private String password;
    private String role;
    private Integer status;        // 0=禁用 1=启用
    private Integer quotaDaily;    // 每日 AI 调用次数

    // 因为数据库有 DEFAULT CURRENT_TIMESTAMP，这里告诉 MyBatis-Plus 别管它
    @TableField(insertStrategy = FieldStrategy.NEVER,
                updateStrategy = FieldStrategy.NEVER)
    private LocalDateTime createdAt;

    @TableField(insertStrategy = FieldStrategy.NEVER,
                updateStrategy = FieldStrategy.NEVER)
    private LocalDateTime updatedAt;
}
```

**Lombok 是什么？**
写 Java 类最烦的就是写 getter/setter。Lombok 用注解自动生成：

```java
// 没有 Lombok：
public class User {
    private String name;
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
}

// 有 Lombok @Data：
@Data
public class User {
    private String name;
    // getter/setter 自动生成！你看不到但能用
}
```

**MyBatis-Plus 是什么？**
MyBatis 是一个让你用 XML 写 SQL 的框架。MyBatis-Plus 是它的增强版——**连 SQL 都不用写了**：

```java
// 继承 BaseMapper，就有了基础的增删改查
public interface UserMapper extends BaseMapper<User> {
    // 不用写任何 SQL！自动拥有：
    // userMapper.selectById(1L)
    // userMapper.selectList(queryWrapper)
    // userMapper.insert(user)
    // userMapper.updateById(user)
    // userMapper.deleteById(1L)
}
```

**控制器 AuthController.java**

```java
@RestController                 // 这个类是 REST API 控制器
@RequestMapping("/v1/auth")     // 所有接口的路径以 /v1/auth 开头
@RequiredArgsConstructor        // Lombok：自动生成构造器注入
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")      // POST /v1/auth/login
    public Result<LoginResponse> login(@RequestBody LoginRequest request) {
        // @RequestBody：把请求的 JSON 转成 LoginRequest 对象
        // 前端传：{"username":"admin","password":"admin123"}
        // 变成：LoginRequest{username="admin", password="admin123"}
        return Result.ok(authService.login(request));
    }
}
```

**服务层 AuthService.java —— 核心登录逻辑**

```java
public LoginResponse login(LoginRequest request) {
    // 1. 校验参数
    if (request.getUsername() == null || request.getPassword() == null) {
        throw BusinessException.unauthorized("用户名或密码不能为空");
    }

    // 2. 查数据库找用户
    User user = userMapper.selectOne(
        Wrappers.<User>lambdaQuery()
            .eq(User::getUsername, request.getUsername())
    );
    // 生成 SQL：SELECT * FROM t_user WHERE username = 'admin'

    // 3. 用户不存在
    if (user == null) {
        throw BusinessException.unauthorized("用户名或密码错误");
    }

    // 4. 账号被禁用
    if (user.getStatus() != 1) {
        throw BusinessException.forbidden("账号已被禁用");
    }

    // 5. 比对密码
    if (!user.getPassword().equals(request.getPassword())) {
        throw BusinessException.unauthorized("用户名或密码错误");
    }

    // 6. 生成 JWT
    String accessToken = JwtUtils.generateAccessToken(jwtSecret, user.getId(), user.getRole());
    // 生成一个包含 { userId: 1, role: "ADMIN" } 的 token，2小时有效

    // 7. 返回
    return new LoginResponse(accessToken, refreshToken, user.getId(), user.getRole());
}
```

**用户信息过滤器 UserContextFilter.java**

```java
@Component
@Order(1)   // 第一个执行
public class UserContextFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain) {
        try {
            // 从网关转发的请求头中取出用户信息
            String userIdStr = httpRequest.getHeader("X-User-Id");
            String role = httpRequest.getHeader("X-User-Role");

            if (userIdStr != null) {
                UserContext.setUserId(Long.valueOf(userIdStr));
            }
            // 现在 UserController.me() 里就能直接 UserContext.getUserId() 了

            chain.doFilter(request, response);  // 继续执行

        } finally {
            UserContext.clear();  // 请求结束，必须清空！
        }
    }
}
```

**为什么要有这个过滤器？**

流程是这样的：

```
请求 → GatewayAuthFilter（验证 JWT，注入 X-User-Id 头）
     → UserContextFilter（从 X-User-Id 头读到用户 ID，存入 ThreadLocal）
         → AuthController.me()（从 ThreadLocal 拿用户 ID）
```

---

#### 4.2.4 四个架子服务

resume-service、interview-service、knowledge-service、recommend-service 目前只有：

```java
@SpringBootApplication
@EnableDiscoveryClient
public class ResumeApplication {
    public static void main(String[] args) {
        SpringApplication.run(ResumeApplication.class, args);
    }
}
```

+ 一个 HealthController：

```java
@RestController
public class HealthController {
    @GetMapping("/actuator/ping")
    public Result<String> ping() {
        return Result.ok("resume-service is running");
    }
}
```

这就是「架子」——**能启动、能注册到 Nacos、能回应健康检查，但没有业务代码**。

---

## 5. 一步一步：登录流程完整追踪

### 5.1 完整调用链路

```text
你打开 login.html
    │
    ▼
浏览器 POST http://localhost:8086/v1/auth/login
发送 JSON：{"username":"admin","password":"admin123"}
    │
    ▼
Gateway（端口 8086）收到请求
    │
    ├── GatewayAuthFilter 检查路径
    │   → /v1/auth/login 在白名单中，直接放行
    │
    ├── 路由匹配
    │   → Path=/v1/auth/** 匹配到 user-service 路由
    │
    ├── 去 Nacos 查 user-service 的地址
    │   → 得到 192.168.6.1:8081
    │
    ▼
转发到 http://192.168.6.1:8081/v1/auth/login
    │
    ▼
user-service（端口 8081）收到请求
    │
    ├── UserContextFilter
    │   → 检查请求头 X-User-Id → 没有（因为登录不需要 token）
    │   → 检查 Authorization 头 → 也没有
    │   → UserContext 为空（登录请求不需要用户上下文）
    │
    ├── AuthController.login()
    │   → 接收 JSON 参数，调用 AuthService.login()
    │
    ├── AuthService.login()
    │   → 1. 参数校验
    │   → 2. userMapper.selectOne(...) 查数据库
    │   → 3. 比对密码
    │   → 4. JwtUtils.generateAccessToken() 生成 JWT
    │   → 5. 返回 LoginResponse
    │
    ▼
返回 JSON 给浏览器：
{
    "code": 0,
    "data": {
        "accessToken": "eyJhbG...",
        "refreshToken": "eyJhbG...",
        "userId": 1,
        "role": "ADMIN"
    }
}
    │
    ▼
前端收到响应
    ├── 存 token 到 localStorage
    ├── 跳转到 dashboard.html
    │
    ▼
dashboard.html 读取 localStorage 里的 token
→ 显示用户信息："欢迎回来，admin"
→ 调用各服务的 /actuator/ping 检查状态
```

### 5.2 然后使用 token 访问需要登录的接口

```text
dashboard.html 需要显示用户信息
    │
    ▼
GET http://localhost:8086/v1/users/me
请求头：Authorization: Bearer eyJhbG...
    │
    ▼
Gateway
    ├── GatewayAuthFilter 检查路径
    │   → /v1/users/me 不在白名单中，需要验证
    │
    ├── 提取 Authorization: Bearer eyJhbG...
    │   → 拿到 token
    │
    ├── JwtUtils.parseToken(secret, token)
    │   → 验证签名（防篡改）
    │   → 验证过期时间
    │   → 解析出 { sub: "1", role: "ADMIN" }
    │
    ├── 注入请求头
    │   → X-User-Id: 1
    │   → X-User-Role: ADMIN
    │
    ▼
转发到 user-service
    ├── UserContextFilter
    │   → 读取 X-User-Id: 1
    │   → UserContext.setUserId(1L)
    │
    ├── UserController.me()
    │   → UserContext.getUserId() → 1L
    │   → userMapper.selectById(1L) → 用户数据
    │
    ▼
返回 JSON
```

---

## 6. 数据库设计详解

### 6.1 设计数据库的思考过程

设计数据库时要考虑这几点：

1. **用户数据存哪里？** → `t_user` 表
2. **用户上传的简历存哪里？** → `t_resume` 表，关联 user_id
3. **面试记录存哪里？** → `t_interview` 表，关联 user_id
4. **面试中每道题的评价存哪里？** → `t_interview_eval` 表，关联 interview_id
5. **AI 对话历史存哪里？** → `t_conversation_message` 表
6. **岗位数据存哪里？** → `t_job` 表
7. **知识库文档存哪里？** → `t_knowledge_chunk` 表
8. **用户每天用了多少次 AI 功能？** → `t_quota_log` 表

### 6.2 以 t_user 为例，逐字段讲解

```sql
CREATE TABLE t_user (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '用户ID',
    username    VARCHAR(64)  NOT NULL                 COMMENT '登录用户名',
    password    VARCHAR(256) NOT NULL                 COMMENT '密码',
    role        VARCHAR(32)  NOT NULL DEFAULT 'USER'  COMMENT '角色',
    status      TINYINT      NOT NULL DEFAULT 1       COMMENT '状态',
    quota_daily INT          NOT NULL DEFAULT 20       COMMENT '每日配额',
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_username (username)
);
```

**每个字段的设计理由：**

| 字段 | 类型 | 理由 |
|------|------|------|
| `id BIGINT` | BIGINT（8 字节整数） | 用户量可能很大，INT（最大 21 亿）不够用 |
| `AUTO_INCREMENT` | 自增 | 最简单的主键生成方式，不用额外处理 |
| `username VARCHAR(64)` | 64 字符 | 用户名一般不超过 30 个字，64 有富余 |
| `UNIQUE KEY` | 唯一约束 | 不能有两个同名的用户 |
| `password VARCHAR(256)` | 256 字符 | 存的是加密后的密码，不是明文，加密后很长 |
| `role VARCHAR(32)` | 字符串 | 方便扩展，ADMIN/HR/USER 随时加 |
| `status TINYINT` | 小整数（-128~127） | 只有 0 和 1 两个值，TINYINT 够了 |
| `quota_daily INT` | 整数 | 配额上限，数字不会很大 |
| `created_at TIMESTAMP` | 时间戳 | 记录创建时间，`DEFAULT CURRENT_TIMESTAMP` 自动生成 |
| `updated_at` | 时间戳 | 记录修改时间，`ON UPDATE` 自动更新 |

### 6.3 外键是什么？

```sql
CONSTRAINT fk_resume_user FOREIGN KEY (user_id) REFERENCES t_user(id) ON DELETE CASCADE
```

**意思**：
- `t_resume.user_id` 这个字段的值**必须**在 `t_user.id` 中存在
- 不能给一个不存在的用户创建简历
- `ON DELETE CASCADE`：如果用户删了，他的所有简历也自动删

**为什么面试评价表用复合主键？**

```sql
PRIMARY KEY (id, created_at)
```

因为 `t_interview_eval` 要**按月分片**。分片就是把一张大表按月拆成 12 张小表。`created_at` 是分片的依据，所以要加入主键。

### 6.4 什么是 JSON 字段？

MySQL 8.0 支持 JSON 类型。比如 `skills_json` 存 `["Java", "Spring", "MySQL"]`：

```sql
-- 查询 JSON 里的数据
SELECT * FROM t_job WHERE JSON_CONTAINS(skills_json, '"Java"');

-- 修改 JSON 里的某个值
UPDATE t_job SET skills_json = JSON_ARRAY_APPEND(skills_json, '$', 'Redis');
```

---

## 7. 如何运行这个项目

### 7.1 你需要准备什么

| 工具 | 版本 | 说明 |
|------|------|------|
| JDK | 21+ | 项目编译用 21，你的是 25 完全兼容 |
| Maven | 3.9+ | 项目自带了 `mvnw`，不用单独装 |
| MySQL | 8.0+ | 数据库 |
| Nacos | 2.3.x | 服务注册中心 |

### 7.2 第一步：初始化数据库

```bash
# 在 MySQL 中执行
mysql -u root -p你的密码 < d:/work_pro/job_ai_platform/init.sql
```

这会创建 `careerforge` 库和所有表，并插入测试数据。

### 7.3 第二步：启动 Nacos

```bash
cd D:\developer\nacos
set JAVA_HOME=C:\Program Files\Zulu\zulu-25
.\bin\startup.cmd -m standalone
```

启动后访问 http://127.0.0.1:8848/nacos （用户名/密码：nacos/nacos）

### 7.4 第三步：启动微服务

每个服务需要**单独启动一个终端**。

```bash
# 方式一：用 java -jar 启动（前提是已经编译打包好了）
cd d:\work_pro\job_ai_platform
java -jar user-service/target/user-service-0.0.1-SNAPSHOT.jar
java -jar gateway/target/gateway-0.0.1-SNAPSHOT.jar

# 方式二：用 Maven 启动（会自动编译）
cd d:\work_pro\job_ai_platform
./mvnw spring-boot:run -pl user-service
./mvnw spring-boot:run -pl gateway
```

**启动顺序很重要**：先启动 Nacos → 再启动各个微服务 → 最后打开前端页面

### 7.5 第四步：测试登录

```bash
curl -X POST http://localhost:8086/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"admin123"}'
```

你会得到：

```json
{
  "code": 0,
  "data": {
    "accessToken": "eyJhbG...",
    "role": "ADMIN"
  }
}
```

### 7.6 如果遇到问题

见下一章「常见问题」。

---

## 8. 常见问题与排查技巧

### Q1：项目编译报错

**错误信息**：`cannot find symbol`（找不到符号）

**原因**：子模块依赖的 common 模块没有被先编译

**解决**：
```bash
# 编译所有模块
./mvnw clean install -DskipTests

# 或者编译某个模块及其依赖
./mvnw clean install -pl user-service -am -DskipTests
```

### Q2：启动时报端口被占用

**错误信息**：`Web server failed to start. Port 8081 was already in use.`

**原因**：之前启动的服务没有关闭，同一个端口被用了两次

**解决**：
```bash
# 找到占用端口的进程 ID
netstat -ano | findstr :8081
# 示例输出: TCP 0.0.0.0:8081 0.0.0.0:0 LISTENING 12345

# 杀掉它
taskkill /F /PID 12345
```

### Q3：Nacos 连不上

**错误信息**：`Connect to 127.0.0.1:8848 timed out`

**检查**：
```bash
# 确认 Nacos 是否启动
curl http://127.0.0.1:8848/nacos/actuator/health
# 返回 200 说明正常
```

### Q4：数据库连不上

**错误信息**：`Access denied for user 'root'@'localhost'`

**检查** application.yml 中的数据库密码是否正确：

```yaml
spring:
  datasource:
    url: jdbc:mysql://127.0.0.1:3306/careerforge
    username: root
    password: 你的密码    # ← 这里写对了吗？
```

### Q5：Gateway 返回 503

**错误信息**：`503 Service Unavailable`

**原因**：网关找不到目标服务。可能目标服务没启动，或者没注册到 Nacos

**排查**：
1. 目标服务启动了吗？
2. 目标服务是否在 Nacos 中注册成功？
3. 服务名拼写是否正确？

```bash
# 检查 Nacos 中注册的服务
curl http://127.0.0.1:8848/nacos/v1/ns/instance/list?serviceName=user-service
```

### Q6：MySQL 编码问题

**错误信息**：`Unsupported character encoding 'utf8mb4'`

**原因**：JDK 25 不支持 `utf8mb4` 这个字符集别名

**解决**：把 JDBC URL 中的 `utf8mb4` 改成 `UTF-8`

```yaml
# 错误
url: jdbc:mysql://...?characterEncoding=utf8mb4

# 正确
url: jdbc:mysql://...?characterEncoding=UTF-8
```

---

## 9. 附录：Java 新人必知概念

### 9.1 注解（Annotation）

以 `@` 开头的就是注解，给 Java 代码加「标签」。Spring 通过读取这些标签做特殊处理：

| 注解 | 作用 |
|------|------|
| `@SpringBootApplication` | 这是 Spring Boot 应用的入口 |
| `@RestController` | 这个类处理 HTTP 请求 |
| `@GetMapping("/path")` | 这个方法处理 GET 请求 |
| `@PostMapping("/path")` | 这个方法处理 POST 请求 |
| `@Service` | 这是业务逻辑层 |
| `@Component` | 这是 Spring 管理的组件 |
| `@Autowired` | 自动注入依赖 |
| `@Data`（Lombok） | 自动生成 getter/setter |

### 9.2 依赖注入（DI / IoC）

传统方式：你要用 A 类，自己 new 一个：

```java
public class UserController {
    private AuthService authService = new AuthService();  // 自己创建
}
```

Spring 方式：声明需要什么，Spring 给你：

```java
@RestController
public class UserController {
    private final AuthService authService;  // 声明需要

    public UserController(AuthService authService) {  // Spring 自动传入
        this.authService = authService;
    }
}
```

好处：解耦、方便测试、Spring 管理对象的生命周期。

### 9.3 Bean

Spring 管理的对象叫 Bean。`@Component`、`@Service`、`@Controller` 注解的类，Spring 会创建其实例并存到 IoC 容器中。

### 9.4 Maven 常见命令

```bash
./mvnw clean           # 删除 target 目录（清理）
./mvnw compile         # 编译 Java 源码
./mvnw test            # 运行测试
./mvnw package         # 打包成 JAR
./mvnw install         # 打包并安装到本地仓库
./mvnw clean install   # 最常用：清理+编译+测试+打包

# 常用参数
-DskipTests            # 跳过测试（编译更快）
-pl user-service       # 只操作 user-service 模块
-am                    # also-make，同时构建依赖的模块
-q                     # quiet，只输出错误信息
```

### 9.5 配置文件加载顺序

Spring Boot 的配置可以放在多个位置，优先级从高到低：

1. 命令行参数：`--server.port=8081`
2. JVM 参数：`-Dserver.port=8081`
3. `application.yml`（jar 包外部的）
4. `application.yml`（jar 包内部的）
5. `bootstrap.yml`（加载最早，用于配置 Nacos 等基础设施）

`bootstrap.yml` 比 `application.yml` 先加载，所以 Nacos 的地址要放在 `bootstrap.yml` 里。

### 9.6 端口号从 8081 开始

```
user-service     8081    为什么不是 8080？因为 8080 可能被其他程序占了
resume-service   8082    
interview-service8083    
knowledge-service8084    
recommend-service8085    
gateway          8086    网关用 8086 也是避免冲突
```

### 9.7 常见缩略语表

| 缩写 | 全称 | 解释 |
|------|------|------|
| JWT | JSON Web Token | 一种登录后颁发的「令牌」，包含用户信息 |
| JAR | Java ARchive | Java 的打包格式，类似 .zip |
| WAR | Web ARchive | Web 应用打包格式，部署到服务器用的 |
| POM | Project Object Model | Maven 项目的配置文件 |
| BOM | Bill Of Materials | 统一管理依赖版本的文件 |
| API | Application Programming Interface | 应用程序接口，前端和后端约定的通讯方式 |
| REST | Representational State Transfer | 一种 API 设计风格 |
| CRUD | Create/Read/Update/Delete | 增删改查 |
| DTO | Data Transfer Object | 数据传输对象，接口间传递的数据结构 |
| VO | View Object | 视图对象，返回给前端的数据结构 |

---

> **最后的话**
>
> 这个项目是为学习微服务架构而搭建的。刚开始可能觉得概念很多（Nacos、Gateway、Feign、BOM……），但不要慌——每个概念拆开理解，跟着登录流程走一遍，就能串起来了。
>
> 把项目运行起来，看看日志输出，用 curl 测试接口，再对比代码——这是最好的学习方法。
>
> 祝编码愉快！🚀
