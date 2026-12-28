/**
 * 服务管理接口。后端统一返回 { code, msg, data }:
 * 200 成功；403 无权限；401 登录失效；其他为业务错误，msg 可直接给用户看。
 * 业务错误不自动弹 Element 消息，由页面就地显示。
 */
import { http } from "@/utils/http";
import { useUserStoreHook } from "@/store/modules/user";

export type ServiceType = "KNOWLEDGE" | "REPAIR" | "COMPLAINT";
export type OrderStatus = "PROCESSING" | "SUMMARIZING" | "CLOSED" | "VOIDED";
export type ReturnNode = "WAITING" | "TRANSIT" | "RECEIVED" | "REPAIRED" | "SENT";
export type DocType = "SALE_OUT" | "RETURN" | "EXCHANGE";
export type Warranty = "IN" | "OUT";
export type ListScope = "MINE" | "ALL" | "SHIP_OVERDUE" | "RETURN_TRANSIT" | "CLOSED";
export type ListSort = "urgent" | "updated_desc" | "updated_asc" | "code_desc" | "code_asc";
export type StatKey = "statQuality" | "statTraining" | "statCalibration" | "statRepair";

export type RecordAction =
  | "CREATE"
  | "UPDATE_INFO"
  | "ASSIGN"
  | "PROCESS"
  | "CHANGE_MEASURE"
  | "SHIP"
  | "RETURN_NODE"
  | "NEW_ROUND"
  | "VOID_ROUND"
  | "FINISH"
  | "REOPEN"
  | "SUMMARY"
  | "CLOSE"
  | "CORRECT"
  | "VOID_ORDER"
  | "LINK_DOC"
  | "UNLINK_DOC";

export interface ServiceOrder {
  id: number;
  code: string;
  customerId: number | null;
  customerName: string;
  linkman: string | null;
  linkphone: string | null;
  serialCode: string | null;
  serialProductId: number | null;
  goodsName: string | null;
  serviceType: ServiceType;
  problem: string;
  status: OrderStatus;
  creatorId: number;
  assigneeId: number;
  assigneeName: string;
  measureId: number | null;
  measureName: string | null;
  needShip: boolean;
  needReturn: boolean;
  shipRound: number;
  shipDueDate: string | null;
  shipNo: string | null;
  shippedTime: string | null;
  returnRound: number;
  returnNode: ReturnNode | null;
  returnInNo: string | null;
  returnOutNo: string | null;
  returnNodeTime: string | null;
  faultCause: string | null;
  summary: string | null;
  tagId: number | null;
  tagName: string | null;
  statQuality: boolean;
  statTraining: boolean;
  statCalibration: boolean;
  statRepair: boolean;
  warranty: Warranty | null;
  feeAmount: number | null;
  feeRemark: string | null;
  version: number;
  closeTime: string | null;
  createTime: string;
  updateTime: string;
  shipOpen: boolean;
  returnOpen: boolean;
  overdue: boolean;
}

export interface ServiceRecord {
  id: number;
  orderId: number;
  action: RecordAction;
  content: string | null;
  imageCount: number | null;
  round: number | null;
  node: ReturnNode | null;
  trackingNo: string | null;
  dueDate: string | null;
  occurTime: string | null;
  operatorId: number;
  operatorName: string;
  createTime: string;
}

export interface DocLink {
  id: number;
  docType: DocType;
  docId: number;
  docCode: string;
  remark: string | null;
  revoked: boolean;
  createTime: string;
  customerName: string | null;
  docDate: string | null;
  amount: number | null;
  itemSummary: string | null;
  paidPartsQty: number | null;
}

export interface OrderDetail {
  order: ServiceOrder;
  records: ServiceRecord[];
  docs: DocLink[];
  serialCount: number;
  customerCount: number;
  canOperate: boolean;
  canAssign: boolean;
  isAdmin: boolean;
}

export interface Page<T> {
  records: T[];
  total: number;
  size: number;
  current: number;
  pages: number;
}

export interface ViewCounts {
  mine: number;
  all: number;
  overdue: number;
  transit: number;
  closed: number;
}

export interface OrderPageQuery {
  scope?: ListScope;
  status?: OrderStatus | "";
  serviceType?: ServiceType | "";
  customer?: string;
  serialCode?: string;
  code?: string;
  ids?: string;
  reportMonth?: string;
  reportMetric?: DrillKey | "";
  startDate?: string;
  endDate?: string;
  sort?: ListSort;
  currentPage?: number;
  pageSize?: number;
}

export interface SerialInfo {
  serialCode: string;
  serialProductId: number | null;
  goodsName: string | null;
  serviceCount: number;
  openOrders: {
    id: number;
    code: string;
    status: OrderStatus;
    assigneeId: number;
    assigneeName: string;
    customerId: number | null;
    customerName: string | null;
    problem: string;
  }[];
}

export interface CustomerOption {
  id: number;
  name: string;
  linkman: string | null;
  mobile: string | null;
}

export interface UserOption {
  id: number;
  nickname: string | null;
  username: string;
}

export interface DocSearchItem {
  docType: DocType;
  docId: number;
  code: string;
  customerName: string | null;
  docDate: string | null;
  amount: number | null;
  itemSummary: string | null;
  linkedOrderId: number | null;
  linkedOrderCode: string | null;
}

export interface DocDetail {
  docType: DocType;
  header: {
    docId: number;
    code: string;
    customerName: string | null;
    linkman: string | null;
    linkphone: string | null;
    docDate: string | null;
    amount: number | null;
    remark: string | null;
  };
  items: {
    goodsName: string | null;
    goodsSpec: string | null;
    goodsUnit: string | null;
    qty: number | null;
    price: number | null;
    sum: number | null;
    serialCodes: string | null;
    returnQty: number | null;
    oldGoodsName: string | null;
    oldSerialCodes: string | null;
  }[];
}

export interface ServiceDict {
  id: number;
  type: "MEASURE" | "TAG";
  parentId: number;
  name: string;
  needShip: boolean;
  needReturn: boolean;
  enabled: boolean;
  sort: number;
}

export interface DictForm {
  id?: number;
  type: "MEASURE" | "TAG";
  parentId?: number;
  name: string;
  needShip?: boolean;
  needReturn?: boolean;
  enabled?: boolean;
  sort?: number;
}

export interface MonthlyReport {
  month: string;
  statTime: string;
  totalCount: number;
  unclosedCount: number;
  qualityCount: number;
  qualityPct: number;
  trainingCount: number;
  trainingPct: number;
  calibrationCount: number;
  calibrationPct: number;
  repairCount: number;
  repairPct: number;
  partsOrderCount: number;
  partsOrderPct: number;
  partsQty: number;
  repairRoundCount: number;
  avgRepairHours: number | null;
  repairDetails: {
    orderId: number;
    orderCode: string;
    customerName: string;
    serialCode: string | null;
    goodsName: string | null;
    assigneeName?: string | null;
    round: number;
    receivedTime: string;
    repairedTime: string;
    hours: number;
  }[];
  drillOrderIds: Record<DrillKey, number[]>;
}

export type DrillKey =
  | "total"
  | "unclosed"
  | "quality"
  | "training"
  | "calibration"
  | "repair"
  | "parts"
  | "repairTime";

export interface AssignRequest {
  assigneeId: number;
  content?: string | null;
}

export interface OrderForm {
  id?: number;
  version?: number;
  customerId: number | null;
  customerName: string;
  linkman: string;
  linkphone: string;
  serialCode: string;
  goodsName: string;
  serviceType: ServiceType | "";
  problem: string;
  images?: string[];
  /** 仅创建时生效：同一次请求里直接指定责任人 */
  assign?: AssignRequest | null;
}

/** 暂存和关闭提交整张表单：没带的文字、标签、费用会被清空 */
export interface SummaryForm {
  faultCause: string;
  summary: string;
  tagId: number | null;
  statQuality: boolean;
  statTraining: boolean;
  statCalibration: boolean;
  statRepair: boolean;
  warranty: Warranty | null;
  feeAmount: number | null;
  feeRemark: string;
}

export type OrderAction =
  | "assign"
  | "process"
  | "changeMeasure"
  | "ship"
  | "returnNode"
  | "newRound"
  | "voidRound"
  | "finish"
  | "reopen"
  | "saveSummary"
  | "close"
  | "correct"
  | "voidOrder"
  | "linkDoc"
  | "unlinkDoc";

interface Result<T> {
  code: number;
  msg: string;
  data: T;
}

export class ApiError extends Error {
  code: number;
  constructor(code: number, message: string) {
    super(message);
    this.code = code;
  }
}

export const isForbidden = (e: unknown) => e instanceof ApiError && e.code === 403;
export const errorText = (e: unknown) => (e instanceof ApiError ? e.message : "操作没有完成，请检查网络后重试");

function compact(params: object) {
  return Object.fromEntries(Object.entries(params).filter(([, v]) => v !== undefined && v !== null && v !== ""));
}

async function call<T>(method: "get" | "post", url: string, payload?: object): Promise<T> {
  let res: Result<T>;
  try {
    res = await http.post<Result<T>>(
      url,
      method === "get" ? { params: compact(payload ?? {}) } : { data: payload },
      // 接管响应：不让拦截器弹消息，业务码在这里判断
      { method, beforeResponseCallback: () => {} }
    );
  } catch {
    throw new ApiError(0, "网络连接失败，请稍后重试");
  }
  const code = Number(res?.code);
  if (code === 200) return res.data;
  if (code === 401) useUserStoreHook().logOut();
  throw new ApiError(code, res?.msg || "服务暂时不可用，请稍后重试");
}

const get = <T>(url: string, params?: object) => call<T>("get", url, params);
const post = <T>(url: string, data: object) => call<T>("post", url, data);

export const serviceOrderApi = {
  page: (query: OrderPageQuery) => get<Page<ServiceOrder>>("/serviceOrder/page", query),
  viewCounts: () => get<ViewCounts>("/serviceOrder/viewCounts"),
  todoCount: () => get<number>("/serviceOrder/todoCount"),
  detail: (id: number) => get<OrderDetail>("/serviceOrder/detail", { id }),
  recordImages: (recordId: number) => get<string[]>("/serviceOrder/recordImages", { recordId }),
  serialInfo: (serialCode: string) => get<SerialInfo>("/serviceOrder/serialInfo", { serialCode }),
  assignees: (keyword?: string) => get<UserOption[]>("/serviceOrder/assignees", { keyword }),
  customers: (keyword?: string) => get<CustomerOption[]>("/serviceOrder/customers", { keyword }),
  history: (query: { serialCode?: string; customerId?: number; customerName?: string; excludeId: number }) =>
    get<ServiceOrder[]>("/serviceOrder/history", query),
  searchDocs: (docType: DocType, keyword?: string) =>
    get<DocSearchItem[]>("/serviceOrder/searchDocs", { docType, keyword }),
  docDetail: (docType: DocType, docId: number) => get<DocDetail>("/serviceOrder/docDetail", { docType, docId }),
  create: (form: OrderForm) => post<OrderDetail>("/serviceOrder/create", form),
  updateInfo: (form: OrderForm) =>
    post<OrderDetail | { unchanged: true; detail: OrderDetail }>("/serviceOrder/updateInfo", form),
  /** 除建单和改基本信息外的所有动作都带 id + version,返回最新详情 */
  act: (action: OrderAction, body: { id: number; version: number } & Record<string, unknown>) =>
    post<OrderDetail>(`/serviceOrder/${action}`, body)
};

export const serviceDictApi = {
  list: (type?: "MEASURE" | "TAG") => get<ServiceDict[]>("/serviceDict/list", { type }),
  save: (form: DictForm) => post<ServiceDict>("/serviceDict/save", form)
};

export const serviceReportApi = {
  monthly: (month: string) => get<MonthlyReport>("/serviceReport/monthly", { month })
};
