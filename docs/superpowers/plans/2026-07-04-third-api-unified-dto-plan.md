# 第三方接口统一 DTO 实现计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** interface 侧定义公用 DTO（取三家厂商字段并集），各厂商统一使用；hlzj 侧通过 vendor 配置自动拼接 URL 切换厂商。

**Architecture:** interface 侧新建 `domain/dto/common/` 包放三个公用 DTO，各厂商 controller + service 接口签名统一引用。hlzj 侧 `CommonThirdApiServiceImpl` 新增 `buildUrl()` 方法，根据 vendor 配置自动拼接 URL。

**Tech Stack:** Java 8 (interface) / Java 21 (hlzj), Spring Boot, MyBatis tk.mapper, Lombok, JUnit 5 + Mockito, Hutool HttpUtil

---

## 文件结构

```
interface/src/main/java/.../domain/dto/common/
  RejectInitialInspectionDTO.java    # 新建
  CancelInspectionDTO.java           # 新建
  ReportPushDTO.java                 # 新建（从各厂商包提到 common）
interface/src/main/java/.../controller/
  zhenlang/GeneralController.java    # 修改
  tiaoding/GeneralController.java    # 修改
  weining/GeneralController.java     # 修改
interface/src/main/java/.../service/
  zhenlang/ReportDataService.java    # 修改
  tiaoding/ReportDataService.java    # 修改
  weining/ReportDataService.java     # 修改
interface/src/main/java/.../service/*/impl/
  zhenlang/impl/ReportDataServiceImpl.java   # 修改
  tiaoding/impl/ReportDataServiceImpl.java   # 修改
  weining/impl/ReportDataServiceImpl.java    # 修改

hlzj/src/main/java/.../service/general/third/api/
  CommonThirdApiServiceImpl.java     # 修改
hlzj/src/test/java/.../service/general/third/api/
  CommonThirdApiServiceImplTest.java # 修改
```

---

## Task 1: 创建公用 DTO — RejectInitialInspectionDTO

**Files:**
- Create: `interface/src/main/java/com/hjk/init/hems/hemsinterface/domain/dto/common/RejectInitialInspectionDTO.java`

- [ ] **Step 1: 创建文件** — 取 zhenlang/tiaoding 的 InitialInspectionRejectionParam 和 weining 的 CancelDepartParam 字段并集，代码见设计文档字段表。

- [ ] **Step 2: 验证编译** — `cd interface && mvn compile -q`

- [ ] **Step 3: Commit** — `git commit -m "feat(dto): 新增初检打回分科公用DTO"`

---

## Task 2: 创建公用 DTO — CancelInspectionDTO

**Files:**
- Create: `interface/src/main/java/com/hjk/init/hems/hemsinterface/domain/dto/common/CancelInspectionDTO.java`

- [ ] **Step 1: 创建文件** — 取三家厂商取消接口参数并集，refuseDoctorId 统一为 String，代码见设计文档字段表。

- [ ] **Step 2: 验证编译** — `cd interface && mvn compile -q`

- [ ] **Step 3: Commit** — `git commit -m "feat(dto): 新增取消初检/终检公用DTO"`

---

## Task 3: 创建公用 DTO — ReportPushDTO（提到 common 包）

**Files:**
- Create: `interface/src/main/java/com/hjk/init/hems/hemsinterface/domain/dto/common/ReportPushDTO.java`

- [ ] **Step 1: 创建文件** — 三家字段完全一致，从 zhenlang/tiaoding/weining 的 ReportPushDTO 复制到 common 包。

- [ ] **Step 2: 验证编译** — `cd interface && mvn compile -q`

- [ ] **Step 3: Commit** — `git commit -m "feat(dto): 推送报告DTO提到common包"`

---

## Task 4: 改造 zhenlang — controller + service 接口签名

**Files:**
- Modify: `interface/.../controller/zhenlang/GeneralController.java`
- Modify: `interface/.../controller/zhenlang/TestController.java`
- Modify: `interface/.../service/zhenlang/ReportDataService.java`
- Modify: `interface/.../service/zhenlang/impl/ReportDataServiceImpl.java`

- [ ] **Step 1: 修改 ReportDataService 接口签名**

将所有方法参数类型替换为公用 DTO：
- `rejectInitialInspection(InitialInspectionRejectionParam)` → `rejectInitialInspection(RejectInitialInspectionDTO)`
- `cancelFirstInspection(ReportPushDTO)` → `cancelFirstInspection(CancelInspectionDTO)`
- `cancelFinalInspection(ReportPushDTO)` → `cancelFinalInspection(CancelInspectionDTO)`
- `pushInitialReport(ReportPushDTO)` → 类型不变，只换 import 包路径
- `pushFinalReport(ReportPushDTO)` → 同上

import 替换：删除 `domain.bo.zhenlang.ReportPushDTO` 和 `domain.dto.InitialInspectionRejectionParam`，新增 `domain.dto.common.*`

- [ ] **Step 2: 修改 ReportDataServiceImpl** — 更新 import 和方法签名，内部 getXxx() 字段名一致无需改动。

- [ ] **Step 3: 修改 GeneralController** — 更新 import 和 @RequestBody 参数类型。

- [ ] **Step 4: 修改 TestController** — 更新 import，`pushReport(@RequestBody ReportPushDTO dto)` 改为引用 `domain.dto.common.ReportPushDTO`。

- [ ] **Step 5: 验证编译** — `cd interface && mvn compile -q`

- [ ] **Step 6: Commit** — `git commit -m "feat(zhenlang): controller+service改用公用DTO"`

---

## Task 5: 改造 tiaoding — controller + service 接口签名

**Files:**
- Modify: `interface/.../controller/tiaoding/GeneralController.java`
- Modify: `interface/.../controller/tiaoding/TestController.java`
- Modify: `interface/.../service/tiaoding/ReportDataService.java`
- Modify: `interface/.../service/tiaoding/impl/ReportDataServiceImpl.java`

- [ ] **Step 1: 修改 ReportDataService 接口签名** — 同 Task 4 模式

- [ ] **Step 2: 修改 ReportDataServiceImpl** — 注意：原 CancelParam.refuseDoctorId 是 Integer，新 DTO 是 String。cancel 方法中 `dictUserMapper.selectByPrimaryKey(dto.getRefuseDoctorId())` 需改为 `Integer.valueOf(dto.getRefuseDoctorId())`。

- [ ] **Step 3: 修改 GeneralController** — 更新 import 和 @RequestBody 参数类型。

- [ ] **Step 4: 修改 TestController** — 更新 import，`pushReport(@RequestBody ReportPushDTO dto)` 改为引用 `domain.dto.common.ReportPushDTO`。

- [ ] **Step 5: 验证编译** — `cd interface && mvn compile -q`

- [ ] **Step 6: Commit** — `git commit -m "feat(tiaoding): controller+service改用公用DTO"`

---

## Task 6: 改造 weining — controller + service 接口签名

**Files:**
- Modify: `interface/.../controller/weining/GeneralController.java`
- Modify: `interface/.../controller/weining/TestController.java`
- Modify: `interface/.../service/weining/ReportDataService.java`
- Modify: `interface/.../service/weining/impl/ReportDataServiceImpl.java`

- [ ] **Step 1: 修改 ReportDataService 接口签名** — 同 Task 4 模式

- [ ] **Step 2: 修改 ReportDataServiceImpl** — weining 的 CancelParam.refuseDoctorId 已是 String，无需类型转换。

- [ ] **Step 3: 修改 GeneralController** — 更新 import 和 @RequestBody 参数类型。

- [ ] **Step 4: 修改 TestController** — 更新 import，`pushReport(@RequestBody ReportPushDTO dto)` 改为引用 `domain.dto.common.ReportPushDTO`。

- [ ] **Step 5: 验证编译** — `cd interface && mvn compile -q`

- [ ] **Step 6: Commit** — `git commit -m "feat(weining): controller+service改用公用DTO"`

---

## Task 7: hlzj — 修改 CommonThirdApiServiceImpl 新增 buildUrl

**Files:**
- Modify: `hlzj/src/main/java/com/hjk/init/hlzj/service/general/third/api/CommonThirdApiServiceImpl.java`

- [ ] **Step 1: 新增 buildUrl 方法和常量**

```java
private static final String VENDOR_CONFIG_KEY = "third.api.vendor";
private static final String BASE_URL_CONFIG_KEY = "third.api.base-url";
private static final String VENDOR_COMMON = "common";

private String buildUrl(String action, String configKey) {
    String vendor = sysConfigService.getConfigValue(VENDOR_CONFIG_KEY);
    if (VENDOR_COMMON.equals(vendor) || Strings.isBlank(vendor)) {
        return sysConfigService.getConfigValue(configKey);
    }
    String baseUrl = sysConfigService.getConfigValue(BASE_URL_CONFIG_KEY);
    if (Strings.isBlank(baseUrl)) {
        log.error("third.api.base-url 未配置");
        return null;
    }
    return baseUrl + "/" + vendor + "/general/" + action;
}
```

- [ ] **Step 2: 替换各方法中的 URL 获取**

| 方法 | 原 URL 获取 | 新调用 |
|------|-----------|--------|
| rejectInitialInspection | `getConfigValue("rejectInitialInspectionUrl")` | `buildUrl("rejectInitialInspection", "rejectInitialInspectionUrl")` |
| rejectFinalInsepection | `getConfigValue("rejectFinalInspectionUrl")` | `buildUrl("rejectFinalInspection", "rejectFinalInspectionUrl")` |
| cancelInitialInspection | `getConfigValue("cancelGeneralUrl")` | `buildUrl("cancelFirstInspection", "cancelGeneralUrl")` |
| cancelFinalInspection | `getConfigValue("cancelFinalInspectionUrl")` | `buildUrl("cancelFinalInspection", "cancelFinalInspectionUrl")` |
| pushInitReport | `getConfigValue("pushInitReportUrl")` | `buildUrl("pushInitialReport", "pushInitReportUrl")` |
| pushFinalReport | `getConfigValue("pushFinalReportUrl")` | `buildUrl("pushReport", "pushFinalReportUrl")` |
| syncReport | `getConfigValue(SYNC_REPORT_URL)` | `buildUrl("sync/report", SYNC_REPORT_URL)` + GET 请求用 `?patientCode=xxx` 拼接 |

**不走 buildUrl 的方法**（调用第三方体软系统，非 interface 服务）：
- `rejectInitialReview` — 保持原有 `getConfigValue("rejectInitialReviewUrl")`
- `initialInspectionUnLock` — 保持原有 `getConfigValue("generalResetUrl")`

- [ ] **Step 3: 修改 syncReport 方法** — GET 请求的 URL 拼接方式改为 `buildUrl("sync/report", ...) + "?patientCode=" + patientCode`

- [ ] **Step 4: 验证编译** — `cd hlzj && mvn compile -q`

- [ ] **Step 5: Commit** — `git commit -m "feat(hlzj): CommonThirdApiServiceImpl支持vendor配置切换URL"`

---

## Task 8: hlzj — 新增 mock 测试

**Files:**
- Modify: `hlzj/src/test/java/com/hjk/init/hlzj/service/general/third/api/CommonThirdApiServiceImplTest.java`

- [ ] **Step 1: 新增测试 — vendor=common 走原有 URL**

Mock `sysConfigService.getConfigValue("third.api.vendor")` 返回 `"common"`，验证各方法使用原有独立 URL 配置。

```java
@Test
void testBuildUrl_vendorCommon_usesLegacyUrl() {
    when(sysConfigService.getConfigValue("third.api.vendor")).thenReturn("common");
    when(sysConfigService.getConfigValue("rejectInitialInspectionUrl"))
            .thenReturn("http://legacy/reject");
    when(vocapatientMapper.selectPatientByIdPatient(1)).thenReturn(mockPatient);
    when(dictuserMapper.selectByPrimaryKey(101)).thenReturn(mockUser);
    when(dictDepartMapper.selectAll()).thenReturn(Collections.emptyList());

    try (MockedStatic<HttpUtil> mockedHttp = mockStatic(HttpUtil.class)) {
        HttpRequest mockRequest = mock(HttpRequest.class);
        HttpResponse mockResponse = mock(HttpResponse.class);
        mockedHttp.when(() -> HttpUtil.createPost(eq("http://legacy/reject")))
                .thenReturn(mockRequest);
        when(mockRequest.header(anyString(), anyString())).thenReturn(mockRequest);
        when(mockRequest.timeout(anyInt())).thenReturn(mockRequest);
        when(mockRequest.body(anyString())).thenReturn(mockRequest);
        when(mockRequest.execute()).thenReturn(mockResponse);
        when(mockResponse.getStatus()).thenReturn(200);
        when(mockResponse.body()).thenReturn("{\"code\":200}");

        // 使用 spy 绕过 retry 注解
        CommonThirdApiServiceImpl spyService = spy(thirdApiService);
        ThirdApiRes result = spyService.rejectInitialInspection(1, 101,
                new GeneralRejectRequest());

        assertNotNull(result);
        // 验证使用了旧 URL 而非拼接 URL
        mockedHttp.verify(() -> HttpUtil.createPost(eq("http://legacy/reject")));
    }
}
```

- [ ] **Step 2: 新增测试 — vendor=zhenlang 自动拼接 URL**

```java
@Test
void testBuildUrl_vendorZhenlang_buildsUrl() {
    when(sysConfigService.getConfigValue("third.api.vendor")).thenReturn("zhenlang");
    when(sysConfigService.getConfigValue("third.api.base-url"))
            .thenReturn("http://interface-service");
    when(vocapatientMapper.selectPatientByIdPatient(1)).thenReturn(mockPatient);
    when(dictuserMapper.selectByPrimaryKey(101)).thenReturn(mockUser);
    when(dictDepartMapper.selectAll()).thenReturn(Collections.emptyList());

    try (MockedStatic<HttpUtil> mockedHttp = mockStatic(HttpUtil.class)) {
        HttpRequest mockRequest = mock(HttpRequest.class);
        HttpResponse mockResponse = mock(HttpResponse.class);
        mockedHttp.when(() -> HttpUtil.createPost(
                eq("http://interface-service/zhenlang/general/rejectInitialInspection")))
                .thenReturn(mockRequest);
        when(mockRequest.header(anyString(), anyString())).thenReturn(mockRequest);
        when(mockRequest.timeout(anyInt())).thenReturn(mockRequest);
        when(mockRequest.body(anyString())).thenReturn(mockRequest);
        when(mockRequest.execute()).thenReturn(mockResponse);
        when(mockResponse.getStatus()).thenReturn(200);
        when(mockResponse.body()).thenReturn("{\"code\":200}");

        CommonThirdApiServiceImpl spyService = spy(thirdApiService);
        ThirdApiRes result = spyService.rejectInitialInspection(1, 101,
                new GeneralRejectRequest());

        assertNotNull(result);
        mockedHttp.verify(() -> HttpUtil.createPost(
                eq("http://interface-service/zhenlang/general/rejectInitialInspection")));
    }
}
```

- [ ] **Step 3: 新增测试 — 未配置 vendor 走原有 URL（向后兼容）**

```java
@Test
void testBuildUrl_vendorNotSet_usesLegacyUrl() {
    when(sysConfigService.getConfigValue("third.api.vendor")).thenReturn(null);
    when(sysConfigService.getConfigValue("rejectInitialInspectionUrl"))
            .thenReturn("http://legacy/reject");
    when(vocapatientMapper.selectPatientByIdPatient(1)).thenReturn(mockPatient);
    when(dictuserMapper.selectByPrimaryKey(101)).thenReturn(mockUser);
    when(dictDepartMapper.selectAll()).thenReturn(Collections.emptyList());

    try (MockedStatic<HttpUtil> mockedHttp = mockStatic(HttpUtil.class)) {
        HttpRequest mockRequest = mock(HttpRequest.class);
        HttpResponse mockResponse = mock(HttpResponse.class);
        mockedHttp.when(() -> HttpUtil.createPost(anyString())).thenReturn(mockRequest);
        when(mockRequest.header(anyString(), anyString())).thenReturn(mockRequest);
        when(mockRequest.timeout(anyInt())).thenReturn(mockRequest);
        when(mockRequest.body(anyString())).thenReturn(mockRequest);
        when(mockRequest.execute()).thenReturn(mockResponse);
        when(mockResponse.getStatus()).thenReturn(200);
        when(mockResponse.body()).thenReturn("{\"code\":200}");

        CommonThirdApiServiceImpl spyService = spy(thirdApiService);
        spyService.rejectInitialInspection(1, 101, new GeneralRejectRequest());

        mockedHttp.verify(() -> HttpUtil.createPost(eq("http://legacy/reject")));
    }
}
```

- [ ] **Step 4: 运行测试** — `cd hlzj && mvn test -Dtest=CommonThirdApiServiceImplTest -q`

- [ ] **Step 5: Commit** — `git commit -m "test(hlzj): 新增vendor切换mock测试"`

---

## Task 9: 清理旧 DTO

**Files:**
- Delete: `interface/.../domain/bo/zhenlang/ReportPushDTO.java`
- Delete: `interface/.../domain/bo/tiaoding/ReportPushDTO.java`
- Delete: `interface/.../domain/bo/weining/ReportPushDTO.java`
- Delete: `interface/.../domain/bo/tiaoding/CancelParam.java`
- Delete: `interface/.../domain/bo/weining/CancelParam.java`
- Delete: `interface/.../domain/bo/weining/CancelDepartParam.java`
- Delete: `interface/.../domain/dto/InitialInspectionRejectionParam.java`

- [ ] **Step 1: 确认无其他引用** — `grep -rn "InitialInspectionRejectionParam\|domain\.bo\.\(zhenlang\|tiaoding\|weining\)\.\(ReportPushDTO\|CancelParam\|CancelDepartParam\)" interface/src --include="*.java"` 确认无残留引用。

- [ ] **Step 2: 删除旧 DTO 文件**

- [ ] **Step 3: 验证编译** — `cd interface && mvn compile -q`

- [ ] **Step 4: Commit** — `git commit -m "chore: 删除被公用DTO替代的旧DTO"`
