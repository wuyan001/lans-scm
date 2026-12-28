/** 把后端写的处理记录文本整理成时间线要显示的标题、补充信息和正文 */
import type { ServiceOrder, ServiceRecord } from "@/api/servicedesk";
import { calibrationRest, parseCalibration, type Calibration } from "./calibration";
import { ACTION_NAME, NODE_ACTION, NODE_NAME, dateTime } from "./domain";

export interface Change {
  field: string;
  before: string;
  after: string;
}
export interface RecordView {
  title: string;
  /** 标题里加重的部分：人名、对策名、节点名 */
  strong?: string;
  number?: string;
  hints: string[];
  happened?: string;
  calibration?: Calibration;
  text?: string;
  changes?: { verb: string; list: Change[] };
}

function parseChanges(line: string, labels: string[]): Change[] | null {
  const list = line.split("；").map(part => {
    const m = part.match(/^([^：]+)：([\s\S]*?) → ([\s\S]*)$/);
    return m && labels.includes(m[1]) ? { field: m[1], before: m[2], after: m[3] } : null;
  });
  return list.length && list.every(Boolean) ? list : null;
}
const INFO_LABELS = ["客户", "客户档案", "联系人", "电话", "联系电话", "机器号", "货品", "服务类型", "问题"];
const CORRECT_LABELS = [
  "问题标签",
  "质量问题",
  "培训问题",
  "需要校准",
  "需要维修",
  "故障原因",
  "总结",
  "保修",
  "费用",
  "费用说明"
];

/** 追加更正的改动是最后一行的 JSON(改前改后的值可能有换行和分号)；兼容旧版文本格式 */
function parseCorrection(line: string): Change[] | null {
  if (line.startsWith("[")) {
    try {
      const list: unknown = JSON.parse(line);
      if (
        Array.isArray(list) &&
        list.length > 0 &&
        list.every(
          (c): c is Change =>
            !!c &&
            typeof c === "object" &&
            CORRECT_LABELS.includes((c as Change).field) &&
            typeof (c as Change).before === "string" &&
            typeof (c as Change).after === "string"
        )
      ) {
        return list;
      }
    } catch {
      /* 非合法 JSON，回退按旧版文本格式解析 */
    }
  }
  return parseChanges(line, CORRECT_LABELS);
}

const splitFirstLine = (text: string) => {
  const at = text.indexOf("\n");
  return at < 0 ? [text, ""] : [text.slice(0, at), text.slice(at + 1)];
};

export function describeRecord(r: ServiceRecord, order: ServiceOrder, records: ServiceRecord[]): RecordView {
  const content = r.content || "";
  const view: RecordView = { title: ACTION_NAME[r.action] || r.action, hints: [], text: content };
  const round = r.round > 1 ? `第 ${r.round} 轮` : "";
  switch (r.action) {
    case "CREATE":
      view.text = content === order.problem ? "" : content;
      break;
    case "ASSIGN": {
      const [head, rest] = splitFirstLine(content);
      const m = head.match(/→\s*(.*)$/);
      if (m) Object.assign(view, { title: "派发给", strong: m[1], text: rest });
      break;
    }
    case "PROCESS": {
      const calibration = parseCalibration(content);
      if (!calibration) break;
      view.calibration = calibration;
      const rest = calibrationRest(content);
      view.text = rest === null ? content : rest;
      break;
    }
    case "CHANGE_MEASURE": {
      const [head, rest] = splitFirstLine(content);
      const m = head.match(/^处理对策：([\s\S]*?) → (.*)$/);
      if (m) Object.assign(view, { title: m[1] === "（未选）" ? "选择对策" : "更换对策", strong: m[2], text: rest });
      if (r.dueDate) view.hints.push(`要求 ${r.dueDate} 寄出`);
      if (r.node) view.hints.push(...[round, "待寄回"].filter(Boolean));
      break;
    }
    case "RETURN_NODE": {
      const again = records.some(
        x => x.id < r.id && x.round === r.round && x.node === r.node && x.action !== "VOID_ROUND"
      );
      if (again) Object.assign(view, { title: "更正返厂进度", strong: NODE_NAME[r.node] });
      else view.title = (r.node && NODE_ACTION[r.node]) || "登记返厂";
      if (r.trackingNo) view.number = r.trackingNo;
      else if (r.node === "SENT") view.hints.push("不走快递");
      const happened = dateTime(r.occurTime);
      if (happened && happened !== dateTime(r.createTime)) view.happened = happened;
      break;
    }
    case "SHIP":
      if (r.trackingNo) view.number = r.trackingNo;
      else view.hints.push("不走快递");
      if (r.occurTime) view.hints.push(`寄出时间 ${dateTime(r.occurTime)}`);
      break;
    case "NEW_ROUND":
      if (r.node) Object.assign(view, { title: "再返厂一轮", hints: [round, "待寄回"].filter(Boolean) });
      else {
        view.title = r.round > 1 ? "再寄一轮" : "开始寄件";
        view.hints = [round, r.dueDate ? `要求 ${r.dueDate} 寄出` : ""].filter(Boolean);
      }
      break;
    case "VOID_ROUND":
      view.title = `作废${round}${r.node ? "返厂" : "寄件"}`;
      break;
    case "SUMMARY":
    case "CLOSE":
      view.text = content === order.summary ? "" : content;
      break;
    case "CORRECT": {
      const at = content.lastIndexOf("\n");
      const list = at >= 0 ? parseCorrection(content.slice(at + 1)) : null;
      if (list) Object.assign(view, { text: content.slice(0, at), changes: { verb: "更正", list } });
      break;
    }
    case "UPDATE_INFO": {
      const list = parseChanges(content, INFO_LABELS);
      if (list) Object.assign(view, { text: "", changes: { verb: "修改", list } });
      break;
    }
    case "LINK_DOC":
    case "UNLINK_DOC": {
      const [head, rest] = splitFirstLine(content);
      view.number = head.split(" ").pop();
      view.text = rest;
      break;
    }
  }
  return view;
}
