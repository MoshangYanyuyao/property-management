-- =====================================================================
-- 演示数据脚本（MySQL 8）：所有演示账号密码均为 123456
-- 用法：mysql -uroot -p property_management < db/mysql/data.sql
-- =====================================================================
SET NAMES utf8mb4;

-- ---------------- 角色 ----------------
INSERT INTO sys_role (id, code, name, remark, created_at) VALUES
 (1, 'ADMIN', '系统管理员', '拥有全部菜单、按钮与数据权限', '2026-01-01 09:00:00'),
 (2, 'FINANCE', '物业财务', '账单、缴费核销、收据、对账报表', '2026-01-01 09:00:00'),
 (3, 'SERVICE', '物业客服', '业主房屋、报修受理与派单', '2026-01-01 09:00:00'),
 (4, 'REPAIR', '维修人员', '接单、处理、完工与费用录入', '2026-01-01 09:00:00'),
 (5, 'OWNER', '业主', '小程序端账单、缴费、报修', '2026-01-01 09:00:00');

-- ---------------- 权限点 ----------------
INSERT INTO sys_permission (id, code, name, type, parent_id, path, sort_no) VALUES
 (1, 'dashboard:view', '数据看板', 'MENU', NULL, '/dashboard', 1),
 (2, 'house:view', '房屋管理', 'MENU', NULL, '/houses', 2),
 (3, 'owner:view', '业主管理', 'MENU', NULL, '/owners', 3),
 (4, 'fee:view', '收费项目', 'MENU', NULL, '/fee-items', 4),
 (5, 'bill:view', '账单管理', 'MENU', NULL, '/bills', 5),
 (6, 'payment:view', '缴费登记', 'MENU', NULL, '/payments', 6),
 (7, 'receipt:view', '收据管理', 'MENU', NULL, '/receipts', 7),
 (8, 'repair:view', '报修工单', 'MENU', NULL, '/repair-orders', 8),
 (9, 'repairFee:view', '工单费用', 'MENU', NULL, '/repair-fees', 9),
 (10, 'statistics:view', '欠费与对账', 'MENU', NULL, '/reports', 10),
 (11, 'user:view', '用户管理', 'MENU', NULL, '/users', 11),
 (12, 'role:view', '角色权限', 'MENU', NULL, '/roles', 12),
 (13, 'log:view', '操作日志', 'MENU', NULL, '/logs', 13),
 (14, 'parking:view', '车位管理', 'MENU', NULL, '/parking-spaces', 14),
 (20, 'house:save', '新增/修改房屋', 'BUTTON', 2, NULL, 1),
 (21, 'house:delete', '删除房屋', 'BUTTON', 2, NULL, 2),
 (22, 'owner:save', '新增/修改业主', 'BUTTON', 3, NULL, 1),
 (23, 'owner:bind', '业主绑定/解绑房屋', 'BUTTON', 3, NULL, 2),
 (24, 'fee:save', '维护收费项目与规则', 'BUTTON', 4, NULL, 1),
 (25, 'bill:generate', '生成账单', 'BUTTON', 5, NULL, 1),
 (26, 'bill:adjust', '调整账单', 'BUTTON', 5, NULL, 2),
 (27, 'bill:void', '作废账单', 'BUTTON', 5, NULL, 3),
 (28, 'bill:export', '导出账单/欠费清单', 'BUTTON', 5, NULL, 4),
 (29, 'payment:cash', '现金收款登记', 'BUTTON', 6, NULL, 1),
 (30, 'payment:refund', '缴费退款', 'BUTTON', 6, NULL, 2),
 (31, 'receipt:print', '收据打印/补打', 'BUTTON', 7, NULL, 1),
 (32, 'repair:create', '代业主报修', 'BUTTON', 8, NULL, 1),
 (33, 'repair:assign', '派单/转派', 'BUTTON', 8, NULL, 2),
 (34, 'repair:status', '接单/处理/驳回/取消', 'BUTTON', 8, NULL, 3),
 (35, 'repair:finish', '提交完工', 'BUTTON', 8, NULL, 4),
 (36, 'repair:accept', '工单验收', 'BUTTON', 8, NULL, 5),
 (37, 'repair:fee', '确认工单费用归集', 'BUTTON', 9, NULL, 1),
 (38, 'user:save', '维护用户账号', 'BUTTON', 11, NULL, 1),
 (39, 'role:save', '分配角色权限', 'BUTTON', 12, NULL, 1),
 (41, 'parking:save', '维护车位', 'BUTTON', 2, NULL, 2),
 (50, 'bill:self', '查看本人账单', 'API', NULL, NULL, 0),
 (51, 'payment:online', '业主在线缴费', 'API', NULL, NULL, 0),
 (52, 'repair:self', '查看本人工单', 'API', NULL, NULL, 0),
 (53, 'receipt:self', '查看本人收据', 'API', NULL, NULL, 0);

-- ---------------- 角色权限 ----------------
INSERT INTO sys_role_permission (role_id, permission_id)
SELECT 1, id FROM sys_permission;
INSERT INTO sys_role_permission (role_id, permission_id) VALUES
 (2,1),(2,2),(2,3),(2,5),(2,6),(2,7),(2,8),(2,9),(2,10),(2,14),
 (2,25),(2,26),(2,27),(2,28),(2,29),(2,30),(2,31),(2,37),
 (2,50),(2,51),(2,52),(2,53),
 (3,1),(3,2),(3,3),(3,5),(3,6),(3,7),(3,8),(3,14),
 (3,20),(3,22),(3,23),(3,29),(3,31),(3,32),(3,33),(3,34),(3,35),(3,36),
 (3,50),(3,51),(3,52),(3,53),
 (4,1),(4,8),(4,9),(4,34),(4,35),(4,52),
 (5,50),(5,51),(5,52),(5,53);

-- ---------------- 用户（密码均为 123456） ----------------
INSERT INTO sys_user (id, username, password, real_name, phone, status, owner_id, wechat_openid, external_flag, remark, created_at, updated_at, deleted) VALUES
 (1, 'admin', '$2a$10$4Y.L1rqDZV3mYxZ0EAlCHen3G5lWiWA/XcKI6tZltB2x3L2IZZnS2', '系统管理员', '13900000001', 'ACTIVE', NULL, NULL, 0, NULL, '2026-01-01 09:00:00', '2026-01-01 09:00:00', 0),
 (2, 'finance', '$2a$10$4Y.L1rqDZV3mYxZ0EAlCHen3G5lWiWA/XcKI6tZltB2x3L2IZZnS2', '王敏', '13900000002', 'ACTIVE', NULL, NULL, 0, '物业财务', '2026-01-01 09:00:00', '2026-01-01 09:00:00', 0),
 (3, 'service', '$2a$10$4Y.L1rqDZV3mYxZ0EAlCHen3G5lWiWA/XcKI6tZltB2x3L2IZZnS2', '赵丽', '13900000003', 'ACTIVE', NULL, NULL, 0, '物业客服', '2026-01-01 09:00:00', '2026-01-01 09:00:00', 0),
 (4, 'repair01', '$2a$10$4Y.L1rqDZV3mYxZ0EAlCHen3G5lWiWA/XcKI6tZltB2x3L2IZZnS2', '孙师傅', '13900000004', 'ACTIVE', NULL, NULL, 0, '水电维修，内部员工', '2026-01-01 09:00:00', '2026-01-01 09:00:00', 0),
 (5, 'repair02', '$2a$10$4Y.L1rqDZV3mYxZ0EAlCHen3G5lWiWA/XcKI6tZltB2x3L2IZZnS2', '周师傅', '13900000005', 'ACTIVE', NULL, NULL, 1, '门窗维修，外部合作人员', '2026-01-01 09:00:00', '2026-01-01 09:00:00', 0),
 (6, 'owner01', '$2a$10$4Y.L1rqDZV3mYxZ0EAlCHen3G5lWiWA/XcKI6tZltB2x3L2IZZnS2', '张伟', '13800000001', 'ACTIVE', 1, 'mock_openid_owner01', 0, NULL, '2026-01-01 09:00:00', '2026-01-01 09:00:00', 0),
 (7, 'owner02', '$2a$10$4Y.L1rqDZV3mYxZ0EAlCHen3G5lWiWA/XcKI6tZltB2x3L2IZZnS2', '李娜', '13800000002', 'ACTIVE', 2, 'mock_openid_owner02', 0, NULL, '2026-01-01 09:00:00', '2026-01-01 09:00:00', 0),
 (8, 'owner03', '$2a$10$4Y.L1rqDZV3mYxZ0EAlCHen3G5lWiWA/XcKI6tZltB2x3L2IZZnS2', '王强', '13800000003', 'ACTIVE', 3, 'mock_openid_owner03', 0, NULL, '2026-01-01 09:00:00', '2026-01-01 09:00:00', 0);

INSERT INTO sys_user_role (user_id, role_id) VALUES (1,1),(2,2),(3,3),(4,4),(5,4),(6,5),(7,5),(8,5);

-- ---------------- 小区/楼栋/房屋 ----------------
INSERT INTO community (id, name, address, contact, phone, created_at, deleted) VALUES
 (1, '阳光花园小区', '北京市朝阳区阳光路 88 号', '物业服务中心', '010-88886666', '2026-01-01 09:00:00', 0);

INSERT INTO building (id, community_id, name, unit_count, floor_count, created_at, deleted) VALUES
 (1, 1, '1栋', 2, 18, '2026-01-01 09:00:00', 0),
 (2, 1, '2栋', 2, 18, '2026-01-01 09:00:00', 0);

INSERT INTO house (id, community_id, building_id, house_no, unit_no, floor_no, room_no, area, house_type, status, parking_no, created_at, updated_at, deleted) VALUES
 (1, 1, 1, 'YGHY-001-101', '1', 1, '101', 89.50, '两室一厅', 'OCCUPIED', 'A-101', '2026-01-01 09:00:00', '2026-01-01 09:00:00', 0),
 (2, 1, 1, 'YGHY-001-102', '1', 1, '102', 120.00, '三室两厅', 'OCCUPIED', 'A-102', '2026-01-01 09:00:00', '2026-01-01 09:00:00', 0),
 (3, 1, 1, 'YGHY-001-201', '2', 2, '201', 89.50, '两室一厅', 'OCCUPIED', NULL, '2026-01-01 09:00:00', '2026-01-01 09:00:00', 0),
 (4, 1, 2, 'YGHY-002-101', '1', 1, '101', 135.00, '三室两厅', 'OCCUPIED', 'B-101', '2026-01-01 09:00:00', '2026-01-01 09:00:00', 0),
 (5, 1, 2, 'YGHY-002-102', '1', 1, '102', 78.00, '两室一厅', 'VACANT', NULL, '2026-01-01 09:00:00', '2026-01-01 09:00:00', 0),
 (6, 1, 2, 'YGHY-002-301', '2', 3, '301', 110.00, '三室一厅', 'OCCUPIED', 'B-301', '2026-01-01 09:00:00', '2026-01-01 09:00:00', 0);

-- ---------------- 业主与绑定关系 ----------------
INSERT INTO owner (id, name, phone, id_card, wechat_openid, remark, created_at, updated_at, deleted) VALUES
 (1, '张伟', '13800000001', '110101199001011234', 'mock_openid_owner01', '1栋1单元101业主', '2026-01-01 09:00:00', '2026-01-01 09:00:00', 0),
 (2, '李娜', '13800000002', '110101199202022345', 'mock_openid_owner02', '1栋1单元102业主', '2026-01-01 09:00:00', '2026-01-01 09:00:00', 0),
 (3, '王强', '13800000003', '110101198803033456', 'mock_openid_owner03', '2栋1单元101业主', '2026-01-01 09:00:00', '2026-01-01 09:00:00', 0),
 (4, '陈静', '13800000004', '110101199504044567', NULL, '1栋2单元201业主', '2026-01-01 09:00:00', '2026-01-01 09:00:00', 0),
 (5, '刘洋', '13800000005', '110101199605055678', NULL, '2栋2单元301业主', '2026-01-01 09:00:00', '2026-01-01 09:00:00', 0);

INSERT INTO owner_house (id, owner_id, house_id, relation, primary_flag, status, bind_time, unbind_time, operator_id, remark) VALUES
 (1, 1, 1, 'OWNER', 1, 'ACTIVE', '2026-01-02 10:00:00', NULL, 1, NULL),
 (2, 2, 2, 'OWNER', 1, 'ACTIVE', '2026-01-02 10:00:00', NULL, 1, NULL),
 (3, 3, 4, 'OWNER', 1, 'ACTIVE', '2026-01-02 10:00:00', NULL, 1, NULL),
 (4, 4, 3, 'OWNER', 1, 'ACTIVE', '2026-01-02 10:00:00', NULL, 1, NULL),
 (5, 5, 6, 'OWNER', 1, 'ACTIVE', '2026-01-02 10:00:00', NULL, 1, NULL),
 (6, 1, 6, 'FAMILY', 0, 'ACTIVE', '2026-03-01 10:00:00', NULL, 1, '家庭成员，可查询不可作为主要账单归属');

-- ---------------- 收费项目与计费规则 ----------------
INSERT INTO fee_item (id, code, name, calc_mode, unit_price, unit, cycle, ladder_rule, late_fee_rate, status, remark, created_at, updated_at, deleted) VALUES
 (1, 'PROPERTY_FEE', '物业费', 'BY_AREA', 1.80, '元/㎡·月', 'MONTH', NULL, 0.000500, 'ENABLED', '按建筑面积计费的物业服务费', '2026-01-01 09:00:00', '2026-01-01 09:00:00', 0),
 (2, 'PARKING_FEE', '停车费', 'BY_PARKING', 80.00, '元/月·车位', 'MONTH', NULL, 0.000500, 'ENABLED', '按车位数计费', '2026-01-01 09:00:00', '2026-01-01 09:00:00', 0),
 (3, 'REPAIR_FEE', '维修费', 'BY_WORK_ORDER', 0.00, '元/单', 'ONCE', NULL, 0.000000, 'ENABLED', '按报修工单实际费用计费', '2026-01-01 09:00:00', '2026-01-01 09:00:00', 0),
 (4, 'GARBAGE_FEE', '垃圾清运费', 'FIXED', 8.00, '元/月·户', 'MONTH', NULL, 0.000300, 'ENABLED', '固定金额', '2026-01-01 09:00:00', '2026-01-01 09:00:00', 0),
 (5, 'SHARE_FEE', '公摊电费', 'BY_AREA', 0.30, '元/㎡·月', 'MONTH', NULL, 0.000300, 'ENABLED', '按建筑面积分摊', '2026-01-01 09:00:00', '2026-01-01 09:00:00', 0),
 (6, 'ENERGY_FEE', '公共能耗费', 'LADDER', 0.00, '元/㎡·月', 'MONTH', '[{"max":100,"price":0.20},{"max":200,"price":0.30},{"max":999999,"price":0.40}]', 0.000300, 'ENABLED', '按面积阶梯计费', '2026-01-01 09:00:00', '2026-01-01 09:00:00', 0);

INSERT INTO fee_rule (id, fee_item_id, community_id, building_id, calc_mode, unit_price, cycle, ladder_rule, late_fee_rate, effective_date, status, created_at, updated_at, deleted) VALUES
 (1, 1, 1, NULL, 'BY_AREA', 1.80, 'MONTH', NULL, 0.000500, '2026-01-01', 'ENABLED', '2026-01-01 09:00:00', '2026-01-01 09:00:00', 0),
 (2, 2, 1, NULL, 'BY_PARKING', 80.00, 'MONTH', NULL, 0.000500, '2026-01-01', 'ENABLED', '2026-01-01 09:00:00', '2026-01-01 09:00:00', 0),
 (3, 6, 1, NULL, 'LADDER', 0.00, 'MONTH', '[{"max":100,"price":0.20},{"max":200,"price":0.30},{"max":999999,"price":0.40}]', 0.000300, '2026-01-01', 'ENABLED', '2026-01-01 09:00:00', '2026-01-01 09:00:00', 0);

-- ---------------- 账单 ----------------
INSERT INTO bill (id, bill_no, house_id, owner_id, fee_item_id, period, area, quantity, unit_price, principal_amount, late_fee, discount_amount, receivable_amount, paid_amount, status, due_date, generate_type, generated_by, generated_at, repair_order_id, remark, version, created_at, updated_at, deleted) VALUES
 (1, 'B2026100001', 2, 2, 1, '2026-10', 120.00, 120.00, 1.80, 216.00, 0.00, 0.00, 216.00, 216.00, 'PAID', '2026-11-15', 'SCHEDULED', NULL, '2026-10-01 02:00:00', NULL, NULL, 1, '2026-10-01 02:00:00', '2026-10-06 20:15:00', 0),
 (2, 'B2026100002', 4, 3, 1, '2026-10', 135.00, 135.00, 1.80, 243.00, 0.00, 0.00, 243.00, 100.00, 'PARTIAL', '2026-11-15', 'SCHEDULED', NULL, '2026-10-01 02:00:00', NULL, NULL, 1, '2026-10-01 02:00:00', '2026-10-10 10:05:00', 0),
 (3, 'B2026100003', 1, 1, 1, '2026-10', 89.50, 89.50, 1.80, 161.10, 4.83, 0.00, 165.93, 0.00, 'UNPAID', '2026-11-15', 'SCHEDULED', NULL, '2026-10-01 02:00:00', NULL, '逾期未缴，已产生滞纳金', 0, '2026-10-01 02:00:00', '2026-12-01 02:00:00', 0),
 (4, 'B2026100004', 3, 4, 4, '2026-10', 89.50, 1.00, 8.00, 8.00, 0.24, 0.00, 8.24, 0.00, 'UNPAID', '2026-11-15', 'SCHEDULED', NULL, '2026-10-01 02:00:00', NULL, NULL, 0, '2026-10-01 02:00:00', '2026-12-01 02:00:00', 0),
 (5, 'B2026100005', 6, 5, 1, '2026-10', 110.00, 110.00, 1.80, 198.00, 0.00, 0.00, 198.00, 0.00, 'VOID', '2026-11-15', 'MANUAL', 2, '2026-10-01 02:00:00', NULL, '重复出账已作废', 1, '2026-10-01 02:00:00', '2026-10-03 11:00:00', 0),
 (6, 'B2026110006', 1, 1, 1, '2026-11', 89.50, 89.50, 1.80, 161.10, 0.00, 0.00, 161.10, 161.10, 'PAID', '2026-12-15', 'SCHEDULED', NULL, '2026-11-01 02:00:00', NULL, NULL, 1, '2026-11-01 02:00:00', '2026-11-05 09:30:00', 0),
 (7, 'B2026110007', 2, 2, 1, '2026-11', 120.00, 120.00, 1.80, 216.00, 2.16, 0.00, 218.16, 0.00, 'UNPAID', '2026-12-15', 'SCHEDULED', NULL, '2026-11-01 02:00:00', NULL, NULL, 0, '2026-11-01 02:00:00', '2026-12-16 02:00:00', 0),
 (8, 'B2026110008', 4, 3, 1, '2026-11', 135.00, 135.00, 1.80, 243.00, 0.00, 0.00, 243.00, 0.00, 'UNPAID', '2026-12-15', 'SCHEDULED', NULL, '2026-11-01 02:00:00', NULL, NULL, 0, '2026-11-01 02:00:00', '2026-11-01 02:00:00', 0),
 (9, 'B2026110009', 4, 3, 2, '2026-11', 135.00, 1.00, 80.00, 80.00, 0.00, 0.00, 80.00, 80.00, 'PAID', '2026-12-15', 'SCHEDULED', NULL, '2026-11-01 02:00:00', NULL, NULL, 1, '2026-11-01 02:00:00', '2026-11-12 15:20:00', 0),
 (10, 'B2026110010', 3, 4, 1, '2026-11', 89.50, 89.50, 1.80, 161.10, 0.00, 11.10, 150.00, 0.00, 'REDUCED', '2026-12-15', 'MANUAL', 2, '2026-11-01 02:00:00', NULL, '业主申请减免并审批通过', 0, '2026-11-01 02:00:00', '2026-11-08 16:00:00', 0),
 (11, 'B2026110011', 6, 5, 1, '2026-11', 110.00, 110.00, 1.80, 198.00, 0.00, 0.00, 198.00, 98.00, 'PARTIAL', '2026-12-15', 'SCHEDULED', NULL, '2026-11-01 02:00:00', NULL, NULL, 1, '2026-11-01 02:00:00', '2026-11-20 21:00:00', 0),
 (12, 'B2026120012', 1, 1, 1, '2026-12', 89.50, 89.50, 1.80, 161.10, 0.00, 0.00, 161.10, 0.00, 'UNPAID', '2027-01-15', 'SCHEDULED', NULL, '2026-12-01 02:00:00', NULL, NULL, 0, '2026-12-01 02:00:00', '2026-12-01 02:00:00', 0),
 (13, 'B2026120013', 2, 2, 1, '2026-12', 120.00, 120.00, 1.80, 216.00, 0.00, 0.00, 216.00, 0.00, 'UNPAID', '2027-01-15', 'SCHEDULED', NULL, '2026-12-01 02:00:00', NULL, NULL, 0, '2026-12-01 02:00:00', '2026-12-01 02:00:00', 0),
 (14, 'B2026120014', 3, 4, 1, '2026-12', 89.50, 89.50, 1.80, 161.10, 0.00, 0.00, 161.10, 0.00, 'UNPAID', '2027-01-15', 'SCHEDULED', NULL, '2026-12-01 02:00:00', NULL, NULL, 0, '2026-12-01 02:00:00', '2026-12-01 02:00:00', 0),
 (15, 'B2026120015', 4, 3, 1, '2026-12', 135.00, 135.00, 1.80, 243.00, 0.00, 0.00, 243.00, 0.00, 'UNPAID', '2027-01-15', 'SCHEDULED', NULL, '2026-12-01 02:00:00', NULL, NULL, 0, '2026-12-01 02:00:00', '2026-12-01 02:00:00', 0),
 (16, 'B2026120016', 6, 5, 1, '2026-12', 110.00, 110.00, 1.80, 198.00, 0.00, 0.00, 198.00, 0.00, 'UNPAID', '2027-01-15', 'SCHEDULED', NULL, '2026-12-01 02:00:00', NULL, NULL, 0, '2026-12-01 02:00:00', '2026-12-01 02:00:00', 0),
 (17, 'B2026120017', 1, 1, 2, '2026-12', 89.50, 1.00, 80.00, 80.00, 0.00, 0.00, 80.00, 0.00, 'UNPAID', '2027-01-15', 'SCHEDULED', NULL, '2026-12-01 02:00:00', NULL, NULL, 0, '2026-12-01 02:00:00', '2026-12-01 02:00:00', 0),
 (18, 'B2026120018', 2, 2, 4, '2026-12', 120.00, 1.00, 8.00, 8.00, 0.00, 0.00, 8.00, 0.00, 'UNPAID', '2027-01-15', 'SCHEDULED', NULL, '2026-12-01 02:00:00', NULL, NULL, 0, '2026-12-01 02:00:00', '2026-12-01 02:00:00', 0),
 (19, 'B2026120019', 6, 5, 3, '2026-12', 110.00, 1.00, 150.00, 150.00, 0.00, 0.00, 150.00, 0.00, 'UNPAID', '2027-01-15', 'WORK_ORDER', 2, '2026-12-15 17:00:00', 5, '由工单 R2026120005 归集生成', 0, '2026-12-15 17:00:00', '2026-12-15 17:00:00', 0);

INSERT INTO bill_detail (bill_id, fee_item_id, item_name, source_type, source_id, quantity, unit_price, amount, calc_desc, created_at)
SELECT b.id, b.fee_item_id, f.name, 'FEE_ITEM', NULL, b.quantity, b.unit_price, b.principal_amount,
       CONCAT(f.name, ' 账期 ', b.period, '，数量 ', b.quantity, '，单价 ', b.unit_price), b.generated_at
FROM bill b
JOIN fee_item f ON f.id = b.fee_item_id
WHERE b.repair_order_id IS NULL
  AND NOT EXISTS (SELECT 1 FROM bill_detail d WHERE d.bill_id = b.id AND d.source_type = 'FEE_ITEM');

INSERT INTO bill_detail (bill_id, fee_item_id, item_name, source_type, source_id, quantity, unit_price, amount, calc_desc, created_at) VALUES
 (19, 3, '维修费（工单 R2026120005）', 'WORK_ORDER', 5, 1.00, 150.00, 150.00, '材料费 100.00 元、人工费 50.00 元，经财务确认归集', '2026-12-15 17:00:00');

INSERT INTO bill_adjust_log (bill_id, adjust_type, before_amount, after_amount, adjust_amount, reason, operator_id, operator_name, created_at) VALUES
 (10, 'DISCOUNT', 161.10, 150.00, -11.10, '业主申请减免并审批通过', 2, '王敏', '2026-11-08 16:00:00'),
 (5, 'VOID', 198.00, 0.00, -198.00, '重复出账已作废', 2, '王敏', '2026-10-03 11:00:00');

-- ---------------- 缴费流水与收据 ----------------
INSERT INTO payment (id, payment_no, bill_id, house_id, owner_id, amount, pay_method, pay_status, channel, callback_time, payer_name, operator_id, pay_time, refunded_amount, remark, created_at, updated_at) VALUES
 (1, 'PAY2026100001', 1, 2, 2, 216.00, 'WECHAT', 'SUCCESS', 'MOCK_WECHAT', '2026-10-06 20:15:10', '李娜', NULL, '2026-10-06 20:15:00', 0.00, '线上模拟支付', '2026-10-06 20:14:30', '2026-10-06 20:15:10'),
 (2, 'PAY2026100002', 2, 4, 3, 100.00, 'CASH', 'SUCCESS', 'CASH', NULL, '王强', 2, '2026-10-10 10:05:00', 0.00, '前台部分缴费', '2026-10-10 10:05:00', '2026-10-10 10:05:00'),
 (3, 'PAY2026110003', 6, 1, 1, 161.10, 'WECHAT', 'SUCCESS', 'MOCK_WECHAT', '2026-11-05 09:30:20', '张伟', NULL, '2026-11-05 09:30:00', 0.00, '线上模拟支付', '2026-11-05 09:29:40', '2026-11-05 09:30:20'),
 (4, 'PAY2026110004', 9, 4, 3, 80.00, 'CASH', 'SUCCESS', 'CASH', NULL, '王强', 3, '2026-12-22 09:40:00', 0.00, '停车费现金收款', '2026-11-12 15:20:00', '2026-11-12 15:20:00'),
 (5, 'PAY2026110005', 11, 6, 5, 98.00, 'WECHAT', 'SUCCESS', 'MOCK_WECHAT', '2026-11-20 21:00:15', '刘洋', NULL, '2026-11-20 21:00:00', 0.00, '部分缴费', '2026-11-20 20:59:30', '2026-11-20 21:00:15'),
 (6, 'PAY2026120006', 12, 1, 1, 50.00, 'WECHAT', 'PENDING', 'MOCK_WECHAT', NULL, '张伟', NULL, NULL, 0.00, '待支付（模拟支付未回调）', '2026-12-20 19:00:00', '2026-12-20 19:00:00');

INSERT INTO receipt (id, receipt_no, payment_no, bill_id, owner_name, house_no, fee_item_name, period, amount, amount_cn, pay_method, payee, pay_time, print_count, last_print_at, last_print_by, last_print_name, created_at) VALUES
 (1, 'RCP2026100001', 'PAY2026100001', 1, '李娜', 'YGHY-001-102', '物业费', '2026-10', 216.00, '贰佰壹拾陆元整', 'WECHAT', '微信支付', '2026-10-06 20:15:00', 0, NULL, NULL, NULL, '2026-10-06 20:15:10'),
 (2, 'RCP2026100002', 'PAY2026100002', 2, '王强', 'YGHY-002-101', '物业费', '2026-10', 100.00, '壹佰元整', 'CASH', '王敏', '2026-10-10 10:05:00', 1, '2026-10-10 10:06:00', 2, '王敏', '2026-10-10 10:05:00'),
 (3, 'RCP2026110003', 'PAY2026110003', 6, '张伟', 'YGHY-001-101', '物业费', '2026-11', 161.10, '壹佰陆拾壹元壹角整', 'WECHAT', '微信支付', '2026-11-05 09:30:00', 0, NULL, NULL, NULL, '2026-11-05 09:30:20'),
 (4, 'RCP2026110004', 'PAY2026110004', 9, '王强', 'YGHY-002-101', '停车费', '2026-11', 80.00, '捌拾元整', 'CASH', '赵丽', '2026-12-22 09:40:00', 0, NULL, NULL, NULL, '2026-11-12 15:20:00'),
 (5, 'RCP2026110005', 'PAY2026110005', 11, '刘洋', 'YGHY-002-301', '物业费', '2026-11', 98.00, '玖拾捌元整', 'WECHAT', '微信支付', '2026-11-20 21:00:00', 0, NULL, NULL, NULL, '2026-11-20 21:00:15');

-- ---------------- 报修工单 ----------------
INSERT INTO repair_order (id, order_no, house_id, owner_id, repair_type, description, urgency, contact_name, contact_phone, expect_time, images, status, assignee_id, assignee_name, dispatch_remark, reject_reason, finish_time, total_fee, fee_confirmed, bill_id, rating, accept_comment, source, created_at, updated_at, deleted) VALUES
 (1, 'R2026120001', 1, 1, 'WATER_ELECTRIC', '厨房下水管道漏水，地面积水严重，请尽快上门处理', 'URGENT', '张伟', '13800000001', '2026-12-22 18:00:00', NULL, 'PENDING', NULL, NULL, NULL, NULL, NULL, 0.00, 0, NULL, NULL, NULL, 'MINI', '2026-12-22 08:10:00', '2026-12-22 08:10:00', 0),
 (2, 'R2026120002', 2, 2, 'DOOR_WINDOW', '卧室窗户关闭不严，冬天漏风', 'NORMAL', '李娜', '13800000002', '2026-12-23 10:00:00', NULL, 'ASSIGNED', 4, '孙师傅', '请携带密封条上门', NULL, NULL, 0.00, 0, NULL, NULL, NULL, 'MINI', '2026-12-21 10:00:00', '2026-12-21 11:00:00', 0),
 (3, 'R2026120003', 4, 3, 'ELEVATOR', '2栋1单元电梯运行时有明显异响，业主担心安全', 'URGENT', '王强', '13800000003', '2026-12-20 12:00:00', NULL, 'PROCESSING', 4, '孙师傅', '紧急工单，已同步物业经理', NULL, NULL, 0.00, 0, NULL, NULL, NULL, 'MINI', '2026-12-20 09:00:00', '2026-12-20 10:20:00', 0),
 (4, 'R2026120004', 3, 4, 'PUBLIC_AREA', '单元门门禁刷卡失灵，业主无法正常进入', 'NORMAL', '陈静', '13800000004', '2026-12-19 15:00:00', NULL, 'PENDING_ACCEPT', 5, '周师傅', '属于物业维修范围，已派单', NULL, '2026-12-19 16:30:00', 200.00, 0, NULL, NULL, NULL, 'MINI', '2026-12-18 14:00:00', '2026-12-19 16:30:00', 0),
 (5, 'R2026120005', 6, 5, 'OTHER', '卫生间排气扇不转，需要更换', 'NORMAL', '刘洋', '13800000005', '2026-12-13 09:00:00', NULL, 'COMPLETED', 4, '孙师傅', NULL, NULL, '2026-12-14 11:00:00', 150.00, 1, 19, 5, '师傅上门很及时，维修效果满意', 'MINI', '2026-12-12 20:00:00', '2026-12-15 17:00:00', 0),
 (6, 'R2026120006', 1, 1, 'WATER_ELECTRIC', '阳台水龙头漏水', 'NORMAL', '张伟', '13800000001', '2026-12-11 10:00:00', NULL, 'PROCESSING', 5, '周师傅', NULL, NULL, '2026-12-14 18:00:00', 80.00, 0, NULL, 2, '维修后仍有渗水，请重新处理', 'MINI', '2026-12-10 09:30:00', '2026-12-15 09:00:00', 0);

INSERT INTO repair_order_log (order_id, from_status, to_status, action, operator_id, operator_name, remark, images, created_at) VALUES
 (1, NULL, 'PENDING', 'SUBMIT', 6, '张伟', '业主提交报修', NULL, '2026-12-22 08:10:00'),
 (2, NULL, 'PENDING', 'SUBMIT', 7, '李娜', '业主提交报修', NULL, '2026-12-21 10:00:00'),
 (2, 'PENDING', 'ASSIGNED', 'ASSIGN', 3, '赵丽', '请携带密封条上门', NULL, '2026-12-21 11:00:00'),
 (3, NULL, 'PENDING', 'SUBMIT', 8, '王强', '业主提交报修', NULL, '2026-12-20 09:00:00'),
 (3, 'PENDING', 'ASSIGNED', 'ASSIGN', 3, '赵丽', '紧急工单，已同步物业经理', NULL, '2026-12-20 09:20:00'),
 (3, 'ASSIGNED', 'ACCEPTED', 'ACCEPT', 4, '孙师傅', '已接单，正在赶往现场', NULL, '2026-12-20 09:40:00'),
 (3, 'ACCEPTED', 'PROCESSING', 'START', 4, '孙师傅', '开始排查电梯异响', NULL, '2026-12-20 10:20:00'),
 (4, NULL, 'PENDING', 'SUBMIT', NULL, '陈静', '业主提交报修', NULL, '2026-12-18 14:00:00'),
 (4, 'PENDING', 'ASSIGNED', 'ASSIGN', 3, '赵丽', '属于物业维修范围，已派单', NULL, '2026-12-18 15:00:00'),
 (4, 'ASSIGNED', 'ACCEPTED', 'ACCEPT', 5, '周师傅', '已接单', NULL, '2026-12-18 15:30:00'),
 (4, 'ACCEPTED', 'PROCESSING', 'START', 5, '周师傅', '开始处理', NULL, '2026-12-19 09:00:00'),
 (4, 'PROCESSING', 'PENDING_ACCEPT', 'FINISH', 5, '周师傅', '已更换门禁读卡器，请业主验收', NULL, '2026-12-19 16:30:00'),
 (5, NULL, 'PENDING', 'SUBMIT', NULL, '刘洋', '业主提交报修', NULL, '2026-12-12 20:00:00'),
 (5, 'PENDING', 'ASSIGNED', 'ASSIGN', 3, '赵丽', '派单给孙师傅', NULL, '2026-12-13 08:30:00'),
 (5, 'ASSIGNED', 'ACCEPTED', 'ACCEPT', 4, '孙师傅', '已接单', NULL, '2026-12-13 09:00:00'),
 (5, 'ACCEPTED', 'PROCESSING', 'START', 4, '孙师傅', '开始更换排气扇', NULL, '2026-12-13 10:00:00'),
 (5, 'PROCESSING', 'PENDING_ACCEPT', 'FINISH', 4, '孙师傅', '已更换全新排气扇', NULL, '2026-12-14 11:00:00'),
 (5, 'PENDING_ACCEPT', 'COMPLETED', 'PASS', NULL, '刘洋', '师傅上门很及时，维修效果满意', NULL, '2026-12-14 19:00:00'),
 (5, 'COMPLETED', 'COMPLETED', 'CONFIRM_FEE', 2, '王敏', '费用确认并归集到账单 B2026120019', NULL, '2026-12-15 17:00:00'),
 (6, NULL, 'PENDING', 'SUBMIT', 6, '张伟', '业主提交报修', NULL, '2026-12-10 09:30:00'),
 (6, 'PENDING', 'ASSIGNED', 'ASSIGN', 3, '赵丽', '派单给周师傅', NULL, '2026-12-10 10:00:00'),
 (6, 'ASSIGNED', 'ACCEPTED', 'ACCEPT', 5, '周师傅', '已接单', NULL, '2026-12-10 10:30:00'),
 (6, 'ACCEPTED', 'PROCESSING', 'START', 5, '周师傅', '开始处理', NULL, '2026-12-10 14:00:00'),
 (6, 'PROCESSING', 'PENDING_ACCEPT', 'FINISH', 5, '周师傅', '已更换水龙头阀芯', NULL, '2026-12-14 18:00:00'),
 (6, 'PENDING_ACCEPT', 'PROCESSING', 'REJECT_ACCEPT', 6, '张伟', '维修后仍有渗水，请重新处理', NULL, '2026-12-15 09:00:00');

INSERT INTO repair_fee (order_id, material_fee, labor_fee, other_fee, total_fee, item_desc, confirmed, confirm_by, confirm_name, confirm_at, created_at) VALUES
 (4, 120.00, 80.00, 0.00, 200.00, '门禁读卡器 1 个 120 元，上门人工 80 元', 0, NULL, NULL, NULL, '2026-12-19 16:30:00'),
 (5, 100.00, 50.00, 0.00, 150.00, '排气扇 1 台 100 元，人工 50 元', 1, 2, '王敏', '2026-12-15 17:00:00', '2026-12-14 11:00:00'),
 (6, 50.00, 30.00, 0.00, 80.00, '水龙头阀芯 30 元，人工 50 元', 0, NULL, NULL, NULL, '2026-12-14 18:00:00');

-- ---------------- 站内通知 ----------------
INSERT INTO notice (receiver_id, title, content, type, biz_id, read_flag, created_at) VALUES
 (6, '工单已提交', '您的报修工单 R2026120001 已提交，客服会尽快受理。', 'ORDER_SUBMITTED', 1, 0, '2026-12-22 08:10:00'),
 (1, '紧急工单待受理', '业主张伟提交紧急报修工单 R2026120001（厨房下水管道漏水），请优先处理。', 'URGENT_ORDER', 1, 0, '2026-12-22 08:10:00'),
 (4, '新工单派单提醒', '工单 R2026120002 已派单给您，请及时接单。', 'ORDER_ASSIGNED', 2, 0, '2026-12-21 11:00:00'),
 (7, '账单生成提醒', '您 2026-12 账期账单已生成，请在 2027-01-15 前完成缴费。', 'BILL_GENERATED', 13, 0, '2026-12-01 02:00:00'),
 (6, '工单待验收', '工单 R2026120006 维修完成，请及时验收。', 'ORDER_PENDING_ACCEPT', 6, 1, '2026-12-14 18:00:00'),
 (6, '缴费成功', '账单 B2026110006 已缴费成功，金额 161.10 元，收据编号 RCP2026110003。', 'PAYMENT_SUCCESS', 6, 1, '2026-11-05 09:30:20');

-- ---------------- 车位（一户一车位） ----------------
INSERT INTO parking_space (id, community_id, house_id, owner_id, space_no, parking_type, monthly_fee, status, remark, created_at, updated_at, deleted) VALUES
 (1, 1, 1, 1, 'P-A-101', 'GROUND', 80.00, 'IN_USE', '1栋1单元101 地面固定车位', '2026-01-01 09:00:00', '2026-01-01 09:00:00', 0),
 (2, 1, 2, 2, 'P-A-102', 'GROUND', 80.00, 'IN_USE', '1栋1单元102 地面固定车位', '2026-01-01 09:00:00', '2026-01-01 09:00:00', 0),
 (3, 1, 3, 3, 'P-A-201', 'UNDERGROUND', 120.00, 'IN_USE', '1栋2单元201 地下车位', '2026-01-01 09:00:00', '2026-01-01 09:00:00', 0),
 (4, 1, 4, 4, 'P-B-101', 'GROUND', 80.00, 'IN_USE', '2栋1单元101 地面固定车位', '2026-01-01 09:00:00', '2026-01-01 09:00:00', 0),
 (5, 1, 5, NULL, 'P-B-102', 'GROUND', 80.00, 'IDLE', '2栋1单元102 空置房车位', '2026-01-01 09:00:00', '2026-01-01 09:00:00', 0),
 (6, 1, 6, 5, 'P-B-301', 'UNDERGROUND', 120.00, 'IN_USE', '2栋2单元301 地下车位', '2026-01-01 09:00:00', '2026-01-01 09:00:00', 0);

UPDATE house h JOIN parking_space p ON p.house_id = h.id SET h.parking_no = p.space_no;
