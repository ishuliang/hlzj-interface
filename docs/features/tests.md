# 重点测试定位

[返回功能目录](../FEATURES.md)

| 要验证的行为 | 对应测试 / 夹具 |
|---|---|
| Token 注册、签发与出站固定凭据 | [TokenConfigurationTest](../../src/test/java/com/hjk/init/hems/hemsinterface/config/token/TokenConfigurationTest.java)、[OutboundFixedTokenTest](../../src/test/java/com/hjk/init/hems/hemsinterface/config/token/OutboundFixedTokenTest.java) |
| SM4 信封、随机 nonce、成功及错误响应 | [MockEnvelopeTest](../../src/test/java/com/hjk/init/hems/hemsinterface/service/crypto/MockEnvelopeTest.java)、[RandomNoncePolicyTest](../../src/test/java/com/hjk/init/hems/hemsinterface/model/integration/RandomNoncePolicyTest.java)、[EncryptedReportResponseTest](../../src/test/java/com/hjk/init/hems/hemsinterface/filter/integration/EncryptedReportResponseTest.java)、[EncryptedExamDataResponseTest](../../src/test/java/com/hjk/init/hems/hemsinterface/filter/integration/EncryptedExamDataResponseTest.java)、[体软业务失败](../../src/test/java/com/hjk/init/hems/hemsinterface/filter/integration/KangpingBusinessFailureTest.java) |
| 世纪坛装配、两类入站身份、Mock 端点 | [ShijitanProfileIsolationTest](../../src/test/java/com/hjk/init/hems/hemsinterface/config/ShijitanProfileIsolationTest.java)、[MainExamDevAccessTest](../../src/test/java/com/hjk/init/hems/hemsinterface/controller/kangping/kangping/MainExamDevAccessTest.java)、[ThirdPartyInboundAccessTest](../../src/test/java/com/hjk/init/hems/hemsinterface/controller/kangping/kangping/ThirdPartyInboundAccessTest.java)、[MockCryptoEndpointTest](../../src/test/java/com/hjk/init/hems/hemsinterface/controller/kangping/kangping/MockCryptoEndpointTest.java) |
| 康平单号和范围拉取、落库、事务、手工入口 | [KangpingReportPullTest](../../src/test/java/com/hjk/init/hems/hemsinterface/service/shijitan/kangping/KangpingReportPullTest.java)、[KangpingReportWriterTest](../../src/test/java/com/hjk/init/hems/hemsinterface/service/shijitan/kangping/KangpingReportWriterTest.java)、[KangpingReportControllerTest](../../src/test/java/com/hjk/init/hems/hemsinterface/service/shijitan/kangping/KangpingReportControllerTest.java)、[H2 基础表夹具](../../src/test/resources/shijitan/kangping-tr-base.sql) |
| 短信提交与回执 | [HjkControllerTest](../../src/test/java/com/hjk/init/hems/hemsinterface/controller/kangping/hjk/HjkControllerTest.java)、[OpenSmsControllerTest](../../src/test/java/com/hjk/init/hems/hemsinterface/controller/kangping/hjk/OpenSmsControllerTest.java)、[SmsClientTest](../../src/test/java/com/hjk/init/hems/hemsinterface/client/shijitan/sms/SmsClientTest.java) |

报告写入测试使用 H2 夹具，短信客户端使用替代 HTTP 传输。运行 `mvn test` 执行保留测试，或按类名运行目标用例。[构建与测试命令](../../AGENTS.md)
