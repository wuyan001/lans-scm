<script setup lang="ts">
import { ref, onMounted, computed, watch } from "vue";
import { http_get_array } from "@/api/system";
import dayjs from "dayjs";
const loading = ref(false);
const list_data = ref([]);

const props = defineProps(["data"]);

watch(
  () => props.data,
  (newValue, oldValue) => {
    onSearch(newValue);
  }
);

onMounted(() => {
  onSearch();
});

const onSearch = async (plainTime = props.data) => {
  loading.value = true;
  const { data } = await http_get_array("/cgTemplate/listItemsFromHzOrders_pszx", { plainTime });
  list_data.value = data;
  loading.value = false;
};

defineExpose({ list_data });
</script>

<template>
  <div>
    <el-table v-loading="loading" :data="list_data" height="400px" style="width: 100%">
      <el-table-column type="index" width="80" label="序号" />
      <el-table-column property="goodsName" label="商品名称" min-width="160" />
      <el-table-column property="goodsSpec" label="规格" min-width="80" />
      <el-table-column property="unit" label="单位" />
      <el-table-column property="orderCount" label="订单量" />
    </el-table>
  </div>
</template>

<style scoped lang="scss"></style>
