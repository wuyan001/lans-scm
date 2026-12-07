<script setup lang="ts">
import { useGoodsDetailHook } from "./hooks/goodsdetailhook";
import { h, ref, onMounted, onBeforeUnmount, nextTick, watch } from "vue";
import echarts from "@/plugins/echarts";
defineOptions({
  name: "GoodsReportDetail"
});
const ref_table = ref();
const chartRef = ref<HTMLDivElement | null>(null);
let chartInstance: echarts.ECharts | null = null;

const { loading, list_data, onSearch, columns, item } = useGoodsDetailHook();

// 从 list_data 中提取图表所需数据
const buildChartData = () => {
  // =============== 模拟数据（已注释，保留作为参考） ===============
  const mockDates = [
    "2026-05-22",
    "2026-05-23",
    "2026-05-24",
    "2026-05-25",
    "2026-05-26",
    "2026-05-27",
    "2026-05-28",
    "2026-05-29",
    "2026-05-30",
    "2026-05-31",
    "2026-06-01"
  ];
  const mockPrices = [12.5, 12.8, 13.2, 12.9, 13.5, 14.1, 13.8, 14.3, 14.0, 14.6, 15.0];
  // 模拟数据：数量（验收数量）
  const mockCounts = [120, 135, 150, 142, 160, 178, 165, 182, 170, 195, 210];
  // 模拟数据：金额（单价 * 数量，保留两位小数）
  const mockAmounts = mockPrices.map((p, i) => Number((p * mockCounts[i]).toFixed(2)));
  // =====================================================================

  // const list = list_data.value || [];
  // const mockDates = list.map((d: any) => (d.plainTime || "").substring(0, 10));
  // const mockPrices = list.map((d: any) => Number(d.actualPrice) || 0);
  // const mockCounts = list.map((d: any) => Number(d.actualCount) || 0);
  // const mockAmounts = list.map((d: any) => Number(d.actualSum) || 0);
  return { mockDates, mockPrices, mockCounts, mockAmounts };
};

// 系列名称与单位、颜色映射：数量单位动态取 item.unitWeight
const getSeriesMeta = (): Record<string, { unit: string; color: string }> => ({
  单价: { unit: "元", color: "#409EFF" },
  数量: { unit: item.value?.unitWeight || "", color: "#67C23A" },
  金额: { unit: "元", color: "#E6A23C" }
});

const initChart = () => {
  if (!chartRef.value) return;
  chartInstance = echarts.init(chartRef.value);
  renderChart();

  // 监听图例切换，动态只显示当前选中系列对应的 yAxis
  chartInstance.on("legendselectchanged", (params: any) => {
    const selected = params?.selected || {};
    const active = Object.keys(selected).find(k => selected[k]);
    if (!active) return;
    chartInstance!.setOption({
      yAxis: [{ show: active === "单价" }, { show: active === "数量" }, { show: active === "金额" }]
    });
  });
};

const renderChart = () => {
  if (!chartInstance) return;
  const { mockDates, mockPrices, mockCounts, mockAmounts } = buildChartData();
  const seriesMeta = getSeriesMeta();
  chartInstance.setOption({
    title: {
      text: "单价 / 数量 / 金额 走势图",
      left: "center",
      textStyle: { fontSize: 14 }
    },
    tooltip: {
      trigger: "axis",
      formatter: (params: any) => {
        if (!params || !params.length) return "";
        let html = `${params[0].axisValue}<br/>`;
        params.forEach((p: any) => {
          const meta = seriesMeta[p.seriesName] || { unit: "", color: p.color };
          html += `${p.marker}${p.seriesName}：${Number(p.data).toFixed(2)} ${meta.unit}<br/>`;
        });
        return html;
      }
    },
    legend: {
      // 单选模式：每次只显示一个图例对应的系列
      selectedMode: "single",
      top: 28,
      data: ["单价", "数量", "金额"],
      selected: { 单价: true, 数量: false, 金额: false }
    },
    grid: { left: 60, right: 70, bottom: "8%", top: 80, containLabel: true },
    xAxis: {
      type: "category",
      name: "日期",
      boundaryGap: false,
      data: mockDates,
      axisLabel: { rotate: 0, fontSize: 11 }
    },
    yAxis: [
      {
        type: "value",
        name: "单价(元)",
        position: "left",
        show: true,
        axisLine: { show: true, lineStyle: { color: seriesMeta["单价"].color } },
        axisLabel: { formatter: "{value}" }
      },
      {
        type: "value",
        name: `数量(${seriesMeta["数量"].unit})`,
        position: "left",
        show: false,
        axisLine: { show: true, lineStyle: { color: seriesMeta["数量"].color } },
        axisLabel: { formatter: "{value}" }
      },
      {
        type: "value",
        name: "金额(元)",
        position: "left",
        show: false,
        axisLine: { show: true, lineStyle: { color: seriesMeta["金额"].color } },
        axisLabel: { formatter: "{value}" }
      }
    ],
    series: [
      {
        name: "单价",
        type: "line",
        smooth: true,
        symbol: "circle",
        symbolSize: 7,
        yAxisIndex: 0,
        data: mockPrices,
        itemStyle: { color: seriesMeta["单价"].color },
        lineStyle: { width: 2, color: seriesMeta["单价"].color },
        areaStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: "rgba(64,158,255,0.35)" },
            { offset: 1, color: "rgba(64,158,255,0.02)" }
          ])
        }
      },
      {
        name: "数量",
        type: "line",
        smooth: true,
        symbol: "circle",
        symbolSize: 7,
        yAxisIndex: 1,
        data: mockCounts,
        itemStyle: { color: seriesMeta["数量"].color },
        lineStyle: { width: 2, color: seriesMeta["数量"].color },
        areaStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: "rgba(103,194,58,0.35)" },
            { offset: 1, color: "rgba(103,194,58,0.02)" }
          ])
        }
      },
      {
        name: "金额",
        type: "line",
        smooth: true,
        symbol: "circle",
        symbolSize: 7,
        yAxisIndex: 2,
        data: mockAmounts,
        itemStyle: { color: seriesMeta["金额"].color },
        lineStyle: { width: 2, color: seriesMeta["金额"].color },
        areaStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: "rgba(230,162,60,0.35)" },
            { offset: 1, color: "rgba(230,162,60,0.02)" }
          ])
        }
      }
    ]
  });
};

const handleResize = () => {
  chartInstance && chartInstance.resize();
};

onMounted(() => {
  nextTick(() => {
    initChart();
    window.addEventListener("resize", handleResize);
  });
});

// 数据、单位变化时重新渲染图表
watch(
  [list_data, () => item.value?.unitWeight],
  () => {
    if (chartInstance) renderChart();
  },
  { deep: true }
);

onBeforeUnmount(() => {
  window.removeEventListener("resize", handleResize);
  if (chartInstance) {
    chartInstance.dispose();
    chartInstance = null;
  }
});

const getSummaries = param => {
  const { columns, data } = param;
  const sums = [];
  columns.forEach((column, index) => {
    if (index === 0) {
      sums[index] = h("span", { style: { color: "red" } }, "合计");
      return;
    }
    if (
      column.property === "orderCount" ||
      column.property === "actualCount" ||
      column.property === "actualSum" ||
      column.property === "sum" ||
      column.property === "percentActualSum"
    ) {
      const values = data.map(item => Number(item[column.property]));
      const total = values.reduce((prev, curr) => {
        const value = Number(curr);
        if (!isNaN(value)) {
          return prev + curr;
        } else {
          return prev;
        }
      }, 0);
      sums[index] = total.toFixed(2);
    }
  });
  return sums;
};
</script>

<template>
  <div>
    <div class="grid grid-cols-4 bg-white text-[13px] p-2 gap-y-2">
      <div>商品名称:{{ item.goodsName }}</div>
      <div>商品规格:{{ item.goodsSpec }}</div>
      <div>商品单位:{{ item.unitWeight }}</div>
      <div>订货量:{{ item.orderCount }}&ensp;/{{ item.unit }}</div>
      <div>验收量:{{ item.actualCount }}&ensp;/{{ item.unitWeight }}</div>
      <div>验收金额:{{ item.actualSum }}</div>
    </div>

    <pure-table
      :ref="ref_table"
      :border="true"
      align-whole="center"
      row-key="supplierId"
      size="small"
      :loading="loading"
      :data="list_data"
      :columns="columns"
      :default-sort="{ prop: 'percentActualSum', order: 'descending' }"
      show-summary
      :summary-method="getSummaries"
      :header-cell-style="{
        background: 'var(--el-table-row-hover-bg-color)',
        color: 'var(--el-text-color-primary)'
      }" />

    <div v-if="false" ref="chartRef" class="price-chart bg-white mt-2" style="width: 100%; height: 320px" />
  </div>
</template>

<style scoped lang="scss">
//:deep(.el-table th.el-table__cell){
//  background-color: transparent;
//}
</style>
