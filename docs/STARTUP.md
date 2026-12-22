# 项目启动说明

## 1. 环境要求

| 组件 | 版本要求 | 说明 |
| --- | --- | --- |
| JDK | 21 | 后端运行环境 |
| Maven | 3.8+（可用自带 `mvnw`） | 构建后端 |
| Node.js | 18+（推荐 20/22） | Web 后台与小程序构建 |
| MySQL | 8.x（必需，本地 3306） | 系统数据库，账号 `root/root` |
| 微信开发者工具 | 可选 | 导入小程序构建产物预览 |

## 2. 目录结构

```
demo/
├── src/main/java/com/community/property   # 后端源码（controller/service/mapper/entity/dto/enums/security）
├── src/main/resources                     # 配置与建表/演示数据脚本
│   ├── application.yaml                   # 公共配置（默认激活 mysql）
│   ├── application-mysql.yaml             # MySQL 数据源配置
│   └── db/demo-data.sql                   # 演示数据（库为空时自动导入）
├── src/test/java                          # 单元/集成测试
├── db/mysql/                              # MySQL 建表与演示数据脚本
├── admin-web/                             # 物业端 Web 后台（Vue3 + TS + Element Plus + ECharts）
├── miniapp/                               # 业主端小程序（uni-app + Vue3）
└── docs/                                  # 接口文档、数据库设计、业务流程、启动说明
```

## 3. 启动后端（默认 MySQL 8）

前置条件：MySQL80 服务已启动（端口 3306），并已创建 `property_management` 库、导入 [db/mysql/schema.sql](../db/mysql/schema.sql) 与 [db/mysql/data.sql](../db/mysql/data.sql)。

```bash
# 方式一：Maven 直接运行
./mvnw spring-boot:run

# 方式二：打包后运行（推荐）
./mvnw -DskipTests package
java -jar target/property-management.jar
```

- 服务地址：`http://localhost:8080`
- 默认激活 `mysql` 配置，连接 `127.0.0.1:3306/property_management`，账号 `root/root`（本地学习环境，可通过环境变量覆盖）
- 数据来源：MySQL 中的 23 张表；后端启动不会重复建表，也不会重复导入演示数据

## 3.1 用 IDEA 连接 MySQL

IDEA → 右侧 `Database` → `+` → `Data Source` → `MySQL`：

| 配置项 | 值 |
| --- | --- |
| Host | `127.0.0.1` |
| Port | `3306` |
| User | `root` |
| Password | `root` |
| Database | `property_management` |
| URL | `jdbc:mysql://127.0.0.1:3306/property_management?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true` |

首次连接会提示 `Download missing driver files`，点下载即可。连上后可执行：

```sql
SELECT COUNT(*) FROM bill;            -- 19
SELECT * FROM bill_detail;            -- 账单明细（含工单来源）
SELECT bill_no, paid_amount, status FROM bill ORDER BY id;
SELECT * FROM receipt ORDER BY id;
```

在后台页面做一次“现金收款”后刷新表数据，`bill.paid_amount`、`payment`、`receipt` 会立即变化，可据此确认接口与数据库是实时联动的。

### 重建/重置数据库

```bash
MYSQL="/c/Program Files/MySQL/MySQL Server 8.0/bin/mysql.exe"
"$MYSQL" -uroot -proot -e "DROP DATABASE IF EXISTS property_management; CREATE DATABASE property_management DEFAULT CHARSET utf8mb4;"
"$MYSQL" -uroot -proot property_management < db/mysql/schema.sql
"$MYSQL" -uroot -proot property_management < db/mysql/data.sql
```

## 4. 数据库配置项

| 环境变量 | 默认值 | 说明 |
| --- | --- | --- |
| `MYSQL_HOST` | `127.0.0.1` | MySQL 地址 |
| `MYSQL_PORT` | `3306` | 端口 |
| `MYSQL_DB` | `property_management` | 库名 |
| `MYSQL_USER` | `root` | 账号 |
| `MYSQL_PASSWORD` | `root` | 密码 |
| `SPRING_PROFILES_ACTIVE` | `mysql` | 如需临时覆盖可指定 mysql |
| `PROPERTY_JWT_SECRET` | 内置演示密钥 | 生产环境请替换 |

> IDEA 里直接运行 `PropertyApplication` 时同样默认连 MySQL；若要强制指定，可在 Run Configuration 的 VM options 加 `-Dspring.profiles.active=mysql`。

## 5. 启动物业 Web 后台

```bash
cd admin-web
npm install --registry=https://registry.npmmirror.com
npm run dev        # http://localhost:5173，已配置 /api 与 /uploads 代理到 8080
npm run build      # 产物 admin-web/dist，可交给 Nginx 托管并反向代理 /api
```

## 6. 启动业主小程序

```bash
cd miniapp
npm install --registry=https://registry.npmmirror.com
npm run dev:h5         # H5 预览
npm run dev:mp-weixin  # 产物 miniapp/dist/dev/mp-weixin，用微信开发者工具导入
```

- 小程序请求地址默认 `http://localhost:8080/api`，可通过环境变量 `VITE_API_BASE_URL` 覆盖。
- 演示环境 `manifest.json` 未配置真实微信 AppID，在微信开发者工具中使用测试号即可；不接入真实微信支付，缴费走模拟回调闭环。

## 7. 演示账号

所有账号初始密码均为 `123456`。

| 角色 | 账号 | 姓名 | 可用入口 | 权限说明 |
| --- | --- | --- | --- | --- |
| 系统管理员 | `admin` | 系统管理员 | Web 后台 | 全部菜单、按钮与数据 |
| 物业财务 | `finance` | 王敏 | Web 后台 | 账单、缴费核销、收据、对账、工单费用确认 |
| 物业客服 | `service` | 赵丽 | Web 后台 | 业主房屋、报修受理与派单 |
| 维修人员 | `repair01` | 孙师傅 | Web 后台 | 仅本人工单：接单、处理、完工 |
| 维修人员（外部） | `repair02` | 周师傅 | Web 后台 | 仅本人工单，外部合作人员 |
| 业主 | `owner01` | 张伟 | 小程序 | 本人两套房屋账单、缴费、报修、收据 |
| 业主 | `owner02` | 李娜 | 小程序 | 1栋1单元102 账单与报修 |
| 业主 | `owner03` | 王强 | 小程序 | 2栋1单元101 账单与报修 |

小程序演示登录：微信授权按钮 + 手机号 `13800000001`（张伟）；若手机号未在物业登记会返回业务提示，可先用后台“业主管理”登记再绑定。

## 8. 演示数据说明

- 1 个小区（阳光花园小区）、2 栋楼、6 套房屋（含 1 套空置）。
- 5 位业主，其中张伟绑定 2 套（一套为家庭成员绑定），用于验证“一业主多套房”。
- 6 个收费项目：物业费（按面积）、停车费（按车位）、维修费（按工单）、垃圾清运费（固定）、公摊电费（按面积）、公共能耗费（阶梯）。
- 19 张账单，覆盖：待缴费、部分缴费、已缴费、已减免、已作废、逾期（含滞纳金）、工单归集生成的维修费账单。
- 6 笔缴费流水（线上模拟支付 3 笔、现金收款 2 笔、待支付 1 笔）与 5 张电子收据（含 1 条补打记录）。
- 6 个工单，覆盖：待受理、已派单、处理中、待验收、已完成（费用已归集）、验收不通过后重新处理。
- 站内通知覆盖工单、账单、缴费、紧急工单场景。

## 9. 构建与测试

```bash
./mvnw test        # 20 个测试用例：金额、出账幂等、并发重复缴费、状态机、权限越权、导出
./mvnw package     # 生成 target/property-management.jar
```

> 测试同样使用 MySQL：自动创建并重建 `property_management_test` 库（`createDatabaseIfNotExist=true`），每次运行前执行 [test-schema.sql](../src/test/resources/db/test-schema.sql) 重建 23 张表并导入演示数据，不影响业务库 `property_management`。测试库用完后可手动删除：`DROP DATABASE property_management_test;`

## 10. 常见问题

| 问题 | 处理 |
| --- | --- |
| 端口 8080 被占用 | `java -jar target/property-management.jar --server.port=8081`，同时修改前端代理 |
| 想清空演示数据 | 停止服务后删除项目根目录 `data/`，重启会自动重新初始化 |
| 上传图片无法访问 | 确认 `./uploads` 目录存在且静态映射 `/uploads/**` 未被网关拦截 |
| 令牌过期 | 默认 12 小时（`property.jwt.expire-minutes`），重新登录即可 |
| 生产环境密钥 | 通过环境变量 `PROPERTY_JWT_SECRET` 覆盖默认演示密钥 |
