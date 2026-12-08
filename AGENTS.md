# 世纪坛 / 康平精简分支协作约定

先阅读 [CLAUDE.md](CLAUDE.md) 和 [项目宪法](.claude/Constitution.md)，遵守当前医院 profile、分层和测试要求。新会话从[功能目录](docs/FEATURES.md)选择当前任务涉及的主题，按页内路径核对源码。涉及配置或启动时查阅[配置与本地运行](docs/CONFIGURATION.md)的对应章节。

## 文档入口

- [功能目录](docs/FEATURES.md)按任务链接到 `docs/features/` 下的主题页，可单独查阅 Token、SM4-GCM、世纪坛/康平等调用链。
- [配置与本地运行](docs/CONFIGURATION.md)：profile、默认值、敏感配置占位符和可验证的环境覆盖方式。
- [世纪坛康平报告字段/SQL 说明](docs/shijitan/kangping-report.md)：报告同步数据映射及相关建表脚本。

## 构建与测试命令

项目按 Java 8 构建，使用本机安装的 Maven。[构建配置](pom.xml)、[PowerShell 本地启动](docs/CONFIGURATION.md#1-从本地启动)

```bash
# 默认 shijitan-dev。启动之前先按配置文档设置本地测试库和 Mock 对端
SPRING_PROFILES_ACTIVE=shijitan-dev mvn spring-boot:run

# 全部 Java 测试 / 指定测试
mvn test
mvn -Dtest=KangpingReportPullTest test
mvn "-Dtest=TokenConfigurationTest,MockEnvelopeTest,KangpingReportPullTest" test

# 完整打包；可选关闭 jar 内的诊断源码副本
mvn clean package
mvn clean package -Ddsh.source.skip=true

# GitLab CI 提交信息脚本的 Node 测试
node --test tests/check-commit-message.test.mjs
```

连接真实数据库/外部服务前先阅读 [CONFIGURATION.md](docs/CONFIGURATION.md)，通过当前终端的环境变量覆盖地址与凭据。不要把仓库 profile 的敏感值抄进文档、命令历史或提交。

## 文档维护规则

- 功能入口、路由、权限、依赖、profile 条件或触发时机变更时，同步更新 `docs/features/` 下对应主题页的触发方式、调用链和源码路径。新增、移除或更名主题时，同步更新 `docs/FEATURES.md` 的目录链接。
- profile/property 默认值变更时同步更新 `docs/CONFIGURATION.md`；只有能由 Java 默认字段、YAML、POM、启动类或部署配置核实的值才写成确定事实。仓库无法证明的标“待验证”。
- 核对配置覆盖时，从 profile 文件追到实际消费的 Bean。把 YAML 声明值、绑定实测值与现场待验证项分别注明。可复核的示例使用端口、超时等非敏感值。[覆盖验证方法](docs/CONFIGURATION.md#7-核对覆盖是否生效)
- 明确区分活动的 `@Scheduled`、被注释的调度注解、手动 Controller 和 `@PostConstruct` 启动动作；不要把方法存在等同于它会自动运行。检索监听器时核对是否存在实际 `@RabbitListener` / `@KafkaListener` / `@JmsListener` 等入口。
- 配置文档严禁复制密码、Token、签名密钥、SM4 key、内网主机名/IP、带凭据 URL；统一写成占位符。发现静态凭据时只记“文件存在配置值/待验证”，安全迁移或轮换需单独授权处理。
- 文档里的路径必须可从 Markdown 所在位置直接定位到仓库源码；文档不可取代源码、partner 协议或部署团队的最终确认。
- 此分支只维护 Token、SM4-GCM、世纪坛、康平、短信及其公共依赖。复用其他站点功能时查阅共享分支。

## 任务与提交

- 开发前确定任务目标、适用环境、任务类型和 Redmine 关联。通用固定使用 `common`，演示固定使用 `show`，其它环境使用已确认的实际环境或站点标识，均可按规范提交；提交类型使用 `fix`（问题修复，统计为 BUG）或 `feat`（需求，统计为 REQ），已有明确答案不重复询问。
- 环境表示本次改动确认适用的范围，不能只凭发现问题的环境或当前分支推断；未知环境、类型或工单关联先检查上下文，仍不明确时集中确认一次。未提供编号、工单查询失败均不能当作无单。
- 新提交首行统一为 `fix(环境): 具体修复（Redmine #编号）` 或 `feat(环境): 具体需求（NO-RM）`；fix/feat 均按实际选择有单或无单后缀。类型小写，环境只填一个已确认标识，使用小写字母、数字和单个连字符；环境用英文圆括号，英文冒号后一个空格，工单后缀用中文全角括号且紧接描述末尾。Redmine 编号为不带前导零的正整数；明确无单才填 NO-RM。
- 已推送的旧方括号格式保留兼容，不要求重写历史；新提交使用上述 fix/feat 格式，描述首尾不留空白。两种格式统一输出 BUG/REQ 统计字段，无单也计入汇总。
- 描述根据实际暂存的 diff 生成；配套测试和文档沿用当前任务已确认的环境、类型和工单。独立任务分别提交，任务归属变化时重新核对环境、类型和工单。
- 提交前检查格式、环境、类型、编号与本次 diff，只暂存本任务文件；提交、推送和合并分别遵循当前任务授权；MR 合并前须通过服务端 CI 格式校验，格式不通过不得 Merge。

## 工作区与验证

- 在本项目自己的 Git 仓库中处理和提交接口改动；需要隔离开发时从当前开发分支建立 worktree，不切换默认分支作为通用前提。
- 沿用现有 profile、测试和审查要求；使用团队基座时，通过基座 PROJECT_CONTEXT.md 及开发上下文读取完整公共流程，避免在本文件复制易变命令和配置。

## 项目文档

- 新增、删除或修改功能、接口、定时任务、关键业务流程时，在同一次改动中维护功能目录指向的对应主题页。
- 修改配置项、默认值、触发频率、环境变量或启动方式时，
  在同一次改动中更新 `docs/CONFIGURATION.md` 对应条目。
- 完成任务前检查代码和相关文档是否一致。纯重构且文档描述仍准确时可跳过更新。
