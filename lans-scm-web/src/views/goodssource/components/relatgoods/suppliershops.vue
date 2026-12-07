<script setup lang="ts">
import { ref } from "vue";
import { useSupplierShop } from "./suppshophook";
defineOptions({
  name: "SupplierShop"
});
const tableRef1 = ref();
// const tableRef2 = ref();

const { loading, list_data_bd, list_data_all, tableRef2, closepage, bt_bd_shops } = useSupplierShop();
const colums_bd: TableColumnList = [
  {
    type: "index"
  },
  {
    label: "门店名称",
    prop: "deptName",
    showOverflowTooltip: true,
    align: "left",
    minWidth: 140
  },
  {
    label: "负责人",
    prop: "manager",
    align: "left",
    minWidth: 120
  },
  {
    label: "电话",
    prop: "phone",
    align: "left",
    minWidth: 120
  }
];
const colums_unbd: TableColumnList = [
  {
    type: "selection"
  },
  {
    label: "门店名称",
    prop: "deptName",
    showOverflowTooltip: true,
    align: "left",
    minWidth: 140
  },
  {
    label: "负责人",
    prop: "manager",
    align: "left",
    minWidth: 120
  },
  {
    label: "电话",
    prop: "phone",
    align: "left",
    minWidth: 120
  }
];

const clicksingle = (selection, row) => {
  const index = list_data_bd.value.findIndex(item => item.id === row.id);
  if (index === -1) {
    list_data_bd.value.push(row);
  } else {
    list_data_bd.value.splice(index, 1);
  }
};
function selectAll(selection) {
  //删除
  if (selection.length === 0) {
    list_data_bd.value.length = 0;
  } else {
    //添加
    selection.forEach(item => {
      const hasitem = list_data_bd.value.some(item_curr => item_curr.id === item.id);
      if (!hasitem) {
        list_data_bd.value.push(item);
      }
    });
  }
}
const handleSelectionChange = beans => {
  // console.log(beans);
};
</script>

<template>
  <div style="height: calc(100vh - 158px)">
    <div class="py-3 px-3 bg-white font-bold flex justify-between items-center">
      <span>已绑定</span>
      <div>
        <el-button type="info" text @click="closepage">取 消</el-button>
        <el-button type="primary" text @click="bt_bd_shops">确 定</el-button>
      </div>
    </div>
    <pure-table
      ref="tableRef1"
      :border="true"
      :header-cell-style="{
        backgroundColor: 'white',
        color: 'var(--el-text-color-primary)'
      }"
      height="40vh"
      max-height="40vh"
      align-whole="center"
      :loading="loading"
      :data="list_data_bd"
      row-key="id"
      size="small"
      :columns="colums_bd">
    </pure-table>

    <div class="px-3 bg-white mt-2 font-bold py-1">所有门店</div>
    <pure-table
      ref="tableRef2"
      :border="true"
      max-height="30vh"
      heigt="30vh"
      align-whole="center"
      :loading="loading"
      :data="list_data_all"
      row-key="id"
      size="small"
      :columns="colums_unbd"
      @select="clicksingle"
      @select-all="selectAll"
      @selection-change="handleSelectionChange"
      :header-cell-style="{
        background: 'white',
        color: 'var(--el-text-color-primary)'
      }">
    </pure-table>
  </div>
</template>

<style lang="scss" scoped></style>
