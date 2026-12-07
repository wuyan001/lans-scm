<script setup lang="ts">
import { ref, onMounted } from "vue";
import { http_get_array } from "@/api/system";
const list_data = ref([]);
const template_id = ref(0);
const template_ids = ref([]);
const loading = ref(false);
onMounted(async () => {
  loading.value = true;
  const { data } = await http_get_array("/cgTemplate/list_pszx");
  list_data.value = data;
  loading.value = false;
});
// const handleCurrentChange = val => {
//   console.log(val.id);
//   template_id.value = val.id;
// };

const handleSelectionChange = val => {
  console.log(val);
  template_id.value = val.id;
  template_ids.value = val.map(item => item.id).join(",");
  console.log(template_ids.value);
};

// defineExpose({ template_id });
defineExpose({ template_ids });
</script>

<template>
  <!--  @current-change="handleCurrentChange"-->
  <div>
    <el-table :loading="loading" :data="list_data" style="width: 100%" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="80" label="-" />
      <el-table-column type="index" width="80" label="序号" />
      <el-table-column property="name" label="模板名称" />
      <el-table-column property="cgName" label="采购员" width="120" />
      <el-table-column property="count" label="数量" />
    </el-table>
  </div>
</template>

<style scoped lang="scss">
.el-table {
  --el-table-current-row-bg-color: #80d8ec;
}
</style>
