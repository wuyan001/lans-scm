<script setup lang="ts">
import { PureTableBar } from "@/components/RePureTableBar";
import { useUsageAnalysisHook, useCheckedAnalysisHook } from "./hooks/analysisHooks";
import { getInventoryFlowType } from "@/utils/Common";
import { ref } from "vue";

defineOptions({
  name: "UsageAnalysis"
});

const {
  list_data,
  loading,
  columns,
  form,
  onSearch,
  resetForm,
  formatNumber,
  formatDeviation,
  dishDialogVisible,
  dishDialogLoading,
  currentGoods,
  dishList
} = useUsageAnalysisHook();

const {
  list_data: checked_list_data,
  loading: checked_loading,
  columns: checked_columns,
  form: checked_form,
  onSearch: checked_onSearch,
  resetForm: checked_resetForm,
  formatNumber: checked_formatNumber,
  formatDeviation: checked_formatDeviation,
  dishDialogVisible: checked_dishDialogVisible,
  dishDialogLoading: checked_dishDialogLoading,
  currentGoods: checked_currentGoods,
  dishList: checked_dishList,
  flowDialogVisible,
  flowDialogLoading,
  currentFlowGoods,
  flowList
} = useCheckedAnalysisHook();

const activeTab = ref("unchecked");

//流水详情出入库数量:增加显示 +,减少显示 -
const formatFlowCount = (row: any) => {
  const before = Number(row.beforeStoreCount ?? 0);
  const after = Number(row.afterStoreCount ?? 0);
  const rawCount = Number(row.count ?? 0);
  const text = Number.isNaN(rawCount) ? "0.00" : Math.abs(rawCount).toFixed(2);
  if (after > before) return { text: `+${text}`, color: "#67c23a" };
  if (after < before) return { text: `-${text}`, color: "#f56c6c" };
  return { text, color: "inherit" };
};

//菜品详情表格底部合计
const getDishSummary = ({ columns: tableColumns, data }: any) => {
  return tableColumns.map((column: any, index: number) => {
    if (index === 0) return "合计";
    const prop = column.property ?? column.prop;
    if (prop === "saleCount" || prop === "theoryCount") {
      const total = (data ?? []).reduce((sum: number, row: any) => sum + (Number(row[prop]) || 0), 0);
      return formatNumber(total);
    }
    return "";
  });
};
</script>

<template>
  <div>
    <el-tabs v-model="activeTab" class="usage-analysis-tabs">
      <el-tab-pane label="未盘点前分析" name="unchecked">
        <PureTableBar title="" :columns="columns" @refresh="onSearch">
          <template #buttons>
            <div class="flex items-center">
              <el-form :model="form" inline style="margin-right: 8px">
                <el-form-item prop="date">
                  <span style="font-size: 13px; width: 60px">销售日期:</span>
                  <el-date-picker
                    v-model="form.date"
                    style="width: 220px"
                    value-format="YYYY-MM-DD"
                    format="YYYY-MM-DD"
                    type="daterange"
                    range-separator="至"
                    size="small" />
                </el-form-item>
                <el-form-item prop="goodsName">
                  <span style="font-size: 13px; width: 60px">货品:</span>
                  <el-input
                    v-model="form.goodsName"
                    style="width: 160px"
                    size="small"
                    class="inline-block"
                    placeholder="货品名称"
                    clearable />
                </el-form-item>
                <el-form-item>
                  <el-button type="primary" plain size="small" @click="onSearch">查询</el-button>
                  <el-button plain size="small" @click="resetForm">重置</el-button>
                </el-form-item>
              </el-form>
            </div>
          </template>
          <template v-slot="{ dynamicColumns }">
            <pure-table
              :columns="dynamicColumns"
              size="small"
              :data="list_data"
              :loading="loading"
              border
              row-key="goodsId" />
          </template>
        </PureTableBar>
      </el-tab-pane>
      <el-tab-pane label="盘点后分析" name="checked">
        <PureTableBar title="" :columns="checked_columns" @refresh="checked_onSearch">
          <template #buttons>
            <div class="flex items-center">
              <el-form :model="checked_form" inline style="margin-right: 8px">
                <el-form-item prop="date">
                  <span style="font-size: 13px; width: 60px">销售日期:</span>
                  <el-date-picker
                    v-model="checked_form.date"
                    style="width: 220px"
                    value-format="YYYY-MM-DD"
                    format="YYYY-MM-DD"
                    type="daterange"
                    range-separator="至"
                    size="small" />
                </el-form-item>
                <el-form-item prop="goodsName">
                  <span style="font-size: 13px; width: 60px">货品:</span>
                  <el-input
                    v-model="checked_form.goodsName"
                    style="width: 160px"
                    size="small"
                    class="inline-block"
                    placeholder="货品名称"
                    clearable />
                </el-form-item>
                <el-form-item>
                  <el-button type="primary" plain size="small" @click="checked_onSearch">查询</el-button>
                  <el-button plain size="small" @click="checked_resetForm">重置</el-button>
                </el-form-item>
              </el-form>
            </div>
          </template>
          <template v-slot="{ dynamicColumns }">
            <pure-table
              :columns="dynamicColumns"
              size="small"
              :data="checked_list_data"
              :loading="checked_loading"
              border
              row-key="goodsId" />
          </template>
        </PureTableBar>
      </el-tab-pane>
    </el-tabs>

    <el-dialog
      v-model="dishDialogVisible"
      :title="`菜品详情 - ${currentGoods?.goodsName ?? ''}`"
      width="720px"
      draggable
      :close-on-click-modal="false">
      <div v-loading="dishDialogLoading">
        <el-descriptions :column="4" border size="small" class="mb-3">
          <el-descriptions-item label="当前货品">{{ currentGoods?.goodsName ?? "-" }}</el-descriptions-item>
          <el-descriptions-item label="理论消耗量">{{ formatNumber(currentGoods?.theoryCount) }}</el-descriptions-item>
          <el-descriptions-item label="实际消耗量">{{ formatNumber(currentGoods?.actualCount) }}</el-descriptions-item>
          <el-descriptions-item label="偏差">
            <span
              :style="{
                color: formatDeviation(currentGoods?.deviationCount).color,
                fontWeight: formatDeviation(currentGoods?.deviationCount).fontWeight
              }">
              {{ formatDeviation(currentGoods?.deviationCount).text }}
            </span>
          </el-descriptions-item>
        </el-descriptions>
        <el-table :data="dishList" border size="small" show-summary :summary-method="getDishSummary">
          <el-table-column prop="dishGoodsName" label="菜品名称" min-width="200" show-overflow-tooltip />
          <el-table-column prop="saleCount" label="销售数" width="120" align="center">
            <template #default="{ row }">{{ formatNumber(row.saleCount) }}</template>
          </el-table-column>
          <el-table-column prop="theoryCount" label="理论消耗数" width="120" align="center">
            <template #default="{ row }">{{ formatNumber(row.theoryCount) }}</template>
          </el-table-column>
        </el-table>
      </div>
    </el-dialog>

    <el-dialog
      v-model="checked_dishDialogVisible"
      :title="`菜品详情 - ${checked_currentGoods?.goodsName ?? ''}`"
      width="720px"
      draggable
      :close-on-click-modal="false">
      <div v-loading="checked_dishDialogLoading">
        <el-descriptions :column="4" border size="small" class="mb-3">
          <el-descriptions-item label="当前货品">{{ checked_currentGoods?.goodsName ?? "-" }}</el-descriptions-item>
          <el-descriptions-item label="理论消耗量">
            {{ checked_formatNumber(checked_currentGoods?.theoryCount) }}
          </el-descriptions-item>
          <el-descriptions-item label="实际消耗量">
            {{ checked_formatNumber(checked_currentGoods?.actualCount) }}
          </el-descriptions-item>
          <el-descriptions-item label="偏差">
            <span
              :style="{
                color: checked_formatDeviation(checked_currentGoods?.deviationCount).color,
                fontWeight: checked_formatDeviation(checked_currentGoods?.deviationCount).fontWeight
              }">
              {{ checked_formatDeviation(checked_currentGoods?.deviationCount).text }}
            </span>
          </el-descriptions-item>
        </el-descriptions>
        <el-table :data="checked_dishList" border size="small" show-summary :summary-method="getDishSummary">
          <el-table-column prop="dishGoodsName" label="菜品名称" min-width="200" show-overflow-tooltip />
          <el-table-column prop="saleCount" label="销售数" width="120" align="center">
            <template #default="{ row }">{{ checked_formatNumber(row.saleCount) }}</template>
          </el-table-column>
          <el-table-column prop="theoryCount" label="理论消耗数" width="120" align="center">
            <template #default="{ row }">{{ checked_formatNumber(row.theoryCount) }}</template>
          </el-table-column>
        </el-table>
      </div>
    </el-dialog>

    <el-dialog
      v-model="flowDialogVisible"
      :title="`流水详情 - ${currentFlowGoods?.goodsName ?? ''}`"
      width="760px"
      draggable
      :close-on-click-modal="false">
      <div v-loading="flowDialogLoading">
        <el-table :data="flowList" border size="small" max-height="420">
          <el-table-column type="index" label="序号" width="60" align="center" />
          <el-table-column prop="goodsName" label="货品名" min-width="160" show-overflow-tooltip />
          <el-table-column label="出入库数量" width="120" align="center">
            <template #default="{ row }">
              <span :style="{ color: formatFlowCount(row).color, fontWeight: 600 }">
                {{ formatFlowCount(row).text }}
              </span>
            </template>
          </el-table-column>
          <el-table-column label="出入库类型" width="130" align="center">
            <template #default="{ row }">{{ getInventoryFlowType(row.type) }}</template>
          </el-table-column>
          <el-table-column prop="createTime" label="日期" width="170" align="center" />
        </el-table>
      </div>
    </el-dialog>
  </div>
</template>

<style scoped lang="scss">
:deep(.el-form-item) {
  margin-bottom: 0;
}
</style>
