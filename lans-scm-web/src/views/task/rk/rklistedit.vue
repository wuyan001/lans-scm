<script setup lang="ts">
import { useHooks } from "./hooks/schooks";
import PureTableBar from "@/components/RePureTableBar/src/bar";
import { ElMessageBox } from "element-plus";
import { message } from "@/utils/message";
import { getList, http_post } from "@/api/system";
import { computed, onMounted, ref } from "vue";
defineOptions({
  name: "RkListEdit"
});
const { columns, list_data, loading, onSearch, openSerailDialog } = useHooks();
const handlerRuku = () => {
  //1.进行校验---当前入库量必须大于0.1
  let list_error = list_data.value.filter(task => task.currInboundCount <= 0.1);
  if (list_error.length > 0) {
    return message(list_error[0].goodsName + "入库数量必须大于0.1", { type: "warning" });
  }
  //2.校验仓库
  let list_error2 = list_data.value.filter(task => !task.inventoryId);
  if (list_error2.length > 0) {
    return message(list_error2[0].goodsName + "无仓库,请选择仓库", { type: "warning" });
  }
  //3.如果是序列产品---进行检查
  let list_serial_tasks = list_data.value.filter(task => task.sn);
  //校验序列号是否存在满足
  for (let task of list_serial_tasks) {
    const list_serialcodes = task.list_serialcodes;
    if (!list_serialcodes) {
      return message(task.goodsName + "无序列号,请选择序列号", { type: "warning" });
    } else {
      //检查序列号数量和入库数量是否一致
      let list_right = list_serialcodes.filter(item => item.serialCode.length > 0);
      if (list_right.length != task.currInboundCount) {
        return message(task.goodsName + "序列号数量和入库数量不一致", { type: "warning" });
      }
    }
  }

  ElMessageBox.confirm("确定入库吗？", "提示", {
    confirmButtonText: "确定",
    cancelButtonText: "取消",
    type: "warning"
  }).then(() => {
    http_post("/scrk/addRkOrders", list_data.value)
      .then(res => {
        if (res.code == 200) {
          message("入库成功", { type: "success" });
          onSearch();
        } else {
          message(res.msg, { type: "error" });
        }
      })
      .catch(error => {
        message(error.message, { type: "error" });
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
  console.log(select_inventory);
};
</script>

<template>
  <div>
    <PureTableBar title="生产入库列表" :columns="columns" style="width: 80%" @refresh="onSearch">
      <template #buttons>
        <el-button type="primary" size="small" @click="handlerRuku">入库</el-button>
      </template>
      <template v-slot="{ size, dynamicColumns }">
        <pure-table
          ref="tableRef"
          :border="true"
          adaptive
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
          }">
          <template #inventory="{ row }">
            <el-select
              v-model="row.inventoryId"
              size="small"
              clearable
              popper-class="warehouse-select-dropdown"
              placeholder="请选择"
              style="width: 220px"
              @change="val => changeInventory(val, row)">
              <template #header>
                <el-input style="width: 320px" placeholder="请输入" size="small" />
                <!--                <div style="margin-top: 4px">-->
                <!--                  <el-button size="small" type="primary" @click="selectAllInventory">全选</el-button>-->
                <!--                  <el-button size="small" plain @click="cancelSelectInventory">取消全选</el-button>-->
                <!--                </div>-->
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
          </template>
        </pure-table>
      </template>
    </PureTableBar>
  </div>
</template>

<style scoped lang="scss">
:deep(.el-input__prefix) {
  display: none;
}
:deep(.el-input__wrapper) {
  box-shadow: none;
}
:deep(.el-select__wrapper) {
  box-shadow: none;
}
</style>
