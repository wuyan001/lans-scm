import { computed, onMounted, reactive, ref } from "vue";
import { ElMessageBox, type FormInstance, type FormRules } from "element-plus";
import type { PaginationProps } from "@pureadmin/table";
import { http_get, http_get_array, http_get_array_page, http_post } from "@/api/system";
import { message } from "@/utils/message";

export type HycAdapterMode = "REAL" | "FAKE";
export type HycProtocol = "HTTPS" | "HTTP";
export type HycMappingType = "GOODS_USAGE" | "SUPPLIER_CLASS" | "WAREHOUSE_CLASS" | "UNIT" | "ORDER_STATUS";
export type HycSyncScope =
  | "ALL"
  | "MASTER"
  | "GOODS"
  | "SUPPLIER"
  | "WAREHOUSE"
  | "CUSTOMER"
  | "SALE_ORDER"
  | "SALE_OUTBOUND";

export interface HycConfigForm {
  id?: number;
  baseUrl: string;
  bookId: string;
  appKey: string;
  appSecret: string;
  tokenMode: "AUTO" | "TICKET" | "CERTIFICATE" | "STATIC";
  certificate: string;
  encryptKey: string;
  openToken: string;
  outboundEnabledFrom: string;
  adapterMode: HycAdapterMode;
  protocol: HycProtocol;
  timeoutMs: number;
  maxRetries: number;
  enabled: boolean;
  syncGoods: boolean;
  syncSupplier: boolean;
  syncWarehouse: boolean;
  syncCustomer: boolean;
  syncSaleOrder: boolean;
  syncSaleOutbound: boolean;
  masterCron: string;
  orderCron: string;
  outboundCron: string;
}

export interface HycConfigView extends Partial<HycConfigForm> {
  enterpriseId?: number;
  appSecretMasked?: string;
  certificateMasked?: string;
  encryptKeyMasked?: string;
  openTokenMasked?: string;
  hasAppSecret?: boolean;
  lastGoodsSyncAt?: string | null;
  lastSupplierSyncAt?: string | null;
  lastWarehouseSyncAt?: string | null;
  lastCustomerSyncAt?: string | null;
  lastOrderSyncAt?: string | null;
  lastOutboundSyncAt?: string | null;
}

interface AuthStatus {
  tokenMode: string;
  ready: boolean;
  ticketFresh: boolean;
  ticketAt?: string;
  accessTokenValid: boolean;
  refreshTokenValid: boolean;
  lastErrorCode?: string;
  configHint?: string;
  ticketCallbackPath: string;
}

export interface HycTestResult {
  stage?: string;
  tokenMode?: string;
  errorCode?: string;
  hint?: string;
  bookVerified?: boolean;
  ok: boolean;
  latencyMs: number;
  message: string;
  adapterMode?: string;
}

export interface HycTriggerSummaryItem {
  domain: string;
  synced: number;
  skipped: number;
  failed: number;
  verifyRequired: number;
}

export interface HycTriggerSummary {
  scope: HycSyncScope;
  fullSync: boolean;
  executedAt: string;
  items: HycTriggerSummaryItem[];
  rawText?: string;
}

export interface HycFieldMappingRow {
  id: number;
  mappingType: HycMappingType;
  hycKey: string;
  lansValue: string;
  lansLabel?: string;
  isDefault: boolean;
  enabled: boolean;
  remark?: string;
  createTime?: string;
  updateTime?: string;
}

export interface HycFieldMappingForm {
  id?: number;
  mappingType: HycMappingType;
  hycKey: string;
  lansValue: string;
  lansLabel: string;
  isDefault: boolean;
  enabled: boolean;
  remark: string;
}

export interface HycSyncLogRow {
  id: number;
  syncType: string;
  direction: string;
  bizKey?: string;
  status: string;
  retryCount: number;
  durationMs: number;
  errorMessage?: string;
  createTime?: string;
}

export interface HycReconcileEntityDiff {
  entityType: string;
  hycCount: number;
  lansCount: number;
  matchedCount: number;
  missingInLans: string[] | number;
  extraInLans: string[] | number;
  fieldMismatches: Array<string | Record<string, any>> | number;
}

export interface HycOutboundWritebackSummary {
  totalSyncOutbounds: number;
  writtenBackCount: number;
  pendingOrFailedCodes: string[];
  verifyRequiredCodes: string[];
}

export interface HycReconcileReport {
  balanced: boolean;
  checkedAt?: string;
  enterpriseId?: number;
  entities: HycReconcileEntityDiff[];
  outboundWriteback?: HycOutboundWritebackSummary;
}

export const ADAPTER_MODE_OPTIONS: Array<{ label: string; value: HycAdapterMode }> = [
  { label: "真实接口 (REAL)", value: "REAL" },
  { label: "模拟回放 (FAKE)", value: "FAKE" }
];

export const PROTOCOL_OPTIONS: Array<{ label: string; value: HycProtocol }> = [
  { label: "HTTPS", value: "HTTPS" },
  { label: "HTTP", value: "HTTP" }
];

export const MAPPING_TYPE_OPTIONS: Array<{ label: string; value: HycMappingType }> = [
  { label: "货品用途 (GOODS_USAGE)", value: "GOODS_USAGE" },
  { label: "供应商分类 (SUPPLIER_CLASS)", value: "SUPPLIER_CLASS" },
  { label: "仓库/组织分类 (WAREHOUSE_CLASS)", value: "WAREHOUSE_CLASS" },
  { label: "计量单位 (UNIT)", value: "UNIT" },
  { label: "订单状态 (ORDER_STATUS)", value: "ORDER_STATUS" }
];

export const SYNC_TYPE_OPTIONS: Array<{ label: string; value: string }> = [
  { label: "货品 (GOODS)", value: "GOODS" },
  { label: "供应商 (SUPPLIER)", value: "SUPPLIER" },
  { label: "仓库 (WAREHOUSE)", value: "WAREHOUSE" },
  { label: "客户 (CUSTOMER)", value: "CUSTOMER" },
  { label: "销售订单 (SALE_ORDER)", value: "SALE_ORDER" },
  { label: "出库回写 (SALE_OUTBOUND)", value: "SALE_OUTBOUND" }
];

export const LOG_STATUS_OPTIONS: Array<{ label: string; value: string }> = [
  { label: "待核对", value: "VERIFY_REQUIRED" },
  { label: "发送中", value: "SENDING" },
  { label: "成功 (SUCCESS)", value: "SUCCESS" },
  { label: "失败 (FAILED)", value: "FAILED" },
  { label: "跳过 (SKIPPED)", value: "SKIPPED" }
];

const MAPPING_TYPE_LABEL_MAP: Record<string, string> = {
  GOODS_USAGE: "货品用途",
  SUPPLIER_CLASS: "供应商分类",
  WAREHOUSE_CLASS: "仓库/组织分类",
  UNIT: "计量单位",
  ORDER_STATUS: "订单状态"
};

// Valid LANS target values per mapping type; these mirror the backend validator.
const MAPPING_VALUE_PLACEHOLDER_MAP: Record<string, string> = {
  GOODS_USAGE: "物料类型编码，可逗号组合，例如: 3 或 3,4（1 自加工 2 外加工 3 销售 4 采购 5 配件 6 分割品）",
  SUPPLIER_CLASS: "供应商类型编码，只能填一个: 1 普通供应商 / 2 配送中心 / 3 采购中心 / 99 临时供应商",
  WAREHOUSE_CLASS: "例如: 加工中心(门店) / 配送中心",
  UNIT: "LANS 计量单位名称，例如: kg / 箱",
  ORDER_STATUS: "只能填: ELIGIBLE（参与同步）或 INELIGIBLE（不同步）"
};

export function getMappingValuePlaceholder(mappingType?: string): string {
  return MAPPING_VALUE_PLACEHOLDER_MAP[mappingType ?? ""] ?? "请输入 LANS 目标值";
}

const SYNC_TYPE_LABEL_MAP: Record<string, string> = {
  ALL: "全量同步",
  MASTER: "主数据",
  GOODS: "货品",
  SUPPLIER: "供应商",
  WAREHOUSE: "仓库",
  CUSTOMER: "客户",
  SALE_ORDER: "销售订单",
  SALE_OUTBOUND: "出库回写"
};

function toBool(value: unknown, fallback: boolean): boolean {
  if (typeof value === "boolean") return value;
  if (typeof value === "number") return value !== 0;
  if (typeof value === "string") {
    const normalized = value.trim().toLowerCase();
    if (normalized === "true" || normalized === "1") return true;
    if (normalized === "false" || normalized === "0") return false;
  }
  return fallback;
}

function toNum(value: unknown, fallback = 0): number {
  const num = Number(value);
  return Number.isFinite(num) ? num : fallback;
}

function reportUnexpectedError(err: unknown, fallbackMsg: string): void {
  if (typeof err === "object" && err !== null && "code" in err) {
    return;
  }
  const detail = err instanceof Error && err.message ? err.message : fallbackMsg;
  message(detail, { type: "error" });
}

export function getMappingTypeLabel(type?: string): string {
  if (!type) return "-";
  return MAPPING_TYPE_LABEL_MAP[type] ? `${MAPPING_TYPE_LABEL_MAP[type]} (${type})` : type;
}

export function getSyncTypeLabel(type?: string): string {
  if (!type) return "-";
  return SYNC_TYPE_LABEL_MAP[type] ? `${SYNC_TYPE_LABEL_MAP[type]} (${type})` : type;
}

export function getDirectionLabel(direction?: string): string {
  if (direction === "HYC_TO_LANS") return "好业财 → LANS";
  if (direction === "LANS_TO_HYC") return "LANS → 好业财";
  return direction || "-";
}

export function getLogStatusMeta(status?: string): {
  label: string;
  tagType: "success" | "danger" | "warning" | "info";
} {
  if (status === "VERIFY_REQUIRED") return { label: "待核对", tagType: "warning" };
  if (status === "SENDING") return { label: "发送中", tagType: "info" };
  if (status === "SUCCESS") return { label: "成功", tagType: "success" };
  if (status === "FAILED") return { label: "失败", tagType: "danger" };
  if (status === "SKIPPED") return { label: "跳过", tagType: "warning" };
  if (status === "PROCESSING") return { label: "执行中", tagType: "info" };
  return { label: status || "未知", tagType: "info" };
}

export function getDiffCount(val: unknown): number {
  if (Array.isArray(val)) return val.length;
  if (typeof val === "number" && Number.isFinite(val)) return val;
  return 0;
}

export function getDiffItems(val: unknown): string[] {
  if (!Array.isArray(val)) return [];
  return val.map(item => {
    if (typeof item === "string") return item;
    if (item && typeof item === "object") {
      const obj = item as Record<string, any>;
      const key = obj.code || obj.externalKey || obj.bizKey || obj.id || "";
      const field = obj.field || obj.fieldName || "";
      if (key || field) {
        const left = obj.hycValue ?? obj.expected ?? "";
        const right = obj.lansValue ?? obj.actual ?? "";
        if (left !== "" || right !== "") {
          return `${key}${field ? `.${field}` : ""}: HYC=${left} / LANS=${right}`;
        }
        return `${key}${field ? ` (${field})` : ""}`;
      }
      return JSON.stringify(obj);
    }
    return String(item);
  });
}

function extractCountsObject(
  obj: Record<string, any>
): { synced: number; skipped: number; failed: number; verifyRequired: number } | null {
  const hasCountKey =
    "synced" in obj ||
    "skipped" in obj ||
    "failed" in obj ||
    "successCount" in obj ||
    "skippedCount" in obj ||
    "failedCount" in obj ||
    "success" in obj;
  if (!hasCountKey) return null;
  return {
    synced: toNum(obj.synced ?? obj.successCount ?? obj.success ?? 0),
    skipped: toNum(obj.skipped ?? obj.skippedCount ?? 0),
    failed: toNum(obj.failed ?? obj.failedCount ?? 0),
    verifyRequired: toNum(obj.verifyRequired ?? 0)
  };
}

function parseTriggerSummary(scope: HycSyncScope, fullSync: boolean, data: unknown): HycTriggerSummary {
  const executedAt = new Date().toLocaleString("zh-CN", { hour12: false });
  const items: HycTriggerSummaryItem[] = [];

  if (data && typeof data === "object" && !Array.isArray(data)) {
    const record = data as Record<string, any>;
    const nested =
      record.details && typeof record.details === "object"
        ? (record.details as Record<string, any>)
        : record.results && typeof record.results === "object"
          ? (record.results as Record<string, any>)
          : record.summary && typeof record.summary === "object"
            ? (record.summary as Record<string, any>)
            : null;
    if (nested) {
      for (const [key, value] of Object.entries(nested)) {
        if (value && typeof value === "object" && !Array.isArray(value)) {
          const counts = extractCountsObject(value as Record<string, any>);
          if (counts) {
            items.push({ domain: key, ...counts });
          }
        }
      }
    }
    if (items.length === 0) {
      const direct = extractCountsObject(record);
      if (direct) {
        items.push({ domain: scope, ...direct });
      }
    }
  }

  return {
    scope,
    fullSync,
    executedAt,
    items,
    rawText: items.length === 0 && data !== undefined ? JSON.stringify(data) : undefined
  };
}

function createEmptyMappingForm(defaultType: HycMappingType = "GOODS_USAGE"): HycFieldMappingForm {
  return {
    id: undefined,
    mappingType: defaultType,
    hycKey: "",
    lansValue: "",
    lansLabel: "",
    isDefault: false,
    enabled: true,
    remark: ""
  };
}

export function useHycSync() {
  const activeTab = ref<"config" | "mapping" | "logs">("config");

  const configLoading = ref(false);
  const configSaving = ref(false);
  const testingConnection = ref(false);
  const triggeringScope = ref<HycSyncScope | "">("");

  const hasAppSecret = ref(false);
  const appSecretMasked = ref("");
  const testResult = ref<HycTestResult | null>(null);
  const triggerResult = ref<HycTriggerSummary | null>(null);

  const configForm = reactive<HycConfigForm>({
    id: undefined,
    baseUrl: "https://openapi.chanjet.com",
    bookId: "",
    appKey: "",
    appSecret: "",
    tokenMode: "AUTO",
    certificate: "",
    encryptKey: "",
    openToken: "",
    outboundEnabledFrom: "",
    adapterMode: "REAL",
    protocol: "HTTPS",
    timeoutMs: 10000,
    maxRetries: 3,
    enabled: false,
    syncGoods: true,
    syncSupplier: true,
    syncWarehouse: true,
    syncCustomer: true,
    syncSaleOrder: true,
    syncSaleOutbound: false,
    masterCron: "0 */30 * * * ?",
    orderCron: "0 */5 * * * ?",
    outboundCron: "0 */2 * * * ?"
  });

  const lastSyncTimestamps = reactive({
    lastGoodsSyncAt: "",
    lastSupplierSyncAt: "",
    lastWarehouseSyncAt: "",
    lastCustomerSyncAt: "",
    lastOrderSyncAt: "",
    lastOutboundSyncAt: ""
  });

  const appSecretPlaceholder = computed(() =>
    hasAppSecret.value ? `已配置 (${appSecretMasked.value || "已加密"})，留空保持不变` : "请输入好业财 AppSecret"
  );

  const configRules: FormRules = {
    baseUrl: [
      { required: true, message: "请输入好业财接口地址", trigger: "blur" },
      {
        validator: (_rule, value: string, callback) => {
          if (!value || /^https?:\/\/.+/i.test(value.trim())) {
            callback();
          } else {
            callback(new Error("接口地址必须以 http:// 或 https:// 开头"));
          }
        },
        trigger: "blur"
      }
    ],
    bookId: [{ required: true, message: "请输入账套编号 (bookId)", trigger: "blur" }],
    appKey: [{ required: true, message: "请输入 AppKey", trigger: "blur" }],
    appSecret: [
      {
        validator: (_rule, value: string, callback) => {
          if (!hasAppSecret.value && (!value || !value.trim())) {
            callback(new Error("首次配置请输入 AppSecret"));
          } else {
            callback();
          }
        },
        trigger: "blur"
      }
    ],
    adapterMode: [{ required: true, message: "请选择适配器模式", trigger: "change" }],
    protocol: [{ required: true, message: "请选择通信协议", trigger: "change" }],
    timeoutMs: [{ required: true, message: "请输入请求超时时间", trigger: "change" }],
    maxRetries: [{ required: true, message: "请输入最大重试次数", trigger: "change" }],
    masterCron: [{ required: true, message: "请输入主数据同步 Cron 表达式", trigger: "blur" }],
    orderCron: [{ required: true, message: "请输入销售订单同步 Cron 表达式", trigger: "blur" }],
    outboundCron: [{ required: true, message: "请输入出库回写 Cron 表达式", trigger: "blur" }]
  };

  const authStatus = ref<AuthStatus>();
  const secretFields = reactive([
    { key: "certificate" as const, mask: "certificateMasked" as const, label: "软证书", placeholder: "" },
    { key: "encryptKey" as const, mask: "encryptKeyMasked" as const, label: "消息密钥", placeholder: "" },
    { key: "openToken" as const, mask: "openTokenMasked" as const, label: "静态 openToken", placeholder: "" }
  ]);

  async function refreshAuth() {
    try {
      authStatus.value = (await http_get("/hyc/auth/status"))?.data as AuthStatus;
    } catch (err) {
      reportUnexpectedError(err, "获取授权状态失败");
    }
  }

  async function resendTicket() {
    try {
      const res = await http_post("/hyc/config/resend-ticket", {});
      const result = res.data as { ok: boolean; message: string };
      message(result.message, { type: result.ok ? "success" : "warning" });
      await refreshAuth();
    } catch (err) {
      reportUnexpectedError(err, "请求重推失败");
    }
  }

  async function verifyOutbound(externalKey: string) {
    try {
      const res = await http_post("/hyc/outbound/verify", { externalKey, action: "CHECK" });
      const result = res.data as { message: string; statusAfter: string; matches: unknown[]; recommendation: string };
      const title = externalKey + " · " + result.statusAfter;
      const detail = result.message + " " + JSON.stringify(result.matches);
      if (result.recommendation !== "CONFIRM_CREATED") {
        await ElMessageBox.alert(detail, title);
        return;
      }
      await ElMessageBox.confirm(detail, title, {
        confirmButtonText: "已核实，登记为成功",
        cancelButtonText: "保留待核对",
        type: "warning"
      });
      const confirmed = await http_post("/hyc/outbound/verify", { externalKey, action: "CONFIRM_CREATED" });
      const outcome = confirmed.data as { message: string; statusAfter: string };
      message(outcome.message, { type: outcome.statusAfter === "SUCCESS" ? "success" : "warning" });
      if (reconcileReport.value) await runReconcile();
    } catch (err) {
      if (err !== "close" && err !== "cancel") reportUnexpectedError(err, "查询核对失败");
    }
  }

  function applyConfigView(view?: HycConfigView | null) {
    if (!view) return;
    configForm.id = view.id;
    configForm.baseUrl = view.baseUrl || "https://openapi.chanjet.com";
    configForm.bookId = view.bookId ?? "";
    configForm.appKey = view.appKey ?? "";
    configForm.appSecret = "";
    configForm.tokenMode = view.tokenMode ?? "AUTO";
    configForm.outboundEnabledFrom = view.outboundEnabledFrom ?? "";
    for (const field of secretFields) {
      configForm[field.key] = "";
      field.placeholder = view[field.mask] ? "已配置 ****，留空保留" : "请录入" + field.label;
    }
    configForm.adapterMode = view.adapterMode === "FAKE" ? "FAKE" : "REAL";
    configForm.protocol = view.protocol === "HTTP" ? "HTTP" : "HTTPS";
    configForm.timeoutMs = toNum(view.timeoutMs, 10000);
    configForm.maxRetries = toNum(view.maxRetries, 3);
    configForm.enabled = toBool(view.enabled, false);
    configForm.syncGoods = toBool(view.syncGoods, true);
    configForm.syncSupplier = toBool(view.syncSupplier, true);
    configForm.syncWarehouse = toBool(view.syncWarehouse, true);
    configForm.syncCustomer = toBool(view.syncCustomer, true);
    configForm.syncSaleOrder = toBool(view.syncSaleOrder, true);
    configForm.syncSaleOutbound = toBool(view.syncSaleOutbound, false);
    configForm.masterCron = view.masterCron || "0 */30 * * * ?";
    configForm.orderCron = view.orderCron || "0 */5 * * * ?";
    configForm.outboundCron = view.outboundCron || "0 */2 * * * ?";

    hasAppSecret.value = toBool(view.hasAppSecret, Boolean(view.appSecretMasked));
    appSecretMasked.value = view.appSecretMasked ?? "";

    lastSyncTimestamps.lastGoodsSyncAt = view.lastGoodsSyncAt ?? "";
    lastSyncTimestamps.lastSupplierSyncAt = view.lastSupplierSyncAt ?? "";
    lastSyncTimestamps.lastWarehouseSyncAt = view.lastWarehouseSyncAt ?? "";
    lastSyncTimestamps.lastCustomerSyncAt = view.lastCustomerSyncAt ?? "";
    lastSyncTimestamps.lastOrderSyncAt = view.lastOrderSyncAt ?? "";
    lastSyncTimestamps.lastOutboundSyncAt = view.lastOutboundSyncAt ?? "";
  }

  async function loadConfig() {
    configLoading.value = true;
    try {
      const res = await http_get("/hyc/config/get");
      applyConfigView(res?.data as HycConfigView | null);
      await refreshAuth();
    } catch (err) {
      reportUnexpectedError(err, "加载好业财配置失败");
    } finally {
      configLoading.value = false;
    }
  }

  async function saveConfig(formEl?: FormInstance) {
    if (formEl) {
      const valid = await formEl.validate().catch(() => false);
      if (!valid) return;
    }
    if (configForm.adapterMode === "REAL" && configForm.syncSaleOutbound && !configForm.outboundEnabledFrom) {
      message("开启真实回写前请选择出库起算时间", { type: "warning" });
      return;
    }
    configSaving.value = true;
    try {
      const payload = {
        ...configForm,
        baseUrl: configForm.baseUrl.trim(),
        bookId: configForm.bookId.trim(),
        appKey: configForm.appKey.trim(),
        appSecret: configForm.appSecret.trim(),
        masterCron: configForm.masterCron.trim(),
        orderCron: configForm.orderCron.trim(),
        outboundCron: configForm.outboundCron.trim()
      };
      const res = await http_post("/hyc/config/save", payload);
      applyConfigView(res?.data as HycConfigView | null);
      await refreshAuth();
      message("配置保存成功", { type: "success" });
    } catch (err) {
      reportUnexpectedError(err, "保存好业财配置失败");
    } finally {
      configSaving.value = false;
    }
  }

  async function testConnection() {
    testingConnection.value = true;
    testResult.value = null;
    try {
      const payload: Record<string, any> = {
        baseUrl: configForm.baseUrl.trim(),
        bookId: configForm.bookId.trim(),
        appKey: configForm.appKey.trim(),
        adapterMode: configForm.adapterMode,
        protocol: configForm.protocol,
        tokenMode: configForm.tokenMode,
        certificate: configForm.certificate.trim(),
        encryptKey: configForm.encryptKey.trim(),
        openToken: configForm.openToken.trim(),
        timeoutMs: configForm.timeoutMs,
        maxRetries: configForm.maxRetries
      };
      if (configForm.appSecret.trim()) {
        payload.appSecret = configForm.appSecret.trim();
      }
      const res = await http_post("/hyc/config/test", payload);
      const data = (res?.data || {}) as Partial<HycTestResult>;
      const result: HycTestResult = {
        ...data,
        ok: toBool(data.ok, false),
        latencyMs: toNum(data.latencyMs, 0),
        message: data.message || (data.ok ? "连接成功" : "连接失败"),
        adapterMode: data.adapterMode || configForm.adapterMode
      };
      testResult.value = result;
      await refreshAuth();
      message(result.ok ? `连接测试成功 (${result.latencyMs}ms)` : `连接测试失败: ${result.message}`, {
        type: result.ok ? "success" : "warning"
      });
    } catch (err: any) {
      testResult.value = {
        ok: false,
        latencyMs: 0,
        stage: "CONFIG",
        tokenMode: configForm.tokenMode,
        message: typeof err === "string" ? err : err?.msg || "连接测试请求失败",
        adapterMode: configForm.adapterMode
      };
    } finally {
      testingConnection.value = false;
    }
  }

  async function triggerSync(scope: HycSyncScope, fullSync = false) {
    triggeringScope.value = scope;
    try {
      const res = await http_post("/hyc/sync/trigger", { scope, fullSync });
      triggerResult.value = parseTriggerSummary(scope, fullSync, res?.data);
      const hasFailed = triggerResult.value.items.some(item => item.failed > 0 || item.verifyRequired > 0);
      message(hasFailed ? "同步执行完成，存在失败或待核对记录，请在日志中查看" : "同步执行完成", {
        type: hasFailed ? "warning" : "success"
      });
      loadConfig();
      if (logsLoaded.value) {
        loadLogs();
      }
    } catch (err) {
      reportUnexpectedError(err, "触发同步失败");
    } finally {
      triggeringScope.value = "";
    }
  }

  const mappingsLoaded = ref(false);
  const mappingLoading = ref(false);
  const mappingSaving = ref(false);
  const mappingTypeFilter = ref<HycMappingType | "">("");
  const mappingList = ref<HycFieldMappingRow[]>([]);
  const mappingDialogVisible = ref(false);
  const mappingDialogMode = ref<"create" | "edit">("create");
  const mappingForm = reactive<HycFieldMappingForm>(createEmptyMappingForm());

  const mappingRules: FormRules = {
    mappingType: [{ required: true, message: "请选择映射类型", trigger: "change" }],
    hycKey: [{ required: true, message: "请输入好业财源值 (hycKey)", trigger: "blur" }],
    lansValue: [{ required: true, message: "请输入 LANS 目标值 (lansValue)", trigger: "blur" }]
  };

  async function loadMappings() {
    mappingLoading.value = true;
    try {
      const params = mappingTypeFilter.value ? { mappingType: mappingTypeFilter.value } : {};
      const res = await http_get_array("/hyc/mapping/list", params);
      const rows = Array.isArray(res?.data) ? res.data : [];
      mappingList.value = rows.map(row => ({
        id: row.id,
        mappingType: row.mappingType,
        hycKey: row.hycKey ?? "",
        lansValue: row.lansValue ?? "",
        lansLabel: row.lansLabel ?? "",
        isDefault: toBool(row.isDefault, false),
        enabled: toBool(row.enabled, true),
        remark: row.remark ?? "",
        createTime: row.createTime,
        updateTime: row.updateTime
      }));
      mappingsLoaded.value = true;
    } catch (err) {
      reportUnexpectedError(err, "加载字段映射失败");
    } finally {
      mappingLoading.value = false;
    }
  }

  function openCreateMapping() {
    mappingDialogMode.value = "create";
    Object.assign(mappingForm, createEmptyMappingForm(mappingTypeFilter.value || "GOODS_USAGE"));
    mappingDialogVisible.value = true;
  }

  function openEditMapping(row: HycFieldMappingRow) {
    mappingDialogMode.value = "edit";
    Object.assign(mappingForm, {
      id: row.id,
      mappingType: row.mappingType,
      hycKey: row.hycKey,
      lansValue: row.lansValue,
      lansLabel: row.lansLabel ?? "",
      isDefault: row.isDefault,
      enabled: row.enabled,
      remark: row.remark ?? ""
    });
    mappingDialogVisible.value = true;
  }

  async function submitMapping(formEl?: FormInstance) {
    if (formEl) {
      const valid = await formEl.validate().catch(() => false);
      if (!valid) return;
    }
    mappingSaving.value = true;
    try {
      const payload = {
        id: mappingForm.id,
        mappingType: mappingForm.mappingType,
        hycKey: mappingForm.hycKey.trim(),
        lansValue: mappingForm.lansValue.trim(),
        lansLabel: mappingForm.lansLabel.trim(),
        isDefault: mappingForm.isDefault,
        enabled: mappingForm.enabled,
        remark: mappingForm.remark.trim()
      };
      await http_post("/hyc/mapping/save", payload);
      message(mappingDialogMode.value === "create" ? "新增映射成功" : "更新映射成功", { type: "success" });
      mappingDialogVisible.value = false;
      await loadMappings();
    } catch (err) {
      reportUnexpectedError(err, "保存字段映射失败");
    } finally {
      mappingSaving.value = false;
    }
  }

  async function toggleMappingEnabled(row: HycFieldMappingRow, nextEnabled: boolean) {
    const previous = row.enabled;
    row.enabled = nextEnabled;
    try {
      await http_post("/hyc/mapping/save", {
        id: row.id,
        mappingType: row.mappingType,
        hycKey: row.hycKey,
        lansValue: row.lansValue,
        lansLabel: row.lansLabel ?? "",
        isDefault: row.isDefault,
        enabled: nextEnabled,
        remark: row.remark ?? ""
      });
      message(nextEnabled ? "已启用该映射规则" : "已停用该映射规则", { type: "success" });
      // Enabling a default row clears the other defaults of the same mapping
      // type on the server; reload so the sibling rows show that state.
      await loadMappings();
    } catch {
      row.enabled = previous;
    }
  }

  async function deleteMapping(row: HycFieldMappingRow) {
    try {
      await ElMessageBox.confirm(`确认删除映射规则 "${row.hycKey} -> ${row.lansValue}" 吗？`, "删除确认", {
        confirmButtonText: "确定",
        cancelButtonText: "取消",
        type: "warning"
      });
    } catch {
      return;
    }
    try {
      await http_post("/hyc/mapping/delete", { id: row.id });
      message("删除成功", { type: "success" });
      await loadMappings();
    } catch (err) {
      reportUnexpectedError(err, "删除映射失败");
    }
  }

  const logsLoaded = ref(false);
  const logLoading = ref(false);
  const retryingLogId = ref<number | null>(null);
  const logList = ref<HycSyncLogRow[]>([]);
  const logFilter = reactive({
    syncType: "",
    status: "",
    bizKey: ""
  });
  const logPagination = reactive<PaginationProps>({
    currentPage: 1,
    pageSize: 20,
    pageSizes: [20, 50, 100],
    total: 0,
    small: true,
    background: true
  });

  async function loadLogs(resetPage = false) {
    if (resetPage) {
      logPagination.currentPage = 1;
    }
    logLoading.value = true;
    try {
      const params: Record<string, any> = {
        currentPage: logPagination.currentPage,
        pageSize: logPagination.pageSize
      };
      if (logFilter.syncType) params.syncType = logFilter.syncType;
      if (logFilter.status) params.status = logFilter.status;
      if (logFilter.bizKey.trim()) params.bizKey = logFilter.bizKey.trim();

      const res = await http_get_array_page("/hyc/log/list", params);
      const page = res?.data;
      logList.value = Array.isArray(page?.records) ? page.records : [];
      logPagination.total = toNum(page?.total, 0);
      if (page?.size) {
        logPagination.pageSize = toNum(page.size, logPagination.pageSize);
      }
      logsLoaded.value = true;
    } catch (err) {
      reportUnexpectedError(err, "加载同步日志失败");
    } finally {
      logLoading.value = false;
    }
  }

  function resetLogFilter() {
    logFilter.syncType = "";
    logFilter.status = "";
    logFilter.bizKey = "";
    loadLogs(true);
  }

  function onLogSizeChange(val: number) {
    logPagination.pageSize = val;
    logPagination.currentPage = 1;
    loadLogs();
  }

  function onLogCurrentChange(val: number) {
    logPagination.currentPage = val;
    loadLogs();
  }

  async function retrySyncLog(row: HycSyncLogRow) {
    retryingLogId.value = row.id;
    try {
      const res = await http_post("/hyc/sync/retry", { logId: row.id });
      const data = (res?.data || {}) as { ok?: boolean; status?: string };
      const succeeded = data.ok === true || data.status === "SUCCESS";
      message(succeeded ? "重推成功，日志已刷新" : `重推未成功 (${data.status || "FAILED"})，请查看最新日志`, {
        type: succeeded ? "success" : "warning"
      });
      await loadLogs();
    } catch (err) {
      reportUnexpectedError(err, "重推请求失败");
    } finally {
      retryingLogId.value = null;
    }
  }

  const reconcileLoading = ref(false);
  const reconcileReport = ref<HycReconcileReport | null>(null);
  const reconcileDescription = computed(() => {
    const report = reconcileReport.value;
    if (!report) return "";
    const parts = [`检查时间: ${report.checkedAt || "-"}`];
    if (report.enterpriseId !== undefined && report.enterpriseId !== null) {
      parts.push(`企业ID: ${report.enterpriseId}`);
    }
    return parts.join(" | ");
  });

  async function runReconcile() {
    reconcileLoading.value = true;
    try {
      const res = await http_get("/hyc/reconcile");
      const raw = (res?.data || {}) as Partial<HycReconcileReport>;
      const entities: HycReconcileEntityDiff[] = Array.isArray(raw.entities)
        ? raw.entities.map(item => ({
            entityType: item.entityType ?? "-",
            hycCount: toNum(item.hycCount, 0),
            lansCount: toNum(item.lansCount, 0),
            matchedCount: toNum(item.matchedCount, 0),
            missingInLans: item.missingInLans ?? [],
            extraInLans: item.extraInLans ?? [],
            fieldMismatches: item.fieldMismatches ?? []
          }))
        : [];
      const outbound = raw.outboundWriteback
        ? {
            totalSyncOutbounds: toNum(raw.outboundWriteback.totalSyncOutbounds, 0),
            writtenBackCount: toNum(raw.outboundWriteback.writtenBackCount, 0),
            verifyRequiredCodes: raw.outboundWriteback.verifyRequiredCodes ?? [],
            pendingOrFailedCodes: Array.isArray(raw.outboundWriteback.pendingOrFailedCodes)
              ? raw.outboundWriteback.pendingOrFailedCodes
              : []
          }
        : undefined;
      reconcileReport.value = {
        balanced: toBool(raw.balanced, false),
        checkedAt: raw.checkedAt,
        enterpriseId: raw.enterpriseId,
        entities,
        outboundWriteback: outbound
      };
      message(reconcileReport.value.balanced ? "对账完成：数据一致" : "对账完成：发现差异，请核查明细", {
        type: reconcileReport.value.balanced ? "success" : "warning"
      });
    } catch (err) {
      reportUnexpectedError(err, "执行对账失败");
    } finally {
      reconcileLoading.value = false;
    }
  }

  function handleTabChange(tabName: string | number) {
    if (tabName === "mapping" && !mappingsLoaded.value) {
      loadMappings();
    } else if (tabName === "logs" && !logsLoaded.value) {
      loadLogs();
    }
  }

  onMounted(() => {
    loadConfig();
  });

  return {
    activeTab,
    handleTabChange,
    configLoading,
    configSaving,
    testingConnection,
    triggeringScope,
    configForm,
    configRules,
    hasAppSecret,
    appSecretMasked,
    authStatus,
    secretFields,
    refreshAuth,
    resendTicket,
    verifyOutbound,
    appSecretPlaceholder,
    lastSyncTimestamps,
    testResult,
    triggerResult,
    loadConfig,
    saveConfig,
    testConnection,
    triggerSync,
    mappingLoading,
    mappingSaving,
    mappingTypeFilter,
    mappingList,
    mappingDialogVisible,
    mappingDialogMode,
    mappingForm,
    mappingRules,
    loadMappings,
    openCreateMapping,
    openEditMapping,
    submitMapping,
    toggleMappingEnabled,
    deleteMapping,
    logLoading,
    retryingLogId,
    logList,
    logFilter,
    logPagination,
    loadLogs,
    resetLogFilter,
    onLogSizeChange,
    onLogCurrentChange,
    retrySyncLog,
    reconcileLoading,
    reconcileReport,
    reconcileDescription,
    runReconcile
  };
}
