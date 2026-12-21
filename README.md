# lans-scm 蓝石供应链管理系统

lans-scm 是一个供应链（SCM）管理系统，包含后端服务、Web 管理端和微信小程序端三部分，覆盖询价、下单、采购、配送、入库、出库、盘点、对账等业务环节。

## 项目结构

```
lans-scm
├── lans-scm/          # 后端服务（Spring Boot）
│   └── scm/           # Maven 工程：com.lans:scm
├── lans-scm-web/      # Web 管理端（Vue 3 + Vite + TypeScript）
└── xcx-lans/          # 微信小程序端（uni-app）
```

## 技术栈

| 模块 | 技术 |
| --- | --- |
| 后端 `lans-scm/scm` | Spring Boot 3.2.5、Java 17、MyBatis-Plus 3.5.5、MySQL、Thymeleaf、Lombok、Maven |
| Web 管理端 `lans-scm-web` | Vue 3、Vite、TypeScript、Tailwind CSS、pnpm（Node 18.18+ / 20.9+ / 21.1+） |
| 小程序端 `xcx-lans` | uni-app、Vue、mp-html、@escook/request-miniprogram |

## 快速开始

### 后端（lans-scm/scm）

前置要求：JDK 17、Maven（或使用内置 `mvnw`）、MySQL。

```bash
cd lans-scm/scm
# 配置数据库连接（application.yml 中的数据源）
./mvnw spring-boot:run
```

### Web 管理端（lans-scm-web）

前置要求：Node.js、pnpm >= 8.6.10。

```bash
cd lans-scm-web
pnpm install
pnpm dev          # 本地开发
pnpm build        # 生产构建
pnpm build:staging # 预发布构建
```

### 小程序端（xcx-lans）

使用 HBuilderX 打开 `xcx-lans` 目录，或通过微信开发者工具导入编译产物进行预览与发布。

## 核心业务流程

- **门店单据链路**：档口单据 → 厨师长审核/合单 → 门店单据 → 采购分配供应商/合单 → 采购单据 → 合单 → 配送单
- **入库链路**：门店验收单 → 入库单 → 库存/流水（日配出库单回写库存流水并同步电子秤）
- **其他单据**：领料单、门店退货单、盘点单均会生成对应的出库/库存流水
- **询价链路**：询价单创建 → 更新采购员采购清单 → 评标/发布 → 更新总部供应商供货清单 → 更新配送中心供货清单
- **对账**：经过电子秤回传的单据方可对账，涉及总部供应商（未走电子秤）的单据不参与对账

> 更多业务细则（单位换算、报表指标、特殊账号与机构关系等）见 `lans-scm/scm/readme.txt`。

## 说明

- 报表指标定义：交付率 = 实收量 / 订货量，履约率 = 实收金额 / 订货金额
- 单位约定：验收单位 = 财务单位 = 最小单位；订货单位为大单位，按订货单位出入库时需按比例换算

## License

本项目为私有业务项目，未声明开源许可证。
