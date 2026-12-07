<script setup lang="ts">
import { ref, computed, watch, h } from "vue";
import { useHooks } from "./hooks/storagehook";
import { http_get_array } from "@/api/system";

defineOptions({
  name: "StorageList"
});
const {
  form,
  loading,
  list_data,
  columns,
  pagination,
  list_inventory_mds,
  list_inventory_pszx,
  list_inventory_jgzx,
  list_inventoryflow_type,
  list_goodsType,
  onSearch
} = useHooks();

function onSizeChange(val) {
  pagination.pageSize = val;
  onSearch();
}

function onCurrentChange(val) {
  pagination.currentPage = val;
  onSearch();
}

const ref_form = ref();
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
</script>

<template>
  <div class="bg-white">
    <el-form ref="ref_form" :model="form" inline style="margin-bottom: 12px; padding: 12px">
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
      <el-form-item label="物料分类:" prop="deptId">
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

      <el-form-item label="物料名称:" prop="goodsId">
        <el-select
          v-model="form.goodsId"
          size="small"
          placeholder="请选择物料"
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
      <el-form-item label="日期:" prop="dateRange">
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
      adaptive
      class="elTable"
      align-whole="center"
      size="small"
      :loading="loading"
      row-key="id"
      :pagination="pagination"
      :paginationSmall="true"
      :header-cell-style="{
        background: 'var(--el-table-row-hover-bg-color)',
        color: 'var(--el-text-color-primary)'
      }"
      @page-size-change="onSizeChange"
      @page-current-change="onCurrentChange" />
  </div>
</template>

<style scoped lang="scss">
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
