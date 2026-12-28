<script setup lang="ts">
/** 月度统计报表。月份放在地址里，返回和刷新不丢 */
import { computed, onMounted, ref } from "vue";
import { useRoute, useRouter } from "vue-router";
import "../styles";
import ServiceIcon from "../components/ServiceIcon.vue";
import SdTip from "../components/SdTip.vue";
import SdDateTime from "../components/SdDateTime.vue";
import SdFeedback from "../components/SdFeedback.vue";
import PageState from "../components/PageState.vue";
import AccessDenied from "../components/AccessDenied.vue";
import { errorText, isForbidden, serviceReportApi, type DrillKey, type MonthlyReport } from "@/api/servicedesk";
import { dateTime, todayText } from "../utils/domain";
import { closeHostDrawer } from "../utils/closeHostDrawer";

defineOptions({ name: "ServiceReport" });

const route = useRoute();
const router = useRouter();
const current = todayText().slice(0, 7);
const queryMonth = typeof route.query.month === "string" ? route.query.month : "";
const month = /^\d{4}-(0[1-9]|1[0-2])$/.test(queryMonth) ? queryMonth : current;

const report = ref<MonthlyReport | null>(null);
const denied = ref(false);
const failed = ref("");

async function load() {
  failed.value = "";
  report.value = null;
  try {
    report.value = await serviceReportApi.monthly(month);
  } catch (e) {
    if (isForbidden(e)) denied.value = true;
    else failed.value = errorText(e);
  }
}
function shiftMonth(ym: string, delta: number) {
  const [y, m] = ym.split("-").map(Number);
  const d = new Date(Date.UTC(y, m - 1 + delta, 1));
  return `${d.getUTCFullYear()}-${String(d.getUTCMonth() + 1).padStart(2, "0")}`;
}
const prevMonth = shiftMonth(current, -1);
function goMonth(value: string) {
  if (/^\d{4}-(0[1-9]|1[0-2])$/.test(value) && value !== month)
    router.replace({ path: "/servicedesk/report", query: { month: value } });
}
const monthValue = computed({
  get: () => month,
  set: (value: string) => goMonth(value)
});
/* 未来的月份不可选 */
function disableFuture(date: Date) {
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, "0")}` > current;
}

const hours = (h: number | null) => (h === null || h === undefined ? "—" : String(Math.round(h * 10) / 10));
const pct = (n: number) => Number(n).toFixed(1);
const DRILL_NAME: Record<DrillKey, string> = {
  total: "总起数",
  unclosed: "未关闭",
  quality: "质量问题",
  training: "培训问题",
  calibration: "需要校准",
  repair: "需要维修",
  parts: "卖出配件",
  repairTime: "维修时间"
};
const drill = (key: DrillKey) => ({
  path: "/servicedesk/order",
  query: { drillMonth: month, drillMetric: key, drillLabel: DRILL_NAME[key] }
});
const unclosedPct = computed(() => {
  const r = report.value;
  return r && r.totalCount ? (r.unclosedCount * 100) / r.totalCount : 0;
});
const rows = computed(() => {
  const r = report.value;
  if (!r) return [];
  return [
    { key: "quality" as DrillKey, name: "质量问题", count: r.qualityCount, pct: r.qualityPct, testid: "m-quality" },
    { key: "training" as DrillKey, name: "培训问题", count: r.trainingCount, pct: r.trainingPct, testid: "m-training" },
    {
      key: "calibration" as DrillKey,
      name: "需要校准",
      count: r.calibrationCount,
      pct: r.calibrationPct,
      testid: "m-calibration"
    },
    { key: "repair" as DrillKey, name: "需要维修", count: r.repairCount, pct: r.repairPct, testid: "m-repair" },
    { key: "parts" as DrillKey, name: "卖出配件", count: r.partsOrderCount, pct: r.partsOrderPct, testid: "m-parts" }
  ];
});
const openOrder = (id: number) => router.push({ path: "/servicedesk/order", query: { id } });
onMounted(() => {
  closeHostDrawer();
  load();
});
</script>

<template>
  <AccessDenied v-if="denied" title="没有统计报表权限" heading="统计报表" back-to-orders />
  <div v-else class="sd-root sd-scope">
    <div class="page page-report">
      <div class="page-head">
        <h1>统计报表</h1>
        <div class="month-pick" data-testid="report-month" :data-value="month">
          <SdDateTime
            v-model="monthValue"
            type="month"
            format="YYYY年MM月"
            value-format="YYYY-MM"
            placeholder="选择月份"
            :disabled-date="disableFuture" />
          <button type="button" class="btn sm" :aria-pressed="month === prevMonth" @click="goMonth(prevMonth)">
            上月
          </button>
          <button type="button" class="btn sm" :aria-pressed="month === current" @click="goMonth(current)">本月</button>
        </div>
      </div>

      <div v-if="failed" class="panel">
        <PageState title="报表没有加载出来" :text="failed" @retry="load" />
      </div>
      <div v-else-if="!report" class="panel" aria-busy="true">
        <p class="empty pad">加载中</p>
      </div>
      <template v-else>
        <section class="panel">
          <div class="kpi">
            <router-link
              class="kpi-cell"
              :to="drill('total')"
              data-testid="m-total"
              :data-value="report.totalCount"
              :data-pct="report.totalCount ? '100.0' : '0.0'">
              <span class="kpi-label">工单总起数</span>
              <span class="kpi-val">
                <b class="num">{{ report.totalCount }}</b>
                <span>起</span>
              </span>
              <span class="kpi-sub">当月新建</span>
            </router-link>
            <router-link
              class="kpi-cell"
              :to="drill('unclosed')"
              data-testid="m-unclosed"
              :data-value="report.unclosedCount"
              :data-pct="pct(unclosedPct)">
              <span class="kpi-label">未关闭</span>
              <span class="kpi-val">
                <b class="num">{{ report.unclosedCount }}</b>
                <span>起</span>
              </span>
              <span class="kpi-sub">占当月新建 {{ pct(unclosedPct) }}%</span>
            </router-link>
            <router-link
              class="kpi-cell"
              :to="drill('repairTime')"
              data-testid="m-time"
              :data-value="report.avgRepairHours === null ? '' : hours(report.avgRepairHours)"
              data-pct=""
              :aria-label="
                report.avgRepairHours === null
                  ? '平均维修时长 暂无数据，查看对应工单'
                  : `平均维修时长 ${hours(report.avgRepairHours)} 小时，查看对应工单`
              ">
              <span class="kpi-label">平均维修时长</span>
              <span class="kpi-val">
                <template v-if="report.avgRepairHours === null">
                  <b class="num kpi-none">暂无数据</b>
                </template>
                <template v-else>
                  <b class="num">{{ hours(report.avgRepairHours) }}</b>
                  <span>小时</span>
                </template>
                <span class="kpi-chev"><ServiceIcon name="chevron-right" :size="14" /></span>
              </span>
              <span class="kpi-sub">当月修好，共 {{ report.repairRoundCount }} 轮</span>
            </router-link>
          </div>
          <div class="dist">
            <div class="sec-head dist-head">
              <div class="dist-title">
                <h2>工单分布</h2>
                <SdTip label="统计口径" :text="`统计时间 ${dateTime(report.statTime)}。已作废的工单不计入。`" />
              </div>
              <p class="sec-sub">按新建月份统计，单张工单可同时命中多项</p>
            </div>
            <div class="distribution">
              <div v-for="row in rows" :key="row.key" class="drow" :class="{ zero: !row.count }">
                <span class="dname-cell">
                  <router-link
                    v-if="row.count"
                    class="dname"
                    :to="drill(row.key)"
                    :data-testid="row.testid"
                    :data-value="row.count"
                    :data-pct="pct(row.pct)">
                    {{ row.name }}
                    <span class="sr">，{{ row.count }} 起，占 {{ pct(row.pct) }}%</span>
                  </router-link>
                  <span v-else class="dname" :data-testid="row.testid" :data-value="row.count" :data-pct="pct(row.pct)">
                    {{ row.name }}
                    <span class="sr">，{{ row.count }} 起，占 {{ pct(row.pct) }}%</span>
                  </span>
                </span>
                <span class="bar" aria-hidden="true">
                  <i :style="{ transform: `scaleX(${Math.min(Math.max(row.pct, 0), 100) / 100})` }" />
                </span>
                <span class="right dcount num" :class="{ 'parts-count': row.key === 'parts' }">
                  {{ row.key === "parts" ? `${row.count} 起（共 ${report.partsQty} 件）` : row.count }}
                </span>
                <span class="right dpct num" aria-hidden="true">{{ pct(row.pct) }}%</span>
                <span class="chev"><ServiceIcon name="chevron-right" :size="14" /></span>
              </div>
            </div>
          </div>
        </section>

        <section class="panel repair" aria-labelledby="rep-h">
          <div class="sec-head">
            <div class="repair-title">
              <div class="repair-title-row">
                <h2 id="rep-h">维修时间明细</h2>
                <SdTip label="维修时间口径" text="取最后一次登记的时间，未修好和已作废的不算。" />
              </div>
              <p class="sec-sub">按修好月份统计，自然小时，共 {{ report.repairRoundCount }} 轮</p>
            </div>
          </div>
          <table v-if="report.repairDetails.length" class="plain-table rounds">
            <caption class="sr">
              维修时间明细
            </caption>
            <thead>
              <tr>
                <th scope="col">工单号</th>
                <th scope="col">客户</th>
                <th scope="col">责任人</th>
                <th scope="col">签收时间</th>
                <th scope="col">修好时间</th>
                <th scope="col" class="right">维修时长</th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="x in report.repairDetails"
                :key="`${x.orderId}-${x.round}`"
                data-row
                :data-code="x.orderCode"
                @click="openOrder(x.orderId)">
                <td data-k="工单号">
                  <a class="num" href="#" @click.prevent.stop="openOrder(x.orderId)">{{ x.orderCode }}</a>
                  <span v-if="x.round > 1" class="hint">第 {{ x.round }} 轮</span>
                </td>
                <td data-k="客户">{{ x.customerName }}</td>
                <td data-k="责任人">{{ x.assigneeName || "–" }}</td>
                <td data-k="签收时间" class="num">{{ dateTime(x.receivedTime) }}</td>
                <td data-k="修好时间" class="num">{{ dateTime(x.repairedTime) }}</td>
                <td data-k="维修时长" class="right">
                  <span class="go">
                    <span>
                      <span class="num">{{ hours(x.hours) }}</span>
                      小时
                    </span>
                    <span class="chev"><ServiceIcon name="chevron-right" :size="14" /></span>
                  </span>
                </td>
              </tr>
            </tbody>
          </table>
          <p v-else class="empty pad">这个月没有修好的返厂</p>
        </section>
      </template>
    </div>
    <SdFeedback />
  </div>
</template>
