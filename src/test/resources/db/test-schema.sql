-- 测试库建表脚本（每次测试前重建，表结构与 db/mysql/schema.sql 一致）

DROP TABLE IF EXISTS sys_role;
DROP TABLE IF EXISTS sys_user;
DROP TABLE IF EXISTS sys_user_role;
DROP TABLE IF EXISTS sys_permission;
DROP TABLE IF EXISTS sys_role_permission;
DROP TABLE IF EXISTS sys_operation_log;
DROP TABLE IF EXISTS community;
DROP TABLE IF EXISTS building;
DROP TABLE IF EXISTS house;
DROP TABLE IF EXISTS owner;
DROP TABLE IF EXISTS owner_house;
DROP TABLE IF EXISTS fee_item;
DROP TABLE IF EXISTS fee_rule;
DROP TABLE IF EXISTS bill;
DROP TABLE IF EXISTS bill_detail;
DROP TABLE IF EXISTS bill_adjust_log;
DROP TABLE IF EXISTS payment;
DROP TABLE IF EXISTS receipt;
DROP TABLE IF EXISTS repair_order;
DROP TABLE IF EXISTS repair_order_log;
DROP TABLE IF EXISTS repair_fee;
DROP TABLE IF EXISTS repair_attachment;
DROP TABLE IF EXISTS notice;
DROP TABLE IF EXISTS parking_space;

-- =====================================================================
-- 社区物业收费与报修工单登记管理系统 - MySQL 8 建表脚本
-- 金额统一 DECIMAL(12,2)，禁止使用浮点类型
-- 用法：mysql -uroot -p property_management < db/mysql/schema.sql
-- =====================================================================

-- ---------- 权限与用户 ----------
CREATE TABLE sys_role (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    code        VARCHAR(32)  NOT NULL,
    name        VARCHAR(64)  NOT NULL,
    remark      VARCHAR(255),
    created_at  DATETIME     NOT NULL,
    CONSTRAINT uk_role_code UNIQUE (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE sys_user (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    username      VARCHAR(64)  NOT NULL,
    password      VARCHAR(100) NOT NULL,
    real_name     VARCHAR(64)  NOT NULL,
    phone         VARCHAR(20),
    status        VARCHAR(16)  NOT NULL DEFAULT 'ACTIVE',
    owner_id      BIGINT,
    wechat_openid VARCHAR(64),
    external_flag INT          NOT NULL DEFAULT 0,
    remark        VARCHAR(255),
    last_login_at DATETIME,
    created_at    DATETIME     NOT NULL,
    updated_at    DATETIME     NOT NULL,
    deleted       INT          NOT NULL DEFAULT 0,
    CONSTRAINT uk_user_username UNIQUE (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE sys_user_role (
    id      BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    CONSTRAINT uk_user_role UNIQUE (user_id, role_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE sys_permission (
    id        BIGINT AUTO_INCREMENT PRIMARY KEY,
    code      VARCHAR(64) NOT NULL,
    name      VARCHAR(64) NOT NULL,
    type      VARCHAR(16) NOT NULL,
    parent_id BIGINT,
    path      VARCHAR(128),
    sort_no   INT NOT NULL DEFAULT 0,
    CONSTRAINT uk_permission_code UNIQUE (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE sys_role_permission (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    role_id       BIGINT NOT NULL,
    permission_id BIGINT NOT NULL,
    CONSTRAINT uk_role_permission UNIQUE (role_id, permission_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE sys_operation_log (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id       BIGINT,
    username      VARCHAR(64),
    role_name     VARCHAR(128),
    http_method   VARCHAR(16),
    uri           VARCHAR(255),
    operation_type VARCHAR(64),
    param_digest  VARCHAR(1000),
    result        VARCHAR(16),
    error_msg     VARCHAR(1000),
    ip            VARCHAR(64),
    trace_id      VARCHAR(64),
    cost_ms       BIGINT,
    created_at    DATETIME NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

-- ---------- 基础资料 ----------
CREATE TABLE community (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    name       VARCHAR(64) NOT NULL,
    address    VARCHAR(255),
    contact    VARCHAR(64),
    phone      VARCHAR(20),
    created_at DATETIME NOT NULL,
    deleted    INT NOT NULL DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE building (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    community_id BIGINT NOT NULL,
    name         VARCHAR(64) NOT NULL,
    unit_count   INT DEFAULT 1,
    floor_count  INT DEFAULT 1,
    created_at   DATETIME NOT NULL,
    deleted      INT NOT NULL DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE house (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    community_id BIGINT NOT NULL,
    building_id  BIGINT NOT NULL,
    house_no     VARCHAR(64) NOT NULL,
    unit_no      VARCHAR(16),
    floor_no     INT,
    room_no      VARCHAR(16),
    area         DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    house_type   VARCHAR(32),
    status       VARCHAR(16) NOT NULL DEFAULT 'OCCUPIED',
    parking_no   VARCHAR(32),
    created_at   DATETIME NOT NULL,
    updated_at   DATETIME NOT NULL,
    deleted      INT NOT NULL DEFAULT 0,
    CONSTRAINT uk_house_no UNIQUE (community_id, house_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE owner (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    name          VARCHAR(64) NOT NULL,
    phone         VARCHAR(20) NOT NULL,
    id_card       VARCHAR(32),
    wechat_openid VARCHAR(64),
    remark        VARCHAR(255),
    created_at    DATETIME NOT NULL,
    updated_at    DATETIME NOT NULL,
    deleted       INT NOT NULL DEFAULT 0,
    CONSTRAINT uk_owner_phone UNIQUE (phone)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE owner_house (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    owner_id     BIGINT NOT NULL,
    house_id     BIGINT NOT NULL,
    relation     VARCHAR(16) NOT NULL DEFAULT 'OWNER',
    primary_flag INT NOT NULL DEFAULT 0,
    status       VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',
    bind_time    DATETIME NOT NULL,
    unbind_time  DATETIME,
    operator_id  BIGINT,
    remark       VARCHAR(255)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
CREATE INDEX idx_owner_house_owner ON owner_house (owner_id);
CREATE INDEX idx_owner_house_house ON owner_house (house_id);

-- ---------- 收费项目与计费规则 ----------
CREATE TABLE fee_item (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    code          VARCHAR(32) NOT NULL,
    name          VARCHAR(64) NOT NULL,
    calc_mode     VARCHAR(24) NOT NULL,
    unit_price    DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    unit          VARCHAR(16),
    cycle         VARCHAR(16) NOT NULL DEFAULT 'MONTH',
    ladder_rule   VARCHAR(1000),
    late_fee_rate DECIMAL(8,6) NOT NULL DEFAULT 0.000000,
    status        VARCHAR(16) NOT NULL DEFAULT 'ENABLED',
    remark        VARCHAR(255),
    created_at    DATETIME NOT NULL,
    updated_at    DATETIME NOT NULL,
    deleted       INT NOT NULL DEFAULT 0,
    CONSTRAINT uk_fee_item_code UNIQUE (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

CREATE TABLE fee_rule (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    fee_item_id   BIGINT NOT NULL,
    community_id  BIGINT,
    building_id   BIGINT,
    calc_mode     VARCHAR(24) NOT NULL,
    unit_price    DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    cycle         VARCHAR(16) NOT NULL DEFAULT 'MONTH',
    ladder_rule   VARCHAR(1000),
    late_fee_rate DECIMAL(8,6) NOT NULL DEFAULT 0.000000,
    effective_date DATE,
    status        VARCHAR(16) NOT NULL DEFAULT 'ENABLED',
    created_at    DATETIME NOT NULL,
    updated_at    DATETIME NOT NULL,
    deleted       INT NOT NULL DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
CREATE INDEX idx_fee_rule_item ON fee_rule (fee_item_id);

-- ---------- 账单 ----------
CREATE TABLE bill (
    id                 BIGINT AUTO_INCREMENT PRIMARY KEY,
    bill_no            VARCHAR(32) NOT NULL,
    house_id           BIGINT NOT NULL,
    owner_id           BIGINT,
    fee_item_id        BIGINT NOT NULL,
    period             VARCHAR(7) NOT NULL,
    area               DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    quantity           DECIMAL(12,2) NOT NULL DEFAULT 1.00,
    unit_price         DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    principal_amount   DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    late_fee           DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    discount_amount    DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    receivable_amount  DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    paid_amount        DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    status             VARCHAR(16) NOT NULL DEFAULT 'UNPAID',
    due_date           DATE,
    generate_type      VARCHAR(16) NOT NULL DEFAULT 'MANUAL',
    generated_by       BIGINT,
    generated_at       DATETIME NOT NULL,
    repair_order_id    BIGINT,
    remark             VARCHAR(255),
    version            INT NOT NULL DEFAULT 0,
    created_at         DATETIME NOT NULL,
    updated_at         DATETIME NOT NULL,
    deleted            INT NOT NULL DEFAULT 0,
    CONSTRAINT uk_bill_house_fee_period UNIQUE (house_id, fee_item_id, period),
    CONSTRAINT uk_bill_no UNIQUE (bill_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
CREATE INDEX idx_bill_owner ON bill (owner_id);
CREATE INDEX idx_bill_status ON bill (status);

CREATE TABLE bill_detail (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    bill_id     BIGINT NOT NULL,
    fee_item_id BIGINT,
    item_name   VARCHAR(64) NOT NULL,
    source_type VARCHAR(16) NOT NULL DEFAULT 'FEE_ITEM',
    source_id   BIGINT,
    quantity    DECIMAL(12,2) NOT NULL DEFAULT 1.00,
    unit_price  DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    amount      DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    calc_desc   VARCHAR(255),
    created_at  DATETIME NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
CREATE INDEX idx_bill_detail_bill ON bill_detail (bill_id);

CREATE TABLE bill_adjust_log (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    bill_id        BIGINT NOT NULL,
    adjust_type    VARCHAR(24) NOT NULL,
    before_amount  DECIMAL(12,2) NOT NULL,
    after_amount   DECIMAL(12,2) NOT NULL,
    adjust_amount  DECIMAL(12,2) NOT NULL,
    reason         VARCHAR(255),
    operator_id    BIGINT,
    operator_name  VARCHAR(64),
    created_at     DATETIME NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

-- ---------- 缴费与收据 ----------
CREATE TABLE payment (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    payment_no     VARCHAR(40) NOT NULL,
    bill_id        BIGINT NOT NULL,
    house_id       BIGINT NOT NULL,
    owner_id       BIGINT,
    amount         DECIMAL(12,2) NOT NULL,
    pay_method     VARCHAR(16) NOT NULL,
    pay_status     VARCHAR(16) NOT NULL,
    channel        VARCHAR(32),
    callback_time  DATETIME,
    payer_name     VARCHAR(64),
    operator_id    BIGINT,
    pay_time       DATETIME,
    refunded_amount DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    remark         VARCHAR(255),
    created_at     DATETIME NOT NULL,
    updated_at     DATETIME NOT NULL,
    CONSTRAINT uk_payment_no UNIQUE (payment_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
CREATE INDEX idx_payment_bill ON payment (bill_id);
CREATE INDEX idx_payment_status ON payment (pay_status);

CREATE TABLE receipt (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    receipt_no     VARCHAR(40) NOT NULL,
    payment_no     VARCHAR(40) NOT NULL,
    bill_id        BIGINT NOT NULL,
    owner_name     VARCHAR(64) NOT NULL,
    house_no       VARCHAR(64) NOT NULL,
    fee_item_name  VARCHAR(64) NOT NULL,
    period         VARCHAR(7) NOT NULL,
    amount         DECIMAL(12,2) NOT NULL,
    amount_cn      VARCHAR(128) NOT NULL,
    pay_method     VARCHAR(16) NOT NULL,
    payee          VARCHAR(64),
    pay_time       DATETIME NOT NULL,
    print_count    INT NOT NULL DEFAULT 0,
    last_print_at  DATETIME,
    last_print_by  BIGINT,
    last_print_name VARCHAR(64),
    created_at     DATETIME NOT NULL,
    CONSTRAINT uk_receipt_no UNIQUE (receipt_no),
    CONSTRAINT uk_receipt_payment UNIQUE (payment_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

-- ---------- 报修工单 ----------
CREATE TABLE repair_order (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_no       VARCHAR(32) NOT NULL,
    house_id       BIGINT NOT NULL,
    owner_id       BIGINT,
    repair_type    VARCHAR(32) NOT NULL,
    description    VARCHAR(1000) NOT NULL,
    urgency        VARCHAR(16) NOT NULL DEFAULT 'NORMAL',
    contact_name   VARCHAR(64),
    contact_phone  VARCHAR(20),
    expect_time    DATETIME,
    images         VARCHAR(2000),
    status         VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    assignee_id    BIGINT,
    assignee_name  VARCHAR(64),
    dispatch_remark VARCHAR(255),
    reject_reason  VARCHAR(255),
    finish_time    DATETIME,
    total_fee      DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    fee_confirmed  INT NOT NULL DEFAULT 0,
    bill_id        BIGINT,
    rating         INT,
    accept_comment VARCHAR(255),
    source         VARCHAR(16) NOT NULL DEFAULT 'MINI',
    created_at     DATETIME NOT NULL,
    updated_at     DATETIME NOT NULL,
    deleted        INT NOT NULL DEFAULT 0,
    CONSTRAINT uk_repair_order_no UNIQUE (order_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
CREATE INDEX idx_repair_status ON repair_order (status);
CREATE INDEX idx_repair_assignee ON repair_order (assignee_id);
CREATE INDEX idx_repair_owner ON repair_order (owner_id);

CREATE TABLE repair_order_log (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id      BIGINT NOT NULL,
    from_status   VARCHAR(20),
    to_status     VARCHAR(20),
    action        VARCHAR(32) NOT NULL,
    operator_id   BIGINT,
    operator_name VARCHAR(64),
    remark        VARCHAR(1000),
    images        VARCHAR(2000),
    created_at    DATETIME NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
CREATE INDEX idx_repair_log_order ON repair_order_log (order_id);

CREATE TABLE repair_fee (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id     BIGINT NOT NULL,
    material_fee DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    labor_fee    DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    other_fee    DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    total_fee    DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    item_desc    VARCHAR(1000),
    confirmed    INT NOT NULL DEFAULT 0,
    confirm_by   BIGINT,
    confirm_name VARCHAR(64),
    confirm_at   DATETIME,
    created_at   DATETIME NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
CREATE INDEX idx_repair_fee_order ON repair_fee (order_id);

CREATE TABLE repair_attachment (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id    BIGINT NOT NULL,
    file_url    VARCHAR(255) NOT NULL,
    file_type   VARCHAR(16) NOT NULL DEFAULT 'IMAGE',
    uploader_id BIGINT,
    created_at  DATETIME NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
CREATE INDEX idx_repair_attachment_order ON repair_attachment (order_id);

-- ---------- 通知 ----------
CREATE TABLE notice (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    receiver_id BIGINT NOT NULL,
    title       VARCHAR(128) NOT NULL,
    content     VARCHAR(500) NOT NULL,
    type        VARCHAR(32) NOT NULL,
    biz_id      BIGINT,
    read_flag   INT NOT NULL DEFAULT 0,
    created_at  DATETIME NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
CREATE INDEX idx_notice_receiver ON notice (receiver_id, read_flag);

-- ---------------- 车位（一户一车位） ----------------
CREATE TABLE parking_space (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    community_id BIGINT NOT NULL,
    house_id     BIGINT NOT NULL,
    owner_id     BIGINT,
    space_no     VARCHAR(32) NOT NULL,
    parking_type VARCHAR(16) NOT NULL DEFAULT 'FIXED',
    monthly_fee  DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    status       VARCHAR(16) NOT NULL DEFAULT 'IN_USE',
    remark       VARCHAR(255),
    created_at   DATETIME NOT NULL,
    updated_at   DATETIME NOT NULL,
    deleted      INT NOT NULL DEFAULT 0,
    CONSTRAINT uk_parking_space_no UNIQUE (community_id, space_no),
    CONSTRAINT uk_parking_house UNIQUE (house_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
