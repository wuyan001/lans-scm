<script setup lang="ts">
import { PureTableBar } from "@/components/RePureTableBar";
import { useSupplierList } from "./tabhook";
import AddFill from "@iconify-icons/ri/add-circle-line";
import Delete from "@iconify-icons/ep/delete";
import { useRenderIcon } from "@/components/ReIcon/src/hooks";
import { ref } from "vue";
import ExcelJS from "exceljs";
const { columns, openDialog, reset, bindOrUnBind, onSearch, goodsName, supplierId, loading, dataList, exportItems } =
  useSupplierList();
defineOptions({
  name: "SupplierGoods"
});
const handleEnter = e => {
  onSearch();
};
</script>

<template>
  <div>
    <PureTableBar title="商品列表" :columns="columns" @refresh="onSearch">
      <template #buttons>
        <el-button type="primary" class="mr-4" size="small" @click="exportItems"> 导出 </el-button>
        <el-form inline size="small">
          <el-form-item>
            <el-input v-model="goodsName" placeholder="请输入名称" @keyup.enter="handleEnter" />
          </el-form-item>
          <el-form-item>
            <el-button @click="onSearch">搜索</el-button>
            <el-button @click="reset">重置</el-button>
          </el-form-item>
        </el-form>

        <el-button type="primary" size="small" :icon="useRenderIcon(AddFill)" @click="openDialog('批量添加品项')">
          批量添加品项
        </el-button>
      </template>

      <template v-slot="{ size, dynamicColumns }">
        <pure-table
          ref="tableRef"
          :border="true"
          adaptive
          :adaptive-config="{ offsetBottom: 32 }"
          align-whole="center"
          :loading="loading"
          row-key="id"
          size="small"
          :data="dataList"
          :columns="dynamicColumns"
          :paginationSmall="size === 'small' ? true : false"
          :header-cell-style="{
            background: 'var(--el-table-row-hover-bg-color)',
            color: 'var(--el-text-color-primary)'
          }">
          <template #operation="{ row, size }">
            <el-popconfirm :title="`是否确认要重新定义名称为${row.goods.name}的这条数据`" @confirm="bindOrUnBind(row)">
              <template #reference>
                <el-button class="reset-margin" link type="primary" :size="size" :icon="useRenderIcon(Delete)">
                  {{ row.bind ? "解绑" : "绑定" }}
                </el-button>
              </template>
            </el-popconfirm>
          </template>
        </pure-table>
      </template>
    </PureTableBar>
  </div>
</template>

<style lang="scss" scoped>
:deep(.el-form-item) {
  margin-bottom: 0;
}
</style>
