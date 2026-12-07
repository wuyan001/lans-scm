<script setup lang="ts">
import { useHook } from "./suppliergoodspricehook";
import PureTableBar from "@/components/RePureTableBar/src/bar";
import { ref } from "vue";
import Back from "@iconify-icons/ep/back";
import More2Fill from "@iconify-icons/ri/more-2-fill";
import { http_get } from "@/api/system";
defineOptions({
  name: "SupplierGoodsPrice"
});

const {
  loading,
  pojo,
  columns,
  onSearch,
  updateGoodsPrice,
  handleSelectionChange,
  list_data,
  tableRef,
  currentChange,
  goBack
} = useHook();
const changeMdExclude = index => {
  loading.value = true;
  const dept = list_data.value[index];
  const supplierGoods = pojo.value.supplierGoods;
  http_get("/goodsSupplier/bindExcludeMd", {
    supplierGoodsId: supplierGoods.id,
    mdId: dept.id,
    exclude: !dept.exclude
  })
    .then(res => {
      if (res.code == 200) {
        onSearch();
      }
    })
    .finally(() => {
      loading.value = false;
    });
};
</script>

<template>
  <div>
    <div class="flex items-center">
      <!--    返回键-->
      <div class="flex items-center cursor-pointer" @click="goBack">
        <IconifyIconOffline class="w-[28px] cursor-pointer inline" width="18px" :icon="Back" />
        <el-text tag="b" size="large">{{ pojo?.goods.name }}</el-text>
      </div>
      <el-text class="!ml-8">订货单位:{{ pojo?.goods.unit_base }}</el-text>
      <el-text class="!ml-8">供应商:{{ pojo?.supplier.supplierName }}</el-text>
    </div>
    <PureTableBar title="" :columns="columns" style="width: 70%" @refresh="onSearch">
      <template #buttons>
        <el-button type="primary" size="small" @click="updateGoodsPrice">销售价格修改</el-button>
      </template>
      <template v-slot="{ size, dynamicColumns }">
        <!--        @current-change="currentChange"-->

        <pure-table
          ref="tableRef"
          :border="true"
          adaptive
          highlight-current-row
          :columns="dynamicColumns"
          showOverflowTooltip
          align-whole="center"
          :loading="loading"
          row-key="id"
          size="small"
          :data="list_data"
          :header-row-style="{
            background: 'var(--el-table-row-hover-bg-color)',
            color: 'var(--el-text-color-primary)'
          }"
          @selection-change="handleSelectionChange">
          <template #operation="{ row, index }">
            <el-popconfirm
              v-if="row.exclude"
              :title="`确认绑定门店` + row.deptName + `吗`"
              @confirm.stop="changeMdExclude(index)">
              <template #reference>
                <el-button class="w-[100px]" type="primary" size="small" plain>添加</el-button>
              </template>
            </el-popconfirm>
            <el-popconfirm v-else :title="`确认排除门店` + row.deptName + `吗`" @confirm.stop="changeMdExclude(index)">
              <template #reference>
                <el-button class="w-[100px]" type="info" size="small" plain>排除</el-button>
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
</style>
