# AGENTS.md - 蓝石供应链项目指南

## 项目结构
- `lans-scm/`：Java 后端（Spring Boot）。
- `lans-scm-web/`：Web 端（Vue 3 + Vite）。
- `xcx-lans/`：微信小程序端（uni-app）。

## 核心约束
1. **统一返回格式**：所有后端接口必须返回 `com.lans.scm.util.Result`（包含 code / data / msg），禁止自定义裸 JSON。
2. **数据源单一**：后端是唯一数据源。改接口时，必须检查 Web 端和小程序端是否有调用。
3. **包管理器**：Web 端只能用 `pnpm`，严禁使用 `npm` 或 `yarn`。

## 开发注意
- 小程序端直连后端 3000 端口，无 `/api` 前缀；Web 端有 `/api` 代理。
- `lans-scm-web/build/` 是源码，绝不能加入 `.gitignore`；`unpackage/` 和 `target/` 是产物，绝不能提交。