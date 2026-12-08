# 第三方接口统一 DTO 设计

## 背景

hlzj 的 `ThirdApiService` 通过 HTTP 调用 interface 服务完成拒审、取消、推送等操作。interface 中 zhenlang、tiaoding、weining 三家厂商的 GeneralController 接口路径完全一致（`/{vendor}/general/{action}`），但各厂商使用了不同的入参 DTO，字段存在差异。

hlzj 侧 `CommonThirdApiServiceImpl` 每个方法从 SysConfig 独立读取 URL，切换厂商需逐个修改配置，无法一键切换。

## 目标

1. **interface 侧**：定义公用入参 DTO（取三家厂商字段并集），各厂商统一使用，保持入参一致性
2. **hlzj 侧**：通过 vendor 配置自动拼接 URL，改一个配置即可切换厂商

## 设计方案

### interface 侧改造

新建 `domain/dto/common/` 包，定义三个公用 DTO：

```
domain/dto/common/
  ├── RejectInitialInspectionDTO.java    # 初检打回分科
  ├── CancelInspectionDTO.java           # 取消初检/终检
  └── ReportPushDTO.java                 # 推送报告
```

各厂商 controller 的 `@RequestBody` 参数类型改为公用 DTO，service 接口签名同步修改。内部字段访问代码（`getXxx()`）因字段名一致无需改动。

### hlzj 侧改造

`CommonThirdApiServiceImpl` 新增配置：

```yaml
third:
  api:
    vendor: zhenlang          # common | zhenlang | tiaoding | weining
    base-url: http://interface-service
```

- `vendor=common` 或不配置 → 走原有独立 URL（`rejectInitialInspectionUrl` 等），完全向后兼容
- `vendor=zhenlang/tiaoding/weining` → 自动拼接 `{baseUrl}/{vendor}/general/{action}`

## 公用 DTO 字段设计

### 1. RejectInitialInspectionDTO（初检打回分科）

| 字段 | 类型 | 必填 | 说明 | zhenlang | tiaoding | weining |
|------|------|:---:|------|:---:|:---:|:---:|
| patientCode | String | 是 | 体检编号 | ✅ | ✅ | ✅ |
| departIds | List\<String\> | 是 | 科室ID集合 | ✅ | ✅ | ✅ |
| refuseReason | String | 否 | 拒审原因 | ✅ | ✅ | ✅ |
| refuseDoctorId | String | 是 | 拒审医生ID | ✅ | ✅ | ✅ |
| refuseTime | String | 否 | 拒审时间 | ✅ | ✅ | — |
| idPatient | Integer | 否 | 患者ID | ✅ | ✅ | — |
| orderCode | String | 否 | 订单编码 | ✅ | ✅ | — |
| rptItemCode | String | 否 | 分类编码 | ✅ | ✅ | — |
| generalDepartIds | List\<Integer\> | 否 | 主检拒审科室集合 | ✅ | ✅ | — |

### 2. CancelInspectionDTO（取消初检/终检）

| 字段 | 类型 | 必填 | 说明 | zhenlang | tiaoding | weining |
|------|------|:---:|------|:---:|:---:|:---:|
| patientCode | String | 是 | 体检编号 | ✅ | ✅ | ✅ |
| idPatient | Integer | 否 | 患者ID | ✅ | ✅ | — |
| refuseReason | String | 否 | 拒审原因 | — | ✅ | ✅ |
| refuseDoctorId | String | 否 | 拒审医生ID（统一为String） | — | ✅(Integer) | ✅(String) |
| idFinalExam | Integer | 否 | 初检人员ID | ✅ | — | — |
| finalExamName | String | 否 | 初检人员名 | ✅ | — | — |
| finalExamTime | String | 否 | 初检时间 | ✅ | — | — |
| idFinalJudgment | Integer | 否 | 终检人员ID | ✅ | — | — |
| finalJudgmentName | String | 否 | 终检人员名 | ✅ | — | — |
| finalJudgmentTime | String | 否 | 终检时间 | ✅ | — | — |
| status | String | 否 | 状态 | ✅ | — | — |
| healthSuggestTitleMark | String | 否 | 健康建议标题隐藏标记 | ✅ | — | — |

### 3. ReportPushDTO（推送初检/终检报告）

三家字段完全一致，从各厂商包提到 common 包：

| 字段 | 类型 | 必填 | 说明 |
|------|------|:---:|------|
| idPatient | Integer | 是 | 患者ID |
| patientCode | String | 是 | 体检编号 |
| idFinalExam | Integer | 否 | 初检人员ID |
| finalExamName | String | 否 | 初检人员名 |
| finalExamTime | String | 否 | 初检时间 |
| idFinalJudgment | Integer | 否 | 终检人员ID |
| finalJudgmentName | String | 否 | 终检人员名 |
| finalJudgmentTime | String | 否 | 终检时间 |
| status | String | 否 | 状态 |
| healthSuggestTitleMark | String | 否 | 健康建议标题隐藏标记 |

## 接口路径对齐

三家厂商 GeneralController 统一以下路径，hlzj 通过 vendor 配置自动拼接：

| 操作 | 路径 | 方法 |
|------|------|:---:|
| 初检打回分科 | `/{vendor}/general/rejectInitialInspection` | POST |
| 取消初检 | `/{vendor}/general/cancelFirstInspection` | POST |
| 取消终检 | `/{vendor}/general/cancelFinalInspection` | POST |
| 推送初检报告 | `/{vendor}/general/pushInitialReport` | POST |
| 推送终检报告 | `/{vendor}/general/pushReport` | POST |
| 终检打回初检 | `/{vendor}/general/open/final/inspection/reject` | POST |
| 同步分科数据 | `/{vendor}/general/sync/report?patientCode=xxx` | GET |

## hlzj 侧 URL 拼接逻辑

```java
// CommonThirdApiServiceImpl 新增方法
// action: interface 端路径（如 rejectInitialInspection）
// configKey: 原有 SysConfig key（如 rejectInitialInspectionUrl），用于 vendor=common 时向后兼容
private String buildUrl(String action, String configKey) {
    String vendor = sysConfigService.getConfigValue("third.api.vendor");
    if ("common".equals(vendor) || Strings.isBlank(vendor)) {
        return sysConfigService.getConfigValue(configKey);
    }
    String baseUrl = sysConfigService.getConfigValue("third.api.base-url");
    if (Strings.isBlank(baseUrl)) {
        log.error("third.api.base-url 未配置");
        return null;
    }
    return baseUrl + "/" + vendor + "/general/" + action;
}
```

**注意**：`rejectInitialReview`（打回初审）和 `initialInspectionUnLock`（初检解锁）两个方法调用的是第三方体软系统，不是 interface 服务，**不走 buildUrl**，保持原有独立 URL 配置。

## 改造范围

### interface 仓库

| 文件 | 改动 |
|------|------|
| 新增 `domain/dto/common/RejectInitialInspectionDTO.java` | 公用 DTO |
| 新增 `domain/dto/common/CancelInspectionDTO.java` | 公用 DTO |
| 新增 `domain/dto/common/ReportPushDTO.java` | 从各厂商包提到 common |
| `controller/zhenlang/GeneralController.java` | @RequestBody 改用公用 DTO |
| `controller/tiaoding/GeneralController.java` | @RequestBody 改用公用 DTO |
| `controller/weining/GeneralController.java` | @RequestBody 改用公用 DTO |
| `controller/zhenlang/TestController.java` | @RequestBody 改用公用 DTO |
| `controller/tiaoding/TestController.java` | @RequestBody 改用公用 DTO |
| `controller/weining/TestController.java` | @RequestBody 改用公用 DTO |
| `service/zhenlang/ReportDataService.java` | 接口签名改用公用 DTO |
| `service/tiaoding/ReportDataService.java` | 接口签名改用公用 DTO |
| `service/weining/ReportDataService.java` | 接口签名改用公用 DTO |
| `service/*/impl/ReportDataServiceImpl.java` | 实现签名改用公用 DTO |
| 删除 `domain/bo/zhenlang/ReportPushDTO.java` | 清理冗余 |
| 删除 `domain/bo/tiaoding/ReportPushDTO.java` | 清理冗余 |
| 删除 `domain/bo/weining/ReportPushDTO.java` | 清理冗余 |
| 删除 `domain/bo/tiaoding/CancelParam.java` | 清理冗余 |
| 删除 `domain/bo/weining/CancelParam.java` | 清理冗余 |
| 删除 `domain/bo/weining/CancelDepartParam.java` | 清理冗余 |
| 删除 `domain/dto/InitialInspectionRejectionParam.java` | 清理冗余（三家共用，被 RejectInitialInspectionDTO 替代） |

### hlzj 仓库

| 文件 | 改动 |
|------|------|
| `CommonThirdApiServiceImpl.java` | 新增 vendor + base-url 配置读取，新增 `buildUrl()` 方法，各方法 URL 获取改用 `buildUrl()`。**注意**：`rejectInitialReview` 和 `initialInspectionUnLock` 调用第三方体软系统，不走 buildUrl |
| `SysConfig` 表 | 新增 `third.api.vendor`、`third.api.base-url` 配置项 |
| `CommonThirdApiServiceImplTest.java` | 新增 mock 测试，覆盖 vendor 切换和 URL 拼接 |

## Mock 测试设计

### 测试范围

hlzj 侧 `CommonThirdApiServiceImplTest` 新增 mock 测试，覆盖以下场景：

| 测试场景 | 验证点 |
|------|------|
| vendor=common 走原有 URL | 各方法使用独立配置的 URL（rejectInitialInspectionUrl 等） |
| vendor=zhenlang 自动拼接 | URL 为 `{baseUrl}/zhenlang/general/rejectInitialInspection` |
| vendor=tiaoding 自动拼接 | URL 为 `{baseUrl}/tiaoding/general/rejectInitialInspection` |
| vendor=weining 自动拼接 | URL 为 `{baseUrl}/weining/general/rejectInitialInspection` |
| 未配置 vendor 走原有 URL | 向后兼容 |
| URL 为空时的降级处理 | 返回失败状态 |

### Mock 策略

- **SysConfigService**：mock `getConfigValue()`，按 key 返回 vendor、base-url 或独立 URL
- **Mapper**（VocapatientMapper、DictuserMapper、DictdepartMapper 等）：mock 返回测试数据
- **HTTP 调用**：使用 Spring 的 `MockRestServiceServer` 或 mock `HttpUtil` 静态方法，验证请求 URL 和参数

### 测试方法清单

```
CommonThirdApiServiceImplTest
  ├── testRejectInitialInspection_VendorCommon       # vendor=common 走独立URL
  ├── testRejectInitialInspection_VendorZhenlang     # vendor=zhenlang 拼接URL
  ├── testRejectInitialInspection_VendorNotSet       # 未配置vendor走独立URL
  ├── testRejectInitialInspection_UrlEmpty           # URL为空降级
  ├── testRejectFinalInspection_VendorZhenlang       # 终审拒审 URL 拼接
  ├── testRejectInitialReview_VendorZhenlang         # 打回初审 URL 拼接
  ├── testCancelInitialInspection_VendorZhenlang     # 取消初检 URL 拼接
  ├── testCancelFinalInspection_VendorZhenlang       # 取消终检 URL 拼接
  ├── testPushInitReport_VendorZhenlang              # 推送初检报告 URL 拼接
  ├── testPushFinalReport_VendorZhenlang             # 推送终检报告 URL 拼接
  └── testSyncReport_VendorZhenlang                  # 同步分科 URL 拼接
```

## 注意事项

1. `refuseDoctorId` 在 tiaoding 中是 Integer、weining 中是 String，统一为 String
2. `CancelInspectionDTO` 字段较多（zhenlang 用 ReportPushDTO 作为取消参数），各厂商 service 实现中按需取用
3. 终检打回初检（`open/final/inspection/reject`）三家 service 实现均为空（`return ApiResponse.ok("")`），保持现有 VO 不动
4. 原有独立 URL 配置项保留，`vendor=common` 时继续生效，确保向后兼容
5. hlzj 侧 `CommonThirdApiServiceImpl` 的参数构造方式不变，仍为 JSON 序列化发送
6. `rejectInitialReview`（打回初审）和 `initialInspectionUnLock`（初检解锁）调用的是第三方体软系统而非 interface 服务，不走 buildUrl，保持原有独立 URL 配置
7. 各厂商 `TestController` 也引用了旧 ReportPushDTO，需同步修改
