# 世纪坛 / 康平精简分支协作约定

先阅读 [CLAUDE.md](CLAUDE.md) 和 [项目宪法](.claude/Constitution.md)，遵守当前医院 profile、分层和测试要求。新会话从[功能目录](docs/FEATURES.md)选择当前任务涉及的主题，按页内路径核对源码。涉及配置或启动时查阅[配置与本地运行](docs/CONFIGURATION.md)的对应章节。

## 按功能定位代码

- 用户用业务语言描述功能时，先在 `feature.md` 中搜索对应条目，只读取相关章节。
- 从条目提取类名、方法名、配置键或接口路径。已有明确文件路径时，直接读取该文件。
- 需要追踪调用关系时，以入口类或方法查询 code-review-graph，默认只看直接调用方和被调用方。确有跨模块依赖时再扩大范围。
- 图谱用于定位，经源码核对后再修改。文档缺项或图谱未命中时，按已知标识定向搜索。
- 功能入口、配置键或关键调用关系发生变化时，同步更新 `feature.md` 对应条目。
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


## 文档维护规则

- 功能入口、路由、权限、依赖、profile 条件或触发时机变更时，同步更新 `docs/features/` 下对应主题页的触发方式、调用链和源码路径。新增、移除或更名主题时，同步更新 `docs/FEATURES.md` 的目录链接。
- profile/property 默认值变更时同步更新 `docs/CONFIGURATION.md`；只有能由 Java 默认字段、YAML、POM、启动类或部署配置核实的值才写成确定事实。仓库无法证明的标“待验证”。
- 核对配置覆盖时，从 profile 文件追到实际消费的 Bean。把 YAML 声明值、绑定实测值与现场待验证项分别注明。可复核的示例使用端口、超时等非敏感值。[覆盖验证方法](docs/CONFIGURATION.md#7-核对覆盖是否生效)
- 明确区分活动的 `@Scheduled`、被注释的调度注解、手动 Controller 和 `@PostConstruct` 启动动作；不要把方法存在等同于它会自动运行。检索监听器时核对是否存在实际 `@RabbitListener` / `@KafkaListener` / `@JmsListener` 等入口。
- 配置文档严禁复制密码、Token、签名密钥、SM4 key、内网主机名/IP、带凭据 URL；统一写成占位符。发现静态凭据时只记“文件存在配置值/待验证”，安全迁移或轮换需单独授权处理。
- 文档里的路径必须可从 Markdown 所在位置直接定位到仓库源码；文档不可取代源码、partner 协议或部署团队的最终确认。
- 此分支只维护 Token、SM4-GCM、世纪坛、康平、短信及其公共依赖。复用其他站点功能时查阅共享分支。

## 工作区与验证

- 在本项目自己的 Git 仓库中处理和提交接口改动；需要隔离开发时从当前开发分支建立 worktree，不切换默认分支作为通用前提。
- 沿用现有 profile、测试和审查要求；使用团队基座时，通过基座 PROJECT_CONTEXT.md 及开发上下文读取完整公共流程，避免在本文件复制易变命令和配置。

## 项目文档

- 新增、删除或修改功能、接口、定时任务、关键业务流程时，在同一次改动中维护功能目录指向的对应主题页。
- 修改配置项、默认值、触发频率、环境变量或启动方式时，
  在同一次改动中更新 `docs/CONFIGURATION.md` 对应条目。
- 完成任务前检查代码和相关文档是否一致。纯重构且文档描述仍准确时可跳过更新。
- 修改源码后，在仓库根目录运行 `code-review-graph update`。同一任务内需要再次查询刚改过的代码时，先更新图谱。
