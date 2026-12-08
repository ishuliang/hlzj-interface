# 第三方接口统一 DTO — 端到端测试指南

## 环境信息

| 项目 | 端口 | JDK | 数据库 |
|------|:----:|:---:|--------|
| **hlzj** | 8881 | JDK 21 (`/opt/jdk/jdk-21`) | OceanBase `10.20.4.98:2881/hlzj` |
| **interface** | 10004 | JDK 8 | OceanBase（各厂商不同库） |

Redis：`10.20.254.18:6379`，database 15，密码 `Helian@2022`

---

## 关键发现

interface 的三个厂商 GeneralController **没有** `@ConditionalOnProperty`，全部同时注册：
- `/zhenlang/general/*`
- `/tiaoding/general/*`
- `/weining/general/*`

因此 **interface 只需启动一次**，无需切换 profile。

---

## 第一步：配置数据库

连接 hlzj 的 OceanBase 数据库：

```bash
mysql -h 10.20.4.98 -P 2881 -u root -p'LeV4G0ilzPZ2tiAiHOHQ' hlzj
```

执行以下 SQL 插入/更新配置：

```sql
-- 设置供应商（zhenlang / tiaoding / weining，三选一）
INSERT INTO SysConfig (ConfigName, ConfigKey, configValue)
VALUES ('三方接口供应商', 'third.api.vendor', 'zhenlang')
ON DUPLICATE KEY UPDATE configValue = 'zhenlang';

-- 设置 interface 基础 URL
INSERT INTO SysConfig (ConfigName, ConfigKey, configValue)
VALUES ('三方接口基础URL', 'third.api.base-url', 'http://127.0.0.1:10004')
ON DUPLICATE KEY UPDATE configValue = 'http://127.0.0.1:10004';
```

### 切换厂商时

只需更新 `third.api.vendor` 的值：

```sql
UPDATE SysConfig SET configValue = 'tiaoding' WHERE ConfigKey = 'third.api.vendor';
-- 或
UPDATE SysConfig SET configValue = 'weining' WHERE ConfigKey = 'third.api.vendor';
```

---

## 第二步：清除 Redis 缓存

hlzj 使用 Redis 缓存 sys_config，key 格式为 `hems:sys:config:common:{configKey}`。

连接 Redis 清除缓存：

```bash
redis-cli -h 10.20.254.18 -p 6379 -a 'Helian@2022' -n 15
```

```
DEL hems:sys:config:common:third.api.vendor
DEL hems:sys:config:common:third.api.base-url
```

或者直接重启 hlzj（启动时会重新加载缓存）。

---

## 第三步：启动 interface

```bash
cd interface
mvn spring-boot:run
```

默认 profile 为 `test`，三个厂商的 GeneralController 都会注册。

---

## 第四步：启动 hlzj

```bash
cd hlzj
export JAVA_HOME=/opt/jdk/jdk-21
export PATH=$JAVA_HOME/bin:$PATH
mvn spring-boot:run
```

---

## 第五步：登录获取 token

```bash
curl -s -X POST http://127.0.0.1:8881/user/login \
  -H "Content-Type: application/json" \
  -d '{"loginName":"admin","password":"hjk12345!@#$%HJK"}' | python3 -m json.tool
```

从返回 JSON 中提取 `token` 字段，后续请求使用。

设置环境变量方便后续使用：

```bash
export TOKEN="这里粘贴token值"
```

---

## 第六步：测试各厂商接口

### 测试接口列表

| # | 功能 | 方法 | hlzj 路径 |
|:-:|------|:----:|-----------|
| 1 | 推送终审报告 | GET | `/general/pushFinalReport?idPatient=123` |
| 2 | 取消总检 | POST | `/general/cancelGeneral` |
| 3 | 总检拒绝 | POST | `/general/general/reject` |
| 4 | 取消终审 | POST | `/general/cancelFinalJudgment` |

### 6.1 推送终审报告（最简单，推荐首选）

```bash
curl -s -X GET "http://127.0.0.1:8881/general/pushFinalReport?idPatient=123" \
  -H "token: $TOKEN" | python3 -m json.tool
```

### 6.2 取消总检

```bash
curl -s -X POST http://127.0.0.1:8881/general/cancelGeneral \
  -H "Content-Type: application/json" \
  -H "token: $TOKEN" \
  -H "operateName: admin" \
  -H "operateId: 1" \
  -d '{"idPatient":123}' | python3 -m json.tool
```

### 6.3 总检拒绝

```bash
curl -s -X POST http://127.0.0.1:8881/general/general/reject \
  -H "Content-Type: application/json" \
  -H "token: $TOKEN" \
  -H "operateName: admin" \
  -H "operateId: 1" \
  -d '{"idPatient":123,"note":"测试拒绝","departs":[{"idDepart":1,"note":"test"}]}' | python3 -m json.tool
```

### 6.4 取消终审

```bash
curl -s -X POST http://127.0.0.1:8881/general/cancelFinalJudgment \
  -H "Content-Type: application/json" \
  -H "token: $TOKEN" \
  -H "operateName: admin" \
  -H "operateId: 1" \
  -d '{"idPatient":123}' | python3 -m json.tool
```

---

## 第七步：验证请求到达 interface

查看 interface 控制台日志，确认收到请求。

**预期日志中应出现对应路径：**

| sys_config vendor 值 | interface 收到的请求路径 |
|:---:|---|
| `zhenlang` | `/zhenlang/general/pushReport` |
| `tiaoding` | `/tiaoding/general/pushReport` |
| `weining` | `/weining/general/pushReport` |

> 业务报错（如找不到患者、数据不存在）是正常的，只要看到请求路径正确、参数能传过去即可。

---

## 测试矩阵

按以下顺序逐轮测试，每轮切换 vendor：

| 轮次 | 操作 |
|:----:|------|
| **1** | `third.api.vendor = zhenlang` → 清缓存 → 执行 6.1~6.4 → 查看 interface 日志 |
| **2** | `third.api.vendor = tiaoding` → 清缓存 → 执行 6.1~6.4 → 查看 interface 日志 |
| **3** | `third.api.vendor = weining` → 清缓存 → 执行 6.1~6.4 → 查看 interface 日志 |

每轮切换的完整操作：

```bash
# 1. 更新数据库
mysql -h 10.20.4.98 -P 2881 -u root -p'LeV4G0ilzPZ2tiAiHOHQ' hlzj \
  -e "UPDATE SysConfig SET configValue = 'tiaoding' WHERE ConfigKey = 'third.api.vendor';"

# 2. 清 Redis 缓存
redis-cli -h 10.20.254.18 -p 6379 -a 'Helian@2022' -n 15 \
  DEL hems:sys:config:common:third.api.vendor

# 3. 重新登录获取 token（token 可能仍然有效，但建议重新获取）
curl -s -X POST http://127.0.0.1:8881/user/login \
  -H "Content-Type: application/json" \
  -d '{"loginName":"admin","password":"hjk12345!@#$%HJK"}'

# 4. 执行测试请求
```

---

## 判断标准

| 检查项 | 通过条件 |
|--------|---------|
| hlzj 返回 | 不报 500 错误（业务错误如"患者不存在"算通过） |
| interface 日志 | 收到对应 vendor 路径的 HTTP 请求 |
| 参数传递 | interface 日志中能看到传入的 JSON body（idPatient 等字段） |
| 三个厂商 | 每个厂商至少一个接口请求路径正确 |

---

## 一键测试脚本

将以下内容保存为 `test-e2e.sh` 执行：

```bash
#!/bin/bash
set -e

HLZJ="http://127.0.0.1:8881"
VENDORS=("zhenlang" "tiaoding" "weining")

# 登录
echo "=== 登录 ==="
TOKEN=$(curl -s -X POST $HLZJ/user/login \
  -H "Content-Type: application/json" \
  -d '{"loginName":"admin","password":"hjk12345!@#$%HJK"}' \
  | python3 -c "import sys,json; print(json.load(sys.stdin).get('data',{}).get('token',''))")

if [ -z "$TOKEN" ]; then
  echo "登录失败，未获取到 token"
  exit 1
fi
echo "Token: ${TOKEN:0:20}..."

for VENDOR in "${VENDORS[@]}"; do
  echo ""
  echo "=========================================="
  echo "  测试厂商: $VENDOR"
  echo "=========================================="

  # 更新数据库
  mysql -h 10.20.4.98 -P 2881 -u root -p'LeV4G0ilzPZ2tiAiHOHQ' hlzj \
    -e "INSERT INTO SysConfig (ConfigName, ConfigKey, configValue) VALUES ('三方接口供应商', 'third.api.vendor', '$VENDOR') ON DUPLICATE KEY UPDATE configValue = '$VENDOR';" 2>/dev/null

  # 清 Redis 缓存
  redis-cli -h 10.20.254.18 -p 6379 -a 'Helian@2022' -n 15 \
    DEL hems:sys:config:common:third.api.vendor 2>/dev/null

  echo "--- 推送终审报告 ---"
  curl -s -X GET "$HLZJ/general/pushFinalReport?idPatient=123" \
    -H "token: $TOKEN" | python3 -m json.tool 2>/dev/null || echo "(请求已发送)"

  echo ""
  echo "--- 取消总检 ---"
  curl -s -X POST $HLZJ/general/cancelGeneral \
    -H "Content-Type: application/json" \
    -H "token: $TOKEN" \
    -H "operateName: admin" \
    -H "operateId: 1" \
    -d '{"idPatient":123}' | python3 -m json.tool 2>/dev/null || echo "(请求已发送)"

  echo ""
  echo "--- 总检拒绝 ---"
  curl -s -X POST $HLZJ/general/general/reject \
    -H "Content-Type: application/json" \
    -H "token: $TOKEN" \
    -H "operateName: admin" \
    -H "operateId: 1" \
    -d '{"idPatient":123,"note":"测试拒绝","departs":[{"idDepart":1,"note":"test"}]}' | python3 -m json.tool 2>/dev/null || echo "(请求已发送)"

  echo ""
  echo ">>> 请查看 interface 日志确认 $VENDOR 路径请求到达 <<<"
  echo ""
  read -p "按回车继续下一个厂商..."
done

echo ""
echo "=== 全部厂商测试完成 ==="
```
