-- Minimal LANS SCM base schema for isolated local real-process E2E verification.
-- Applied BEFORE lans-scm/hyc-sync/ddl/01_hyc_sync_schema.sql and 02_hyc_menu_seed.sql
-- so the real production DDL migrations are exercised end-to-end against MySQL 8.

CREATE TABLE IF NOT EXISTS enterprise (
  id INT AUTO_INCREMENT PRIMARY KEY,
  enterpriseName VARCHAR(128),
  linkman VARCHAR(64),
  mobile VARCHAR(32),
  createTime DATETIME DEFAULT CURRENT_TIMESTAMP,
  expireTime DATETIME NULL,
  account VARCHAR(64),
  password VARCHAR(128),
  uid INT DEFAULT 0,
  deptId INT DEFAULT 0,
  ps VARCHAR(255)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS dept (
  id INT AUTO_INCREMENT PRIMARY KEY,
  deleteStatus INT DEFAULT 0,
  createTime DATETIME DEFAULT CURRENT_TIMESTAMP,
  updateTime DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  dept_name VARCHAR(128),
  address VARCHAR(255),
  order_num INT DEFAULT 0,
  manager VARCHAR(64),
  phone VARCHAR(32),
  email VARCHAR(64),
  md2ZbSettleFlag TINYINT(1) DEFAULT 0,
  status INT DEFAULT 1,
  create_by VARCHAR(64),
  update_by VARCHAR(64),
  parent_id INT DEFAULT 0,
  type INT DEFAULT 0,
  enterpriseId INT NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS `user` (
  id INT AUTO_INCREMENT PRIMARY KEY,
  nickname VARCHAR(64),
  username VARCHAR(64) NOT NULL,
  password VARCHAR(128) NOT NULL,
  deleteStatus INT DEFAULT 0,
  enterpriseId INT NOT NULL,
  enabled TINYINT(1) DEFAULT 1,
  createTime DATETIME DEFAULT CURRENT_TIMESTAMP,
  updateTime DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  createBy VARCHAR(64),
  updateBy VARCHAR(64),
  mobile VARCHAR(32),
  email VARCHAR(64),
  dept_id INT NULL,
  supplierId INT NULL,
  mdId INT NULL,
  inventoryId INT NULL,
  sex INT DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS `role` (
  id INT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(64),
  tag VARCHAR(64) NOT NULL,
  remark VARCHAR(255),
  editable INT DEFAULT 1,
  createTime DATETIME DEFAULT CURRENT_TIMESTAMP,
  updateTime DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  create_by VARCHAR(64),
  update_by VARCHAR(64),
  deleteStatus INT DEFAULT 0,
  cateId INT NULL,
  deptTypes VARCHAR(64) NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS user_role (
  userId INT NOT NULL,
  roleId INT NOT NULL,
  enterpriseId INT NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS permission (
  id INT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(64),
  tag VARCHAR(64),
  remark VARCHAR(255),
  parentId INT DEFAULT 0,
  type INT DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS user_perm (
  userId INT NOT NULL,
  permId INT NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS menu (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  updateTime DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  name VARCHAR(64),
  path VARCHAR(128),
  component VARCHAR(255),
  title VARCHAR(128),
  type INT DEFAULT 1,
  icon VARCHAR(64),
  showLink TINYINT(1) DEFAULT 1,
  `rank` INT DEFAULT 0,
  deleteStatus INT DEFAULT 0,
  parent_id INT DEFAULT 0,
  activePath VARCHAR(128),
  ps VARCHAR(255),
  keepAlive TINYINT(1) DEFAULT 0,
  update_by VARCHAR(64)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS menu_role (
  menu_id BIGINT NOT NULL,
  role_id INT NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS unit (
  id INT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(64) NOT NULL,
  enterpriseId INT DEFAULT 0,
  parentId INT DEFAULT 0,
  deleteStatus INT DEFAULT 0,
  createTime DATETIME DEFAULT CURRENT_TIMESTAMP,
  updateTime DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  create_by VARCHAR(64),
  update_by VARCHAR(64),
  editable TINYINT(1) DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS goodstype (
  id INT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(128) NOT NULL,
  path VARCHAR(255),
  parentId INT DEFAULT 0,
  deleteStatus INT DEFAULT 0,
  createTime DATETIME DEFAULT CURRENT_TIMESTAMP,
  updateTime DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  create_by VARCHAR(64),
  update_by VARCHAR(64),
  enterpriseId INT NOT NULL,
  status INT DEFAULT 1
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS goods (
  id INT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(128) NOT NULL,
  code VARCHAR(64),
  jp VARCHAR(128),
  goodsTypeId INT NULL,
  goodsTypePath VARCHAR(255),
  expiration FLOAT DEFAULT 0,
  createTime DATETIME DEFAULT CURRENT_TIMESTAMP,
  updateTime DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  create_by VARCHAR(64),
  update_by VARCHAR(64),
  order_num INT DEFAULT 0,
  taxrate VARCHAR(32),
  pi VARCHAR(255),
  sm VARCHAR(255),
  materialTypes VARCHAR(64),
  daycare TINYINT(1) DEFAULT 0,
  barCode VARCHAR(64),
  spec VARCHAR(128),
  fullSpec VARCHAR(255),
  spuProduct TINYINT(1) DEFAULT 0,
  pid INT NULL,
  optionValueIds VARCHAR(255),
  workHour DECIMAL(18,4) DEFAULT 0,
  sn TINYINT(1) DEFAULT 0,
  deleteStatus INT DEFAULT 0,
  multiUnit TINYINT(1) DEFAULT 0,
  saleType INT DEFAULT 1,
  status INT DEFAULT 1,
  enterpriseId INT NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS goods_unit (
  goodId INT NOT NULL,
  unit_base_id INT NOT NULL,
  unit_id INT NOT NULL,
  ratio DECIMAL(18,4) DEFAULT 1,
  type INT DEFAULT 1
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS supplier_type (
  id INT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(128) NOT NULL,
  parentId INT DEFAULT 0,
  deleteStatus INT DEFAULT 0,
  createTime DATETIME DEFAULT CURRENT_TIMESTAMP,
  updateTime DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  create_by VARCHAR(64),
  update_by VARCHAR(64),
  status INT DEFAULT 1,
  enterpriseId INT NOT NULL,
  path VARCHAR(255)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS supplier (
  id INT AUTO_INCREMENT PRIMARY KEY,
  supplierName VARCHAR(128) NOT NULL,
  code VARCHAR(64),
  address VARCHAR(255),
  detailAddress VARCHAR(255),
  linkman VARCHAR(64),
  mobile VARCHAR(32),
  status INT DEFAULT 1,
  tag VARCHAR(64),
  level INT DEFAULT 0,
  ps VARCHAR(255),
  deleteStatus INT DEFAULT 0,
  createTime DATETIME DEFAULT CURRENT_TIMESTAMP,
  updateTime DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  create_by VARCHAR(64),
  update_by VARCHAR(64),
  account VARCHAR(64),
  password VARCHAR(128),
  enterpriseId INT NOT NULL,
  type INT DEFAULT 1,
  supplierTypeId INT DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS inventory (
  id INT AUTO_INCREMENT PRIMARY KEY,
  inventoryName VARCHAR(128) NOT NULL,
  deptId INT NOT NULL,
  mobile VARCHAR(32),
  account VARCHAR(64),
  password VARCHAR(128),
  linkman VARCHAR(64),
  enterpriseId INT NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS inventory_items (
  id INT AUTO_INCREMENT PRIMARY KEY,
  goodsId BIGINT NOT NULL,
  inventoryId INT NOT NULL,
  deptId BIGINT NOT NULL,
  supplierId INT DEFAULT 0,
  count VARCHAR(64) DEFAULT '0',
  daycare TINYINT(1) DEFAULT 0,
  updateTime DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  updateBy VARCHAR(64),
  enterpriseId INT NOT NULL,
  lastPrice VARCHAR(64) DEFAULT '0',
  costPrice VARCHAR(64) DEFAULT '0',
  yuzhi VARCHAR(64) DEFAULT '0'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS inventory_flow (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  goodsId BIGINT,
  goodsTypeId INT,
  goodsName VARCHAR(128),
  goodsSpec VARCHAR(128),
  goodsUnit VARCHAR(64),
  count VARCHAR(64),
  afterStoreCount VARCHAR(64),
  beforeStoreCount VARCHAR(64),
  beforeCostPrice VARCHAR(64),
  afterCostPrice VARCHAR(64),
  price VARCHAR(64),
  type INT,
  enterpriseId INT,
  ps VARCHAR(255),
  daycare TINYINT(1) DEFAULT 0,
  inventoryId INT,
  inventoryItemId INT,
  createTime DATETIME DEFAULT CURRENT_TIMESTAMP,
  updateBy VARCHAR(64),
  triggerSource VARCHAR(64),
  goodsCode VARCHAR(64),
  triggerOrderCode VARCHAR(64),
  inventoryName VARCHAR(128),
  itemId BIGINT,
  deptId BIGINT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS inventory_zy (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  count DECIMAL(18,4) DEFAULT 0,
  ptIds VARCHAR(255),
  ptmIds VARCHAR(255),
  createTime DATETIME DEFAULT CURRENT_TIMESTAMP,
  saleItemIds VARCHAR(255),
  yhItemIds VARCHAR(255),
  goodsId INT,
  enterpriseId INT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS customer_type (
  id INT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(128) NOT NULL,
  enterpriseId INT NOT NULL,
  path VARCHAR(255),
  parentId INT DEFAULT 0,
  createTime DATETIME DEFAULT CURRENT_TIMESTAMP,
  createBy VARCHAR(64)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS customer (
  id INT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(128) NOT NULL,
  jp VARCHAR(128),
  enterpriseId INT NOT NULL,
  ps VARCHAR(255),
  createTime DATETIME DEFAULT CURRENT_TIMESTAMP,
  createBy VARCHAR(64),
  code VARCHAR(64),
  custTypePath VARCHAR(255),
  mobile VARCHAR(32),
  linkman VARCHAR(64),
  address VARCHAR(255),
  detailAddress VARCHAR(255),
  custTypeId INT NULL,
  custAttr INT DEFAULT 1,
  deptId INT NULL,
  custAreId BIGINT NULL,
  parentId INT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS customer_settle (
  id INT AUTO_INCREMENT PRIMARY KEY,
  customerId INT NOT NULL,
  settleCustomerId INT NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS orders_sale (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  customerName VARCHAR(128),
  customerAddress VARCHAR(255),
  saleMrpCode VARCHAR(64),
  createTime DATETIME DEFAULT CURRENT_TIMESTAMP,
  deliveryDate DATE NULL,
  createBy VARCHAR(64),
  sum DECIMAL(18,4) DEFAULT 0,
  linkphone VARCHAR(32),
  saleMrpId BIGINT NULL,
  code VARCHAR(64),
  ps VARCHAR(255),
  customerId INT,
  settleCustomerId INT,
  settleCustomerName VARCHAR(128),
  mdId INT NULL,
  mdName VARCHAR(128),
  outInvTime DATETIME NULL,
  enterpriseId INT NOT NULL,
  saleToDeptId INT NULL,
  saleToDeptName VARCHAR(128),
  custTypeId INT NULL,
  count DECIMAL(18,4) DEFAULT 0,
  countBcp DECIMAL(18,4) DEFAULT 0,
  countGift DECIMAL(18,4) DEFAULT 0,
  countTotal BIGINT DEFAULT 0,
  linkman VARCHAR(64),
  fromMdOrderId BIGINT NULL,
  materialTypes VARCHAR(64),
  finalInvOutTime DATETIME NULL,
  allToChuku TINYINT(1) DEFAULT 0,
  executeState INT DEFAULT 0,
  returnCount DECIMAL(18,4) DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS order_item_sale (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  goodsName VARCHAR(128),
  ptId BIGINT NULL,
  purchaseItemId BIGINT NULL,
  inventoryZyIds VARCHAR(255),
  goodsUnit VARCHAR(64),
  outInvClosed TINYINT(1) DEFAULT 0,
  goodsSpec VARCHAR(128),
  goodsId INT,
  multiUnit TINYINT(1) DEFAULT 0,
  orderCount DECIMAL(18,4) DEFAULT 0,
  createTime DATETIME DEFAULT CURRENT_TIMESTAMP,
  outInvTotalCount DECIMAL(18,4) DEFAULT 0,
  returnCount DECIMAL(18,4) DEFAULT 0,
  mrpRequireCount DECIMAL(18,4) NULL,
  saleType INT DEFAULT 1,
  enterpriseId INT NOT NULL,
  lyCount DECIMAL(18,4) NULL,
  mdId INT NULL,
  fromOrderItemId BIGINT NULL,
  fromOrderItemIds VARCHAR(255),
  customerId INT,
  settleCustomerId INT,
  settleCustomerName VARCHAR(128),
  price DECIMAL(18,4) DEFAULT 0,
  itemSum DECIMAL(18,4) DEFAULT 0,
  orderId BIGINT NOT NULL,
  customerName VARCHAR(128),
  purchaseState VARCHAR(64),
  processState VARCHAR(64),
  materialTypes VARCHAR(64),
  sn TINYINT(1) DEFAULT 0,
  deliveryDate DATE NULL,
  tempPid BIGINT NULL,
  tempId BIGINT NULL,
  custTypeId INT NULL,
  spuId INT NULL,
  spuName VARCHAR(128)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS salemrp (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(128),
  code VARCHAR(64),
  saleOrderCount INT DEFAULT 0,
  saleOrderIds VARCHAR(255),
  ptIds VARCHAR(255),
  sgId BIGINT NULL,
  enterpriseId INT,
  createTime DATETIME DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS sale_mrp_item (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  orderId BIGINT,
  goodsId INT,
  saleItemIds VARCHAR(255),
  requireCount DECIMAL(18,4) DEFAULT 0,
  inventoryAvailableCount DECIMAL(18,4) DEFAULT 0,
  lyCount DECIMAL(18,4) DEFAULT 0,
  purchaseCount DECIMAL(18,4) DEFAULT 0,
  processCount DECIMAL(18,4) DEFAULT 0,
  outInvCount DECIMAL(18,4) DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS bom (
  id INT AUTO_INCREMENT PRIMARY KEY,
  createTime DATETIME DEFAULT CURRENT_TIMESTAMP,
  updateTime DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  goodsId BIGINT NOT NULL,
  active INT DEFAULT 1,
  description VARCHAR(255),
  enterpriseId INT NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS bom_item (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  pid INT NOT NULL,
  hasReplace TINYINT(1) DEFAULT 0,
  goodsId BIGINT NOT NULL,
  count DECIMAL(18,4) DEFAULT 1
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS pretask (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  createTime DATETIME DEFAULT CURRENT_TIMESTAMP,
  goodsId BIGINT,
  goodsName VARCHAR(128),
  unit VARCHAR(64),
  materialTypes VARCHAR(64),
  sn TINYINT(1) DEFAULT 0,
  bomSureTime VARCHAR(64),
  executeState INT DEFAULT 0,
  count DECIMAL(18,4) DEFAULT 0,
  lyCount DECIMAL(18,4) DEFAULT 0,
  orderYhIds VARCHAR(255),
  orderItemYhIds VARCHAR(255),
  mrpCount INT DEFAULT 0,
  purchasePushedCount INT DEFAULT 0,
  processPushedCount INT DEFAULT 0,
  createBy VARCHAR(64),
  plainTime DATETIME NULL,
  enterpriseId INT,
  producedCount DECIMAL(18,4) DEFAULT 0,
  zyCount DECIMAL(18,4) DEFAULT 0,
  urgentLevel INT DEFAULT 0,
  orderItemSaleIds VARCHAR(255),
  orderSaleIds VARCHAR(255),
  name VARCHAR(128),
  finalCompletionTime DATETIME NULL,
  spec VARCHAR(128),
  code VARCHAR(64),
  ptmId BIGINT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS pretaskbomitem (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  ptId BIGINT,
  ptmId BIGINT,
  goodsId INT,
  originGoodsId INT,
  replaceGroupId BIGINT,
  defaultGoodsId INT,
  taskCount DECIMAL(18,4) DEFAULT 0,
  goodsName VARCHAR(128),
  unit VARCHAR(64),
  pid BIGINT,
  spec VARCHAR(128),
  hasNodes TINYINT(1) DEFAULT 0,
  hasReplace TINYINT(1) DEFAULT 0,
  level INT DEFAULT 0,
  materialTypes VARCHAR(64),
  sn TINYINT(1) DEFAULT 0,
  bomItemIdPath VARCHAR(255),
  bomItemRatio VARCHAR(64)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS orders_purchase (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  code VARCHAR(64),
  createTime DATETIME DEFAULT CURRENT_TIMESTAMP,
  createBy VARCHAR(64),
  type INT DEFAULT 1,
  orderSaleIds VARCHAR(255),
  orderItemSaleIds VARCHAR(255),
  orderYhIds VARCHAR(255),
  orderItemYhIds VARCHAR(255),
  pids VARCHAR(255),
  relationId BIGINT NULL,
  supplierId INT NULL,
  orderReconcileId BIGINT NULL,
  payState INT DEFAULT 0,
  paidSum DECIMAL(18,4) DEFAULT 0,
  supplierName VARCHAR(128),
  inventoryName VARCHAR(128),
  inventoryId INT NULL,
  ps VARCHAR(255),
  deliveryType INT DEFAULT 0,
  linkman VARCHAR(64),
  linkphone VARCHAR(32),
  receiveAddress VARCHAR(255),
  plainTime DATETIME NULL,
  count INT DEFAULT 0,
  sum DECIMAL(18,4) DEFAULT 0,
  ysSum DECIMAL(18,4) DEFAULT 0,
  ysTime VARCHAR(64),
  ysCount INT DEFAULT 0,
  ysDeptId INT NULL,
  ptmId BIGINT NULL,
  ptId BIGINT NULL,
  ptmIds VARCHAR(255),
  ptIds VARCHAR(255),
  fromType VARCHAR(64),
  enterpriseId INT,
  allToPurchase TINYINT(1) DEFAULT 0,
  convertNextOrderTime VARCHAR(64),
  purchaseCount INT DEFAULT 0,
  allToRuku TINYINT(1) DEFAULT 0,
  rukuCount INT DEFAULT 0
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS order_item_purchase (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  goodsId INT,
  goodsName VARCHAR(128),
  unit VARCHAR(64),
  multiUnit TINYINT(1) DEFAULT 0,
  spec VARCHAR(128),
  purchaseCount DECIMAL(18,4) DEFAULT 0,
  requireCount DECIMAL(18,4) DEFAULT 0,
  zyCount DECIMAL(18,4) DEFAULT 0,
  remainCount DECIMAL(18,4) DEFAULT 0,
  enterpriseId INT,
  inventoryName VARCHAR(128),
  inventoryId INT NULL,
  ysCount DECIMAL(18,4) DEFAULT 0,
  ysPrice DECIMAL(18,4) DEFAULT 0,
  ysSum DECIMAL(18,4) DEFAULT 0,
  ysTime VARCHAR(64),
  ysType INT DEFAULT 0,
  storageTime DATETIME NULL,
  price DECIMAL(18,4) DEFAULT 0,
  pids VARCHAR(255),
  relationId BIGINT NULL,
  childrenPurchaseItemId BIGINT NULL,
  childrenYsItemId BIGINT NULL,
  childrenRukuItemId BIGINT NULL,
  orderId BIGINT,
  rkOrderId BIGINT NULL,
  priorityLevel INT DEFAULT 0,
  supplierId INT NULL,
  supplierName VARCHAR(128),
  fromTypes VARCHAR(64),
  materialTypes VARCHAR(64),
  sum DECIMAL(18,4) DEFAULT 0,
  ptmId BIGINT NULL,
  ptId BIGINT NULL,
  ptmIds VARCHAR(255),
  ptIds VARCHAR(255),
  orderItemSaleIds VARCHAR(255),
  orderSaleIds VARCHAR(255),
  orderItemSaleIdsZy VARCHAR(255),
  fromMdOrderItemIds VARCHAR(255),
  fromMdOrderItemId BIGINT NULL,
  orderYhIds VARCHAR(255),
  orderItemYhIds VARCHAR(255),
  orderItemYhIdsZy VARCHAR(255),
  type INT DEFAULT 1
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS orders_sale_outinv (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  code VARCHAR(64),
  orderSaleId BIGINT,
  orderSaleCode VARCHAR(64),
  customerId INT,
  customerName VARCHAR(128),
  settleCustomerId INT,
  settleCustomerName VARCHAR(128),
  createTime DATETIME DEFAULT CURRENT_TIMESTAMP,
  dbilldate DATE NULL,
  createBy VARCHAR(64),
  name VARCHAR(128),
  mdId INT NULL,
  count DECIMAL(18,4) DEFAULT 0,
  countTotal BIGINT DEFAULT 0,
  returnCount DECIMAL(18,4) DEFAULT 0,
  sum DECIMAL(18,4) DEFAULT 0,
  enterpriseId INT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS order_item_saleinvout (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  goodsId INT,
  goodsName VARCHAR(128),
  goodsUnit VARCHAR(64),
  goodsSpec VARCHAR(128),
  orderCount DECIMAL(18,4) DEFAULT 0,
  sum DECIMAL(18,4) DEFAULT 0,
  invOutCount DECIMAL(18,4) DEFAULT 0,
  returnCount DECIMAL(18,4) DEFAULT 0,
  inventoryId INT,
  inventoryName VARCHAR(128),
  createTime DATETIME DEFAULT CURRENT_TIMESTAMP,
  deliveryDate DATE NULL,
  inventoryCount DECIMAL(18,4) DEFAULT 0,
  price DECIMAL(18,4) DEFAULT 0,
  jyCount DECIMAL(18,4) GENERATED ALWAYS AS (inventoryCount - invOutCount) STORED,
  saleItemId BIGINT,
  orderId BIGINT,
  materialTypes VARCHAR(64),
  sn TINYINT(1) DEFAULT 0,
  serialCodes VARCHAR(255),
  serialCodeIds VARCHAR(255),
  returnSerialCodeIds VARCHAR(255),
  returnSerialCodes VARCHAR(255),
  tempPid BIGINT NULL,
  tempId BIGINT NULL,
  saleType INT DEFAULT 1
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS task_serial_product (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  taskId BIGINT,
  taskRkId BIGINT,
  goodsId BIGINT,
  orderItemSaleIds VARCHAR(255),
  orderSaleIds VARCHAR(255),
  goodsName VARCHAR(128),
  createTime DATETIME DEFAULT CURRENT_TIMESTAMP,
  serialCode VARCHAR(64),
  enterpriseId INT,
  canuse TINYINT(1) DEFAULT 1,
  inventoryId INT,
  inventoryName VARCHAR(128),
  rkCode VARCHAR(64),
  ptId BIGINT,
  outType VARCHAR(64),
  ptmId BIGINT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS task_ll_item (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  goodsName VARCHAR(128),
  unit VARCHAR(64),
  spec VARCHAR(128),
  goodsId INT,
  tid BIGINT,
  ptmId BIGINT,
  ptId BIGINT,
  sn TINYINT(1) DEFAULT 0,
  ptiId BIGINT,
  hasNodes TINYINT(1) DEFAULT 0,
  count DECIMAL(18,4) DEFAULT 0,
  needInvOutCount DECIMAL(18,4) DEFAULT 0,
  finishLlCount DECIMAL(18,4) DEFAULT 0,
  needSubmitCount DECIMAL(18,4) DEFAULT 0,
  finishLlSubCount DECIMAL(18,4) DEFAULT 0,
  lyCount DECIMAL(18,4) DEFAULT 0,
  pickRatio DECIMAL(18,4) DEFAULT 1,
  pid BIGINT,
  sourceType INT DEFAULT 0,
  enterpriseId INT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
