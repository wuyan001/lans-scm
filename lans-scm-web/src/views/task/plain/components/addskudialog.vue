<script setup lang="ts">
import { ref } from "vue";
import { http_get_array } from "@/api/system";
import { message } from "@/utils/message";
const goodsName = ref();
const list_data = ref([]);
const loading = ref(false);

const onSearch = async () => {
  if (!goodsName.value || goodsName.value.trim().length == 0) {
    return message("请输入名称", { type: "warning" });
  }
  loading.value = true;
  const { data } = await http_get_array("/pretask/searchBomByGoodsNameDim", { goodsName: goodsName.value });
  data.forEach(item => {
    item.unit_base = item.list_units.find(unit => unit.type == 1)?.currUnitName ?? "";
  });
  list_data.value = data;
  loading.value = false;
};
defineExpose({
  list_skus: list_data
});
const disabledBeforeToday = time => {
  const today = new Date();
  today.setHours(0, 0, 0, 0); // 清除时间部分，只比较日期
  return time.getTime() < today.getTime();
};
</script>

<template>
  <div class="mb-4">
    <div clas="header">
      <span>加工品:</span>
      <el-input
        v-model="goodsName"
        clearable
        style="width: 320px; margin-right: 8px"
        size="small"
        placeholder="请输入名称" />
      <el-button type="primary" size="small" plain @click="onSearch">搜索</el-button>
    </div>

    <el-table v-loading="loading" :data="list_data" border style="height: 40vh; margin-top: 12px" size="small">
      <el-table-column prop="name" label="名称" width="180" show-overflow-tooltip />
      <el-table-column prop="goodsType" label="类别" width="140" show-overflow-tooltip />
      <!--      <el-table-column prop="spuSpecs" label="spu规格" width="140" show-overflow-tooltip />-->
      <el-table-column prop="spec" label="规格" width="240" show-overflow-tooltip />
      <el-table-column prop="unit_base" label="单位" />
      <el-table-column label="数量" width="120">
        <template #default="{ row }">
          <el-input v-model="row.count" placeholder="请输入数量" clearable type="number" size="small" />
        </template>
      </el-table-column>
      <el-table-column prop="address" label="最迟完工" width="180">
        <template #default="{ row }">
          <el-date-picker
            v-model="row.finalCompletionTime"
            type="date"
            :disabled-date="disabledBeforeToday"
            format="YYYY-MM-DD"
            value-format="YYYY-MM-DD"
            placeholder="最迟完工时间"
            size="small"
            clearable />
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<style scoped lang="scss">
:deep(.el-table .el-input__wrapper) {
  box-shadow: none;
}
</style>
