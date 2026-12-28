// Live HTTP & concurrency proof for the Service Management backend.
// Usage: node .agents/skills/verify-lans-scm/scripts/journeys/service-desk-api.mjs <run-id>
import fs from "node:fs";
import os from "node:os";
import zlib from "node:zlib";
import crypto from "node:crypto";
import path from "node:path";
import { execFileSync } from "node:child_process";

const runId = process.argv[2];
if (!runId) {
  console.error("Usage: node service-desk-api.mjs <run-id>");
  process.exit(2);
}

const MYSQL_HOME = process.env.MYSQL_HOME || "/Users/tapp/.local/egg-verify/mysql-8.0.46-macos15-arm64";
const state = JSON.parse(fs.readFileSync(`/tmp/lans-scm-verify-${runId}/state.json`, "utf8"));
const scratchDir = fs.mkdtempSync(path.join(os.tmpdir(), "sd-api-imgs-"));
const log = [];
let passed = 0;
let failed = 0;
const say = s => {
  log.push(s);
  console.log(s);
};
function check(label, okVal, detail) {
  if (okVal) {
    passed++;
    say(`PASS ${label}`);
  } else {
    failed++;
    say(`FAIL ${label} :: ${JSON.stringify(detail)?.slice(0, 600)}`);
  }
}
const sql = q =>
  execFileSync(
    path.join(MYSQL_HOME, "bin", "mysql"),
    [`--socket=${state.mysqlSock}`, "-u", "root", "-N", "-B", state.dbName],
    { input: q, encoding: "utf8" }
  ).trim();

const tokens = {};
async function login(u) {
  const r = await fetch(`${state.webUrl}/api/login`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ username: u, password: "pass123" })
  });
  tokens[u] = (await r.json()).data.accessToken;
}
async function call(user, method, p, body) {
  const r = await fetch(`${state.webUrl}/api${p}`, {
    method,
    headers: {
      Authorization: tokens[user],
      ...(body !== undefined ? { "Content-Type": "application/json" } : {})
    },
    body: body === undefined ? undefined : typeof body === "string" ? body : JSON.stringify(body)
  });
  const text = await r.text();
  let json;
  try {
    json = JSON.parse(text);
  } catch {
    json = { raw: text };
  }
  return { http: r.status, ...json };
}
const get = (u, p) => call(u, "GET", p);
const post = (u, p, b) => call(u, "POST", p, b);
const ok = r => r.http === 200 && r.code === 200;
async function must(label, promise) {
  const r = await promise;
  if (!ok(r)) check(label, false, r);
  return r.data;
}
async function rejects(label, promise, pattern, code = 500) {
  const r = await promise;
  check(`${label} -> ${r.code} "${r.msg}"`, r.http === 200 && r.code === code && (!pattern || pattern.test(r.msg ?? "")), r);
}

function png(w, h) {
  const crcTable = Array.from({ length: 256 }, (_, n) => {
    let c = n;
    for (let k = 0; k < 8; k++) c = c & 1 ? 0xedb88320 ^ (c >>> 1) : c >>> 1;
    return c >>> 0;
  });
  const crc = b => {
    let c = 0xffffffff;
    for (const x of b) c = crcTable[(c ^ x) & 0xff] ^ (c >>> 8);
    return (c ^ 0xffffffff) >>> 0;
  };
  const chunk = (t, d) => {
    const len = Buffer.alloc(4);
    len.writeUInt32BE(d.length);
    const td = Buffer.concat([Buffer.from(t), d]);
    const c = Buffer.alloc(4);
    c.writeUInt32BE(crc(td));
    return Buffer.concat([len, td, c]);
  };
  const ihdr = Buffer.alloc(13);
  ihdr.writeUInt32BE(w, 0);
  ihdr.writeUInt32BE(h, 4);
  ihdr[8] = 8;
  ihdr[9] = 2;
  const raw = Buffer.concat(Array.from({ length: h }, () => Buffer.concat([Buffer.from([0]), crypto.randomBytes(w * 3)])));
  return Buffer.concat([
    Buffer.from([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a]),
    chunk("IHDR", ihdr),
    chunk("IDAT", zlib.deflateSync(raw, { level: 0 })),
    chunk("IEND", Buffer.alloc(0))
  ]);
}

try {
  const images = [];
  for (let i = 0; i < 3; i++) images.push(`data:image/png;base64,${png(405, 405).toString("base64")}`);
  for (let i = 0; i < 3; i++) {
    const src = path.join(scratchDir, `n${i}.png`);
    const dst = path.join(scratchDir, `n${i}.jpg`);
    fs.writeFileSync(src, png(600, 600));
    execFileSync("sips", ["-s", "format", "jpeg", "-s", "formatOptions", "80", src, "--out", dst], { stdio: "ignore" });
    images.push(`data:image/jpeg;base64,${fs.readFileSync(dst).toString("base64")}`);
  }
  say(`image bytes: ${images.map(s => Buffer.from(s.split(",")[1], "base64").length).join(", ")}; JSON ${(JSON.stringify(images).length / 1e6).toFixed(2)} MB`);

  for (const u of ["admin", "chenfang", "liqiang", "zhouting", "other_admin", "fresh_admin"]) await login(u);

  const fmt = d => new Date(d.getTime() + 8 * 3600e3).toISOString().slice(0, 19).replace("T", " ");
  const today = fmt(new Date()).slice(0, 10);
  const day = n => fmt(new Date(Date.now() + n * 86400e3)).slice(0, 10);
  const month = today.slice(0, 7);

  const routes = await must("routes", get("admin", "/route/getRoutes"));
  const sd = routes.find(r => r.name === "ServiceDesk");
  check(
    "menu tree ServiceDesk -> Order/Report/Setting with admin roles",
    sd?.path === "/servicedesk" &&
      sd.children.map(c => c.name).join() === "ServiceOrder,ServiceReport,ServiceSetting" &&
      sd.children.every(c => c.meta.roles.includes("role_qygly") && c.meta.roles.includes("role_sys")),
    sd
  );
  check(
    "menu seed not duplicated after two runs",
    sql("SELECT COUNT(*) FROM menu WHERE name IN ('ServiceDesk','ServiceOrder','ServiceReport','ServiceSetting')") === "4" &&
      sql("SELECT COUNT(*) FROM menu_role mr JOIN menu m ON m.id=mr.menu_id WHERE m.name='ServiceSetting'") === "2"
  );

  const parallel = await Promise.all(Array.from({ length: 8 }, () => get("fresh_admin", "/serviceDict/list")));
  check("8 concurrent first reads on fresh tenant succeed with 11 rows", parallel.every(r => ok(r) && r.data.length === 11), parallel.map(r => r.msg ?? r.data.length));
  const freshDict = parallel[0].data;
  const byName = (dict, n) => dict.find(d => d.name === n);

  let o = await must("fresh create", post("fresh_admin", "/serviceOrder/create", { customerName: "手填客户", serviceType: "KNOWLEDGE", problem: "怎么清零", enterpriseId: 9001, assigneeId: 1001 }));
  const fid = o.order.id;
  check("payload enterpriseId/assigneeId ignored", o.order.enterpriseId === 9003 && o.order.assigneeId === 3001 && o.order.code === `FW${String(fid).padStart(8, "0")}`, o.order);
  const step = async (user, url, body) => {
    const d = await must(url, post(user, `/serviceOrder/${url}`, { id: o.order.id, version: o.order.version, ...body }));
    if (d) o = d;
    return d;
  };
  await step("fresh_admin", "changeMeasure", { measureId: byName(freshDict, "线上服务").id });
  await step("fresh_admin", "finish", {});
  await step("fresh_admin", "close", { summary: "电话指导完成", tagId: byName(freshDict, "软件问题").id });
  check("fresh tenant zero-config order reaches CLOSED", o.order.status === "CLOSED" && o.order.tagName === "软件问题" && Boolean(o.order.closeTime), o.order);

  const dict = await must("dict", get("admin", "/serviceDict/list"));
  const info = await must("serialInfo", get("admin", `/serviceOrder/serialInfo?serialCode=${encodeURIComponent("ｓｎ 240655")}`));
  check("serialInfo normalizes and matches production serial", info.serialCode === "SN240655" && info.goodsName === "ACS-30 防水计重电子秤" && info.serviceCount === 0, info);

  await rejects("7 images", post("admin", "/serviceOrder/create", { customerId: 5001, serviceType: "REPAIR", problem: "x", images: [...images, images[0]] }), /最多 6 张/);
  await rejects("forged png", post("admin", "/serviceOrder/create", { customerId: 5001, serviceType: "REPAIR", problem: "x", images: [`data:image/png;base64,${Buffer.from("not an image").toString("base64")}`] }), /不是 JPEG 或 PNG/);
  await rejects("oversize", post("admin", "/serviceOrder/create", { customerId: 5001, serviceType: "REPAIR", problem: "x", images: [`data:image/png;base64,${png(430, 430).toString("base64")}`] }), /超过 500KB/);
  await rejects("other tenant customer", post("admin", "/serviceOrder/create", { customerId: 6001, serviceType: "REPAIR", problem: "x" }), /客户不存在/);

  o = await must("create with 6 images", post("admin", "/serviceOrder/create", { customerId: 5001, customerName: "乱填", serialCode: "sn 240655", serviceType: "REPAIR", problem: "开机不显示", linkman: "张伟", images }));
  const A = o.order.id;
  const Acode = o.order.code;
  const createRecord = o.records[0].id;
  const stored = await must("recordImages", get("admin", `/serviceOrder/recordImages?recordId=${createRecord}`));
  check("6 images round-trip byte-identical", stored.length === 6 && stored.every((s, i) => s === images[i]), stored.map(s => s.length));

  await step("admin", "assign", { assigneeId: 1002, content: "请跟进" });
  const stale = o.order.version;
  await step("chenfang", "process", { content: "远程排查电源", images: [images[3]] });
  const recordsBefore = sql(`SELECT COUNT(*) FROM service_record WHERE orderId=${A}`);
  await rejects("stale version", post("chenfang", "/serviceOrder/process", { id: A, version: stale, content: "重复提交", images }), /工单已被他人更新/);
  check("stale submit left no extra record", sql(`SELECT COUNT(*) FROM service_record WHERE orderId=${A}`) === recordsBefore);
  const race = await Promise.all(Array.from({ length: 6 }, (_, i) => post("chenfang", "/serviceOrder/process", { id: A, version: o.order.version, content: `并发 ${i}` })));
  check("6 concurrent submits: exactly 1 wins", race.filter(ok).length === 1 && race.filter(r => /已被他人更新/.test(r.msg ?? "")).length === 5, race.map(r => r.msg ?? "ok"));
  o = await must("reload", get("chenfang", `/serviceOrder/detail?id=${A}`));

  await step("chenfang", "changeMeasure", { measureId: byName(dict, "整机返修").id });
  const prevMonthEnd = fmt(new Date(Date.parse(`${month}-01T00:00:00+08:00`) - 3 * 86400e3)).slice(0, 10);
  await step("chenfang", "returnNode", { node: "WAITING", occurTime: `${prevMonthEnd} 08:00:00` });
  await step("chenfang", "returnNode", { node: "TRANSIT", trackingNo: "YT200", occurTime: `${prevMonthEnd} 09:00:00`, images: [images[0]] });
  await step("chenfang", "returnNode", { node: "RECEIVED", occurTime: `${prevMonthEnd} 10:00:00` });
  await step("chenfang", "returnNode", { node: "REPAIRED", occurTime: `${month}-02 10:00:00` });
  await step("chenfang", "returnNode", { node: "SENT", noExpress: true });
  await step("chenfang", "newRound", { type: "RETURN" });
  await step("chenfang", "returnNode", { node: "RECEIVED" });
  await step("chenfang", "returnNode", { node: "REPAIRED" });
  await step("chenfang", "voidRound", { type: "RETURN", content: "修不好，改换货" });

  await step("chenfang", "linkDoc", { docType: "SALE_OUT", docId: 9501, remark: "换传感器" });
  await step("chenfang", "finish", {});
  await step("chenfang", "close", { faultCause: "传感器进水", summary: "更换传感器", tagId: byName(dict, "电源问题").id, statQuality: true, statCalibration: true, warranty: "OUT", feeAmount: 85 });
  await step("admin", "correct", { content: "标签选错", tagId: byName(dict, "计量问题").id, statTraining: true, statQuality: false, images: [images[1]] });

  // Tenant isolation & permissions
  await rejects("other: detail", get("other_admin", `/serviceOrder/detail?id=${A}`), /工单不存在/);
  await rejects("other: images", get("other_admin", `/serviceOrder/recordImages?recordId=${createRecord}`), /工单不存在/);
  await rejects("other: edit our dict", post("other_admin", "/serviceDict/save", { id: byName(dict, "退货").id, name: "被改" }), /字典项不存在/);
  const todo = await get("zhouting", "/serviceOrder/todoCount");
  check("zhouting todoCount -> 200/0", todo.http === 200 && todo.code === 200 && todo.data === 0, todo);
  await rejects("zhouting page", get("zhouting", "/serviceOrder/page"), /无权限访问该功能/, 403);
  await rejects("CS without ServiceReport", get("chenfang", `/serviceReport/monthly?month=${month}`), /无权限/, 403);

  // Cross-month report check
  const rep = await must("report", get("admin", `/serviceReport/monthly?month=${month}`));
  const hours = Math.round(((Date.parse(`${month}-02T10:00:00+08:00`) - Date.parse(`${prevMonthEnd}T10:00:00+08:00`)) / 36e5) * 10) / 10;
  check(
    `report cross-month repair (${hours}h), voided round excluded, paid parts counted`,
    rep.totalCount === 1 && rep.repairRoundCount === 1 && rep.avgRepairHours === hours && rep.partsOrderCount === 1 && rep.partsQty === 3 && rep.repairDetails[0].orderCode === Acode,
    rep
  );

  // Post-close amendment (admin only) and voiding a wrongly created order
  const detailA = async () => (o = await must("reload A", get("admin", `/serviceOrder/detail?id=${A}`)));
  await detailA();
  const amend = { faultCause: "传感器进水", summary: "更换传感器\n另换密封圈；复测 A → B", warranty: "IN", feeAmount: 0, feeRemark: "保修内免费" };
  await rejects("assignee cannot amend fee", post("chenfang", "/serviceOrder/correct", { id: A, version: o.order.version, content: "改费用", amend }), /只有管理员/);
  await rejects("amend without reason", post("admin", "/serviceOrder/correct", { id: A, version: o.order.version, content: " ", amend }), /更正原因/);
  await step("admin", "correct", { content: "保修判断错了", amend });
  const changes = JSON.parse(o.records.at(-1).content.split("\n")[1]);
  check(
    "amendment stored with old and new values",
    o.order.warranty === "IN" && o.order.feeAmount === 0 && o.order.summary === amend.summary &&
      changes.map(c => c.field).join() === "总结,保修,费用,费用说明" &&
      changes[0].before === "更换传感器" && changes[2].before === "85.00" && changes[2].after === "0.00",
    { order: o.order, changes }
  );

  await rejects("assignee cannot void", post("chenfang", "/serviceOrder/voidOrder", { id: A, version: o.order.version, content: "x" }), /只有管理员/);
  await rejects("void with linked doc", post("admin", "/serviceOrder/voidOrder", { id: A, version: o.order.version, content: "建错" }), /请先撤销关联单据/);
  const linkId = o.docs.find(d => !d.revoked).id;
  await rejects("assignee cannot unlink on closed", post("chenfang", "/serviceOrder/unlinkDoc", { id: A, version: o.order.version, linkId }), /已关闭的工单只限管理员/);
  await step("admin", "unlinkDoc", { linkId });
  await rejects("void without reason", post("admin", "/serviceOrder/voidOrder", { id: A, version: o.order.version, content: "" }), /作废原因/);
  const countsBefore = await must("counts", get("admin", "/serviceOrder/viewCounts"));
  await step("admin", "voidOrder", { content: "客户选错，重新建单" });
  check("order voided", o.order.status === "VOIDED" && o.records.at(-1).action === "VOID_ORDER", o.order);
  await rejects("voided order is read-only", post("admin", "/serviceOrder/correct", { id: A, version: o.order.version, content: "再改" }), /已作废/);
  await rejects("other: void", post("other_admin", "/serviceOrder/voidOrder", { id: A, version: o.order.version, content: "x" }), /工单不存在/);
  const after = await must("report after void", get("admin", `/serviceReport/monthly?month=${month}`));
  check("voided order leaves the monthly report", after.totalCount === 0 && after.repairRoundCount === 0 && after.partsOrderCount === 0, after);
  const counts = await must("counts", get("admin", "/serviceOrder/viewCounts"));
  check("voided order leaves 已关闭, stays in 全部", counts.closed === countsBefore.closed - 1 && counts.all === countsBefore.all, { countsBefore, counts });
  const listed = await must("voided filter", get("admin", "/serviceOrder/page?status=VOIDED"));
  check("voided order is still searchable", listed.total === 1 && listed.records[0].id === A, listed);
  const after240655 = await must("serialInfo after void", get("admin", "/serviceOrder/serialInfo?serialCode=SN240655"));
  check("voided order not counted in serial history", after240655.serviceCount === 0, after240655);

  // Nested assign.assigneeId: cross-tenant rejected with zero rows, colleague owns order with CREATE + ASSIGN
  const ordersBeforeAssign = sql("SELECT COUNT(*) FROM service_order");
  await rejects(
    "create with other-tenant assignee",
    post("admin", "/serviceOrder/create", {
      customerId: 5001,
      serviceType: "REPAIR",
      problem: "跨企业指派",
      assign: { assigneeId: 2001 }
    }),
    /请选择本企业在职的责任人/
  );
  check(
    "cross-tenant assign.create created 0 orders",
    sql("SELECT COUNT(*) FROM service_order") === ordersBeforeAssign,
    ordersBeforeAssign
  );
  const withColleague = await must(
    "create with colleague assign",
    post("admin", "/serviceOrder/create", {
      customerId: 5001,
      serviceType: "REPAIR",
      problem: "同事接手",
      assign: { assigneeId: 1003, content: "请李强跟进" }
    })
  );
  const colleagueActions = withColleague.records.map(r => r.action);
  check(
    "colleague assign.create is owned by colleague with CREATE then ASSIGN records",
    withColleague.order.assigneeId === 1003 &&
      withColleague.order.assigneeName === "李强" &&
      withColleague.order.creatorId === 1001 &&
      colleagueActions.join(",") === "CREATE,ASSIGN" &&
      /请李强跟进/.test(withColleague.records[1].content ?? ""),
    {
      order: withColleague.order,
      records: withColleague.records.map(r => ({ action: r.action, content: r.content }))
    }
  );

  // Concurrent doc link race
  const mk = async problem => (await must(problem, post("fresh_admin", "/serviceOrder/create", { customerName: "并发客户", serviceType: "REPAIR", problem }))).order;
  const racers = [await mk("并发关联甲"), await mk("并发关联乙")];
  sql("INSERT INTO orders_sale_outinv (id, code, customerId, customerName, dbilldate, sum, enterpriseId) VALUES (9901,'CK-RACE',0,'并发','2026-12-20',1,9003)");
  const linkRace = await Promise.all(racers.map(r => post("fresh_admin", "/serviceOrder/linkDoc", { id: r.id, version: 0, docType: "SALE_OUT", docId: 9901 })));
  check("concurrent doc link: 1 wins, 1 told owner", linkRace.filter(ok).length === 1 && linkRace.filter(r => /已关联到工单 FW\d{8}/.test(r.msg ?? "")).length === 1, linkRace.map(r => r.msg ?? "ok"));

  const backend = fs.readFileSync(`${state.stateDir}/backend.log`, "utf8");
  check("no unexpected server errors in backend log", !backend.includes("服务管理接口出错"));
  check("image base64 not dumped to log", !backend.includes(images[0].slice(30, 130)));

  say(`\n${passed} passed, ${failed} failed`);
  fs.writeFileSync(path.join(state.evidenceDir, "service-desk-api.log"), log.join("\n") + "\n");
  process.exit(failed ? 1 : 0);
} finally {
  fs.rmSync(scratchDir, { recursive: true, force: true });
}
