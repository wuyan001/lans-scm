export async function run({ state, helpers, browser }) {
  const steps = [];
  const failures = [];
  const consoleErrors = [];
  const failedRequests = [];
  const apiNon200 = [];
  const overflow = [];
  const web = state.webUrl;

  const watch = (page, who) => {
    page.on("console", m => m.type() === "error" && consoleErrors.push(`${who}: ${m.text()}`));
    page.on("pageerror", e => consoleErrors.push(`${who} pageerror: ${e}`));
    page.on("requestfailed", r => failedRequests.push(`${who}: ${r.url()} ${r.failure()?.errorText}`));
    page.on("response", async res => {
      if (res.status() >= 400) failedRequests.push(`${who}: ${res.status()} ${res.url()}`);
      if (!res.url().includes("/api/")) return;
      try {
        const b = await res.json();
        if (b && typeof b.code === "number" && b.code !== 200)
          apiNon200.push({ who, path: res.url().replace(web, ""), code: b.code, msg: b.msg });
      } catch {}
    });
  };
  const open = async (who, viewport) => {
    const { ctx, page } = await helpers.newIsolatedPage(viewport);
    watch(page, who);
    page.setDefaultTimeout(10000);
    await helpers.uiLogin(page, who, "pass123");
    return { ctx, page };
  };
  const shot = async (page, name) => {
    await page.waitForTimeout(350);
    await helpers.captureEvidence(page, name);
    const o = await page.evaluate(() => {
      const w = document.documentElement.clientWidth;
      const main = document.querySelector(".app-main .el-scrollbar__wrap");
      const wide = [...document.querySelectorAll(".sd-root *, dialog[open] *")]
        .filter(el => {
          const r = el.getBoundingClientRect();
          return r.width > 0 && r.right > w + 1 && !el.closest(".rounds thead");
        })
        .slice(0, 5)
        .map(el => `${el.tagName}.${el.className}`);
      return {
        doc: document.documentElement.scrollWidth - w,
        main: main ? main.scrollWidth - main.clientWidth : 0,
        wide,
        w
      };
    });
    if (o.doc > 0 || o.main > 0 || o.wide.length) overflow.push({ name, ...o });
  };
  let current;
  const step = async (name, fn) => {
    try {
      await fn();
      steps.push({ step: name, ok: true });
    } catch (e) {
      failures.push({ step: name, error: String(e.message || e).split("\n").slice(0, 6).join(" | ") });
      if (current) {
        await helpers.captureEvidence(current, `FAIL-${name}`).catch(() => {});
        await current.keyboard.press("Escape").catch(() => {});
        const drop = current.getByTestId("confirm-ok");
        if (await drop.count()) await drop.first().click().catch(() => {});
      }
    }
  };
  const t = (page, id) => page.getByTestId(id);
  const toast = (page, text) => t(page, "toast").filter({ hasText: text }).waitFor();
  const png = page => page.screenshot({ type: "png" });
  const img = async page => ({ name: "photo.png", mimeType: "image/png", buffer: await png(page) });
  const textOf = async (page, id) => (await t(page, id).first().innerText()).trim();
  const expect = (cond, msg) => {
    if (!cond) throw new Error(msg);
  };
  const waitText = async (page, id, text) => {
    await t(page, id).filter({ hasText: text }).first().waitFor({ state: "attached" });
  };
  const nav = async (page, leaf) => {
    const link = page.locator(".el-menu-item:visible").filter({ hasText: leaf }).first();
    if (!(await link.count())) await page.locator(":text-is('服务管理'):visible").first().click();
    await link.click();
    await page.waitForLoadState("networkidle");
  };
  const headAction = async (page, testid) => {
    const b = t(page, testid).first();
    if (!(await b.isVisible())) await page.getByRole("button", { name: "更多" }).first().click();
    await b.click();
  };
  const fillNew = async (page, problem, withImage) => {
    await t(page, "new-order").click();
    await t(page, "f-customer").fill("精衡");
    await page.getByRole("option", { name: /杭州精衡/ }).click();
    expect((await t(page, "f-linkman").inputValue()) === "张伟", "linkman not auto-filled");
    await t(page, "f-serial").fill("sn240901");
    await t(page, "f-serial").blur();
    await t(page, "f-type").selectOption({ index: 1 });
    await t(page, "f-problem").fill(problem);
    if (withImage) {
      await page.locator("dialog[open] input[type=file]").setInputFiles(await img(page));
      await page.locator("dialog[open] .thumbs img, dialog[open] img").first().waitFor();
    }
  };

  /* ---------- admin ---------- */
  const A = await open("admin", { width: 1440, height: 900 });
  const admin = A.page;
  current = admin;
  const orders = {};

  await step("sidebar-to-orders", async () => {
    await nav(admin, "服务工单");
    await t(admin, "new-order").waitFor();
    await shot(admin, "01-list-empty-1440");
  });

  await step("create-order-1", async () => {
    await fillNew(admin, "称重结果偏大，放 10kg 砝码显示 10.10kg，客户要求尽快处理。", true);
    await shot(admin, "02-new-drawer");
    await t(admin, "create-submit").click();
    await t(admin, "order-code").waitFor();
    orders.a = { code: await textOf(admin, "order-code"), url: admin.url() };
    await shot(admin, "03-detail-new-admin");
  });

  await step("assign-order-1", async () => {
    await t(admin, "act-assign").click();
    await t(admin, "assign-user").locator("option", { hasText: "陈芳" }).waitFor({ state: "attached" });
    const v = await t(admin, "assign-user").locator("option", { hasText: "陈芳" }).getAttribute("value");
    await t(admin, "assign-user").selectOption(v);
    await t(admin, "assign-submit").click();
    await toast(admin, "已转派给");
    await waitText(admin, "order-assignee", "陈芳");
  });

  await step("create-order-2-duplicate-warning", async () => {
    await admin.getByRole("link", { name: "返回工单列表" }).click();
    await fillNew(admin, "打印标签内容错位，偶尔不出纸。", false);
    await t(admin, "serial-hint").getByText("服务过").waitFor();
    await shot(admin, "04-new-drawer-duplicate");
    await admin.keyboard.press("Escape");
    await admin.getByText("放弃填写的内容？").waitFor();
    await admin.getByRole("button", { name: "继续填写" }).click();
    await t(admin, "create-assign").click();
    await t(admin, "assign-user").locator("option", { hasText: "陈芳" }).waitFor({ state: "attached" });
    const v = await t(admin, "assign-user").locator("option", { hasText: "陈芳" }).getAttribute("value");
    await t(admin, "assign-user").selectOption(v);
    await t(admin, "create-submit").click();
    await toast(admin, "已创建并派给 陈芳");
    orders.b = { code: await textOf(admin, "order-code"), url: admin.url() };
  });

  await step("create-order-3-and-badge", async () => {
    await admin.getByRole("link", { name: "返回工单列表" }).click();
    await fillNew(admin, "屏幕不亮。", false);
    await t(admin, "create-submit").click();
    await t(admin, "order-code").waitFor();
    orders.c = { code: await textOf(admin, "order-code"), url: admin.url() };
    const badge = admin.locator('[data-testid="todo-badge"]:visible');
    await badge.waitFor();
    expect(/(^|\D)1$/.test((await badge.textContent()).trim()), "badge should be 1: " + (await badge.textContent()));
  });

  await step("edit-info-unchanged", async () => {
    await admin.getByRole("button", { name: "修改基本信息" }).click();
    await t(admin, "info-submit").click();
    await toast(admin, "没有改动");
  });

  await step("create-cancel", async () => {
    await admin.goto(`${web}/#/servicedesk/order`);
    await t(admin, "row").first().waitFor();
    const before = await textOf(admin, "list-scope");
    await t(admin, "new-order").click();
    await t(admin, "create-assign").click();
    await t(admin, "assign-user").locator("option", { hasText: "陈芳" }).waitFor({ state: "attached" });
    const v = await t(admin, "assign-user").locator("option", { hasText: "陈芳" }).getAttribute("value");
    await t(admin, "assign-user").selectOption(v);
    await admin.locator("dialog[open]").getByRole("button", { name: "取消" }).click();
    await admin.getByText("放弃填写的内容？").waitFor();
    await t(admin, "confirm-ok").click();
    await admin.locator("dialog[open]").waitFor({ state: "detached" });
    await t(admin, "list-scope").waitFor();
    expect((await textOf(admin, "list-scope")) === before, "list total changed after cancelling create");
  });

  /* ---------- chenfang ---------- */
  const C = await open("chenfang", { width: 1440, height: 900 });
  const chen = C.page;
  current = chen;

  await step("chen-list", async () => {
    await chen.goto(`${web}/#/servicedesk/order`);
    await t(chen, "row").first().waitFor();
    expect((await t(chen, "row").count()) === 2, "chen should have 2 todo rows");
    await shot(chen, "08-list-chen-1440");
    await t(chen, "view-all").click();
    await chen.locator(`[data-testid=row][data-code="${orders.c.code}"]`).waitFor();
    await t(chen, "search").fill("240901");
    await chen.locator(`[data-testid=row][data-code="${orders.a.code}"]`).waitFor();
    await t(chen, "search").fill("不存在的客户");
    await chen.getByText("没有匹配的工单").waitFor();
    await t(chen, "search").fill("精衡");
    await t(chen, "row").first().waitFor();
    await chen.locator(`[data-testid=row][data-code="${orders.a.code}"] .code`).click();
    await t(chen, "order-code").waitFor();
    await chen.goBack();
    await t(chen, "row").first().waitFor();
    expect((await t(chen, "search").inputValue()) === "精衡", "filter not restored on back");
    await chen.goForward();
    await t(chen, "order-code").waitFor();
    await chen.reload();
    await t(chen, "order-code").waitFor();
    expect((await textOf(chen, "order-code")) === orders.a.code, "refresh lost order");
  });

  await step("readonly-colleague", async () => {
    await chen.goto(orders.c.url);
    await waitText(chen, "order-code", orders.c.code);
    const note = t(chen, "readonly-note");
    await note.waitFor();
    expect((await note.innerText()).includes("只能查看"), "colleague should see view-only explanation");
    expect((await t(chen, "note-text").count()) === 0, "readonly colleague must not see note composer");
    await chen.goto(orders.a.url);
    await waitText(chen, "order-code", orders.a.code);
    await t(chen, "note-text").waitFor();
  });

  await step("measure-ship", async () => {
    await headAction(chen, "act-measure");
    await t(chen, "measure-select").locator("option", { hasText: "配件邮寄" }).waitFor({ state: "attached" });
    await t(chen, "measure-select").selectOption({ label: "配件邮寄" });
    await chen.locator("dialog[open]").getByRole("button", { name: "今天" }).click();
    await t(chen, "measure-submit").click();
    await toast(chen, "对策已设为配件邮寄");
    await headAction(chen, "act-ship");
    await t(chen, "ship-submit").click();
    await t(chen, "form-error").filter({ hasText: "填快递单号" }).waitFor();
    await t(chen, "ship-no").fill("SF1234567890");
    await t(chen, "ship-submit").click();
    await toast(chen, "已登记寄出");
  });

  await step("return-nodes", async () => {
    await headAction(chen, "act-measure");
    await t(chen, "measure-select").locator("option", { hasText: "整机返修" }).waitFor({ state: "attached" });
    await t(chen, "measure-select").selectOption({ label: "整机返修" });
    await t(chen, "measure-submit").click();
    await toast(chen, "对策已设为整机返修");
    for (let i = 0; i < 4; i++) {
      await headAction(chen, "act-node");
      await t(chen, "node-select").waitFor();
      const node = await t(chen, "node-select").inputValue();
      if (await t(chen, "node-no").count()) await t(chen, "node-no").fill(`YT00${i}88776655`);
      await t(chen, "node-submit").click();
      await t(chen, "node-submit").waitFor({ state: "detached" });
      steps.push({ step: `node-${node}`, ok: true });
    }
    await shot(chen, "14-return-done");
  });

  await step("return-round-2-void", async () => {
    const pageErrorsBefore = consoleErrors.filter(e => e.includes("pageerror")).length;
    await t(chen, "act-newround").click();
    await chen.locator("dialog[open]").getByText("开始第 2 轮返厂？").waitFor();
    await t(chen, "confirm-ok").click();
    await toast(chen, "已开始第 2 轮返厂");
    await t(chen, "act-void").click();
    await t(chen, "void-reason").fill("客户要求先寄回检查");
    await t(chen, "void-submit").click();
    await toast(chen, "第 2 轮返厂已作废");
    await chen.locator(".void-note").waitFor();
    const last = t(chen, "last-round");
    await last.waitFor();
    const lastText = await last.innerText();
    expect(lastText.includes("第 1 轮已发走"), `last-round missing round 1 title: ${lastText}`);
    expect(lastText.includes("YT00088776655"), `last-round missing round 1 inbound tracking: ${lastText}`);
    expect(lastText.includes("YT00388776655"), `last-round missing round 1 outbound tracking: ${lastText}`);
    expect(!lastText.includes("undefined"), `last-round rendered undefined: ${lastText}`);
    expect(
      consoleErrors.filter(e => e.includes("pageerror")).length === pageErrorsBefore,
      "voiding return round 2 raised pageerror"
    );
  });

  await step("process-note-with-image", async () => {
    await chen.getByRole("button", { name: "插入校准模板" }).click();
    await chen.locator(".sec-composer input[type=file]").setInputFiles(await img(chen));
    await chen.locator(".sec-composer img").first().waitFor();
    await t(chen, "note-text").press("Control+Enter");
    await chen.getByText("还有 __ 没填").waitFor();
    expect((await chen.locator('[data-testid=record][data-action="PROCESS"]').count()) === 0, "blank template submitted");
    await t(chen, "note-text").fill(
      "校准前：10kg 砝码显示 10.10kg，偏差 100g。处理：重新标定。校准后：同一砝码显示 10.00kg。"
    );
    await t(chen, "note-text").press("Control+Enter");
    await toast(chen, "处理记录已添加");
    const rec = chen.locator('[data-testid=record][data-action="PROCESS"]').first();
    await rec.scrollIntoViewIfNeeded();
    await rec.locator(".calib").waitFor();
    expect((await rec.locator(".calib").count()) === 1, "calibration card should not double render");
    expect((await rec.innerText()).includes("处理：重新标定。"), "remaining sentence missing from calibration record");
    await rec.locator("img").first().waitFor();
    await rec.locator("img").first().click();
    await chen.locator("dialog[open] img").waitFor();
    await chen.keyboard.press("Escape");
    await chen.locator("dialog[open]").waitFor({ state: "detached" });
  });

  await step("dirty-leave-guard", async () => {
    await t(chen, "note-text").fill("没提交的内容");
    await chen.getByRole("link", { name: "返回工单列表" }).click();
    await chen.locator("dialog[open]").waitFor();
    await chen.keyboard.press("Escape");
    await chen.locator("dialog[open]").waitFor({ state: "detached" });
    expect((await textOf(chen, "order-code")) === orders.a.code, "left page despite cancel");
    await t(chen, "note-text").fill("");
  });

  await step("finish-reopen-summary-close", async () => {
    await headAction(chen, "act-finish");
    await toast(chen, "已处理完成");
    await t(chen, "act-reopen").click();
    await chen.locator("dialog[open]").getByText("工单回到处理中，已暂存的总结会保留。").waitFor();
    await t(chen, "reopen-reason").fill("复核总结后再关闭");
    await t(chen, "reopen-submit").click();
    await toast(chen, "已退回处理");
    await headAction(chen, "act-finish");
    await t(chen, "sum-close").waitFor();
    await t(chen, "sum-close").click();
    await t(chen, "form-error").filter({ hasText: "写下处理总结" }).waitFor();
    expect((await chen.locator("dialog[open]").count()) === 0, "missing fields must not open close dialog");
    await t(chen, "sum-cause").fill("传感器零点漂移");
    await t(chen, "sum-text").fill("更换传感器并重新校准，复测合格。");
    await t(chen, "sum-tag").locator("option", { hasText: "计量问题" }).waitFor({ state: "attached" });
    await t(chen, "sum-tag").selectOption({ label: "计量问题" });
    await t(chen, "sum-quality").check();
    await t(chen, "sum-calibration").check();
    await t(chen, "sum-save").click();
    await toast(chen, "总结已暂存");
    await t(chen, "sum-close").click();
    await chen.locator("dialog[open]").getByText("关闭后不能退回处理").waitFor();
    await t(chen, "confirm-ok").click();
    await toast(chen, "服务已关闭");
    await waitText(chen, "order-status", "已关闭");
    await shot(chen, "20-closed");
  });

  await step("post-close-correction", async () => {
    await t(chen, "act-correct").click();
    await t(chen, "correct-text").fill("复核后确认客户现场也需要培训。");
    expect((await t(chen, "cor-fee").count()) === 0, "non-admin sees fee amendment");
    expect((await t(chen, "act-void-order").count()) === 0, "non-admin sees void button");
    await chen.locator(".sec-correct").getByTestId("sum-training").check();
    await chen.locator(".correct-preview").getByText("将要记录").waitFor();
    await t(chen, "correct-submit").click();
    await toast(chen, "已追加更正");
    await chen.locator('[data-testid=record][data-action="CORRECT"]').waitFor();
  });

  await step("admin-amend-closed-order", async () => {
    current = admin;
    await admin.goto(orders.a.url);
    await t(admin, "act-correct").click();
    await t(admin, "correct-text").fill("费用和保修当时录错了。");
    await t(admin, "cor-fee").fill("120");
    await t(admin, "cor-warranty").selectOption("OUT");
    await t(admin, "cor-summary").fill("更换传感器并重新校准，复测合格。\n另换密封圈；已告知客户。");
    await admin.locator(".correct-preview").getByText("将要记录").waitFor();
    await t(admin, "correct-submit").click();
    await toast(admin, "已追加更正");
    const rec = admin.locator('[data-testid=record][data-action="CORRECT"]').first();
    await rec.waitFor();
    const text = await rec.innerText();
    for (const part of ["费用", "120.00", "保修外", "另换密封圈；已告知客户。", "（空）"])
      expect(text.includes(part), `amendment record missing ${part}: ${text}`);
    expect((await admin.locator(".sec-summary").innerText()).includes("已更正"), "summary lacks 已更正");
    await shot(admin, "22-amended");
    current = chen;
  });

  await step("all-includes-closed", async () => {
    await chen.goto(`${web}/#/servicedesk/order`);
    await t(chen, "row").first().waitFor();
    await t(chen, "view-all").click();
    await t(chen, "search").fill(orders.a.code);
    const row = chen.locator(`[data-testid=row][data-code="${orders.a.code}"]`);
    await row.waitFor();
    expect((await row.innerText()).includes("已关闭"), "closed order missing in 全部");
  });

  await step("link-unlink-doc", async () => {
    await chen.goto(orders.b.url);
    await waitText(chen, "order-code", orders.b.code);
    const pick = async () => {
      await t(chen, "act-linkdoc").click();
      const item = chen.locator('[data-testid="doc-item"][data-code="CK20261210001"]');
      await item.waitFor();
      /* 先看明细，确认不会因为点在列表上就关联 */
      await item.getByTestId("doc-preview").click();
      const detail = chen.locator("dialog[open]").last();
      await detail.getByText("货品").waitFor();
      expect((await chen.locator("dialog[open]").count()) === 2, "doc preview should open a second dialog");
      await chen.keyboard.press("Escape");
      await chen.locator("dialog[open]").waitFor({ state: "attached" });
      expect((await chen.locator("dialog[open]").count()) === 1, "preview close should return to picker");
      await item.getByTestId("doc-link").waitFor();
      /* 其他客户的单据先确认；取消不关联 */
      const other = chen.locator('[data-testid="doc-item"][data-code="CK20261215002"]');
      await other.waitFor();
      await other.getByTestId("doc-link").click();
      const confirm = chen.locator("dialog[open]").filter({ hasText: "关联其他客户的单据" });
      await confirm.waitFor();
      await confirm.getByRole("button", { name: "取消" }).click();
      await confirm.waitFor({ state: "detached" });
      /* 本客户的单据直接关联 */
      await item.getByTestId("doc-link").click();
      await toast(chen, "已关联 CK20261210001");
    };
    await pick();
    await chen.locator(".doc-row").first().click();
    await chen.locator("dialog[open]").getByText("CK20261210001").first().waitFor();
    await chen.keyboard.press("Escape");
    await t(chen, "doc-unlink").click();
    await chen.locator("dialog[open]").getByText("处理记录会保留关联和撤销两条。").waitFor();
    await t(chen, "confirm-ok").click();
    await toast(chen, "已撤销关联");
    await pick();
  });

  await step("ship-void-newround", async () => {
    await headAction(chen, "act-measure");
    await t(chen, "measure-select").locator("option", { hasText: "配件邮寄" }).waitFor({ state: "attached" });
    await t(chen, "measure-select").selectOption({ label: "配件邮寄" });
    await chen.locator("dialog[open]").getByRole("button", { name: "明天" }).click();
    await t(chen, "measure-submit").click();
    await toast(chen, "对策已设为配件邮寄");
    await t(chen, "act-void").click();
    await t(chen, "void-reason").fill("客户暂时不需要配件");
    await t(chen, "void-submit").click();
    await chen.locator(".void-note").waitFor();
    expect((await t(chen, "last-round").count()) === 0, "order B has no earlier finished round");
    await t(chen, "act-newround").click();
    await t(chen, "newround-submit").waitFor();
    await chen.locator("dialog[open]").getByRole("button", { name: "明天" }).click();
    await t(chen, "newround-submit").click();
    await chen.locator(".void-note").waitFor({ state: "detached" });
    await shot(chen, "26-new-round");
  });

  await step("stale-version-conflict", async () => {
    const other = await C.ctx.newPage();
    watch(other, "chenfang-tab2");
    await other.goto(orders.b.url);
    await t(other, "note-text").waitFor();
    await t(chen, "note-text").fill("第一个页面写的记录");
    await t(chen, "note-submit").click();
    await toast(chen, "处理记录已添加");
    await t(other, "note-text").fill("第二个页面写的记录");
    await t(other, "note-submit").click();
    await other.getByText("已被他人更新").first().waitFor();
    await other.close();
  });

  /* ---------- admin: settings and report ---------- */
  current = admin;
  await step("settings", async () => {
    await nav(admin, "服务设置");
    await admin.getByRole("heading", { name: "服务设置" }).waitFor();
    const sw = admin.getByRole("switch", { name: "客诉回访：我方寄配件" });
    await sw.click();
    await toast(admin, "我方寄配件已打开");
    await sw.click();
    await toast(admin, "我方寄配件已关闭");
    await admin.getByRole("button", { name: "新增对策" }).click();
    await admin.getByRole("textbox", { name: "新对策名称" }).fill("上门服务");
    await admin.getByRole("button", { name: "保存名称" }).click();
    await toast(admin, "已新增“上门服务”");
    await admin.getByRole("button", { name: "改名 上门服务" }).click();
    await admin.getByRole("textbox", { name: "对策名称" }).fill("上门维修");
    await admin.getByRole("button", { name: "保存名称" }).click();
    await toast(admin, "已改名为“上门维修”");
    await admin.getByRole("button", { name: "停用上门维修" }).click();
    await admin.locator("dialog[open]").getByText("以后不能再选，历史记录保留。").waitFor();
    await t(admin, "confirm-ok").click();
    await toast(admin, "已停用“上门维修”");
    await admin.getByRole("button", { name: "给硬件问题新增子标签" }).click();
    await admin.getByRole("textbox", { name: "新标签名称" }).fill("传感器");
    await admin.getByRole("button", { name: "保存名称" }).click();
    await toast(admin, "已新增“传感器”");
    await admin.getByRole("button", { name: "停用硬件问题" }).click();
    await admin.locator("dialog[open]").getByText("3 个下级标签").waitFor();
    await t(admin, "confirm-ok").click();
    await toast(admin, "已停用“硬件问题”");
    await admin.getByText("随上级停用").first().waitFor();
    expect((await admin.getByRole("button", { name: "停用传感器" }).count()) === 0, "child under disabled parent should not have 停用");
    await shot(admin, "29-settings-1440");
    await admin.getByRole("button", { name: "启用硬件问题" }).click();
    await toast(admin, "已启用“硬件问题”");
  });

  await step("report", async () => {
    await nav(admin, "统计报表");
    await t(admin, "m-total").waitFor();
    expect((await t(admin, "m-total").getAttribute("data-value")) === "3", "m-total should be 3");
    expect(
      (await admin.locator(".distribution .drow").filter({ hasText: "未关闭" }).count()) === 0,
      "distribution should not contain 未关闭 row"
    );
    await t(admin, "m-unclosed").waitFor();
    await admin.locator(".rounds tbody tr").first().waitFor();
    await shot(admin, "30-report-1440");
    await t(admin, "m-parts").click();
    await t(admin, "row").first().waitFor();
    expect((await t(admin, "row").count()) === 1, "parts drill should list 1 order");
    expect((await t(admin, "row").first().getAttribute("data-code")) === orders.b.code, "wrong drill order");
    await admin.getByRole("link", { name: "返回统计报表" }).click();
    await admin.locator(".rounds tbody tr").first().click();
    await t(admin, "order-code").waitFor();
    expect((await textOf(admin, "order-code")) === orders.a.code, "repair row opened wrong order");
  });

  await step("void-order", async () => {
    current = admin;
    /* 有未办完的寄件和关联单据的工单先拦住 */
    await admin.goto(orders.b.url);
    await waitText(admin, "order-code", orders.b.code);
    await t(admin, "act-void-order").click();
    await t(admin, "void-order-blocked").waitFor();
    expect(await t(admin, "void-order-submit").isDisabled(), "blocked void still submittable");
    await admin.keyboard.press("Escape");
    await admin.locator("dialog[open]").waitFor({ state: "detached" });

    await admin.goto(orders.a.url);
    await waitText(admin, "order-code", orders.a.code);
    await t(admin, "act-void-order").click();
    await t(admin, "void-order-submit").click();
    await admin.getByText("写下作废原因。").waitFor();
    await t(admin, "void-order-reason").fill("客户选错，已重新建单。");
    await shot(admin, "31-void-modal");
    await t(admin, "void-order-submit").click();
    await toast(admin, "工单已作废");
    await waitText(admin, "order-status", "已作废");
    expect((await t(admin, "readonly-note").innerText()).includes("客户选错"), "void reason not shown");
    for (const id of ["act-void-order", "act-correct", "act-assign", "note-text"])
      expect((await t(admin, id).count()) === 0, `voided order still offers ${id}`);
    await shot(admin, "32-voided-1440");
    await admin.setViewportSize({ width: 390, height: 844 });
    await shot(admin, "33-voided-390");
    await admin.setViewportSize({ width: 1440, height: 900 });
    await nav(admin, "统计报表");
    await t(admin, "m-total").waitFor();
    expect((await t(admin, "m-total").getAttribute("data-value")) === "2", "voided order still in report");
    current = chen;
  });

  /* ---------- responsive overflow check ---------- */
  current = chen;
  await step("responsive-widths", async () => {
    for (const [w, h] of [
      [1280, 800],
      [768, 1024],
      [390, 844]
    ]) {
      await chen.setViewportSize({ width: w, height: h });
      await chen.goto(`${web}/#/servicedesk/order`);
      await t(chen, "row").first().waitFor({ timeout: 10000 }).catch(async () => {
        await t(chen, "row").first().waitFor();
      });
      await shot(chen, `40-list-${w}`);
      await chen.goto(orders.b.url);
      await t(chen, "order-code").waitFor();
      await shot(chen, `41-detail-${w}`);
    }
  });

  await step("mobile-390", async () => {
    const drawerTo = async (m, label) => {
      await m.locator(".hamburger-container").waitFor();
      await m.locator(".hamburger-container").tap();
      await m.waitForTimeout(300);
      const leaf = m.locator(".sidebar-container .el-menu-item").filter({ hasText: label }).first();
      if (!(await leaf.isVisible())) {
        await m.locator(".sidebar-container .el-sub-menu__title").filter({ hasText: "服务管理" }).first().tap();
        await m.waitForTimeout(300);
      }
      await leaf.tap();
    };
    /* admin：抽屉进服务设置，验证遮罩关闭与触屏提示 */
    const actx = await browser.newContext({ viewport: { width: 390, height: 844 }, hasTouch: true });
    const a = await actx.newPage();
    watch(a, "mobile-admin");
    current = a;
    await helpers.uiLogin(a, "admin", "pass123");
    await drawerTo(a, "服务设置");
    await a.getByRole("heading", { name: "服务设置" }).waitFor();
    await a.waitForTimeout(300);
    expect((await a.locator(".app-mask:visible").count()) === 0, "host mask still blocks after drawer navigation");
    const tip = a.locator(".page-settings .tip").first();
    await tip.tap();
    const pop = a.locator(".sd-tip-layer .tip-pop");
    await pop.waitFor();
    const tipRect = await pop.boundingBox();
    expect(
      !!tipRect && tipRect.x >= 0 && tipRect.x + tipRect.width <= 390 && tipRect.y >= 0 && tipRect.y + tipRect.height <= 844,
      "tip out of viewport"
    );
    expect((await pop.innerText()).trim().length > 0, "empty tip text");
    await shot(a, "60-mobile-tip-390");
    await tip.tap();
    await pop.waitFor({ state: "detached" });
    await actx.close();

    /* chenfang：抽屉进服务工单，验证遮罩、筛选计数、清空与表单滚进视口 */
    const mctx = await browser.newContext({ viewport: { width: 390, height: 844 }, hasTouch: true });
    const m = await mctx.newPage();
    watch(m, "mobile");
    current = m;
    await helpers.uiLogin(m, "chenfang", "pass123");
    await drawerTo(m, "服务工单");
    await t(m, "row").first().waitFor();
    await m.waitForTimeout(300);
    expect((await m.locator(".app-mask:visible").count()) === 0, "host mask still blocks service order page");

    /* 390 折叠筛选的计数与清空 */
    await m.locator(".filter-toggle").tap();
    await t(m, "search-serial").fill("240901");
    await t(m, "filter-type").selectOption({ index: 1 });
    await m.waitForTimeout(500);
    await m.locator(".filter-toggle").tap();
    await m.locator(".filter-toggle").filter({ hasText: "筛选 2" }).waitFor();
    const clearVisible = await m.locator(".f-clear").isVisible();
    expect(clearVisible, "清空 should stay visible while filters collapsed");
    await shot(m, "61-mobile-filters-390");

    /* 清空后从列表进详情，滚到底部点底栏登记寄出，表单滚进视口 */
    await m.locator(".f-clear").tap();
    await m.locator(`[data-testid=row][data-code="${orders.b.code}"]`).waitFor();
    await m.locator(`[data-testid=row][data-code="${orders.b.code}"] .code`).tap();
    await m.locator('[data-testid="order-code"]').waitFor();
    await m.waitForTimeout(300);
    await m.evaluate(() => {
      const el = document.querySelector(".app-main .el-scrollbar__wrap");
      if (el) el.scrollTop = el.scrollHeight;
    });
    await m.waitForTimeout(200);
    await t(m, "act-ship").tap();
    await m.locator(".inline-anchor").first().waitFor();
    await m.waitForTimeout(900);
    const metrics = await m.evaluate(() => {
      const box = sel => {
        const e = document.querySelector(sel);
        if (!e) return null;
        const r = e.getBoundingClientRect();
        return { top: Math.round(r.top), bottom: Math.round(r.bottom) };
      };
      return {
        title: box(".inline-anchor h3"),
        shipNo: box('[data-testid="ship-no"]'),
        vh: window.innerHeight,
        vw: window.innerWidth
      };
    });
    expect(!!metrics.title && metrics.title.top >= 0 && metrics.title.bottom <= metrics.vh - 56, "form title not in view");
    expect(
      !!metrics.shipNo && metrics.shipNo.top >= 0 && metrics.shipNo.bottom <= metrics.vh - 56,
      "ship-no not above bottom bar"
    );
    await shot(m, "62-mobile-ship-form-390");
    await mctx.close();
    current = chen;
  });

  /* ---------- zhouting unauthorized ---------- */
  await step("zhouting-no-menu-no-todocount", async () => {
    const todoCalls = [];
    const Z = await open("zhouting", { width: 1440, height: 900 });
    current = Z.page;
    Z.page.on("request", r => r.url().includes("/serviceOrder/todoCount") && todoCalls.push(r.url()));
    await Z.page.waitForTimeout(800);
    expect((await Z.page.getByText("服务管理", { exact: true }).count()) === 0, "zhouting sees service menu");
    expect(!todoCalls.length, "zhouting called todoCount");
    await shot(Z.page, "50-zhouting-home");
    await Z.ctx.close();
  });

  await C.ctx.close();
  await A.ctx.close();

  const dbOrders = Number(helpers.sql("SELECT COUNT(*) FROM service_order WHERE enterpriseId = 9001;"));
  expect(dbOrders === 3, `Expected 3 orders in MySQL for tenant 9001, got ${dbOrders}`);

  return {
    passed: !failures.length && !overflow.length && !consoleErrors.length && !failedRequests.length,
    failures,
    overflow,
    consoleErrors,
    failedRequests,
    apiNon200,
    orders,
    dbOrders,
    steps
  };
}
