<script setup lang="ts">
import { useHook } from "./hooks/pbi";
import { computed, ref } from "vue";
import { useRoute, useRouter } from "vue-router";
import dayjs from "dayjs";
import { ElMessageBox } from "element-plus";
import { PureTableBar } from "@/components/RePureTableBar";
defineOptions({
  name: "PbItem"
});

const spanStyle = ["border-gray-400", "ml-1  ", "border-b-2 ", "flex-1 ", "pl-4 ", "truncate "];
const router = useRouter();
const route = useRoute();
const { columns, loading, order, onSearch, orderId, tabRef } = useHook();

const list_select_items = ref([]);
const handleSelectionChange = val => {
  list_select_items.value = val;
  tabRef.value.setAdaptive();
};
</script>

<template>
  <div class="bg-white p-2">
    <div class="header text-sm pt-1">
      <el-row class="mb-4">
        <el-col :span="6">
          <span>标题:</span>
          <input
            v-model="order.title"
            :disabled="true"
            :class="spanStyle"
            style="background-color: white; outline: none; width: 60%" />
        </el-col>

        <el-col :span="6">
          <span>单据编号:</span>
          <span :class="spanStyle">{{ order.code }}&ensp;&ensp;&ensp;&ensp;</span>
        </el-col>
        <el-col :span="6">
          <span>创建日期:</span>
          <span :class="spanStyle">{{ order.createTime }}&ensp;&ensp;&ensp;&ensp;</span>
        </el-col>
        <el-col :span="6">
          <span>供应商:</span>
          <span :class="spanStyle" class="w-[260px]">{{ order.supplierName }}&ensp;&ensp;&ensp;&ensp;</span>
        </el-col>
      </el-row>
      <el-row class="mb-4">
        <el-col :span="6">
          <span>备注:</span>
          <input
            v-model="order.ps"
            :disabled="true"
            :class="spanStyle"
            style="background-color: white; outline: none; width: 60%" />
        </el-col>
        <el-col :span="6">
          <span>询价日期:&ensp;</span>
          <el-date-picker
            v-model="order.rangTime"
            :disabled="true"
            type="daterange"
            size="small"
            style="width: 260px"
            format="YYYY-MM-DD"
            value-format="YYYY-MM-DD "
            date-format="YYYY-MM-DD"
            range-separator="-"
            start-placeholder="开始时间"
            end-placeholder="结束时间" />
        </el-col>
        <el-col :span="6">
          <span>公布日期:&ensp;</span>
          <el-date-picker
            v-model="order.publicTime"
            :disabled="true"
            format="YYYY-MM-DD"
            type="date"
            size="small"
            value-format="YYYY-MM-DD "
            date-format="YYYY-MM-DD"
            placeholder="请选择" />
        </el-col>
        <el-col :span="6">
          <span>报价有效期至:&ensp;</span>
          <el-date-picker
            v-model="order.loseTime"
            :disabled="true"
            type="date"
            size="small"
            value-format="YYYY-MM-DD"
            format="YYYY-MM-DD"
            date-format="YYYY-MM-DD"
            placeholder="请选择" />
        </el-col>
      </el-row>
      <el-row>
        <el-col :span="2">
          <el-checkbox v-model="order.allQuote" :disabled="true" label="全部报价" />
        </el-col>
        <el-col :span="2">
          <el-checkbox v-model="order.sealQuote" :disabled="true" label="密封报价" />
        </el-col>
        <el-col :span="2">
          <el-checkbox v-model="order.orderBid" :disabled="true" label="整单评标" />
        </el-col>
      </el-row>
    </div>
    <PureTableBar title="" :columns="columns" @refresh="onSearch">
      <!--      <template #title>-->
      <!--        <div class="flex items-center">-->
      <!--          <span class="text-blue-500 font-bold">供应商:&ensp;</span>-->
      <!--          <span class="text-blue-500 font-bold"> {{ order.supplierName }}</span>-->
      <!--        </div>-->
      <!--      </template>-->
      <template v-slot="{ size, dynamicColumns }">
        <pure-table
          ref="tabRef"
          :loading="loading"
          :columns="columns"
          table-layout="auto"
          class="table"
          :data="order.list_items"
          :border="true"
          adaptive
          :adaptiveConfig="{ offsetBottom: 46 }"
          row-key="goodsId"
          size="small"
          showOverflowTooltip
          @search="onSearch"
          @selection-change="handleSelectionChange">
          <template #operation="{ row, index }" />
        </pure-table>
      </template>
    </PureTableBar>
  </div>
</template>

<style scoped lang="scss">
.table :deep(.el-input__wrapper) {
  box-shadow: none;
}
</style>
