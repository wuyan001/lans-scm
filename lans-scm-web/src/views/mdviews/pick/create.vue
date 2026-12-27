<script setup lang="tsx">
import dayjs from "dayjs";
import Preinput from "@/components/preinput.vue";
import { PureTableBar } from "@/components/RePureTableBar";
import { useUserStore } from "@/store/modules/user";
import { usePickCreate } from "./pickCreateHook";

defineOptions({
  name: "TabPickCreate"
});

const userStore = useUserStore();
const createTime = dayjs().format("YYYY-MM-DD HH:mm:ss");

const { order, columns, onAdd, onDel, submitOrder, closeAndBack, submitting } = usePickCreate();
</script>

<template>
  <div class="bg-white">
    <div class="flex items-center justify-between pr-4 pt-[8px]">
      <div class="pl-5 flex items-center">
        <span class="h-[14px] w-[4px] bg-blue-500 inline-block mr-[4px]" />
        <span class="text-blue-500 font-bold">单据信息</span>
      </div>
    </div>
    <div class="grid grid-cols-4 text-[13px] ml-[8px] p-4 gap-y-4">
      <Preinput model-value="领料单" :edited="false" :showIcon="false" title="订单类型:" />
      <Preinput :model-value="userStore.mdName" :edited="false" :showIcon="false" title="门店:" />
      <Preinput :model-value="userStore.username" :edited="false" :showIcon="false" title="下单人:" />
      <Preinput :model-value="createTime" :edited="false" :showIcon="false" title="创建时间:" />
      <Preinput v-model="order.ps" title="备注:" :showIcon="false" hint-text="选填，最多255字" />
    </div>
    <div class="h-[1px] bg-blue-400" />
    <PureTableBar :columns="columns">
      <template #buttons>
        <el-button type="primary" size="small" :loading="submitting" @click="submitOrder">提交</el-button>
        <el-button plain size="small" @click="closeAndBack">返回</el-button>
      </template>
      <template v-slot="{ dynamicColumns }">
        <pure-table
          :border="true"
          adaptive
          :columns="dynamicColumns"
          align-whole="center"
          row-key="_key"
          size="small"
          :data="order.list_items"
          :header-row-style="{
            background: 'var(--el-table-row-hover-bg-color)',
            color: 'var(--el-text-color-primary)'
          }">
          <template #header>
            <el-button type="primary" link size="small" @click="onAdd">新增</el-button>
          </template>
          <template #operation="{ row }">
            <el-popconfirm title="是否确认删除?" @confirm="onDel(row)">
              <template #reference>
                <el-button link type="primary" size="small">删除</el-button>
              </template>
            </el-popconfirm>
          </template>
        </pure-table>
      </template>
    </PureTableBar>
  </div>
</template>

<style scoped lang="scss">
:deep(.el-input__wrapper) {
  box-shadow: none;
}
:deep(.el-select__wrapper) {
  box-shadow: none;
}
</style>
