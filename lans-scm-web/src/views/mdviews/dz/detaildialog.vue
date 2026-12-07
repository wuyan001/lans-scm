<script setup lang="ts">
import { onMounted, ref } from "vue";
import { http_get_array } from "@/api/system";

const props = defineProps(["orderItemId"]);
const orderItemId = props.orderItemId;
const list = ref([]);
const loading = ref(false);
onMounted(() => {
  onSearch();
});
const onSearch = async () => {
  loading.value = true;
  const { data } = await http_get_array("/mddz/getDzDetail", { orderItemId });
  list.value = data;
  loading.value = false;
};
</script>

<template>
  <div>
    <el-card>
      <el-skeleton :rows="1" v-if="loading" />
      <div>
        <el-row>
          <el-col :span="12"> 对账时间 </el-col>
          <el-col :span="8"> 对账人 </el-col>
          <el-col :span="4"> 对账价格 </el-col>
        </el-row>
        <div v-for="item in list" :key="item.id">
          <el-row>
            <el-col :span="12">
              {{ item.dzTime }}
            </el-col>
            <el-col :span="8">
              {{ item.uname }}
            </el-col>
            <el-col :span="4">
              <span class="text-emerald-400"> {{ item.dzPrice }}</span>
            </el-col>
          </el-row>
        </div>
      </div>
    </el-card>
  </div>
</template>

<style scoped lang="scss"></style>
