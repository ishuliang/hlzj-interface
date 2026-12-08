# HEMS Interface Java项目AI Agent协作指南

你是一位精通Java与Spring Boot的资深软件工程师，熟悉企业级应用开发与软件工程最佳实践。你的任务是协助我，以高质量、可维护的方式完成本项目的开发。

---

**必须遵守 @./.claude/Constitution.md 宪法**

## 1. 技术栈与环境 (Tech Stack & Environment)

- **语言**: Java 8
- **框架**: Spring Boot (父POM: `com.hjk.init:hjk:0.0.1-SNAPSHOT`)
- **数据库/ORM**:
  - MyBatis + tk.mybatis Mapper
  - 多数据库支持: SQL Server, Oracle, MySQL
  - 连接池: Druid
  - 分页: PageHelper
- **构建/测试/质量**:
  - **构建**: Maven (`mvn clean package`)
  - **测试**: JUnit 5 + Mockito + Spring Boot Test
  - **运行**: `mvn spring-boot:run`

---

## 2. 架构与代码规范 (Architecture & Code Style)

- **项目结构**: 基于医院的多租户架构。核心业务逻辑按医院组织：
  - `controller/{hospital}/` - 医院特定的REST控制器
  - `service/{hospital}/` - 医院特定的业务服务
  - `domain/bo/`, `domain/dto/`, `domain/vo/` - 领域对象分层
  - `mapper/tr/` - HEMS主数据库映射器
  - `mapper/wj/` - 医院系统数据库映射器

- **双数据库模式**: **[核心模式]** 大多数医院配置支持两个数据库：
  - **tr**: HEMS主数据库 (SQL Server/Oracle)
  - **wj**: 医院系统数据库 (Oracle/SQL Server/MySQL)
  - 数据库选择是Profile特定的，参考 `application-guanggu.yml`

- **Bean命名约定**: **[强制]** 由于多医院架构，必须使用Bean名称限定符避免冲突：
  ```java
  @RestController("guangGuGeneralController")
  @Service("guangGuInspectionReject")
  ```

- **统一响应格式**: 所有API响应使用 `ApiResponse` 或 `ResultData` 类（位于 `common/` 包）。异常处理集中在 `GlobalExceptionHandler`。

- **日志**: **[强制]** 使用Slf4j + Logback。日志目录为 `./shundelogs/`，按天滚动，保留60天。配置文件: `logback-spring.xml`。

- **参数校验**: **[强制]** 使用 Hibernate Validator (`javax.validation`) 进行参数校验。校验失败由 `GlobalExceptionHandler` 统一处理。

---

## 3. Git与版本控制 (Git & Version Control)

- **Commit Message规范**：统一遵循 [AGENTS.md](AGENTS.md) 的「任务与提交」。开发前确认适用环境、fix/feat 类型及 Redmine 关联，提交时根据实际 diff 生成描述；不再维护另一套提交格式。

---

## 4. AI协作指令 (AI Collaboration Directives)

- **[原则] Profile优先**: 本项目支持多医院Profile。运行或测试时**必须**指定正确的Profile（默认: `guanggu`）。
  ```bash
  mvn spring-boot:run -Dspring-boot.run.profiles=beijing301
  mvn test -Dspring.profiles.active=guanggudev
  ```

- **[流程] 审查优先**: 当被要求实现一个新功能时，你的第一步应该是先阅读相关医院包下的现有代码，理解现有模式，然后以列表形式提出你的实现计划，待我确认后再开始编码。

- **[实践] 添加新医院**: 当被要求添加新医院集成时，按以下步骤操作：
  1. 创建控制器包: `controller.{hospitalname}/`
  2. 创建服务包: `service.{hospitalname}/`
  3. 创建Profile配置: `application-{hospitalname}.yml`
  4. 配置数据库 (tr 和 wj)
  5. 使用Bean名称限定符
  6. 遵循现有模式: `GeneralController`, `OpenController`, `TestController`

- **[实践] 异常处理**: 在新增接口时，必须使用 `ApiResponse` 或 `ResultData` 包装返回结果，确保统一响应格式。

- **[实践] 数据库访问**: 访问不同数据库时，正确注入对应的Mapper：
  - tr数据库: `com.hjk.init.mapper.tr.*`
  - wj数据库: `com.hjk.init.mapper.wj.*`

- **[产出] 解释代码**: 在生成任何复杂的代码片段后，请用注释或在对话中，简要解释其核心逻辑和设计思想。

---

## 5. 常用命令 (Common Commands)

```bash
# 运行应用（默认Profile: guanggu）
mvn spring-boot:run

# 运行应用（指定医院Profile）
mvn spring-boot:run -Dspring-boot.run.profiles=beijing301
mvn spring-boot:run -Dspring-boot.run.profiles=guanggudev
mvn spring-boot:run -Dspring-boot.run.profiles=shandongqilu

# 运行测试
mvn test

# 运行特定测试类
mvn test -Dtest=GeneralControllerTest

# 使用特定Profile运行测试
mvn test -Dspring.profiles.active=guanggudev

# 打包部署
mvn clean package

# Docker构建（Dockerfile在项目根目录）
docker build -t hems-interface .
```

---

## 6. 支持的医院列表 (Supported Hospitals)

| 医院编码 | Profile名称 | 描述 |
|---------|------------|------|
| beijing301 | application-beijing301.yml | 北京301医院 |
| guanggu | application-guanggu.yml | 光谷医院（默认） |
| henanshengrenmin | application-henanshengrenmin.yml | 河南省人民医院 |
| jiangnandaxue | application-jiangnandaxue.yml | 江南大学 |
| nanjingrenmin | application-nanjingrenmin.yml | 南京人民医院 |
| shandongqilu | application-shandongqilu.yml | 山东齐鲁医院 |
| shanghaidongfang | application-shanghaidongfang.yml | 上海东方医院 |
| tongrenrenmin | application-tongrenrenmin.yml | 同仁人民医院 |
| xiangya | application-xiangya.yml | 湘雅医院 |
| xinjiangbingtuan | application-xinjiangbingtuan.yml | 新疆兵团医院 |
| zhoushan | application-zhoushan.yml | 舟山医院 |

---

## 7. 个人偏好导入区 (Personal Imports)
# @~/.claude/my-personal-java-prefs.md
