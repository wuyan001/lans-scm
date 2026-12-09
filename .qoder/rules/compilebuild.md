---
trigger: always_on
---
## 编译与测试确认规则（强制）

凡涉及前端、后端、小程序等模块，需要执行命令进行**编译、构建、打包、测试**时，**必须先向用户说明并等待明确确认**，未经确认严禁自行执行。

### 触发命令示例
- 前端：`npm run build`、`npm run test`、`pnpm build`、`yarn test`、`vitest`、`jest`
- 后端：`mvn compile`、`mvn package`、`mvn test`、`gradle build`、`gradle test`
- 小程序：微信开发者工具 CLI 构建、`miniprogram-ci` 上传/预览、uni-app / Taro 的 `build`/`test`

### 执行前必须说明
1. 完整命令
2. 目标模块（前端/后端/小程序）
3. 执行目的（编译/测试/打包）
4. 预计影响（产物、耗时等）

### 确认要求
- 用户明确回复“确认/可以/执行/同意”后方可执行。
- 用户未回复或回复含糊时，不得执行，继续等待。
- 执行后如实反馈结果。

### 例外
- lint 等静态检查、只读查看命令无需确认（若用户另有要求则从其要求）。