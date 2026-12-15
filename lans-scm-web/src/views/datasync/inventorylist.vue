<script setup lang="ts">
import { computed, ref } from "vue";
import { useInventoryHook } from "./hooks/inventoryhook";
import { PureTableBar } from "@/components/RePureTableBar";
import PureTable from "@pureadmin/table";
import { http_get_array } from "@/api/system";
import { openInventoryFlowDialog } from "./components/openinventoryflowdialog";

defineOptions({
  name: "InventoryList"
});

const {
  form,
  loading,
  list_data,
  columns,
  list_inventory_mds,
  list_inventory_pszx,
  list_inventory_jgzx,
  pagination,
  onSearch
} = useInventoryHook();

const ref_form = ref();
const columns2 = ref(columns);
const inventory_name_dim = ref("");
const list_inventory_filter = computed(() =>
  list_inventory_default.value?.filter(
    item => !inventory_name_dim.value || item.inventoryName.includes(inventory_name_dim.value)
  )
);
const resetForm = (formRef: any) => {
  if (!formRef) return;
  formRef.resetFields();
  pagination.currentPage = 1;
  onSearch();
};

function onSizeChange(val: number) {
  pagination.pageSize = val;
  onSearch();
}

const onCurrentChange = (val: number) => {
  pagination.currentPage = val;
  onSearch();
};
const tab_index_inventory = ref(0);
const list_inventory_default = ref([]);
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

//序列号弹窗
const dialog_serial_visible = ref(false);
const loading_serial = ref(false);
const list_serialCode = ref<any[]>([]);
const curr_goods_name = ref("");
const openSerialDialog = async row => {
  curr_goods_name.value = row.goods?.name ?? "";
  list_serialCode.value = [];
  dialog_serial_visible.value = true;
  loading_serial.value = true;
  try {
    const { data } = await http_get_array("/inventory/listCanUseSerialCode", {
      goodsId: row.goods?.id,
      inventoryIds: form.inventoryIds?.join(",")
    });
    list_serialCode.value = data || [];
  } finally {
    loading_serial.value = false;
  }
};
</script>

<template>
  <div>
    <PureTableBar ref="tableRef" title="仓库库存" :columns="columns2" @refresh="onSearch">
      <template #buttons>
        <div class="flex items-center">
          <el-form ref="ref_form" :model="form" inline style="margin-right: 8px">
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
                style="width: 220px">
                <template #header>
                  <el-input v-model="inventory_name_dim" style="width: 320px" placeholder="请输入" size="small" />
                  <div style="margin-top: 4px">
                    <el-button size="small" type="primary" @click="selectAllInventory">全选</el-button>
                    <el-button size="small" plain @click="cancelSelectInventory">取消全选</el-button>
                  </div>
                  <el-tabs
                    v-model="tab_index_inventory"
                    size="small"
                    style="margin-top: 12px"
                    @tab-click="tabClickInventory">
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
            <el-form-item label="货品名称:">
              <el-input v-model="form.goodsName" placeholder="请输入货品名称" size="small" clearable />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" size="small" plain @click="onSearch">搜索</el-button>
              <el-button plain size="small" @click="resetForm(ref_form)">重置</el-button>
            </el-form-item>
          </el-form>
        </div>
      </template>
      <template v-slot="{ dynamicColumns }">
        <pure-table
          ref="ref_table"
          :border="true"
          adaptive
          size="small"
          highlight-current-row
          :data="list_data"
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
          <template #operation="{ row }">
            <el-button class="reset-margin" link type="primary" size="small" @click="openInventoryFlowDialog(row.id)">
              流水
            </el-button>
            <el-button
              v-if="row.goods?.sn && Number(row.count) > 0"
              type="primary"
              size="small"
              link
              plain
              @click="openSerialDialog(row)">
              序列
            </el-button>
          </template>
        </pure-table>
      </template>
    </PureTableBar>

    <!-- 序列号弹窗 -->
    <el-dialog v-model="dialog_serial_visible" :title="`序列号 - ${curr_goods_name}`" width="500" draggable>
      <el-table
        v-loading="loading_serial"
        :data="list_serialCode"
        size="small"
        border
        max-height="420"
        empty-text="暂无可用序列号">
        <el-table-column type="index" label="序号" width="90" align="center" />
        <el-table-column property="serialCode" label="序列号" align="center" min-width="160" show-overflow-tooltip />
      </el-table>
    </el-dialog>
  </div>
</template>

<style scoped lang="scss">
:deep(.el-form-item) {
  margin-bottom: 0;
}
</style>
