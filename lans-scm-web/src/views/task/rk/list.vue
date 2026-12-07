<script setup lang="ts">
import { ref } from "vue";
import { PureTableBar } from "@/components/RePureTableBar";
import { useList } from "./hooks/schome";
import { http_get_array } from "@/api/system";

defineOptions({
  name: "RkList"
});

const { form, columns, loading, dataList, pagination, onSearch, onSizeChange, onCurrentChange, resetForm } = useList();

const formRef = ref();

const dialogTableVisible = ref(false);
const list_serialCode = ref([]);
const loading_serial = ref(false);
const querySerialCode = async row => {
  dialogTableVisible.value = true;
  loading_serial.value = true;
  const { data } = await http_get_array("/scrk/getSerialCodeByRkId", { rkId: row.id });
  list_serialCode.value = data;
  loading_serial.value = false;
};
</script>

<template>
  <div>
    <PureTableBar title="生产入库单" :columns="columns" @refresh="onSearch">
      <template #buttons>
        <el-form ref="formRef" :model="form" inline>
          <el-form-item label="业务时间:" prop="date">
            <el-date-picker
              v-model="form.date"
              type="daterange"
              range-separator="至"
              start-placeholder="开始日期"
              end-placeholder="结束日期"
              format="YYYY-MM-DD"
              value-format="YYYY-MM-DD"
              style="width: 260px" />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" size="small" plain @click="onSearch"> 搜索</el-button>
            <el-button plain size="small" @click="resetForm(formRef)"> 重置</el-button>
          </el-form-item>
        </el-form>
      </template>
      <template v-slot="{ dynamicColumns }">
        <pure-table
          :border="true"
          adaptive
          size="small"
          highlight-current-row
          :data="dataList"
          :columns="dynamicColumns"
          :loading="loading"
          :pagination="pagination"
          :paginationSmall="true"
          row-key="id"
          :header-cell-style="{
            background: 'var(--el-table-row-hover-bg-color)',
            color: 'var(--el-text-color-primary)'
          }"
          @page-size-change="onSizeChange"
          @page-current-change="onCurrentChange">
          <template #serialCode="{ row }">
            <el-button v-if="row.sn" type="primary" size="small" link plain @click="querySerialCode(row)">
              查看
            </el-button>
            <span v-else> - </span>
          </template>
        </pure-table>
      </template>
    </PureTableBar>

    <el-dialog v-model="dialogTableVisible" title="序列号" width="500" draggable>
      <el-table :data="list_serialCode" :loading="loading_serial">
        <el-table-column type="index" label="序号" width="90" align="center" />
        <el-table-column property="serialCode" label="序列号" align="center" width="160" />
        <el-table-column label="状态" align="center" width="100">
          <template #default="{ row }">
            <span v-if="row.canuse">可用</span>
            <span v-else> - </span>
          </template>
        </el-table-column>
      </el-table>
    </el-dialog>
  </div>
</template>

<style scoped lang="scss">
:deep(.el-form-item) {
  margin-bottom: 0;
}
</style>
