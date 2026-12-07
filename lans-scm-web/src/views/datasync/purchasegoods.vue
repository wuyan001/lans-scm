<script setup lang="ts">
import { ref, computed, watch, h } from "vue";
import { useGoodsHook } from "./hooks/purchasegoodshook";
import { http_get_array } from "@/api/system";

defineOptions({
  name: "PurchaseGoodsReport"
});
const {
  form,
  loading,
  list_data,
  columns,
  pagination,
  list_dept_md,
  list_dept_ps,
  list_suppliers_mds,
  list_suppliers_pszx,
  list_goodsType,
  onSearch
} = useGoodsHook();

function onSizeChange(val) {
  pagination.pageSize = val;
  onSearch();
}

function onCurrentChange(val) {
  pagination.currentPage = val;
  onSearch();
}

const ref_form = ref();

const list_dept_default = ref([]);
watch(
  list_dept_md,
  newVal => {
    list_dept_default.value = [...newVal]; // 监听 list_dept_md 的变化并更新
  },
  { immediate: true }
); // immediate: true 确保初始赋值
console.log(list_dept_default.value);

const dept_name_dim = ref("");

const list_dept_filter = computed(() =>
  list_dept_default.value.filter(item => !dept_name_dim.value || item.deptName.includes(dept_name_dim.value))
);

const tab_index_dept = ref(0);
const tabClickDept = val => {
  if (val.index == 0) {
    list_dept_default.value = list_dept_md.value;
  } else if (val.index == 1) {
    list_dept_default.value = list_dept_ps.value;
  }
};
const changeDept = val => {
  console.log(val);
};
const selectAllDept = () => {
  // form.deptIds = list_dept_default.value.map(dept => dept.id)
  const list_deptIds = list_dept_default.value.map(dept => dept.id);
  form.deptIds = [...form.deptIds, ...list_deptIds];
};
const cancelSelectDept = () => {
  const list_deptIds = list_dept_default.value.map(item => item.id);
  form.deptIds = form.deptIds.filter(deptId => !list_deptIds.includes(deptId));
};

const list_supplier_default = ref([]);
watch(
  list_suppliers_mds,
  newVal => {
    list_supplier_default.value = [...newVal]; // 监听 list_dept_md 的变化并更新
  },
  { immediate: true }
); // immediate: true 确保初始赋值

const supplier_name_dim = ref("");
const list_supplier_filter = computed(() =>
  list_supplier_default.value.filter(
    item => !supplier_name_dim.value || item.supplierName.includes(supplier_name_dim.value)
  )
);

const tab_index_supplier = ref(0);
const tabClickSupplier = val => {
  if (val.index == 0) {
    list_supplier_default.value = list_suppliers_mds.value;
  } else if (val.index == 1) {
    list_supplier_default.value = list_suppliers_pszx.value;
  }
};

const selectAllSupplier = () => {
  const list_supplierIds = list_supplier_default.value.map(supplier => supplier.id);
  form.supplierIds = [...form.supplierIds, ...list_supplierIds];
};
const cancelSelectSupplier = () => {
  //只取消当前模块里的选择项
  const list_supplierIds = list_supplier_default.value.map(item => item.id);
  form.supplierIds = form.supplierIds.filter(supplierId => !list_supplierIds.includes(supplierId));
};

const list_goods = ref([]);
const loading_search_goods = ref(false);
const searchGoods = async val => {
  if (val == null || val.length == 0) {
    return;
  }
  loading_search_goods.value = true;
  const { data } = await http_get_array("/goods/listBygoodsNameDim", {
    goodsName: val
  });
  list_goods.value = data;
  loading_search_goods.value = false;
};
const dateChange = val => {
  console.log(val);
};
const getSummaries = param => {
  const { columns, data } = param;
  const sums = [];
  columns.forEach((column, index) => {
    if (index === 0) {
      sums[index] = h("span", { style: { color: "red" } }, "合计");
      return;
    }
    if (column.property === "actualCount" || column.property === "actualMoney") {
      const values = data.map(item => Number(item[column.property]));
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
  <div class="bg-white">
    <el-form ref="ref_form" :model="form" inline style="margin-bottom: 12px; padding: 12px">
      <el-form-item label="机构名称:" prop="deptIds">
        <el-select
          v-model="form.deptIds"
          size="small"
          :max-collapse-tags="1"
          multiple
          clearable
          collapse-tags-tooltip
          collapse-tags
          popper-class="warehouse-select-dropdown"
          placeholder="请选择"
          style="width: 220px"
          @change="changeDept">
          <template #header>
            <el-input v-model="dept_name_dim" style="width: 320px" placeholder="请输入" size="small" />
            <div style="margin-top: 4px">
              <el-button size="small" type="primary" @click="selectAllDept">全选</el-button>
              <el-button size="small" plain @click="cancelSelectDept">取消全选</el-button>
            </div>
            <el-tabs v-model="tab_index_dept" size="small" style="margin-top: 12px" @tab-click="tabClickDept">
              <el-tab-pane label="门店" :name="0" />
              <el-tab-pane label="配送中心" :name="1" />
            </el-tabs>
          </template>
          <el-option v-for="item in list_dept_filter" :key="item.id" :label="item.deptName" :value="item.id" />
        </el-select>
      </el-form-item>
      <el-form-item label="供应商名称:" prop="deptId">
        <el-select
          v-model="form.supplierIds"
          size="small"
          :max-collapse-tags="1"
          multiple
          clearable
          collapse-tags-tooltip
          collapse-tags
          popper-class="warehouse-select-dropdown"
          placeholder="请选择"
          style="width: 220px">
          <template #header>
            <el-input style="width: 320px" placeholder="请输入" size="small" />
            <div style="margin-top: 4px">
              <el-button size="small" type="primary" @click="selectAllSupplier">全选</el-button>
              <el-button size="small" plain @click="cancelSelectSupplier">取消全选</el-button>
            </div>
            <el-tabs v-model="tab_index_supplier" size="small" style="margin-top: 12px" @tab-click="tabClickSupplier">
              <el-tab-pane label="门店" :name="0" />
              <el-tab-pane label="配送中心" :name="1" />
            </el-tabs>
          </template>
          <el-option v-for="item in list_supplier_filter" :key="item.id" :label="item.supplierName" :value="item.id" />
        </el-select>
      </el-form-item>
      <el-form-item label="品项类别:" prop="deptId">
        <el-cascader
          v-model="form.goodsTypeIds"
          size="small"
          collapse-tags
          collapse-tags-tooltip
          :max-collapse-tags="1"
          :options="list_goodsType"
          :props="{
            value: 'id',
            label: 'name',
            emitPath: false,
            multiple: true
          }"
          clearable
          placeholder="请选择" />
      </el-form-item>

      <el-form-item label="品项:" prop="goodsId">
        <el-select
          v-model="form.goodsId"
          size="small"
          placeholder="请选择品项"
          style="width: 220px"
          remote
          :remote-method="searchGoods"
          :loading="loading_search_goods"
          filterable
          clearable
          reserve-keyword>
          <el-option v-for="item in list_goods" :key="item.id" :label="item.name" :value="item.id" />
        </el-select>
      </el-form-item>
      <el-form-item label="期间:" prop="dateRange">
        <el-date-picker
          v-model="form.dateRange"
          type="daterange"
          size="small"
          :clearable="false"
          style="width: 220px"
          format="YYYY-MM-DD"
          value-format="YYYY-MM-DD"
          date-format="YYYY-MM-DD"
          range-separator="-"
          start-placeholder="开始时间"
          end-placeholder="结束时间"
          @change="dateChange" />
      </el-form-item>
      <el-form-item>
        <el-button size="small" style="width: 80px" type="primary" @click="onSearch">查询</el-button>
      </el-form-item>
    </el-form>
    <!--    background: '#f3f3f3',-->
    <pure-table
      ref="tableRef"
      :data="list_data"
      :columns="columns"
      border
      show-summary
      :summary-method="getSummaries"
      class="elTable"
      align-whole="center"
      size="small"
      :loading="loading"
      row-key="id"
      :pagination="pagination"
      :paginationSmall="true"
      :header-cell-style="{
        background: '#dcdcdc',
        color: '#000',
        borderColor: '#a29e9e'
      }"
      :cell-style="{
        borderColor: '#a29e9e'
      }"
      @page-size-change="onSizeChange"
      @page-current-change="onCurrentChange" />
  </div>
</template>

<style scoped lang="scss">
.elTable {
  border: 1px solid #a29e9e;
}

:deep(.el-form-item__label) {
  font-weight: normal !important;
  font-size: 12px;
}

:deep(.el-tabs__header) {
  margin: 0;
}
:deep(.el-form-item) {
  //margin-bottom: 0;
}
:deep(.el-form) {
  margin-bottom: 0 !important;
  padding-bottom: 0 !important;
}
:deep(.el-input__inner) {
  height: 24px !important;
}
</style>
<!--全局样式-->
<style lang="scss">
.warehouse-select-dropdown {
  .el-select-dropdown__header {
    border-bottom: none !important;
    font-size: 12px;
  }
  .el-select-dropdown__item {
    font-size: 12px;
  }
}
.el-cascader-panel {
  font-size: 12px;
}
</style>
