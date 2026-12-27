<script setup lang="ts">
import { ref } from "vue";
import { useInventoryHook } from "./hooks/inventoryhook";
import { PureTableBar } from "@/components/RePureTableBar";
defineOptions({
  name: "InventoryReport"
});
const ref_table = ref();
const { loading, list_data, columns, formdata, onSearch } = useInventoryHook();
</script>

<template>
  <div>
    <PureTableBar title="仓库出入库汇总表" :columns="columns" @refresh="onSearch">
      <template #buttons>
        <el-form ref="formRef" :model="formdata" :inline="true" @submit.native.prevent="onSearch">
          <el-form-item label="货品:" prop="goodsName">
            <el-input v-model="formdata.goodsName" size="small" style="width: 160px" clearable />
          </el-form-item>
          <el-form-item label="到货日期：" prop="time">
            <el-date-picker
              v-model="formdata.time"
              size="small"
              style="width: 200px"
              type="daterange"
              range-separator="到"
              format="YYYY-MM-DD"
              value-format="YYYY-MM-DD"
              start-placeholder="起始时间"
              end-placeholder="结束时间"
              :clearable="false" />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" native-type="submit" plain size="small">搜索</el-button>
          </el-form-item>
        </el-form>
      </template>
      <template v-slot="{ size, dynamicColumns }">
        <pure-table
          :ref="ref_table"
          :border="true"
          align-whole="center"
          row-key="id"
          size="small"
          :default-sort="{ prop: 'percentActualSum', order: 'descending' }"
          :loading="loading"
          :data="list_data"
          :columns="dynamicColumns"
          :header-cell-style="{
            background: '#ff0',
            color: 'var(--el-text-color-primary)'
          }">
          <template #operation="{ row }">
            <!--            <el-button type="primary" link  size="small">查看</el-button>-->
          </template>
        </pure-table>
      </template>
    </PureTableBar>
  </div>
</template>

<style scoped lang="scss">
:deep(.el-form-item) {
  margin-bottom: 0px;
}
:deep(.el-table th.el-table__cell) {
  background-color: transparent;
}
</style>
