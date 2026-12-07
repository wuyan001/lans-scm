<script setup lang="ts">
import { PureTableBar } from "@/components/RePureTableBar";
import { useHook } from "./listhook";
import AddFill from "@iconify-icons/ri/add-circle-line";
import Delete from "@iconify-icons/ep/delete";
import { useRenderIcon } from "@/components/ReIcon/src/hooks";
import { ref } from "vue";
import ExcelJS from "exceljs";

const {
  columns,
  openDialog,
  reset,
  bindOrUnBind,
  onSearch,
  handlerSelectionChange,
  goodsName,
  loading,
  pagination,
  dataList,
  openBatchOperationDialog,
  exportItems
} = useHook();
defineOptions({
  name: "SupplyList"
});
const handleEnter = e => {
  onSearch();
};
const rowClassName = ({ row }) => {
  if (row.bind) {
    return "";
  } else {
    return "warning-row";
  }
};

function onSizeChange(val) {
  pagination.pageSize = val;
  onSearch();
}

function onCurrentChange(val) {
  pagination.currentPage = val;
  onSearch();
}

const onSearch2 = () => {
  pagination.currentPage = 1;
  onSearch();
};
</script>

<template>
  <div>
    <PureTableBar title="商品列表" :columns="columns" @refresh="onSearch">
      <template #buttons>
        <div class="flex justify-between items-center">
          <el-form inline size="small">
            <el-form-item>
              <div class="flex items-center">
                <el-input
                  v-model="goodsName"
                  style="width: 220px"
                  placeholder="请输入名称"
                  clearable
                  @keyup.enter="handleEnter" />
                <el-button @click="onSearch2">清单搜索</el-button>
              </div>
            </el-form-item>
            <el-form-item>
              <el-button @click="openBatchOperationDialog">批量操作</el-button>
              <!--              <el-button @click="reset">重置</el-button>-->
            </el-form-item>
          </el-form>

          <el-button type="primary" :icon="useRenderIcon(AddFill)" size="small" @click="openDialog('新品添加')">
            新品添加
          </el-button>
          <el-button type="primary" class="mr-4" size="small" @click="exportItems"> 导出 </el-button>
        </div>
      </template>

      <template v-slot="{ size, dynamicColumns }">
        <pure-table
          ref="tableRef"
          :border="true"
          adaptive
          :adaptive-config="{ offsetBottom: 62 }"
          align-whole="center"
          :loading="loading"
          row-key="id"
          size="small"
          :row-class-name="rowClassName"
          :data="dataList"
          :columns="dynamicColumns"
          :pagination="pagination"
          :paginationSmall="true"
          :header-cell-style="{
            background: '#dcdcdc',
            color: '#000',
            borderColor: '#a29e9e'
          }"
          :cell-style="{
            borderColor: '#dcd7d7'
          }"
          @selection-change="handlerSelectionChange"
          @page-size-change="onSizeChange"
          @page-current-change="onCurrentChange">
          <template #operation="{ row, size }">
            <el-popconfirm :title="`是否确认要重新定义名称为${row.goods.name}的这条数据`" @confirm="bindOrUnBind(row)">
              <template #reference>
                <el-button class="reset-margin" link type="primary" size="small" :icon="useRenderIcon(Delete)">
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

<style scoped lang="scss">
:deep(.el-form-item--small) {
  margin-bottom: 0px;
}

:deep(.el-table__row.warning-row) {
  --el-table-tr-bg-color: var(--el-color-warning-light-9);
}

:deep(.el-switch) {
  width: 40px !important;
}

:deep(.el-switch__core) {
  width: 40px !important;
  min-width: 40px !important;
}
</style>
