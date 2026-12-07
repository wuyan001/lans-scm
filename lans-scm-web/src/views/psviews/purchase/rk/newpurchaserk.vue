<script setup lang="ts">
import { PureTableBar } from "@/components/RePureTableBar";
import { computed, onMounted, ref } from "vue";
import { getList, http_get, http_post } from "@/api/system";
import { useHook } from "./hooks/newrkhooks";
import PureTable from "@pureadmin/table";
import { Search } from "@element-plus/icons-vue";
import PreInput from "@/components/preinput.vue";

import { ArrowDown } from "@element-plus/icons-vue";
import { message } from "@/utils/message";
import { useRouter } from "vue-router";
import { ElMessageBox } from "element-plus";

defineOptions({
  name: "NewPurchaseRk"
});

const router = useRouter();
const { list_data, loading, columns, order, onSearch } = useHook();

const generatePurchaseOrder = () => {
  //此处选择的货品必须都是有仓库
  let list_error = list_data.value.filter(item => !item.inventoryId);

  if (list_error.length > 0) {
    return message(list_error[0].goodsName + "没有仓库", { type: "warning" });
  }

  //进行弹窗
  ElMessageBox.confirm("确认提交保存采购入库单吗", "提示", {
    confirmButtonText: "确认",
    cancelButtonText: "取消",
    draggable: true
  }).then(({ value }) => {
    loading.value = true;
    order.value.name = value;
    order.value.list_items = list_data.value;
    http_post("/orderPurchaseRk/generatePurchaseRukuOrder", list_data.value)
      .then(res => {
        if (res.code == 200) {
          message("提交成功", { type: "success" });
          //返回列表页
          router.push("/psviews/purchase/rk/index");
        }
      })
      .finally(() => {
        loading.value = false;
      });
  });
};
const tab_index_inventory = ref(0);
onMounted(() => {
  loadOptionInfos();
});
const list_inventory_pszx = ref([]);
const list_inventory_jgzx = ref([]);
const list_inventory_all = ref([]);
const loadOptionInfos = async () => {
  const { data } = await getList("/glob/report/loadOptionInfos");
  list_inventory_pszx.value = data.list_inventory_pszx;
  list_inventory_jgzx.value = data.list_inventory_jgzx;
  list_inventory_default.value = [...list_inventory_jgzx.value, ...list_inventory_pszx.value];
};
const list_inventory_default = ref([]);
const tabClickInventory = val => {
  if (val.index == 0) {
    list_inventory_default.value = [...list_inventory_jgzx.value, ...list_inventory_pszx.value];
  } else if (val.index == 1) {
    list_inventory_default.value = list_inventory_pszx.value;
  } else if (val.index == 2) {
    list_inventory_default.value = list_inventory_jgzx.value;
  }
};
const inventory_name_dim = ref("");
const list_inventory_filter = computed(() =>
  list_inventory_default.value?.filter(
    item => !inventory_name_dim.value || item.inventoryName.includes(inventory_name_dim.value)
  )
);
const changeInventory = (val, row) => {
  let select_inventory = list_inventory_default.value.find(item => item.id == val);
  row.invnetoryName = select_inventory.inventoryName;
};
</script>

<template>
  <div>
    <PureTableBar :columns="columns" title="采购列表" @refresh="onSearch">
      <template #buttons>
        <div v-if="order.id == -1" class="flex align-middle">
          <el-button type="primary" size="small" plain @click="generatePurchaseOrder"> 生成采购入库单</el-button>
        </div>
      </template>
      <template v-slot="{ dynamicColumns }">
        <pure-table
          ref="tableRef"
          :border="true"
          adaptive
          :data="list_data"
          :columns="dynamicColumns"
          showOverflowTooltip
          align-whole="center"
          :loading="loading"
          row-key="id"
          size="small"
          :header-cell-style="{
            background: 'var(--el-table-row-hover-bg-color)',
            color: 'var(--el-text-color-primary)'
          }">
          <template #inventory="{ row }">
            <el-select
              v-if="order.id == -1"
              v-model="row.inventoryId"
              size="small"
              clearable
              popper-class="warehouse-select-dropdown"
              placeholder="请选择"
              style="width: 220px"
              @change="val => changeInventory(val, row)">
              <template #header>
                <el-input style="width: 320px" placeholder="请输入" size="small" />
                <el-tabs
                  v-model="tab_index_inventory"
                  size="small"
                  style="margin-top: 12px"
                  @tab-click="tabClickInventory">
                  <el-tab-pane label="全部" :name="0" />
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
            <span v-else>{{ row.inventoryName }}</span>
          </template>
        </pure-table>
      </template>
    </PureTableBar>
  </div>
</template>

<style scoped lang="scss">
:deep(.el-select__wrapper) {
  box-shadow: none;
}

:deep(.el-table th.el-table__cell) {
  background-color: transparent;
}
</style>
