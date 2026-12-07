<script setup lang="ts">
import { PureTableBar } from "@/components/RePureTableBar";
import { useItemHooks } from "./hooks/itemhooks";
import { h } from "vue";

defineOptions({
  name: "ReconcileItem"
});
const {
  order,
  loading,
  columns,
  list_data,
  onSearch,
  loading_right,
  agreeSingle,
  reasonform,
  rejectSignle,
  btn_reject_disabled,
  columns_right,
  list_reconcile,
  btn_agree_disabled,
  finishReconcile,
  reconcile_curr,
  handleCurrentChange,
  handleSelectionChange,
  dialogVisible,
  list_details,
  pushText,
  submitBatch
} = useItemHooks();
const tableRowClassName = ({ row }) => {
  // console.log(row)
  if (row.differentReconcile) {
    return "warning-row";
  } else {
    return "";
  }
};
const getSummaries = param => {
  const { columns, data } = param;
  const sums = [];
  columns.forEach((column, index) => {
    if (index === 0) {
      sums[index] = h("span", { style: { color: "red" } }, "合计");
      return;
    }
    if (column.property === "ysMoney") {
      const values = data.map(item => Number(item.ysMoney));
      const total = values.reduce((prev, curr) => {
        const value = Number(curr);
        if (!isNaN(value)) {
          return prev + curr;
        } else {
          return prev;
        }
      }, 0);
      sums[index] = total.toFixed(2);
    } else if (column.property === "money") {
      const values = data.map(item => Number(item.money));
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
    <div>
      <el-descriptions :column="3" size="small" border>
        <el-descriptions-item label="单号">{{ order.code }} </el-descriptions-item>
        <el-descriptions-item label="验收时间">{{ order.ysTime }} </el-descriptions-item>
        <el-descriptions-item label="供应商名称">{{ order.supplierName }} </el-descriptions-item>
        <el-descriptions-item label="采购单位">{{ order.purchaseDeptName }} </el-descriptions-item>
        <el-descriptions-item label="验收金额">{{ order.ysMoney }} </el-descriptions-item>
        <el-descriptions-item label="对账金额">{{ order.reconcileMoney }} </el-descriptions-item>
        <el-descriptions-item label="对账日期">{{ order.finishTime }} </el-descriptions-item>
        <el-descriptions-item label="数量">{{ order.count }} </el-descriptions-item>
      </el-descriptions>
      <PureTableBar title="" :columns="columns" :isExpandAll="false" @refresh="onSearch">
        <template #buttons>
          <div class="text-[10px] flex items-center mr-20">
            <span>有异价条目:</span>
            <span style="background-color: rgba(239, 176, 176, 0.61); width: 13px; height: 13px">&ensp;&ensp;</span>
          </div>
          <el-popconfirm width="220" title="确认按照验收数据提交对账吗？" @confirm="submitBatch">
            <template #reference>
              <el-button type="primary" size="small" plain>批量确认</el-button>
            </template>
          </el-popconfirm>
          <!--          <el-button type="primary" size="small" plain @click="exportExcel">导出excel </el-button>-->
        </template>
        <template v-slot="{ size, dynamicColumns }">
          <div class="flex justify-between">
            <div class="w-[70%]">
              <pure-table
                ref="ref_table"
                :border="true"
                size="small"
                highlight-current-row
                :data="list_data"
                :summary-method="getSummaries"
                show-summary
                :columns="columns"
                :row-class-name="tableRowClassName"
                :loading="loading"
                row-key="id"
                @selection-change="handleSelectionChange"
                @current-change="handleCurrentChange">
                <template #operation="{ row, index }">
                  <el-button link type="primary" size="small"> 对账</el-button>
                </template>
              </pure-table>
            </div>
            <div class="w-[30%] text-[12px] text-gray-500">
              <pure-table
                :border="true"
                size="small"
                :loading="loading_right"
                :data="list_reconcile"
                :columns="columns_right"
                row-key="id">
                <template #append>
                  <div class="float-right p-2">
                    <el-popconfirm width="220" title="确认信息正确,同意当前对账？" @confirm="agreeSingle">
                      <template #reference>
                        <el-button size="small" :disabled="btn_agree_disabled" type="success">同意 </el-button>
                      </template>
                    </el-popconfirm>
                    <el-popconfirm width="220" title="确认重新发起对账信息？" @confirm="rejectSignle">
                      <template #reference>
                        <el-button size="small" type="danger" :disabled="btn_reject_disabled">发起异议 </el-button>
                      </template>
                    </el-popconfirm>
                    <el-button size="small" type="warning" :disabled="reasonform.disabled" @click="dialogVisible = true"
                      >文本
                    </el-button>
                    <el-popconfirm width="220" title="确认完成对账？" @confirm="finishReconcile">
                      <template #reference>
                        <el-button
                          size="small"
                          type="danger"
                          :disabled="!reconcile_curr.id || reconcile_curr.finishTime"
                          >完成对账
                        </el-button>
                      </template>
                    </el-popconfirm>
                  </div>
                </template>
              </pure-table>
              <div class="p-2 h-[360px] overflow-auto">
                <div v-for="(item, index) in list_details" :key="index">
                  <div class="custcircle">{{ item.createTime }}&ensp;&ensp;{{ item.uname }}</div>
                  <div v-if="item.ps" class="px-2">{{ item.ps }}</div>
                  <div v-if="item.price || item.count" class="px-2">
                    <span>价格:{{ item.price || "无" }}</span>
                    <span class="ml-4">验收量:{{ item.count || "无" }}</span>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </template>
      </PureTableBar>
    </div>
    <el-dialog v-model="dialogVisible" :title="reasonform.goodsName" width="30%">
      <el-input v-model="reasonform.ps" type="textarea" :rows="4" placeholder="请输入内容" />
      <template #footer>
        <div class="flex justify-center">
          <el-button type="primary" :loading="reasonform.loading" plain @click="pushText">提 交 </el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped lang="scss">
:deep(.el-input__wrapper) {
  box-shadow: none;
}

.custcircle {
  &:before {
    content: "";
    width: 8px;
    display: inline-block;
    margin-right: 2px;
    height: 8px;
    border-radius: 50%;
    background-color: #c2bfbf;
  }
}

:deep(.el-table__row.warning-row) {
  //--el-table-tr-bg-color: var(--el-color-warning-light-9);
  --el-table-tr-bg-color: rgba(239, 176, 176, 0.61);
}
</style>
