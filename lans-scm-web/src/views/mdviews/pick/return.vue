<script setup lang="ts">
import { ref } from "vue";
import { usePickReturn } from "./pickReturnHook";
import Preinput from "@/components/preinput.vue";

defineOptions({
  name: "TabPickReturn"
});
const tableRef = ref();
const {
  adaptiveConfig,
  columns_orderitem,
  loading,
  order,
  list_items,
  errorMsg,
  summary,
  onSearch,
  onBackToDetail,
  submittingId,
  canSubmit,
  submitReturn,
  detail_visible,
  detail_loading,
  detail_error,
  curr_goods_name,
  list_return,
  openDetail,
  retryDetail
} = usePickReturn();
</script>

<template>
  <div v-loading="loading && !order" class="min-h-[120px]">
    <div v-if="order" class="bg-white">
      <div class="flex items-center justify-between pr-4 pt-[8px]">
        <div class="pl-5 flex items-center">
          <span class="h-[14px] w-[4px] bg-blue-500 inline-block mr-[4px]" />
          <span class="text-blue-500 font-bold">单据信息</span>
        </div>
        <el-button plain size="small" @click="onBackToDetail">返回领料单</el-button>
      </div>
      <div class="grid grid-cols-4 text-[13px] ml-[8px] p-4 gap-y-4">
        <Preinput model-value="领料单" :edited="false" :showIcon="false" title="订单类型:" />
        <Preinput :model-value="order.deptName" :edited="false" :showIcon="false" title="门店:" />
        <Preinput :model-value="order.code" :edited="false" :showIcon="false" title="领料单号:" />
        <Preinput :model-value="order.createTime" :edited="false" :showIcon="false" title="创建时间:" />
      </div>
      <div class="h-[1px] bg-blue-400" />
      <div class="text-xs text-[var(--el-text-color-secondary)] px-5 py-2 leading-5">
        <div>
          共 {{ summary.total }} 种货品 · 已退合计 {{ summary.returnedTotal }} · 可退合计 {{ summary.canReturnTotal }} ·
          本次已填 {{ summary.filledRows }} 行
        </div>
        <div>退料数量将回加门店库存并写入库存流水，提交后不可撤销。</div>
        <div v-if="Number(summary.canReturnTotal) <= 0" class="text-orange-500">
          本单已全部退料完成，仅可查看退料记录。
        </div>
      </div>
    </div>
    <pure-table
      v-if="order"
      ref="tableRef"
      :border="true"
      adaptive
      :columns="columns_orderitem"
      showOverflowTooltip
      align-whole="center"
      :adaptiveConfig="adaptiveConfig"
      :loading="loading"
      row-key="id"
      size="small"
      :data="list_items">
      <template #operation="{ row }">
        <el-tooltip
          :content="Number(row.canReturnCount ?? 0) <= 0 ? '该货品已全部退完' : '正在提交其他货品，请稍候'"
          :disabled="canSubmit(row)"
          placement="top">
          <span class="inline-block">
            <el-button
              link
              :loading="submittingId === row.id"
              :disabled="!canSubmit(row)"
              type="primary"
              size="small"
              @click="submitReturn(row)">
              提交退料
            </el-button>
          </span>
        </el-tooltip>
        <el-button link type="primary" size="small" @click="openDetail(row)">退料记录</el-button>
      </template>
    </pure-table>
    <div v-else-if="errorMsg" class="bg-white">
      <el-result icon="warning" :title="errorMsg">
        <template #extra>
          <el-button type="primary" @click="onSearch()">重新加载</el-button>
          <el-button plain @click="onBackToDetail">返回领料单</el-button>
        </template>
      </el-result>
    </div>

    <el-dialog
      v-model="detail_visible"
      :title="curr_goods_name ? `${curr_goods_name} - 退料记录` : '退料记录'"
      width="min(640px, 92vw)"
      destroy-on-close>
      <div v-if="detail_error" class="py-4 text-center">
        <span class="text-sm text-gray-500">退料记录加载失败</span>
        <el-button class="ml-2" size="small" @click="retryDetail">点击重试</el-button>
      </div>
      <el-table
        v-else
        v-loading="detail_loading"
        :data="list_return"
        border
        size="small"
        max-height="320"
        empty-text="暂无退料记录">
        <el-table-column prop="count" label="退料数量" width="110" align="center" />
        <el-table-column prop="createTime" label="时间" width="170" align="center" />
        <el-table-column prop="createBy" label="操作人" width="100" align="center" />
        <el-table-column prop="ps" label="备注" min-width="160" align="left" show-overflow-tooltip />
      </el-table>
      <template #footer>
        <div class="flex justify-center">
          <el-button @click="detail_visible = false">关闭</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped lang="css">
:deep(.el-input__wrapper) {
  box-shadow: none;
}
:deep(.el-input__wrapper.is-focus) {
  box-shadow: 0 0 0 1px var(--el-color-primary) inset;
}
</style>
