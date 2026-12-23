# 社区物业收费与报修工单登记管理系统

面向中小型社区的「收费 + 报修」一体化管理系统：从房屋台账、计费规则、自动出账，到缴费核销、收据打印、报修工单全流程跟踪与工单费用归集，覆盖物业日常运营的主链路。

![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.4.5-6DB33F?logo=springboot&logoColor=white)
![JDK](https://img.shields.io/badge/JDK-21-007396?logo=openjdk&logoColor=white)
![MySQL](https://img.shields.io/badge/MySQL-8.x-4479A1?logo=mysql&logoColor=white)
![Vue](https://img.shields.io/badge/Vue-3.5-42B883?logo=vuedotjs&logoColor=white)
![TypeScript](https://img.shields.io/badge/TypeScript-5.x-3178C6?logo=typescript&logoColor=white)
![uni-app](https://img.shields.io/badge/uni--app-3.x-2B9939)
![MyBatis-Plus](https://img.shields.io/badge/MyBatis--Plus-3.5.7-1E90FF)

## 项目结构总览

| 模块 | 目录 | 技术栈 | 说明 |
| --- | --- | --- | --- |
| 后端服务 | `src/` | Spring Boot 3.4.5 + Spring Security 6 + JWT + MyBatis-Plus + MySQL 8 | 71 个 REST 接口，统一 `{code,message,data}` 返回 |
| 物业 Web 后台 | `admin-web/` | Vue 3 + TypeScript + Vite + Element Plus + ECharts + Pinia | 17 个页面，菜单/按钮级权限控制 |
| 业主端小程序 | `miniapp/` | uni-app + Vue 3 + TypeScript | 11 个页面，可编译 H5 或微信小程序 |
| 数据库脚本 | `db/mysql/` | MySQL 8 DDL/DML | 24 张表 + 演示数据 |
| 项目文档 | `docs/` | Markdown | 接口、数据库、业务流程、启动说明 |

## 功能模块

| 模块 | 主要能力 |
| --- | --- |
| 1. 基础资料 | 小区 / 楼栋 / 房屋台账（编号规则 `YGHY-001-1201`，自动识别楼栋与楼层）、业主档案、业主-房屋关系、**车位管理（一户一车位）**、收费项目、计费规则 |
| 2. 账单管理 | 按规则批量出账（按月/按面积/按固定额/按用量）、账单明细、减免与调整日志、滞纳金自动计算、作废 |
| 3. 缴费核销 | 现金收款登记、线上支付（模拟回调）、核销、退款，支持一张账单多次部分缴费 |
| 4. 收据管理 | 收据号自动生成、金额大写、收据打印 / 补打、CSV 导出 |
| 5. 报修工单 | 业主提交、客服派单、维修工接单/处理/完工、业主验收、驳回、取消、超时预警、附件上传 |
| 6. 工单收费联动 | 维修费用确认后自动生成账单并挂接工单，工单费用明细独立归集与统计 |
| 7. 对账统计 | 分角色看板：管理员/财务看社区整体营收与图表，客服只看本人经手的收款与单据，维修工只看本人工单量与维修费收入；欠费排行、月度收缴率、对账报表导出 |
| 8. 消息通知 | 公告与缴费/报修提醒推送，业主端消息列表 |
| 系统管理 | 用户、角色、权限（`角色-权限` 关联）、操作日志（AOP 审计 + traceId 链路）；报修类型支持水电/管道/门窗/家电/电梯/公共区域/保洁/其他 |

## 核心设计

**单据状态机**

账单：`UNPAID → PARTIAL → PAID → VERIFIED`，可 `REDUCED / VOID` 终止；只有 `UNPAID / PARTIAL` 允许继续收款。

报修工单流转（`RepairStatus.TRANSITIONS` 白名单校验，非法流转直接抛业务异常）：

```mermaid
stateDiagram-v2
    [*] --> PENDING: 业主提交
    PENDING --> ASSIGNED: 客服派单
    PENDING --> REJECTED
    PENDING --> CANCELLED
    ASSIGNED --> ACCEPTED: 维修工接单
    ASSIGNED --> PENDING: 退回
    ASSIGNED --> CANCELLED
    ACCEPTED --> PROCESSING: 开始处理
    ACCEPTED --> ASSIGNED: 转派
    PROCESSING --> PENDING_ACCEPT: 完工提交
    PROCESSING --> ASSIGNED: 转派
    PENDING_ACCEPT --> COMPLETED: 业主验收
    PENDING_ACCEPT --> PROCESSING: 验收不通过
    COMPLETED --> [*]
```

**金额精度**
全链路 `BigDecimal` + `DECIMAL(12,2)` 存储，`MoneyUtils` 统一 HALF_UP 保留两位、等值比较（忽略 scale）、人民币大写转换；禁止 `double` 参与金额运算。

**出账幂等**
账单表唯一索引 `(house_id, fee_item_id, period)`，重复执行出账任务不会产生重复账单，已作废/已缴费的记录也会被跳过。

**并发重复缴费**
`MyBatis-Plus @Version` 乐观锁 + `UPDATE ... WHERE pay_status <> 'SUCCESS'` 幂等闸门 + 支付流水号唯一约束，保证同一笔支付回调重复投递只入账一次。

**权限控制**
接口级：71 个接口全部标注 `@PreAuthorize("hasAuthority('xxx:yyy')")`；
数据级：业主仅能查自己绑定的房屋与工单，维修工仅能查派给自己的工单，客服/前台仅能查自己经手的收款与收据（Service 层强制拼装条件）；
字段级：手机号等敏感字段通过 `MaskUtils` 脱敏输出。

**审计与链路**
`OperationLogAspect` 拦截非 GET 请求记录操作人、IP、耗时、结果；`TraceIdFilter` 为每个请求注入 MDC `traceId`，日志可按链路检索。

**定时任务**（`ScheduledTasks`）
每月 1 日 02:00 自动出账、每日 02:30 计算滞纳金、每 30 分钟扫描超时工单、每日 09:00 推送逾期提醒。

## 数据库设计（24 张表）

| 分组 | 表 |
| --- | --- |
| 权限 | `sys_user`、`sys_role`、`sys_user_role`、`sys_permission`、`sys_role_permission` |
| 审计 | `sys_operation_log` |
| 基础资料 | `community`、`building`、`house`、`owner`、`owner_house`、`parking_space`、`fee_item`、`fee_rule` |
| 收费 | `bill`、`bill_detail`、`bill_adjust_log`、`payment`、`receipt` |
| 报修 | `repair_order`、`repair_order_log`、`repair_fee`、`repair_attachment` |
| 通知 | `notice` |

建表：[db/mysql/schema.sql](db/mysql/schema.sql)　演示数据：[db/mysql/data.sql](db/mysql/data.sql)

## 快速开始

环境要求：JDK 21、Maven 3.9+（或用自带 `mvnw`）、Node.js 18+、MySQL 8。

### 1. 准备数据库

```bash
mysql -uroot -proot -e "CREATE DATABASE property_management DEFAULT CHARSET utf8mb4;"
mysql -uroot -proot property_management < db/mysql/schema.sql
mysql -uroot -proot property_management < db/mysql/data.sql
```

默认连接 `127.0.0.1:3306/property_management`，账号 `root/root`，可用环境变量 `MYSQL_HOST / MYSQL_PORT / MYSQL_DB / MYSQL_USER / MYSQL_PASSWORD` 覆盖。

### 2. 启动后端（8080）

```bash
./mvnw spring-boot:run
# 或
./mvnw -DskipTests package && java -jar target/property-management.jar
```

### 3. 启动物业后台（5173）

```bash
cd admin-web
npm install
npm run dev      # http://localhost:5173，已代理 /api 到 8080
```

### 4. 启动业主小程序

```bash
cd miniapp
npm install
npm run dev:mp-weixin   # 产物 dist/dev/mp-weixin，用微信开发者工具导入
npm run dev:h5          # 或浏览器预览
```

## 演示账号

| 角色 | 账号 | 密码 | 可访问范围 |
| --- | --- | --- | --- |
| 系统管理员 | `admin` | `123456` | 全部模块 |
| 财务 | `finance` | `123456` | 账单、缴费、收据、对账统计 |
| 客服（前台） | `service` | `123456` | 房屋/业主台账、现金收款与收据打印、报修派单；看板仅显示本人经手数据 |
| 维修工 | `repair01` | `123456` | 仅自己的工单与费用 |
| 业主 | `owner01` | `123456` | 仅自己房屋的账单、报修、收据 |

小程序端使用手机号 `13800000001` 模拟微信登录。登录页提供「填充」按钮一键写入演示账号，不预填密码。

## 测试

```bash
./mvnw test
```

20 个用例，覆盖：金额精度与人民币大写、账单出账幂等、并发重复缴费只入账一次、报修工单状态机非法流转拦截、越权访问拦截、收据/报表导出。测试使用独立库 `property_management_test`（自动创建并在每次运行前重建表），不影响业务库。

## 文档

- [接口文档](docs/API.md)：71 个接口的请求/响应示例
- [数据库设计说明](docs/DATABASE.md)：表结构、索引、字段含义
- [业务流程说明](docs/BUSINESS_FLOW.md)：出账、缴费、核销、报修工单流程图
- [启动说明](docs/STARTUP.md)：环境准备、MySQL 连接、常见问题

## 说明

- 支付为**模拟回调**闭环（`/api/payments/mock-callback`），不接入真实微信支付。
- 统一响应结构：`{ "code": 0, "message": "ok", "data": ... }`，分页：`{ "total": 19, "page": 1, "size": 10, "records": [...] }`。
- 本项目为个人学习与求职展示作品，未使用任何商业代码。
