<script setup lang="ts">
import { ref } from "vue";
const props = defineProps({
  pretask: Object
});
const copyPretask = ref(props.pretask);
const disabledBeforeToday = time => {
  const today = new Date();
  today.setHours(0, 0, 0, 0); // 清除时间部分，只比较日期
  return time.getTime() < today.getTime();
};
</script>

<template>
  <div class="p-4 mb-4">
    <el-descriptions :title="copyPretask.goodsName" border :column="2" size="small">
      <el-descriptions-item label="SPU">{{ copyPretask.spuName }}</el-descriptions-item>
      <el-descriptions-item label="SPU规格">{{ copyPretask.spuSpecs }}</el-descriptions-item>
      <el-descriptions-item label="创建时间">{{ copyPretask.createTime }}</el-descriptions-item>
      <el-descriptions-item label="制单人">{{ copyPretask.createBy }}</el-descriptions-item>
      <el-descriptions-item label="任务量">
        <el-input v-model="copyPretask.count" type="number" style="width: 220px" size="small" />
      </el-descriptions-item>
      <el-descriptions-item label="最迟完工时间">
        <el-date-picker
          v-model="copyPretask.finalCompletionTime"
          type="date"
          :disabled-date="disabledBeforeToday"
          style="width: 220px"
          placeholder="最迟完工时间"
          format="YYYY-MM-DD"
          value-format="YYYY-MM-DD"
          size="small" />
      </el-descriptions-item>
    </el-descriptions>
  </div>
</template>

<style scoped lang="scss">
:deep(.el-input__wrapper) {
  box-shadow: none;
}
</style>
