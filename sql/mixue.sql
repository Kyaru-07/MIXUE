-- 蜜雪冰城企业管理系统 建库脚本（MySQL 8.x）
-- 密码规则：password = SHA256(salt + 明文)，16进制小写；所有种子账号明文均为 123456
-- 首次部署直接执行：mysql -h <host> -u <user> -p < sql/mixue.sql
-- 已有库升级到本版本（不想重建时）：
--   ALTER TABLE stock_log ADD COLUMN supplier_id INT NULL COMMENT '入库时对应的供应商，仅 type=IN 时填写', ADD KEY idx_supplier (supplier_id);

CREATE DATABASE IF NOT EXISTS mixue DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE mixue;

DROP TABLE IF EXISTS user_leave_record;
DROP TABLE IF EXISTS recipe;
DROP TABLE IF EXISTS supplier;
DROP TABLE IF EXISTS stock_log;
DROP TABLE IF EXISTS sale;
DROP TABLE IF EXISTS product;
DROP TABLE IF EXISTS stock;
DROP TABLE IF EXISTS material;
DROP TABLE IF EXISTS sys_user;
DROP TABLE IF EXISTS store;

CREATE TABLE store (
  id      INT PRIMARY KEY AUTO_INCREMENT,
  code    VARCHAR(20)  NOT NULL UNIQUE,
  name    VARCHAR(50)  NOT NULL,
  region  VARCHAR(30)  NOT NULL,
  address VARCHAR(120),
  phone   VARCHAR(20),
  status  TINYINT NOT NULL DEFAULT 1,
  KEY idx_region (region)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE sys_user (
  id              INT PRIMARY KEY AUTO_INCREMENT,
  username        VARCHAR(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL UNIQUE,
  password        CHAR(64)    NOT NULL,
  salt            CHAR(16)    NOT NULL,
  real_name       VARCHAR(30) NOT NULL,
  phone           VARCHAR(20),
  role            ENUM('BOSS','HR','REGION','PURCHASE','STORE') NOT NULL,
  store_id        INT NULL,
  region          VARCHAR(30) NULL,
  status          TINYINT NOT NULL DEFAULT 1,
  leave_time      DATETIME NULL COMMENT '当前离职时间（status=0 时记录，复职后清空）',
  must_change_pwd TINYINT NOT NULL DEFAULT 0,
  created_at      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_store (store_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE user_leave_record (
  id             INT PRIMARY KEY AUTO_INCREMENT,
  user_id        INT NOT NULL,
  username       VARCHAR(30) NOT NULL COMMENT '离职时的用户名快照',
  real_name      VARCHAR(30) NOT NULL COMMENT '离职时的姓名快照',
  role           VARCHAR(20) NOT NULL,
  store_id       INT NULL,
  region         VARCHAR(30) NULL,
  leave_time     DATETIME NOT NULL COMMENT '离职时间',
  reinstate_time DATETIME NULL COMMENT '复职时间，NULL 表示至今未复职',
  operator_id    INT NULL COMMENT '经办人 id',
  operator_name  VARCHAR(30) NULL COMMENT '经办人姓名快照',
  remark         VARCHAR(100) NULL,
  KEY idx_user (user_id, leave_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='员工离职/复职记录';

CREATE TABLE material (
  id         INT PRIMARY KEY AUTO_INCREMENT,
  name       VARCHAR(50) NOT NULL UNIQUE,
  unit       VARCHAR(10) NOT NULL,
  unit_price DECIMAL(10,2) NOT NULL DEFAULT 0,
  warn_qty   DECIMAL(10,2) NOT NULL DEFAULT 0,
  status     TINYINT NOT NULL DEFAULT 1
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE stock (
  id          INT PRIMARY KEY AUTO_INCREMENT,
  store_id    INT NOT NULL,
  material_id INT NOT NULL,
  qty         DECIMAL(10,2) NOT NULL DEFAULT 0,
  UNIQUE KEY uk_store_material (store_id, material_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE product (
  id     INT PRIMARY KEY AUTO_INCREMENT,
  name   VARCHAR(50) NOT NULL UNIQUE,
  price  DECIMAL(10,2) NOT NULL,
  status TINYINT NOT NULL DEFAULT 1
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 商品配方：1 份商品消耗多少原料（出品时按配方自动扣库存）
CREATE TABLE recipe (
  id           INT PRIMARY KEY AUTO_INCREMENT,
  product_id   INT NOT NULL,
  material_id  INT NOT NULL,
  qty_per_unit DECIMAL(10,2) NOT NULL,
  UNIQUE KEY uk_product_material (product_id, material_id),
  KEY idx_material (material_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE sale (
  id         INT PRIMARY KEY AUTO_INCREMENT,
  store_id   INT NOT NULL,
  product_id INT NOT NULL,
  qty        INT NOT NULL,
  amount     DECIMAL(10,2) NOT NULL,
  staff_id   INT NOT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_store_time (store_id, created_at),
  KEY idx_staff (staff_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE stock_log (
  id          INT PRIMARY KEY AUTO_INCREMENT,
  store_id    INT NOT NULL,
  material_id INT NOT NULL,
  change_qty  DECIMAL(10,2) NOT NULL,
  type        ENUM('IN','OUT','ADJUST') NOT NULL,
  supplier_id INT NULL COMMENT '入库时对应的供应商，仅 type=IN 时填写',
  ref_id      INT NULL,
  operator_id INT NOT NULL,
  remark      VARCHAR(100),
  created_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_store_time (store_id, created_at),
  KEY idx_supplier (supplier_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 供应商档案：采购经理维护；入库时选择启用中的供应商
CREATE TABLE supplier (
  id         INT PRIMARY KEY AUTO_INCREMENT,
  name       VARCHAR(50) NOT NULL UNIQUE,
  contact    VARCHAR(30),
  phone      VARCHAR(20),
  region     VARCHAR(30),
  address    VARCHAR(100),
  status     TINYINT NOT NULL DEFAULT 1,
  remark     VARCHAR(100),
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ============ 种子数据 ============
INSERT INTO supplier (name, contact, phone, region, address, remark) VALUES
 ('华中糖业经销部','陈经理','027-66660001','华中一区','武汉市洪山区白沙洲市场 A12','糖浆、奶粉供应商'),
 ('茶语茶叶批发','李经理','027-66660002','华中一区','武汉市汉阳区茶叶市场 B3','茶叶、珍珠供应商');
INSERT INTO store (id, code, name, region, address, phone) VALUES
 (1,'ST001','武汉光谷店','华中一区','武汉市洪山区光谷步行街 1 号','027-88880001'),
 (2,'ST002','武汉街道口店','华中一区','武汉市洪山区珞喻路 10 号','027-88880002');

INSERT INTO sys_user (username,password,salt,real_name,phone,role,store_id,region,status,must_change_pwd) VALUES
 ('boss','a1f99ad624d58db3f450404ed4d08091aabd9cba9e4518413a9f3ec0f21ba739','b0b0b0b0b0b0b0b0','老板','13800000001','BOSS',NULL,NULL,1,0),
 ('hr','edc0770c87bd44f9aaa78173cb195d3cfb6414853f9e15b07b9c769907023ec1','h1h1h1h1h1h1h1h1','人事经理','13800000007','HR',NULL,NULL,1,0),
 ('purchase','10018164af8161ece282f1843734c401925c9296e20abe6b778471a45143f3f6','p1p1p1p1p1p1p1p1','采购经理','13800000008','PURCHASE',NULL,NULL,1,0),
 ('region','6a31096d7856a0f9c90f3bc52a5110a63affa9ef75d8b78408249d88b9d98c22','r1r1r1r1r1r1r1r1','华中区域经理','13800000002','REGION',NULL,'华中一区',1,0),
 ('store1','c6f5fa20759889e6f1824629e54836515018e6cac7825bf2df997ea9301b225a','s1s1s1s1s1s1s1s1','武汉光谷店长','13800000003','STORE',1,NULL,1,0),
 ('store2','6b00217be47806aaa5a718d3af66bfcbf3d7e4f1005153decee974c8cdecdd62','s2s2s2s2s2s2s2s2','武汉街道口店长','13800000004','STORE',2,NULL,1,0);

INSERT INTO material (id, name, unit, unit_price, warn_qty) VALUES
 (1,'珍珠','kg',18.00,5.00),
 (2,'茶叶','kg',60.00,3.00),
 (3,'奶粉','kg',35.00,4.00),
 (4,'糖浆','L',12.00,6.00),
 (5,'杯子','个',0.35,500.00),
 (6,'吸管','个',0.05,500.00);

INSERT INTO stock (store_id, material_id, qty) VALUES
 (1,1,20.00),(1,2,10.00),(1,3,15.00),(1,4,4.00),  -- 糖浆 4 < 预警 6，演示预警
 (1,5,2000.00),(1,6,3000.00),
 (2,1,18.00),(2,2,9.00),(2,3,12.00),(2,4,10.00),(2,5,1500.00),(2,6,2000.00);

INSERT INTO product (id, name, price) VALUES
 (1,'珍珠奶茶',8.00),
 (2,'波霸奶茶',8.00),
 (3,'柠檬水',4.00),
 (4,'圣代',6.00);

-- 配方：每份商品消耗的原料量
INSERT INTO recipe (product_id, material_id, qty_per_unit) VALUES
 (1,1,0.05),(1,2,0.01),(1,3,0.03),(1,4,0.02),(1,5,1.00),(1,6,1.00),  -- 珍珠奶茶
 (2,1,0.08),(2,2,0.01),(2,3,0.03),(2,4,0.02),(2,5,1.00),(2,6,1.00),  -- 波霸奶茶
 (3,2,0.01),(3,4,0.03),(3,5,1.00),(3,6,1.00),                         -- 柠檬水
 (4,3,0.05),(4,5,1.00);                                                -- 圣代
