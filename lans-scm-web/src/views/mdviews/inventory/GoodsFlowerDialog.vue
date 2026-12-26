<script setup lang="ts">
import { onMounted, ref, reactive } from "vue";
import { http_get, http_get_array, http_get_array_page } from "@/api/system";
import { PaginationProps } from "@pureadmin/table";
import { InventoryFlowType } from "@/utils/Common";

defineOptions({
  name: "GoodsFlowerDialog2"
});

const props = defineProps(["inventoryItemId"]);
const inventoryItemId = props.inventoryItemId;
onMounted(() => {
  onSearch();
});
const pagination = reactive<PaginationProps>({
  currentPage: 1,
  pageSize: 15,
  total: 0,
  size: "small"
});
const list_data = ref([]);
const loading = ref(false);
const onSearch = async () => {
  loading.value = true;

  const { data } = await http_get_array_page("/inventoryFlower/listGoodsFlower_md", {
    inventoryItemId,
    currentPage: pagination.currentPage,
    pageSize: pagination.pageSize
  });
  pagination.total = data.total;
  pagination.pageSize = data.size;
  pagination.currentPage = data.current;
  list_data.value = data.records;
  loading.value = false;
};
const onSizeChange = val => {
  pagination.pageSize = val;
  onSearch();
};
const onCurrentChange = val => {
  pagination.currentPage = val;
  onSearch();
};
const columns: TableColumnList = [
  {
    label: "变更时间",
    prop: "createTime",
    width: 220
  },
  {
    label: "验收入库",
    width: 120,
    formatter: row => {
      if (row.type == InventoryFlowType.YSRK) {
        //验收入库
        return row.count;
      }
    }
  },
  {
    label: "领料出库",
    width: 120,
    formatter: row => {
      if (row.type == InventoryFlowType.PICK) {
        //领料出库
        return row.count;
      }
    }
  },
  {
    label: "盘点",
    width: 120,
    formatter: row => {
      if (row.type == InventoryFlowType.PD) {
        //盘点
        return row.count;
      }
    }
  },
  {
    label: "退货",
    width: 120,
    formatter: row => {
      if (row.type == InventoryFlowType.TUIHUO) {
        //退货
        return row.count;
      }
    }
  },
  {
    label: "退料",
    width: 120,
    formatter: row => {
      if (row.type == InventoryFlowType.PICKRETURN) {
        //领料退料入库
        return row.count;
      }
    }
  },

  {
    label: "库存量",
    width: 120,
    prop: "afterStoreCount"
  }
];
</script>

<template>
  <div>
    <pure-table
      :loading="loading"
      :columns="columns"
      :data="list_data"
      height="400px"
      :pagination="pagination"
      @page-size-change="onSizeChange"
      @page-current-change="onCurrentChange" />
  </div>
</template>

<style scoped lang="scss"></style>
