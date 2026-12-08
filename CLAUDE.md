# 世纪坛 / 康平接口协作指南

遵守[项目宪法](.claude/Constitution.md)中的分层、测试及审查要求。提交环境、类型与工单规范见[协作约定](AGENTS.md)。

- 此分支使用 Java 8、Spring Boot、MyBatis 与 `tr` 数据源。Controller 处理路由，Service 编排业务，Mapper 负责数据库访问。[项目入口](docs/features/overview.md)
- 开发环境选择 `shijitan-dev`，现场配置使用 `shijitan`。本地启动前提供隔离数据库并用测试地址覆盖对端。单测使用 H2 或 Mock。[配置与构建](docs/CONFIGURATION.md)
- 维护路由、任务、配置或部署方式时，同步更新对应主题和测试。两类入站身份、出站令牌、SM4 方向与短信回执分别见[功能目录](docs/FEATURES.md)。
