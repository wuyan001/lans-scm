# 畅捷通企业自建应用与 LANS 同步契约

生产根地址为 `https://openapi.chanjet.com`。本地验收脚本单独启用 `hyc.sync.real.allow-test-base-url` 并连接回环地址。运行时 8 份样本是合成的协议回放，不能用来证明某个真实账套已授权。

## 鉴权和消息

鉴权请求头含 `appKey`、`appSecret`、`Content-Type: application/json`。业务请求额外带 `openToken`。不要在反向代理、HTTP 调试或异常日志里记录凭据、查询串和响应体。

| 操作 | 请求与成功条件 |
| --- | --- |
| 换票 | `POST /v1/common/auth/selfBuiltApp/generateToken` 发送 `certificate`，高安全级别再传 `appTicket`。要求 `result=true`，读取 `value` 内的 `accessToken, expiresIn, refreshToken, refreshExpiresIn, orgId, userId` |
| 刷新 | `GET /auth/v2/refreshToken?grantType=refresh_token&refreshToken=…`，值做 URL 编码。要求 `code="200"`，读取 `result` 内的 `access_token, expires_in, refresh_token, refresh_expires_in`。签发新刷新令牌后同时轮换两枚令牌 |
| 请求重推 | 管理端 `POST /hyc/config/resend-ticket` 调用 `POST /auth/appTicket/resend`。收到应答后仍需等候实际回调 |
| 接收消息 | 匿名 `POST /integration/chanjet/ticket`，最大 64 KiB。Base64 解码 `encryptMsg`，按配置的 16 字节消息密钥使用 AES/ECB/PKCS5Padding 解密 UTF-8 JSON。核对同一配置的 appKey。若多份配置同时匹配则拒绝写入。APP_TEST 直接确认，APP_TICKET 读取 `id`、毫秒时间 `time` 和 `bizContent.appTicket`。同 ID 或时间未前进时不覆盖。成功返回 `{"result":"success"}` |
| 地址验证 | 将平台校验文件放在 `hyc.sync.callback.check-file-dir`，仅公开 `GET /CHANJET_CHECK*.txt` |

高安全级别选 TICKET。CERTIFICATE 用于允许单独使用软证书的应用。STATIC 使用预配 openToken。AUTO 在有证书及消息密钥时选择 TICKET，仅有证书时选择 CERTIFICATE，否则可用预配令牌。管理接口要求当前租户的系统或企业管理员。配置中的空白密码保留原值，清除可选凭据需显式传 clearCertificate、clearEncryptKey 或 clearOpenToken。变更应用后重填凭据并重新收票。

`GET /hyc/auth/status` 只提供状态和时间。每租户的授权由 appKey 和 credentialVersion 约束。平台返回完整身份后，唯一键 (appKey, orgId, userId) 阻止多个租户独立保存同一授权。短租约通过 lockOwner、lockUntil、tokenVersion 协调，HTTP 期间无数据库行锁。刷新前消耗旧刷新令牌，超时后通过换票恢复。4041 只清除本次换票使用的票据。4047、4048 分别检查出口 IP 和白名单配置。临时测试凭据不回写授权表。

## 只读业务

下表路径均加前缀 `/accounting/openapi/cc`。POST 分页响应要求 `success` 为 true 或字符串 true，非空的 `code`、`errCode`、`errorCode` 均须为 `openapi.e0000`（忽略大小写）或 `000000`。后者见[查询商品列表](https://open.chanjet.com/md/docs/file/apiFile/zplus/zjjcda/sp?id=30796)和[查询仓库列表](https://open.chanjet.com/md/docs/file/apiFile/zplus/zjjcda/ck?id=32541)的响应示例。必须存在数组 `data.rows`，按 `data.totalPage` 翻页，缺失时依据满页判断。当前 REAL 模式采用全量分页兜底，水位仅在该域成功后更新。精确重试只请求第一页，并再次按编码相等过滤。

| 接口 | 约束 |
| --- | --- |
| GET /book/findByEnterpriseId | queryType=BINDING_TO_THIRD_PLATFORM，根数组中匹配 tenant.id。只用于辅助诊断 |
| POST /product/list/{bookid} | pageNo、pageSize ≤ 20、可选 code。读取 baseUomId.uomName，按 isSalable、isPurchasable、isMadeBySelf、isConsumedByProd 推导用途，空用途拒绝。保存 lotCtrlEnabled |
| POST /party/custvendor/query/{bookid} | pageNo、pageSize=500、可选 code。partyRoleTypeId 供应商为 [100101,100400]，客户为 [100001,100400]。statusEnum 可仅有 label |
| POST /warehouse/list/{bookid} | pageNo、pageSize=20、isQueryShippingWarehouse=true、可选 code。联系人可空，缺分类使用“未分类”，仍须匹配有效的本租户部门 |
| POST /salesorder/list/{bookid} | page、pageSize=20、redBlueFlagEnum.value=BLUE、可选 voucherCode。EFFECTIVE 可执行。取 voucherDetailList 的 productCode、transQty、transUomName、netPriceWithTax、netAmountWithTax，单仓一致才可推导表头仓库 |
| GET /salesorder/query/{id}/{bookid} | 按需从 data.orderItems 补来源明细 ID。保留 order_item_sale.hycOrderDetailId，经 saleItemId 关联出库行。重复商品缺少可靠关联时阻止导入 |

`POST /hyc/config/test` 按 CONFIG、TOKEN、BOOK、PROBE 诊断。商品只读探针固定 pageNo=1、pageSize=1。账套列表不可用时仍执行探针，结果同时给出 bookVerified、stage、errorCode、hint 和 tokenMode。

## 出库与恢复

REAL 写入默认关闭。显式启用 syncSaleOutbound 并设置 outboundEnabledFrom 后，按单据日期检查起点，要求来源订单已全部出库并来自当前 REAL 账套。仅支持普通销售、蓝字、不开票、无折扣、单仓且有可靠来源明细的场景。上线前需核实税率和交易单位。FAKE 使用独立的 `FAKE:` 幂等键。

- `POST /salesstockout/add/{bookid}` 发送 bookid、bizDate、code、bizTypeId、redBlueFlagEnum、noteTypeEnum、soldToCustCode、billToCustCode、warehouseCode、refVoucherId 和 detailList。明细含 productCode、warehouseCode、transQty、transUomName、price、amount、listPrice、discount、taxPct 和来源明细关联。序列号数量须匹配，缺批号的批次商品阻止发送。
- PROCESSING 使用独立 claimToken。进入 SENDING 前冻结官方 JSON、SHA-256、目标账套与发送时间。成功必须取得 data.id，真实单号未知时留空。明确拒绝或预检失败进入 FAILED。超时、5xx、不可读响应、无 ID 或超期 SENDING 均进入 VERIFY_REQUIRED。禁止自动和手工重推。
- `POST /hyc/outbound/verify` 传 externalKey 和 action。CHECK 仅查询 `POST /salesstockout/list/{bookid}`，按 voucherCode 数组查询，无结果再查 voucherExternalCode。CONFIRM_CREATED 会重新查询并校验单号、ID、客户、日期、来源和各行数量金额。查无结果不能证明未创建。只有管理员另行核实后才可提交 CONFIRM_ABSENT 和核实说明 note，状态转为可重试的 FAILED。
