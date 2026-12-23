# 接口文档

- 服务地址：`http://localhost:8080`
- 统一前缀：`/api`
- 认证方式：`Authorization: Bearer <token>`（JWT，无状态）
- 请求/响应格式：`application/json;charset=UTF-8`
- 时间格式：`yyyy-MM-dd HH:mm:ss`；日期参数：`yyyy-MM-dd`；账期：`yyyy-MM`

## 1. 统一返回结构

```json
{ "code": 200, "message": "成功", "data": {} }
```

分页接口 `data` 结构：

```json
{ "total": 19, "page": 1, "size": 10, "records": [] }
```

## 2. 错误码

| code | 含义 | HTTP 状态 |
| --- | --- | --- |
| 200 | 成功 | 200 |
| 400 | 参数校验失败 | 400 |
| 401 | 未登录或登录已过期 | 401 |
| 403 | 没有操作权限 | 403 |
| 404 | 数据不存在 | 404 |
| 409 | 数据冲突（唯一约束、并发冲突） | 200 |
| 500 | 系统异常 | 500 |
| 1001 | 用户名或密码错误 | 200 |
| 1002 | 账号已被禁用 | 200 |
| 1003 | 原密码不正确 | 200 |
| 2001 | 房屋不存在 | 200 |
| 2002 | 该房屋已被其他业主绑定 | 200 |
| 2003 | 业主不存在 | 200 |
| 2004 | 业主与房屋绑定关系不存在 | 200 |
| 3001 | 收费项目不存在 | 200 |
| 3002 | 账单不存在 | 200 |
| 3003 | 当前账单状态不允许缴费 | 200 |
| 3004 | 同一房屋、同一收费项目、同一账期已存在账单 | 200 |
| 3005 | 账单已结清 | 200 |
| 3006 | 缴费金额与待缴金额不一致 | 200 |
| 3007 | 账单已作废 | 200 |
| 3101 | 缴费流水不存在 | 200 |
| 3102 | 该笔缴费已处理 | 200 |
| 3103 | 收据不存在 | 200 |
| 3104 | 退款金额超过可退金额 | 200 |
| 4001 | 工单不存在 | 200 |
| 4002 | 工单状态流转不合法 | 200 |
| 4003 | 工单尚未派单 | 200 |
| 4004 | 只能操作指派给自己的工单 | 200 |
| 4005 | 工单费用已确认 | 200 |
| 4006 | 工单费用已进入账单 | 200 |
| 5001 | 无权访问该数据（数据权限） | 200 |

> 业务错误统一返回 HTTP 200 + 业务码，401/403/404/400/500 同时反映在 HTTP 状态码上，前端统一按 `code` 判断。

## 3. 认证

| 方法 | 路径 | 权限 | 说明 |
| --- | --- | --- | --- |
| POST | `/api/auth/login` | 公开 | 账号密码登录 |
| POST | `/api/auth/wechat-login` | 公开 | 小程序模拟微信登录（code + phone） |
| POST | `/api/auth/logout` | 登录 | 登出（JWT 由前端清除） |
| GET | `/api/auth/info` | 登录 | 当前登录人信息 |
| PUT | `/api/auth/password` | 登录 | 修改密码 |

登录请求/响应示例：

```json
// 请求
{ "username": "admin", "password": "123456" }
// 响应 data
{
  "token": "eyJhbGciOiJIUzM4NCJ9...",
  "tokenType": "Bearer",
  "expiresIn": 43200,
  "user": {
    "id": 1, "username": "admin", "realName": "系统管理员", "phone": "13900000001",
    "ownerId": null,
    "roles": ["ADMIN"],
    "permissions": ["dashboard:view", "house:view", "bill:generate"]
  }
}
```

## 4. 基础资料

| 方法 | 路径 | 权限 | 说明 |
| --- | --- | --- | --- |
| GET | `/api/communities` | 登录 | 小区列表 |
| GET | `/api/buildings?communityId=` | 登录 | 楼栋列表 |
| GET | `/api/houses?communityId&buildingId&keyword&status&page&size` | house:view / repair:view | 房屋分页 |
| GET | `/api/houses/{id}` | house:view | 房屋详情（含绑定业主） |
| POST | `/api/houses` | house:save | 新增房屋 |
| PUT | `/api/houses/{id}` | house:save | 修改房屋 |
| DELETE | `/api/houses/{id}` | house:delete | 删除房屋（逻辑删除） |
| GET | `/api/owners?keyword&page&size` | owner:view | 业主分页（手机号脱敏） |
| POST | `/api/owners` | owner:save | 新增业主 |
| PUT | `/api/owners/{id}` | owner:save | 修改业主 |
| POST | `/api/owners/bind` | owner:bind | 绑定房屋 |
| DELETE | `/api/owners/{ownerId}/houses/{houseId}` | owner:bind | 解绑房屋（保留记录） |
| GET | `/api/parking-spaces?keyword&status&page&size` | parking:view / house:view | 车位分页（车位编号、绑定房屋、业主脱敏手机号） |
| POST | `/api/parking-spaces` | parking:save | 新增车位（一户一车位，房屋重复绑定返回 409） |
| PUT | `/api/parking-spaces/{id}` | parking:save | 修改车位（换房时自动清理原房屋车位号） |
| DELETE | `/api/parking-spaces/{id}` | parking:save | 删除车位（同时清空房屋车位号） |

> 房屋编号规则：`YGHY-001-1201`（小区码-3位楼栋号-房号），后端按编号自动解析楼栋与楼层（1201 → 12 层），格式不合法返回 400；单小区部署下小区字段锁定，修改房屋时沿用原小区。
> 手机号可见性：房屋与车位的业主手机号默认返回 `maskedPhone`，管理员额外返回完整 `phone`，前端通过小眼睛按钮切换。
| GET | `/api/owners/{ownerId}/houses` | owner:view / bill:self | 业主名下房屋 |
| GET | `/api/owners/mine/houses` | 登录业主 | 小程序：本人房屋 |
| POST | `/api/owners/self-bind` | 登录业主 | 小程序：自助绑定房屋 |

房屋新增/修改请求：

```json
{
  "communityId": 1, "buildingId": 1, "houseNo": "1栋1单元101",
  "unitNo": "1", "floorNo": 1, "roomNo": "101",
  "area": 89.50, "houseType": "两室一厅", "status": "OCCUPIED", "parkingNo": "A-101"
}
```

绑定房屋请求：

```json
{ "ownerId": 1, "houseId": 1, "relation": "OWNER", "primaryFlag": 1 }
```

## 5. 收费项目与计费规则

| 方法 | 路径 | 权限 | 说明 |
| --- | --- | --- | --- |
| GET | `/api/fee-items?keyword&status` | fee:view / bill:view | 收费项目列表 |
| POST | `/api/fee-items` | fee:save | 新增收费项目 |
| PUT | `/api/fee-items/{id}` | fee:save | 修改收费项目 |
| GET | `/api/fee-rules?feeItemId=` | fee:view | 计费规则列表 |
| POST | `/api/fee-rules` | fee:save | 新增计费规则 |
| PUT | `/api/fee-rules/{id}` | fee:save | 修改计费规则 |

计费方式 `calcMode`：`FIXED` 固定金额、`BY_AREA` 按建筑面积、`BY_PARKING` 按车位、`BY_WORK_ORDER` 按工单实际费用、`LADDER` 阶梯。

阶梯规则 `ladderRule` 为 JSON 字符串：

```json
[{"max":100,"price":0.20},{"max":200,"price":0.30},{"max":999999,"price":0.40}]
```

## 6. 账单

| 方法 | 路径 | 权限 | 说明 |
| --- | --- | --- | --- |
| POST | `/api/bills/generate` | bill:generate | 手动/定时出账（幂等） |
| GET | `/api/bills?period&houseId&ownerId&feeItemId&status&keyword&start&end&page&size` | bill:view / bill:self | 账单分页（业主自动限定本人房屋） |
| GET | `/api/bills/{id}` | bill:view / bill:self | 账单详情（明细 + 缴费记录 + 关联工单） |
| PUT | `/api/bills/{id}/adjust` | bill:adjust | 调整减免/滞纳金（留痕） |
| POST | `/api/bills/{id}/void` | bill:void | 作废账单（留痕） |
| GET | `/api/bills/arrears?communityId&period&page&size` | bill:view | 欠费清单（逾期） |
| GET | `/api/bills/export?period&status&communityId` | bill:export | 导出 CSV（UTF-8 BOM） |

出账请求与响应：

```json
// 请求
{ "period": "2026-12", "feeItemIds": [1, 2], "communityId": 1, "buildingId": null }
// 响应 data
{ "generatedCount": 10, "skippedCount": 0, "totalAmount": 1854.60, "period": "2026-12" }
```

账单对象（节选）：

```json
{
  "id": 19, "billNo": "B2026120019", "houseNo": "2栋2单元301", "ownerName": "刘洋",
  "feeItemName": "维修费", "period": "2026-12",
  "area": 110.00, "quantity": 1.00, "unitPrice": 150.00,
  "principalAmount": 150.00, "lateFee": 0.00, "discountAmount": 0.00,
  "receivableAmount": 150.00, "paidAmount": 0.00, "pendingAmount": 150.00,
  "status": "UNPAID", "statusLabel": "待缴费", "dueDate": "2027-01-15",
  "repairOrderNo": "R2026120005",
  "details": [
    { "itemName": "维修费（工单 R2026120005）", "sourceType": "WORK_ORDER", "sourceLabel": "维修工单",
      "sourceNo": "R2026120005", "quantity": 1.00, "unitPrice": 150.00, "amount": 150.00,
      "calcDesc": "材料费 100.00 元、人工费 50.00 元，经财务确认归集" }
  ],
  "payments": [
    { "paymentNo": "PAY...", "amount": 161.10, "payMethodLabel": "微信支付", "payTime": "2026-11-05 09:30:00", "receiptId": 3 }
  ]
}
```

调整请求：`{ "discountAmount": 11.10, "lateFee": 0, "reason": "业主申请减免" }`

## 7. 缴费与收据

| 方法 | 路径 | 权限 | 说明 |
| --- | --- | --- | --- |
| POST | `/api/payments/online` | payment:online | 创建模拟支付订单 |
| POST | `/api/payments/mock-callback` | 公开（模拟第三方回调） | 模拟支付回调，幂等 |
| POST | `/api/payments/cash` | payment:cash | 现金收款登记（唯一流水号 + 收据） |
| GET | `/api/payments?start&end&houseId&payMethod&payStatus&keyword&page&size` | payment:view / bill:self | 缴费流水 |
| POST | `/api/payments/{id}/refund` | payment:refund | 退款（支持部分退款） |
| GET | `/api/receipts?keyword&start&end&page&size` | receipt:view / receipt:self | 收据分页 |
| GET | `/api/receipts/{id}` | receipt:view / receipt:self | 收据详情 |
| POST | `/api/receipts/{id}/reprint` | receipt:print | 补打（记录补打人/时间） |

缴费与回调示例：

```json
// 创建支付订单请求
{ "billId": 12, "amount": 161.10 }
// 响应 data
{
  "paymentNo": "PAY2026122218364095023", "billNo": "B2026120012", "amount": 161.10,
  "payParams": { "appId": "mock_wx_appid_0001", "package": "prepay_id=mock_PAY...", "signType": "MD5", "paySign": "MOCK_SIGN_...", "mockCallbackUrl": "/api/payments/mock-callback" }
}
// 模拟回调请求
{ "paymentNo": "PAY2026122218364095023", "amount": 161.10, "status": "SUCCESS", "callbackTime": "2026-12-22 18:36:41" }
// 响应 data（重复回调时 idempotent = true，不会重复核销）
{ "paymentNo": "PAY2026122218364095023", "payStatus": "SUCCESS", "billId": 12, "billStatus": "PAID", "receiptId": 6, "idempotent": false }
// 现金收款请求
{ "billId": 13, "amount": 100.00, "payTime": "2026-12-22 10:00:00", "payerName": "李娜", "remark": "前台现金" }
```

收据字段：`receiptNo / paymentNo / billNo / ownerName / houseNo / feeItemName / period / amount / amountCn / payMethodLabel / payee / payTime / printCount / lastPrintName / lastPrintAt`。

## 8. 报修工单

| 方法 | 路径 | 权限 | 说明 |
| --- | --- | --- | --- |
| POST | `/api/repair-orders` | repair:create / repair:self | 提交报修（后台可代报修） |
| GET | `/api/repair-orders?status&urgency&repairType&assigneeId&houseId&keyword&start&end&page&size` | repair:view / repair:self / repairFee:view | 工单分页（业主、维修工自动限定数据范围） |
| GET | `/api/repair-orders/{id}` | 同上 | 工单详情（处理记录、费用、附件、关联账单） |
| GET | `/api/repair-orders/workers` | repair:view 等 | 维修人员列表 |
| GET | `/api/repair-orders/pending-fees?keyword&page&size` | repairFee:view | 待确认费用的工单 |
| PUT | `/api/repair-orders/{id}/assign` | repair:assign | 派单/转派 |
| PUT | `/api/repair-orders/{id}/status` | repair:status / repair:self | 接单、开始处理、转派、退回、驳回、取消 |
| POST | `/api/repair-orders/{id}/finish` | repair:finish / repair:self | 提交完工（材料费/人工费/其他费用） |
| POST | `/api/repair-orders/{id}/accept` | repair:accept / repair:self | 业主验收（通过/不通过） |
| POST | `/api/repair-orders/{id}/fee` | repair:fee | 财务确认费用并归集到账单（幂等） |

请求示例：

```json
// 提交报修
{ "houseId": 1, "repairType": "水电维修", "description": "厨房下水管道漏水",
  "urgency": "URGENT", "contactName": "张伟", "contactPhone": "13800000001",
  "expectTime": "2026-12-22 18:00:00", "images": ["/uploads/2026/12/xxx.png"] }
// 派单
{ "assigneeId": 4, "dispatchRemark": "紧急处理" }
// 状态流转
{ "status": "ACCEPTED", "remark": "已接单", "assigneeId": null }
// 完工
{ "materialFee": 80.00, "laborFee": 40.00, "otherFee": 0, "itemDesc": "更换管道", "remark": "已修复", "images": [] }
// 验收
{ "accepted": true, "rating": 5, "comment": "满意" }
```

## 9. 统计与看板

| 方法 | 路径 | 权限 | 说明 |
| --- | --- | --- | --- |
| GET | `/api/dashboard/summary` | dashboard:view / statistics:view | 首页看板（按登录角色返回不同范围） |
| GET | `/api/statistics/payment?start&end` | statistics:view / payment:view | 缴费统计 |
| GET | `/api/statistics/repair?start&end` | statistics:view / repair:view | 工单统计 |
| GET | `/api/statistics/reconcile?start&end` | statistics:view / payment:view | 对账报表 |

看板 `data` 字段：`scope、receivableTotal、receivedTotal、pendingTotal、arrearsTotal、arrearsCount、todayReceived、todayPaymentCount、billCount、pendingOrderCount、urgentOrderCount、completedOrderCount、completionRate、monthTrend[{period,receivable,received}]、billStatusDistribution[{key,label,count}]、payMethodDistribution[{key,label,count,amount}]、repairTypeDistribution[{key,label,count}]`。

`scope` 按登录角色返回，未授权数据统一不返回（而非返回 0）：

| scope | 返回范围 |
| --- | --- |
| `ADMIN` | 社区整体经营数据 + 全部图表 |
| `FINANCE` | 应收 / 已收 / 欠费 / 收款方式，不含报修类型分布 |
| `SERVICE` | 仅 `myTodayReceived、myTodayPaymentCount、myMonthReceived、myPaymentCount、myReceiptCount、pendingDispatchCount、pendingAcceptCount、myTrend（近 7 天我的收款）、repairTypeDistribution`，不返回社区整体营收 |
| `REPAIR` | 仅 `myOrderCount、myPendingOrderCount、myCompletedOrderCount、pendingAcceptCount、completionRate、myIncomeToday/Week/Month/Year、myTrend（近 6 个月维修费）、myOrderStatusDistribution` |

报修类型字典（`repairType`）：`WATER_ELECTRIC 水电维修`、`PIPELINE 管道疏通`、`DOOR_WINDOW 门窗五金`、`APPLIANCE 家电设备`、`ELEVATOR 电梯故障`、`PUBLIC_AREA 公共区域`、`CLEANING 卫生保洁`、`OTHER 其他`；工单详情额外返回 `repairTypeLabel` 中文名。

对账报表字段：`receivableAmount、receivedAmount、pendingAmount、onlineAmount、cashAmount、otherAmount、refundAmount、verifiedAmount、discountAmount、lateFeeAmount`。

## 10. 日志、通知、文件、系统管理

| 方法 | 路径 | 权限 | 说明 |
| --- | --- | --- | --- |
| GET | `/api/logs?username&uri&result&start&end&page&size` | log:view | 操作日志 |
| GET | `/api/notices?unreadOnly&page&size` | 登录 | 站内通知 |
| GET | `/api/notices/unread-count` | 登录 | 未读数量 |
| POST | `/api/notices/{id}/read` | 登录 | 标记已读 |
| POST | `/api/files/upload` | 登录 | 上传图片/附件，返回 `{ url }` |
| GET | `/api/users?keyword&roleCode&page&size` | user:view | 用户列表 |
| POST | `/api/users` | user:save | 新增用户 |
| PUT | `/api/users/{id}` | user:save | 修改用户 |
| DELETE | `/api/users/{id}` | user:save | 删除用户（逻辑删除） |
| GET | `/api/roles` | role:view | 角色及权限点 |
| PUT | `/api/roles/{id}/permissions` | role:save | 分配权限点 |
| GET | `/api/permissions` | role:view | 权限点列表 |

## 11. 权限点清单

菜单：`dashboard:view、house:view、owner:view、fee:view、bill:view、payment:view、receipt:view、repair:view、repairFee:view、statistics:view、user:view、role:view、log:view`

按钮：`house:save、house:delete、owner:save、owner:bind、fee:save、bill:generate、bill:adjust、bill:void、bill:export、payment:cash、payment:refund、receipt:print、repair:create、repair:assign、repair:status、repair:finish、repair:accept、repair:fee、user:save、role:save`

小程序（业主）：`bill:self、payment:online、repair:self、receipt:self`

## 12. 权限与数据范围规则

- 功能权限：Controller 方法使用 `@PreAuthorize` 校验权限点，前端菜单/按钮按同一份权限点动态渲染。
- 数据权限：业主仅能访问本人（含家庭成员绑定）房屋的账单、缴费、收据、工单；维修人员仅能访问指派给自己的工单。
- 字段脱敏：列表中手机号默认 `138****0001`、身份证 `1101**********5678`；管理员可见完整手机号，前端通过小眼睛切换。
- 操作审计：所有非 GET 请求由 AOP 写入 `sys_operation_log`（操作人、角色、方法、地址、参数摘要、结果、错误、IP、traceId、耗时）。
