package com.lans.scm.hycsync.auth;

import java.util.Locale;
import java.util.Map;

/** Operator-facing hints for the authentication failure codes surfaced by the connection test. */
public final class HycAuthErrors {
    private HycAuthErrors() {
    }

    private static final Map<String, String> HINTS = Map.ofEntries(
            Map.entry("TICKET_MISSING", "尚未收到畅捷通推送的 appTicket。请在开放平台自建应用的“消息订阅”中配置消息密钥与消息接收地址 "
                    + "(POST /integration/chanjet/ticket)，并确认公网可达；平台约每 10 分钟推送一次，也可点击“重推 appTicket”。"),
            Map.entry("TICKET_EXPIRED", "最近收到的 appTicket 已超过 30 分钟有效期。请检查消息接收地址是否仍可从公网访问，或点击“重推 appTicket”。"),
            Map.entry("AUTH_4041", "appTicket 缺失或已失效（4041）。请核对应用的 Token 安全级别、消息密钥与消息接收地址，然后重推 appTicket。"),
            Map.entry("AUTH_4047", "当前服务器公网出口 IP 未命中应用的 IP 白名单（4047）。请在开放平台补充出口 IP。"),
            Map.entry("AUTH_4048", "应用的 IP 白名单为空（4048）。请在开放平台配置服务器出口 IP。"),
            Map.entry("AUTH_14002", "刷新请求过快（14002）。请检查是否有多个实例并发换票，稍后重试。"),
            Map.entry("AUTH_50111", "当前应用或 Token 缺少指定接口调用权限（50111）。请在开放平台为应用开通对应接口权限。"),
            Map.entry("AUTH_50112", "appKey 与 Token 不匹配（50112）。请核对 appKey/appSecret 与授权关系。"),
            Map.entry("AUTH_HTTP_404", "鉴权接口路径或网关地址异常（HTTP 404）。请检查 BaseURL 是否为 https://openapi.chanjet.com。"),
            Map.entry("AUTH_BUSY", "另一个实例正在换票，请稍后重试。"),
            Map.entry("AUTH_CONFIG_INVALID", "鉴权配置不完整：请按所选 Token 模式补全软证书 / 消息密钥 / 静态 Token。"),
            Map.entry("CRYPTO_KEY_MISSING", "服务器未配置凭据加密主密钥 (hyc.sync.secret.master-key 或 HYC_CRYPTO_KEY)。"),
            Map.entry("HYC_ERROR_000000", "商品查询返回 000000，但 success 缺失或不为 true。请核对接口响应中的成功标识。"),
            Map.entry("BUSINESS_PROBE_FAILED", "鉴权已通过，但目标账套的业务探针失败。请核对账套 ID、接口权限与跨账套可用范围。"),
            Map.entry("BOOK_NOT_FOUND", "账套列表中未包含目标账套。该结果仅作诊断：请核对账套 ID，或确认第三方平台绑定关系。"),
            Map.entry("BASE_URL_NOT_ALLOWED", "REAL 模式仅允许 https://openapi.chanjet.com；测试环境需显式开启 hyc.sync.real.allow-test-base-url。")
    );

    public static String hintFor(String code) {
        if (code == null) {
            return null;
        }
        String upper = code.toUpperCase(Locale.ROOT);
        String exact = HINTS.get(upper);
        if (exact != null) {
            return exact;
        }
        if (upper.startsWith("AUTH_")) {
            String numeric = upper.substring(5);
            if (numeric.matches("\\d+")) {
                return "畅捷通鉴权返回错误码 " + numeric + "，请对照开放平台错误码说明核对应用配置。";
            }
        }
        if (upper.startsWith("HYC_ERROR_")) {
            return "畅捷通业务接口返回错误，请对照开放平台错误码说明核对账套权限与参数。";
        }
        return null;
    }
}
