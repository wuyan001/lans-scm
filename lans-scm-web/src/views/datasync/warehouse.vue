<script setup lang="ts">
import { ref, computed, watch, h } from "vue";
import { useWarehouseHook } from "./hooks/warehousehook";
import { http_get_array } from "@/api/system";

defineOptions({
  name: "WarehouseReport"
});
const {
  form,
  loading,
  list_data,
  columns,
  pagination,
  list_dept_md,
  list_dept_jgzx,
  list_dept_ps,
  list_inventory_mds,
  list_inventory_pszx,
  list_inventory_jgzx,
  list_inventoryflow_type,
  list_goodsType,
  onSearch
} = useWarehouseHook();

function onSizeChange(val) {
  pagination.pageSize = val;
  onSearch();
}

function onCurrentChange(val) {
  pagination.currentPage = val;
  onSearch();
}

const ref_form = ref();
// const resetForm = formRef => {
//   if (!formRef) return;
//   formRef.resetFields();
//   pagination.currentPage = 1;
//   list_data.value = [];
// };
const list_dept_default = ref([]);
// const list_dept_default = ref(list_dept_md.value) //不是响应式--初始时候是空的--因为list_dept_md是异步的
// const list_dept_default = computed(() => [...list_dept_md.value]); //是响应式，但是只读的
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
  } else if (val.index == 2) {
    list_dept_default.value = list_dept_jgzx.value;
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

const list_inventory_default = ref([]);
watch(
  list_inventory_mds,
  newVal => {
    if (newVal) {
      list_inventory_default.value = [...newVal]; // 监听 list_dept_md 的变化并更新
    }
  },
  { immediate: true }
); // immediate: true 确保初始赋值

const inventory_name_dim = ref("");
const list_inventory_filter = computed(() =>
  list_inventory_default.value?.filter(
    item => !inventory_name_dim.value || item.inventoryName.includes(inventory_name_dim.value)
  )
);

const tab_index_inventory = ref(0);
const tabClickInventory = val => {
  if (val.index == 0) {
    list_inventory_default.value = list_inventory_mds.value;
  } else if (val.index == 1) {
    list_inventory_default.value = list_inventory_pszx.value;
  } else if (val.index == 2) {
    list_inventory_default.value = list_inventory_jgzx.value;
  }
};

const selectAllInventory = () => {
  const list_inventoryIds = list_inventory_default.value.map(inventory => inventory.id);
  form.inventoryIds = [...form.inventoryIds, ...list_inventoryIds];
};
const cancelSelectInventory = () => {
  //只取消当前模块里的选择项
  const list_inventoryIds = list_inventory_default.value.map(item => item.id);
  form.inventoryIds = form.inventoryIds.filter(inventoryId => !list_inventoryIds.includes(inventoryId));
};
const order_type_dim = ref("");
const list_order_types = computed(() =>
  list_inventoryflow_type.value.filter(item => !order_type_dim.value || item.name.includes(order_type_dim.value))
);

const selectAllOrderType = () => {
  form.inventoryFlowTypes = list_inventoryflow_type.value.map(item => item.id);
};

const cancelSelectOrderType = () => {
  form.inventoryFlowTypes = [];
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
    if (column.property === "count" || column.property === "costMoney") {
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
              <el-tab-pane label="加工中心" :name="2" />
            </el-tabs>
          </template>
          <el-option v-for="item in list_dept_filter" :key="item.id" :label="item.deptName" :value="item.id" />
        </el-select>
      </el-form-item>
      <el-form-item label="仓库名称:" prop="deptId">
        <el-select
          v-model="form.inventoryIds"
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
            <el-input style="width: 320px" placeholder="请输入" size="small" />
            <div style="margin-top: 4px">
              <el-button size="small" type="primary" @click="selectAllInventory">全选</el-button>
              <el-button size="small" plain @click="cancelSelectInventory">取消全选</el-button>
            </div>
            <el-tabs v-model="tab_index_inventory" size="small" style="margin-top: 12px" @tab-click="tabClickInventory">
              <el-tab-pane label="门店" :name="0" />
              <el-tab-pane label="配送中心" :name="1" />
              <el-tab-pane label="加工中心" :name="2" />
            </el-tabs>
          </template>
          <el-option
            v-for="item in list_inventory_filter"
            :key="item.id"
            :label="item.inventoryName"
            :value="item.id" />
        </el-select>
      </el-form-item>
      <el-form-item label="业务类型:" prop="deptId">
        <el-select
          v-model="form.inventoryFlowTypes"
          size="small"
          :max-collapse-tags="1"
          multiple
          clearable
          collapse-tags-tooltip
          collapse-tags
          placeholder="请选择"
          style="width: 220px">
          <template #header>
            <el-input v-model="order_type_dim" style="width: 320px" placeholder="请输入" size="small" />
            <div style="margin-top: 4px">
              <el-button size="small" type="primary" @click="selectAllOrderType">全选</el-button>
              <el-button size="small" plain @click="cancelSelectOrderType">取消全选</el-button>
            </div>
          </template>
          <el-option v-for="item in list_order_types" :key="item.id" :label="item.name" :value="item.id" />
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
