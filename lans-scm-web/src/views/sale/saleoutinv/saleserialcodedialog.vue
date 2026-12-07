<script setup lang="ts">
import { ref, h, onMounted, nextTick, computed, watch } from "vue";
import { message } from "@/utils/message";
import { http_get, http_get_array } from "@/api/system";
import PureTable from "@pureadmin/table";
const loading = ref(false);
const list_data = ref([]);
const props = defineProps(["goodsId", "list_serial_product_ids", "list_disabled_serial_product_ids", "count"]);
const columns: TableColumnList = [
  {
    type: "selection",
    width: 60,
    fixed: "left",
    reserveSelection: true,
    align: "center",
    selectable: row => {
      return !props.list_disabled_serial_product_ids.includes(row.id);
    }
  },
  {
    type: "index",
    width: 80,
    label: "序号",
    align: "center",
    fixed: "left"
  },
  {
    label: "序列号",
    prop: "serialCode",
    align: "center",
    minWidth: 220,
    slot: "serialcode"
  }
];
onMounted(() => {
  onSearch();
});
const tableRef = ref();
const onSearch = async () => {
  loading.value = true;
  const { data } = await http_get_array("/scpick/getCanUseSerialProductByGoodsId", { goodsId: props.goodsId });
  list_data.value = data;
  //进行选中或者不选中
  const { toggleRowSelection } = tableRef.value.getTableRef();
  nextTick(() => {
    if (props.list_serial_product_ids && props.list_serial_product_ids.length > 0) {
      list_data.value.forEach(item => {
        if (props.list_serial_product_ids.includes(item.id)) {
          toggleRowSelection(item, true);
        }
      });
    }
  });
  //设置哪些是选中的
  loading.value = false;
};
const serialCode_internal = ref("");
const filterTableData = computed(() =>
  list_data.value.filter(item => !serialCode_internal.value || item.serialCode.includes(serialCode_internal.value))
);

const list_select = ref([]);
const handleSelectionChange = val => {
  list_select.value = val;
};
defineExpose({ list_serial_product: list_select });
</script>

<template>
  <div>
    <div>
      <!--      <span class="text-blue-500 font-bold text-[16px] float-end">数量:{{ props.count }}</span>-->
      <div>
        <el-input v-model="serialCode_internal" size="small" placeholder="内部搜索" style="width: 200px" clearable />
        <span style="margin-left: 12px">数量:{{ props.count }}</span>
      </div>
    </div>
    <div class="table">
      <pure-table
        ref="tableRef"
        :data="filterTableData"
        :columns="columns"
        adaptive
        :border="true"
        align-whole="center"
        row-key="id"
        style="height: 40vh"
        size="small"
        :loading="loading"
        :header-cell-style="{
          background: 'var(--el-table-row-hover-bg-color)',
          color: 'var(--el-text-color-primary)'
        }"
        @selection-change="handleSelectionChange" />
    </div>
  </div>
</template>

<style scoped lang="scss">
.table {
  :deep(.el-input__wrapper) {
    box-shadow: none;
  }
}
</style>
