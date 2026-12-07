<script setup lang="ts">
import { onMounted, ref } from "vue";
import { http_get_array } from "@/api/system";

const props = defineProps(["excludeMdIds"]);

const list_excludeMdIds = ref([]);
const loading = ref(false);
if (props.excludeMdIds) {
  list_excludeMdIds.value = props.excludeMdIds?.split(",").map(item => Number(item));
}

console.log(props.excludeMdIds);
console.log(list_excludeMdIds.value);
const list_mds = ref([]);
onMounted(() => {
  queryAllMd();
});
const queryAllMd = async () => {
  loading.value = true;
  const { data } = await http_get_array("/dept/getMdList");
  list_mds.value = data;
  loading.value = false;
};
defineExpose({
  list_excludeMdIds
});
</script>

<template>
  <div>
    <el-checkbox-group v-model="list_excludeMdIds" v-loading="loading">
      <el-checkbox v-for="item in list_mds" :key="item.id" :label="item.deptName" :value="item.id" />
    </el-checkbox-group>
  </div>
</template>

<style scoped lang="scss"></style>
