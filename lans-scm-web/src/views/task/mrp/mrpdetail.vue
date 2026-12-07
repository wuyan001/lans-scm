<script setup lang="ts">
import { useDetail } from "@/utils/routerskip";
import OriginalTask from "./components/originaltask.vue";
import ComputeProcessing from "./components/computeprocessing.vue";
import ProcessPlain from "./components/processplain.vue";
import PurchasePlain from "./components/purchaseplain.vue";
import ProcessOutPlain from "./components/processoutplain.vue";
import { ref, provide, onMounted } from "vue";
import { http_get } from "@/api/system";

defineOptions({
  name: "MrpDetail"
});
const { initToDetail, getParameter, router } = useDetail();
const ptmId = parseInt(getParameter.ptmId as string);
const ptId = parseInt(getParameter.ptId as string);
initToDetail("params");
const task = ref<any>({});
onMounted(() => {
  onSearch();
});
const list_ly_count = ref([]);
const taskinfo = {
  ptmId: ptmId,
  ptId: ptId
};
provide("sharedata", { taskinfo, list_ly_count });
const onSearch = async () => {
  if (ptId != -1) {
    const { data } = await http_get("/pretask/getById", { id: ptId });
    task.value = data;
  } else if (ptmId != -1) {
    //组任务
    const { data } = await http_get("/pretaskmain/getById", { id: ptmId });
    task.value = data;
  }
};

const tabs = {
  "0": OriginalTask,
  "1": PurchasePlain,
  "2": ProcessPlain,
  "3": ProcessOutPlain,
  "4": ComputeProcessing
};
const currIndex = ref("0");

const changeTab = val => {
  currIndex.value = val.index + "";
};
const activeName = ref("1");
const changeTab2 = () => {
  currIndex.value = 0;
  activeName.value = "1";
};
</script>

<template>
  <div class="flex flex-col h-[100%] overflow-auto">
    <!--    <div class="bg-white px-4 py-2">-->
    <!--      <span class="border-l-4 border-l-blue-400" />-->
    <!--      <span class="ml-2">单据信息</span>-->
    <!--      <div class="border-b-2 border-b-blue-400 mt-2" />-->
    <!--      <el-row class="text-[15px] pt-4">-->
    <!--        <el-col :span="4">-->
    <!--          <span class="font-bold">计划名称:</span>-->
    <!--          <span class="ml-4">{{ task.name }}</span>-->
    <!--        </el-col>-->
    <!--        <el-col :span="6">-->
    <!--          <span class="font-bold">编码:</span>-->
    <!--          <span class="ml-4">{{ task.code }}</span>-->
    <!--        </el-col>-->
    <!--        <el-col :span="6">-->
    <!--          <span class="font-bold">创建日期:</span>-->
    <!--          <span class="ml-4">{{ task.createTime }}</span>-->
    <!--        </el-col>-->
    <!--        <el-col :span="6">-->
    <!--          <span class="font-bold">创建人:</span>-->
    <!--          <span class="ml-4">{{ task.createBy }}</span>-->
    <!--        </el-col>-->
    <!--      </el-row>-->
    <!--      <el-row style="margin-top: 4px">-->
    <!--        <el-col :span="6">-->
    <!--          <span class="font-bold">备注:</span>-->
    <!--          <span class="ml-4">{{ task.ps }}</span>-->
    <!--        </el-col>-->
    <!--      </el-row>-->
    <!--    </div>-->
    <div class="bg-white mt-2 px-4 flex-1">
      <el-tabs v-model="activeName" @tab-click="changeTab">
        <el-tab-pane label="生产任务" name="1" />
        <el-tab-pane label="采购计划" name="2" />
        <el-tab-pane label="生产计划" name="3" />
        <el-tab-pane label="委外计划" name="4" />
        <el-tab-pane label="运算过程" name="5" />
      </el-tabs>
      <component :is="tabs[currIndex]" style="margin-top: 6px; font-size: 14px" @changeTab="changeTab2" />
    </div>
  </div>
</template>

<style scoped lang="scss">
:deep(.el-tabs__header) {
  margin-bottom: 6px;
}
</style>
