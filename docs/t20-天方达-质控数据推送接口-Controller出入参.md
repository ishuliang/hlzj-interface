# 天方达（白求恩）— 质控数据推送接口（调用方调用我方 Controller）

> 版本：v1.1　适用分支：`feat_天方达_质控`　模块：`interface`（hems-interface）
> 相关代码：`controller/tianfangda/GeneralController#pushQualityControlData`、`domain/bo/tianfangda/QualityControlRequestParam`、`service/tianfangda/impl/QualityControlServiceImpl#pushQualityControlData`

---

## 1. 概述

| 项 | 内容 |
|---|---|
| 用途 | 调用方传入**体检号 + 科室ID**，我方查询该体检人该科室的质控数据，**推送给三方**，并把推送结果返回给调用方 |
| 数据方向 | 调用方 → 本系统（本系统内部再去查库 + 请求三方） |
| 本接口返回 | **只返回推送是否成功**，不返回质控明细（明细由数据接收方从三方获取） |
| 配套文档 | 我方推送给三方的报文结构见《天方达—质控数据推送接口（我方请求三方）》 |

---

## 2. 接口基本信息

| 项 | 值 |
|---|---|
| 请求方式 | `POST` |
| 路径 | `/tianfangda/general/pushQualityControlData` |
| 完整地址 | `http://{host}:10004/tianfangda/general/pushQualityControlData`（`server.port=10004`，`context-path=/`） |
| Content-Type | `application/json;charset=UTF-8` |
| 启动 Profile | 必须使用 **tianfangda**：`java -jar hems-interface-0.0.1-SNAPSHOT.jar --spring.profiles.active=tianfangda` |
| 认证 | 当前无鉴权（内网接口），如需可加网关/白名单 |
| 幂等 | **不保证幂等**：每次调用都会重新查库并推送一次三方；如需去重请由调用方控制 |

---

## 3. 请求参数

### 3.1 请求体（JSON）

| 参数名 | 类型 | 必填 | 说明 |
|---|---|---|---|
| `patientCode` | String | **是** | 体检号（主检系统体检人编号，对应 `VocaPatient.PatientCode`） |
| `idDepart` | Integer | **是** | 科室ID（**主检系统内部科室ID**，对应 `VocaPatientCheckDepartConflict.IdDepart`） |

> ⚠️ `idDepart` 传的是**内部科室ID**（如 33），不是三方科室编码（如 TSD011）。
> 三方编码由本系统自动转换后再推送，无需调用方关心。

### 3.2 请求示例

```json
{
  "patientCode": "TJ202602280001",
  "idDepart": 33
}
```

### 3.3 调用示例

**Git Bash / WSL / Linux**

```bash
curl -X POST "http://{host}:10004/tianfangda/general/pushQualityControlData" \
  -H "Content-Type: application/json;charset=UTF-8" \
  -d '{"patientCode":"TJ202602280001","idDepart":33}'
```

**Windows PowerShell**

```powershell
curl.exe -sS -X POST "http://172.17.1.37:10004/tianfangda/general/pushQualityControlData" `
  -H "Content-Type: application/json;charset=UTF-8" `
  -d "{\"patientCode\":\"TJ202602280001\",\"idDepart\":33}"
```

**请求体文件方式**（body 存为 `qc.json`）

```bash
curl -X POST "http://{host}:10004/tianfangda/general/pushQualityControlData" \
  -H "Content-Type: application/json;charset=UTF-8" \
  --data-binary @qc.json
```

---

## 4. 响应参数

响应统一为 `ApiResponse` 结构：

| 参数名 | 类型 | 说明 |
|---|---|---|
| `code` | Integer | **200**=推送成功；**500**=失败 |
| `message` | String | 结果描述；失败时为具体原因 |
| `data` | Object | 固定为 `null`（本接口不回质控明细） |

### 4.1 成功响应

```json
{
  "code": 200,
  "message": "质控数据推送成功",
  "data": null
}
```

### 4.2 失败响应（示例：该科室无质控数据）

```json
{
  "code": 500,
  "message": "未查询到该科室的质控数据，体检号：TJ202602280001，科室ID：33",
  "data": null
}
```

---

## 5. 失败原因一览（`code = 500`）

| 场景 | `message` |
|---|---|
| 体检号为空 | `体检号不能为空` |
| 科室ID为空 | `科室ID不能为空` |
| 三方接收地址常量未配置 | `三方质控接收地址未配置`（当前常量已配置为 `/api/GeneralInspection/InsertQCAI`，正常不会出现） |
| 该体检号查不到体检人 | `未查询到体检人信息，体检号：{patientCode}` |
| 该体检人该科室无质控数据 | `未查询到该科室的质控数据，体检号：{patientCode}，科室ID：{idDepart}` |
| 查询收费项/科室异常 | `查询本次体检收费项或科室异常：{异常信息}` |
| 查询质控表异常 | `查询质控数据异常：{异常信息}` |
| 三方返回非 200 | `质控数据推送失败：{三方message}` |
| 请求三方网络异常 | `质控数据推送异常：{异常信息}` |

三种典型失败报文：

```json
{
  "code": 500,
  "message": "体检号不能为空",
  "data": null
}
```

```json
{
  "code": 500,
  "message": "三方质控接收地址未配置",
  "data": null
}
```

```json
{
  "code": 500,
  "message": "质控数据推送失败：质控数据格式错误",
  "data": null
}
```

> 若请求体不是合法 JSON 或缺少 `Content-Type: application/json`，请求**不会进入本接口**，
> 由 Spring 直接返回 HTTP 400，报文形如：
> `{"timestamp":"...","status":400,"error":"Bad Request","message":"...","path":"/tianfangda/general/pushQualityControlData"}`

---

## 6. 交互时序（含内部动作）

```
调用方                    主检接口服务                          三方质控系统
  │  POST 体检号+科室ID        │                                    │
  ├──────────────────────────►│                                    │
  │                           │ 1. 按体检号查 VocaPatient → IdPatient
  │                           │ 2. 查本次体检 vpfi/vpd（三方编码索引）
  │                           │ 3. 按 IdPatient+IdDepart 查质控表
  │                           │ 4. ConflictData 解析 idFeeItem、转三方编码
  │                           │ 5. POST 三方（见配套文档）  ────────►│
  │                           │◄──────────── {"code":200,...} ─────│
  │◄── code=200 推送成功 ──────│                                    │
```

---

## 7. 联调注意事项

1. **三方地址已配置**：`ThirdConstant.API_PUSH_QUALITY_CONTROL = /api/GeneralInspection/InsertQCAI`，
   完整外呼地址为 `http://172.17.1.37:8086/api/GeneralInspection/InsertQCAI`；如需变更改常量并重新打包。
2. **无数据即失败**：该体检人该科室查不到质控数据时返回 `code=500`，不会向三方发送空报文。
3. **科室维度**：一次只推一个科室；如需多个科室，请按科室分别调用。
4. **编码转换依赖**：推送报文里的 `idDepart`/`idFeeItem` 均为**三方编码**（由本次体检 vpd/vpfi 转换，
   主检内部ID不推送）；若查不到编码则输出空串，不影响接口返回成功。
   > 注意：本接口**入参**的 `idDepart` 是主检内部科室ID，与推送报文里的三方编码不是同一个值。
5. **错误排查**：接口日志关键字 `质控数据推送请求`（入口）、`质控数据推送三方`（外呼）、
   `查询质控数据异常` / `质控数据推送失败`（异常），日志目录 `./shundelogs/`。
6. **超时**：外呼三方沿用系统统一连接/读取超时；三方响应慢会延长本接口耗时，建议三方快速返回。

---

## 8. 快速自测清单

| # | 用例 | 期望 |
|---|---|---|
| 1 | 传合法体检号 + 有数据的科室ID，三方已配置 | `code=200`，`message=质控数据推送成功` |
| 2 | 同上但该科室无数据 | `code=500`，`message=未查询到该科室的质控数据...` |
| 3 | 体检号传空串 | `code=500`，`message=体检号不能为空` |
| 4 | `idDepart` 不传 | `code=500`，`message=科室ID不能为空` |
| 5 | 常量被置空时调用 | `code=500`，`message=三方质控接收地址未配置` |
| 6 | 三方故意返回 `code=500` | `code=500`，`message=质控数据推送失败：<三方message>` |
| 7 | 传入不存在的体检号 | `code=500`，`message=未查询到体检人信息...` |
