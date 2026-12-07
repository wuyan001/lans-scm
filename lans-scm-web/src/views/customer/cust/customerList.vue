<script setup lang="ts">
import tree from "./tree.vue";
import { useColumns } from "./hook";
import Plus from "@iconify-icons/ep/plus";
import Delete from "@iconify-icons/ep/delete";
import EditPen from "@iconify-icons/ep/edit-pen";
import { useRenderIcon } from "@/components/ReIcon/src/hooks";
import { computed, onMounted, ref } from "vue";
import { http_get } from "@/api/system";
import PureTableBar from "@/components/RePureTableBar/src/bar";

const formRef = ref();

defineOptions({
  name: "GoodsHandle"
});

const {
  columns,
  pagination,
  adaptiveConfig,
  loading,
  list_data,
  form,
  onSearch,
  resetForm,
  onSizeChange,
  onCurrentChange,
  openDialog,
  exportItems,
  handleDelete
} = useColumns();

const onSearch2 = () => {
  form.custTypeId = null;
  onSearch();
};

const page = goodsTypeId => {
  form.custTypeId = goodsTypeId;
  onSearch();
};
onMounted(() => {
  loadOptionInfos();
});
const dept_name_dim = ref("");
const tab_index_dept = ref(0);
const list_dept_default = ref([]);
const list_dept_md = ref([]);
const list_dept_ps = ref([]);
const list_dept_jgzx = ref([]);
const list_dept_filter = computed(() =>
  list_dept_default.value.filter(item => !dept_name_dim.value || item.deptName.includes(dept_name_dim.value))
);
const loadOptionInfos = async () => {
  const { data } = await http_get("/glob/report/loadOptionInfos");
  list_dept_md.value = data.list_md;
  list_dept_ps.value = data.list_ps;
  list_dept_jgzx.value = data.list_jgzx;
  list_dept_default.value = list_dept_md.value; //默认是门店数据
};
const tabClickDept = val => {
  if (val.index == 0) {
    list_dept_default.value = list_dept_md.value;
  } else if (val.index == 1) {
    list_dept_default.value = list_dept_ps.value;
  } else if (val.index == 2) {
    list_dept_default.value = list_dept_jgzx.value;
  }
};
</script>

<template>
  <div>
    <div class="flex justify-between items-center bg-white mt-2 py-3 pl-2">
      <div class="flex items-center">
        <el-form ref="formRef" :model="form" inline>
          <el-form-item prop="goodsName">
            <el-input
              v-model="form.custName"
              size="small"
              class="!w-[200px] mr-3"
              placeholder="客户名称/简拼"
              clearable
              @keyup.enter="onSearch2" />
            <el-input
              v-model="form.custCode"
              size="small"
              class="!w-[200px] mr-3"
              placeholder="客户编码"
              clearable
              @keyup.enter="onSearch2" />
          </el-form-item>
          <el-form-item label="所属机构" prop="deptId" autocom>
            <el-select
              v-model="form.deptId"
              size="small"
              style="width: 200px"
              clearable
              popper-class="warehouse-select-dropdown"
              placeholder="请选择">
              <template #header>
                <el-input v-model="dept_name_dim" style="width: 320px" placeholder="请输入" size="small" />
                <el-tabs v-model="tab_index_dept" size="small" style="margin-top: 12px" @tab-click="tabClickDept">
                  <el-tab-pane label="门店" :name="0" />
                  <el-tab-pane label="配送中心" :name="1" />
                  <el-tab-pane label="加工中心" :name="2" />
                </el-tabs>
              </template>
              <el-option v-for="item in list_dept_filter" :key="item.id" :label="item.deptName" :value="item.id" />
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" size="small" @click="onSearch2">搜索</el-button>
            <el-button plain size="small" @click="resetForm(formRef)"> 重置</el-button>
          </el-form-item>
        </el-form>
      </div>
      <div class="flex items-center mr-4">
        <div class="flex justify-start items-center">
          <!--          class="!text-white !bg-fuchsia-400"-->

          <el-button size="small" type="primary" :icon="useRenderIcon(Plus)" @click="openDialog('创建')"
            >新建
          </el-button>
          <!--          <el-button-->
          <!--            size="small"-->
          <!--            class="box-border !bg-transparent !border-0 hover:!border-[1px]"-->
          <!--            :icon="useRenderIcon(Import)"-->
          <!--            @click="downloadfile"-->
          <!--            >模板下载-->
          <!--          </el-button>-->
          <!--          <el-button-->
          <!--            size="small"-->
          <!--            class="box-border !bg-transparent !border-0 hover:!border-[1px]"-->
          <!--            :icon="useRenderIcon(Import)"-->
          <!--            @click="importGoodsFile"-->
          <!--            >数据导入-->
          <!--          </el-button>-->
          <!--          <input ref="ref_input_file" type="file" hidden accept=".xlsx" @change="handlerFile" />-->
          <!--          <el-button-->
          <!--            size="small"-->
          <!--            class="box-border !bg-transparent !border-0 hover:!border-[1px]"-->
          <!--            :icon="useRenderIcon(Export)"-->
          <!--            @click="exportItems"-->
          <!--            >数据导出-->
          <!--          </el-button>-->
        </div>
      </div>
    </div>
    <tree ref="treeRef" class="w-[24%] float-left mt-2 h-[100%]" @page="page" />
    <div class="float-right w-[75%] h-[100%]">
      <pure-table
        ref="tableRef"
        :data="list_data"
        :columns="columns"
        adaptive
        :border="true"
        align-whole="center"
        size="small"
        :loading="loading"
        :adaptiveConfig="adaptiveConfig"
        row-key="id"
        :pagination="pagination"
        :header-cell-style="{
          background: 'var(--el-table-row-hover-bg-color)',
          color: 'var(--el-text-color-primary)'
        }"
        @page-size-change="onSizeChange"
        @page-current-change="onCurrentChange">
        <template #operation="{ row }">
          <el-button
            class="reset-margin"
            link
            type="primary"
            size="small"
            :icon="useRenderIcon(EditPen)"
            @click="openDialog('编辑', row)">
            修改
          </el-button>
          <el-popconfirm title="是否确认删除?" @confirm="handleDelete(row)">
            <template #reference>
              <el-button class="reset-margin" link type="primary" size="small" :icon="useRenderIcon(Delete)">
                删除
              </el-button>
            </template>
          </el-popconfirm>
        </template>
      </pure-table>
    </div>
  </div>
</template>
<style lang="scss" scoped>
:deep(.el-form--inline .el-form-item) {
  margin-bottom: 0px !important;
}
:deep(.el-select__wrapper) {
  min-height: 24px;
  padding: 2px 6px;
  font-size: 12px;
  color: var(--el-input-text-color, var(--el-text-color-regular));
}
</style>
