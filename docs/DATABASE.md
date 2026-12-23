# 数据库设计说明

- 数据库：MySQL 8（库名 `property_management`，字符集 utf8mb4），建表脚本 [schema.sql](../db/mysql/schema.sql)，演示数据脚本 [data.sql](../db/mysql/data.sql)
- 金额字段统一 `DECIMAL(12,2)`；面积 `DECIMAL(10,2)`；费率 `DECIMAL(8,6)`
- 业务数据不做物理删除：`bill / payment / receipt / repair_order` 等通过 `deleted` 逻辑删除或状态作废

## 1. 表清单

| 分组 | 表名 | 说明 |
| --- | --- | --- |
| 权限 | `sys_user` | 系统用户（含业主账号、维修人员） |
| 权限 | `sys_role` | 角色：ADMIN / FINANCE / SERVICE / REPAIR / OWNER |
| 权限 | `sys_user_role` | 用户角色关联 |
| 权限 | `sys_permission` | 权限点（MENU / BUTTON / API） |
| 权限 | `sys_role_permission` | 角色权限关联 |
| 权限 | `sys_operation_log` | 操作审计日志 |
| 基础资料 | `community` | 小区 |
| 基础资料 | `building` | 楼栋 |
| 基础资料 | `house` | 房屋（房屋编号规则 `YGHY-001-1201`，楼栋/楼层自动解析） |
| 基础资料 | `owner` | 业主 |
| 基础资料 | `owner_house` | 业主房屋绑定（支持多套房、家庭成员） |
| 基础资料 | `parking_space` | 车位（一户一车位，绑定房屋后回写 `house.parking_no`） |
| 收费 | `fee_item` | 收费项目 |
| 收费 | `fee_rule` | 计费规则（按小区/楼栋覆盖） |
| 账单 | `bill` | 账单主表 |
| 账单 | `bill_detail` | 账单明细（标明费用来源） |
| 账单 | `bill_adjust_log` | 账单调整/作废/工单累加留痕 |
| 缴费 | `payment` | 缴费流水（线上/现金/其他） |
| 缴费 | `receipt` | 电子收据（含补打记录） |
| 工单 | `repair_order` | 报修工单 |
| 工单 | `repair_order_log` | 工单状态流转记录 |
| 工单 | `repair_fee` | 工单维修费用 |
| 工单 | `repair_attachment` | 工单附件 |
| 通知 | `notice` | 站内消息 |

## 2. 表关系

```mermaid
erDiagram
    community ||--o{ building : 包含
    building ||--o{ house : 包含
    owner ||--o{ owner_house : 绑定
    house ||--o{ owner_house : 绑定
    fee_item ||--o{ fee_rule : 规则
    house ||--o{ bill : 产生
    fee_item ||--o{ bill : 计费
    owner ||--o{ bill : 归属
    bill ||--o{ bill_detail : 明细
    bill ||--o{ payment : 缴费
    payment ||--o| receipt : 收据
    house ||--o{ repair_order : 报修
    repair_order ||--o{ repair_order_log : 流转
    repair_order ||--o{ repair_fee : 费用
    repair_order ||--o{ repair_attachment : 附件
    repair_order |o--o| bill : 费用归集
    sys_user ||--o{ sys_user_role : 拥有
    sys_role ||--o{ sys_user_role : 授予
    sys_role ||--o{ sys_role_permission : 授权
    sys_permission ||--o{ sys_role_permission : 被授予
    sys_user ||--o{ notice : 接收
```

## 3. 关键字段说明

### 3.1 bill（账单）

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| bill_no | VARCHAR(32) | 账单编号，唯一 |
| house_id / owner_id / fee_item_id | BIGINT | 房屋、业主（主要账单归属）、收费项目 |
| period | VARCHAR(7) | 账期 `yyyy-MM` |
| area / quantity / unit_price | DECIMAL | 计费面积、计费数量、单价 |
| principal_amount | DECIMAL(12,2) | 本金 |
| late_fee | DECIMAL(12,2) | 滞纳金 |
| discount_amount | DECIMAL(12,2) | 优惠/减免 |
| receivable_amount | DECIMAL(12,2) | 应收 = 本金 - 减免 + 滞纳金 |
| paid_amount | DECIMAL(12,2) | 已收 |
| status | VARCHAR(16) | UNPAID 待缴费 / PARTIAL 部分缴费 / PAID 已缴费 / VERIFIED 已核销 / REDUCED 已减免 / VOID 已作废 |
| due_date | DATE | 缴费截止日（账期次月 15 日） |
| generate_type | VARCHAR(16) | MANUAL / SCHEDULED / WORK_ORDER |
| repair_order_id | BIGINT | 关联工单（维修费账单） |
| version | INT | 乐观锁版本号，防止并发重复核销 |

约束与索引：

- `UNIQUE (house_id, fee_item_id, period)`：同一房屋、同一收费项目、同一账期不可重复出账（出账幂等的最终保证）
- `UNIQUE (bill_no)`
- `INDEX (owner_id)`、`INDEX (status)`

### 3.2 bill_detail（账单明细）

| 字段 | 说明 |
| --- | --- |
| source_type | FEE_ITEM 收费项目 / WORK_ORDER 维修工单 / ADJUST 调整 |
| source_id | 来源单据 ID（工单 ID） |
| amount | 明细金额，汇总等于账单本金 |

### 3.3 payment（缴费流水）

| 字段 | 说明 |
| --- | --- |
| payment_no | 缴费流水号，唯一 |
| pay_method | WECHAT / CASH / OTHER |
| pay_status | PENDING / SUCCESS / FAILED / REFUNDED / PARTIAL_REFUND |
| callback_time | 模拟支付回调时间 |
| operator_id | 现金收款经办人 |
| refunded_amount | 已退款金额 |

约束：`UNIQUE (payment_no)`，`INDEX (bill_id)`、`INDEX (pay_status)`。

### 3.4 receipt（收据）

| 字段 | 说明 |
| --- | --- |
| receipt_no | 收据编号，唯一 |
| payment_no | 对应缴费流水，唯一（一笔缴费只能一张收据） |
| amount_cn | 金额大写 |
| print_count / last_print_at / last_print_by / last_print_name | 打印与补打留痕 |

### 3.5 repair_order（工单）

| 字段 | 说明 |
| --- | --- |
| order_no | 工单号，唯一 |
| urgency | URGENT / NORMAL |
| status | PENDING / ASSIGNED / ACCEPTED / PROCESSING / PENDING_ACCEPT / COMPLETED / REJECTED / CANCELLED |
| assignee_id / assignee_name | 派单对象（内部员工或外部合作人员） |
| total_fee / fee_confirmed / bill_id | 完工费用、费用是否已确认、归集后的账单 |
| rating / accept_comment | 业主验收评价 |

索引：`UNIQUE (order_no)`、`INDEX (status)`、`INDEX (assignee_id)`、`INDEX (owner_id)`。

### 3.6 owner_house（绑定关系）

- `relation`：OWNER 产权人 / FAMILY 家庭成员
- `primary_flag`：1 表示主要账单归属与查询主账号
- 解绑不删除，写入 `status = UNBOUND`、`unbind_time`、`operator_id`，满足“解绑、换绑、房屋变更留痕”要求

### 3.7 sys_operation_log（操作日志）

`user_id、username、role_name、http_method、uri、operation_type、param_digest、result、error_msg、ip、trace_id、cost_ms、created_at`

## 4. 索引与约束汇总

| 表 | 唯一约束 | 普通索引 |
| --- | --- | --- |
| sys_user | username | - |
| sys_role | code | - |
| sys_user_role | (user_id, role_id) | - |
| sys_permission | code | - |
| sys_role_permission | (role_id, permission_id) | - |
| house | (community_id, house_no) | - |
| owner | phone | - |
| owner_house | - | owner_id、house_id |
| fee_item | code | - |
| bill | (house_id, fee_item_id, period)、bill_no | owner_id、status |
| bill_detail | - | bill_id |
| payment | payment_no | bill_id、pay_status |
| receipt | receipt_no、payment_no | - |
| repair_order | order_no | status、assignee_id、owner_id |
| repair_order_log | - | order_id |
| repair_fee | - | order_id |
| repair_attachment | - | order_id |
| notice | - | (receiver_id, read_flag) |

## 5. 金额与并发约定

1. Java 层金额全部使用 `BigDecimal`，禁止 `double/float`；比较使用 `compareTo`（`MoneyUtils.eq`）。
2. 统一两位小数、`HALF_UP` 舍入（`MoneyUtils.scale`），收据大写由 `MoneyUtils.toChinese` 生成。
3. 出账幂等：先按 `(house_id, fee_item_id, period)` 判重，再由唯一索引兜底。
4. 缴费幂等：`payment.pay_status` 条件更新作为幂等闸门 + 账单 `version` 乐观锁。
5. 工单费用归集：`repair_order.fee_confirmed / bill_id` 双字段校验，重复确认返回业务错误，整个过程与账单更新在同一事务内。
