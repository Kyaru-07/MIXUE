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

-- 空库版本：只建 10 张表，不含任何种子数据（供空库首次启动演示）
