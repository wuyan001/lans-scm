/**
 * 页面用的派生信息：下一步、紧急程度、返厂节点和时间范围、记录标题。
 * 状态流转的最终判断在后端，这里只决定界面上给出哪个入口。
 */
import type { RecordAction, ReturnNode, ServiceOrder, ServiceRecord, ServiceType, DocType } from "@/api/servicedesk";

export const STATUS_NAME = { PROCESSING: "处理中", SUMMARIZING: "待总结", CLOSED: "已关闭", VOIDED: "已作废" } as const;
/** 还在办的工单:没有关闭,也没有作废 */
export const isOpen = (o: ServiceOrder) => o.status === "PROCESSING" || o.status === "SUMMARIZING";
export const TYPE_NAME: Record<ServiceType, string> = {
  KNOWLEDGE: "知识和技术服务",
  REPAIR: "产品诊断维修",
  COMPLAINT: "客户投诉"
};
export const TYPE_HINT: Record<ServiceType, string> = {
  KNOWLEDGE: "知识和技术服务（咨询、操作指导）",
  REPAIR: "产品诊断维修（故障、校准、返修）",
  COMPLAINT: "客户投诉（对产品或服务不满）"
};
export const NODES: ReturnNode[] = ["WAITING", "TRANSIT", "RECEIVED", "REPAIRED", "SENT"];
export const NODE_NAME: Record<ReturnNode, string> = {
  WAITING: "待寄回",
  TRANSIT: "在途",
  RECEIVED: "已签收",
  REPAIRED: "已修好",
  SENT: "已发走"
};
export const NODE_ACTION: Partial<Record<ReturnNode, string>> = {
  TRANSIT: "登记在途",
  RECEIVED: "登记签收",
  REPAIRED: "登记修好",
  SENT: "登记发走"
};
export const NODE_ICON: Record<ReturnNode, string> = {
  WAITING: "clock",
  TRANSIT: "truck",
  RECEIVED: "package-check",
  REPAIRED: "wrench",
  SENT: "send"
};
export const STATS = [
  ["statQuality", "质量问题"],
  ["statTraining", "培训问题"],
  ["statCalibration", "需要校准"],
  ["statRepair", "需要维修"]
] as const;
export const WARRANTY_NAME = { IN: "保修内", OUT: "保修外" } as const;
export const DOC_TYPE_NAME: Record<DocType, string> = {
  SALE_OUT: "销售出库单",
  EXCHANGE: "换货单",
  RETURN: "退货单"
};
export const MAX_IMAGES = 6;
export const MAX_TAG_LEVEL = 3;

/* ---------- 时间：字符串 "YYYY-MM-DD HH:mm",用 UTC 计算避免时区影响 ---------- */
export const dateTime = (s: string | null | undefined) => (s ? s.replace("T", " ").slice(0, 16) : "");
export const dayOf = (s: string) => String(s).slice(0, 10);
export const mdOf = (s: string) => String(s).slice(5, 10);
export const mdhmOf = (s: string) => dateTime(s).slice(5);
const toMs = (day: string) => Date.UTC(+day.slice(0, 4), +day.slice(5, 7) - 1, +day.slice(8, 10));
export const dayDiff = (a: string, b: string) => Math.round((toMs(dayOf(b)) - toMs(dayOf(a))) / 864e5);
export const addDays = (s: string, n: number) => new Date(toMs(dayOf(s)) + n * 864e5).toISOString().slice(0, 10);
const pad = (n: number) => String(n).padStart(2, "0");
/** 模块时间统一按 GMT+8 显示，"YYYY-MM-DD HH:mm:ss" */
export function nowText(d = new Date()) {
  const t = new Date(d.getTime() + 8 * 3600e3);
  return `${t.getUTCFullYear()}-${pad(t.getUTCMonth() + 1)}-${pad(t.getUTCDate())} ${pad(t.getUTCHours())}:${pad(t.getUTCMinutes())}:${pad(t.getUTCSeconds())}`;
}
export const todayText = () => nowText().slice(0, 10);
export const toInputTime = (s: string) => s.replace(" ", "T").slice(0, 16);

/** 机器号统一格式：全角转半角、去空白、字母大写 */
export const normSerial = (s: string | null | undefined) =>
  String(s || "")
    .replace(/[\uFF01-\uFF5E]/g, c => String.fromCharCode(c.charCodeAt(0) - 0xfee0))
    .replace(/[\s\u3000]/g, "")
    .toUpperCase();

/* ---------- 物流 ---------- */
export const shipPending = (o: ServiceOrder) => !!o.shipDueDate && !o.shippedTime;
export const returnPending = (o: ServiceOrder) => !!o.returnNode && o.returnNode !== "SENT";
export const nextNode = (o: ServiceOrder): ReturnNode | null =>
  returnPending(o) ? NODES[NODES.indexOf(o.returnNode) + 1] : null;

/** 当前轮每个节点取最后一次登记（作废记录不算） */
export function nodeRecords(records: ServiceRecord[], round: number) {
  const map: Partial<Record<ReturnNode, ServiceRecord>> = {};
  records
    .filter(r => (r.action === "RETURN_NODE" || r.action === "NEW_ROUND" || r.action === "CHANGE_MEASURE") && r.node)
    .filter(r => r.round === round)
    .sort((a, b) => a.id - b.id)
    .forEach(r => (map[r.node] = r));
  return map;
}

export function allowedNodes(o: ServiceOrder, records: ServiceRecord[]) {
  if (!o.returnNode) return [];
  const at = NODES.indexOf(o.returnNode);
  const reached = nodeRecords(records, o.returnRound);
  const next: ReturnNode[] = o.returnNode === "WAITING" ? ["TRANSIT", "RECEIVED"] : at < 4 ? [NODES[at + 1]] : [];
  const again = NODES.slice(0, at + 1).filter(n => reached[n] || n === o.returnNode);
  return [...next.map(node => ({ node, again: false })), ...again.map(node => ({ node, again: true }))];
}

const recordTime = (r: ServiceRecord) => dateTime(r.occurTime || r.createTime);

/** 发生时间的允许范围：不早于本轮上一个已登记节点，不晚于下一个已登记节点，也不晚于现在 */
export function nodeTimeRange(o: ServiceOrder, records: ServiceRecord[], node: ReturnNode) {
  const map = nodeRecords(records, o.returnRound);
  const at = NODES.indexOf(node);
  const prev =
    NODES.slice(0, at)
      .reverse()
      .find(n => map[n]) || null;
  const next = NODES.slice(at + 1).find(n => map[n]) || null;
  return {
    prev,
    min: prev ? recordTime(map[prev]) : null,
    next,
    max: next ? recordTime(map[next]) : dateTime(nowText())
  };
}

/* ---------- 下一步 ---------- */
export type StepAction = "ship" | "returnNode" | "changeMeasure" | "finish" | "close" | null;
export interface Step {
  action: StepAction;
  label: string;
  icon: string;
  hint: string;
  tone: "bad" | "warn" | "mute";
  then?: string;
}

export function nextStep(o: ServiceOrder): Step {
  const today = todayText();
  if (o.status === "VOIDED") return { action: null, label: "已作废", icon: "ban", hint: "", tone: "mute" };
  if (o.status === "CLOSED")
    return {
      action: null,
      label: "已关闭",
      icon: "lock",
      hint: o.closeTime ? `${mdOf(o.closeTime)} 关闭` : "",
      tone: "mute"
    };
  if (o.status === "SUMMARIZING")
    return { action: "close", label: "填写总结", icon: "clipboard-check", hint: "", tone: "mute", then: "关闭服务" };
  if (shipPending(o)) {
    const d = dayDiff(o.shipDueDate, today);
    return {
      action: "ship",
      label: "登记寄出",
      icon: "send",
      hint: d > 0 ? `已超 ${d} 天` : d === 0 ? "今天到期" : `还剩 ${-d} 天`,
      tone: d > 0 ? "bad" : d === 0 ? "warn" : "mute",
      then: returnPending(o) ? NODE_ACTION[nextNode(o)] : "处理完成"
    };
  }
  if (returnPending(o)) {
    const node = nextNode(o);
    const stay = o.returnNodeTime ? dayDiff(o.returnNodeTime, today) : 0;
    const after = NODES[NODES.indexOf(node) + 1];
    return {
      action: "returnNode",
      label: NODE_ACTION[node],
      icon: NODE_ICON[node],
      hint: `${o.returnNode === "TRANSIT" ? "在途" : "停留"} ${stay} 天`,
      tone: "mute",
      then: after ? NODE_ACTION[after] : "处理完成"
    };
  }
  if (!o.measureId) return { action: "changeMeasure", label: "选择对策", icon: "tag", hint: "", tone: "mute" };
  const shipVoid = o.needShip && !o.shipDueDate;
  const returnVoid = o.needReturn && !o.returnNode;
  if (shipVoid || returnVoid) {
    const first = (shipVoid && o.shipRound <= 1) || (returnVoid && o.returnRound <= 1);
    return first
      ? { action: "changeMeasure", label: "更换对策", icon: "tag", hint: "本轮已作废", tone: "mute", then: "处理完成" }
      : {
          action: "finish",
          label: "处理完成",
          icon: "circle-check",
          hint: "本轮已作废",
          tone: "mute",
          then: "填写总结"
        };
  }
  return { action: "finish", label: "处理完成", icon: "circle-check", hint: "", tone: "mute", then: "填写总结" };
}

/** 0 超期未寄，1 今天到期，其他 2,已关闭和已作废 3 */
export function urgency(o: ServiceOrder) {
  if (!isOpen(o)) return 3;
  if (o.status !== "PROCESSING" || !shipPending(o)) return 2;
  const d = dayDiff(o.shipDueDate, todayText());
  return d > 0 ? 0 : d === 0 ? 1 : 2;
}
export const urgentClass = (o: ServiceOrder) => {
  const u = urgency(o);
  return u === 0 ? "urgent" : u === 1 ? "urgent today" : "";
};

/** 不能办结或换对策的原因 */
export function openLogisticsReason(o: ServiceOrder, verb: string) {
  const parts: string[] = [];
  const nth = (round: number) => (round > 1 ? `第 ${round} 轮` : "");
  if (shipPending(o)) parts.push(`${nth(o.shipRound)}寄件`);
  if (returnPending(o)) parts.push(`${nth(o.returnRound)}返厂`);
  return parts.length ? `先办完或作废${parts.join("和")}，才能${verb}。` : "";
}

export type LogisticsKind = "SHIP" | "RETURN";
export const KIND_NAME: Record<LogisticsKind, string> = { SHIP: "寄件", RETURN: "返厂" };
export function newRoundKinds(o: ServiceOrder): LogisticsKind[] {
  const kinds: LogisticsKind[] = [];
  if (o.needShip && !shipPending(o)) kinds.push("SHIP");
  if (o.needReturn && !returnPending(o)) kinds.push("RETURN");
  return kinds;
}
export function voidKinds(o: ServiceOrder): LogisticsKind[] {
  const kinds: LogisticsKind[] = [];
  if (o.shipDueDate && (o.needShip || !o.shippedTime)) kinds.push("SHIP");
  if (returnPending(o)) kinds.push("RETURN");
  return kinds;
}

export const ACTION_NAME: Record<RecordAction, string> = {
  CREATE: "创建工单",
  UPDATE_INFO: "修改基本信息",
  ASSIGN: "派发",
  PROCESS: "处理记录",
  CHANGE_MEASURE: "处理对策",
  SHIP: "登记寄出",
  RETURN_NODE: "返厂进度",
  NEW_ROUND: "新一轮",
  VOID_ROUND: "作废",
  FINISH: "处理完成",
  REOPEN: "退回处理",
  SUMMARY: "暂存总结",
  CLOSE: "关闭服务",
  CORRECT: "追加更正",
  VOID_ORDER: "作废工单",
  LINK_DOC: "关联单据",
  UNLINK_DOC: "撤销关联"
};
