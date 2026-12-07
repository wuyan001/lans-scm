<script setup lang="ts">
import { onMounted, ref } from "vue";
import { message } from "@/utils/message";
import { http_get_array } from "@/api/system";
import { useHooks } from "./addspudialoghook";

const select_spu_id = ref();
const list_spu = ref([]);
const list_options = ref([]);
const { columns, loading, list_skus, serachSku } = useHooks();
onMounted(() => {
  onSearchSpu();
});
const onSearchSpu = async () => {
  const { data } = await http_get_array("/goodsSpu/listProcessSpu");
  list_spu.value = data;
};
const changeSelectSpu = val => {
  if (val) {
    let select_spu = list_spu.value.find(item => item.id == val);
    list_options.value = select_spu.list_options;
  } else {
    list_options.value = [];
  }
};
const list_select_option_value = ref([]);
const clickValue = (option, value) => {
  let index = list_select_option_value.value.findIndex(item => item.optionId === option.id);
  console.log(index);
  if (index === -1) {
    list_select_option_value.value.push({
      optionId: option.id,
      value: value,
      label: option.label
    });
  } else {
    //已存在
    if (list_select_option_value.value[index].value.id === value.id) {
      //取消选中:删除此项
      list_select_option_value.value.splice(index, 1);
    } else {
      //替换为新值
      list_select_option_value.value.splice(index, 1, {
        optionId: option.id,
        value: value,
        label: option.label
      });
    }
  }
};
const findSelectedValue = optionId => {
  let currValue = list_select_option_value.value.find(item => item.optionId === optionId);
  return currValue ? currValue.value : null;
};
const searchSku_1 = () => {
  if (!select_spu_id.value) {
    return message("请选择spu", { type: "warning" });
  }
  //1.当前的spu
  let selectSpu = list_spu.value.find(item => item.id === select_spu_id.value);
  const copySpu = { ...selectSpu };
  copySpu.list_options = list_select_option_value.value;
  serachSku(copySpu);
};
defineExpose({
  list_skus: list_skus
});
</script>

<template>
  <div class="h-[60vh] overflow-auto">
    <div class="header">
      <div>
        <el-row>
          <el-col :span="16">
            <span>请选择:</span>
            <el-select
              v-model="select_spu_id"
              size="small"
              clearable
              style="width: 220px"
              filterable
              placeholder="请选择spu"
              @change="changeSelectSpu">
              <el-option v-for="item in list_spu" :key="item.id" :label="item.name" :value="item.id" />
            </el-select>
          </el-col>
          <el-col v-if="select_spu_id" :span="8">
            <el-button type="primary" size="small" @click="searchSku_1">查询sku</el-button>
          </el-col>
        </el-row>
      </div>
      <div v-for="option in list_options" :key="option.id">
        <div class="flex mt-3">
          <div class="w-[80px]">{{ option.label }}:</div>
          <div class="flex-1 aaa flex flex-wrap gap-3">
            <el-button
              v-for="value in option.values"
              :key="value.id"
              :type="findSelectedValue(option.id)?.id === value.id ? 'primary' : 'default'"
              size="small"
              round
              @click="clickValue(option, value)">
              {{ value.text }}
            </el-button>
          </div>
        </div>
      </div>
      <!-- 选中状态展示 -->
      <div v-if="select_spu_id" class="flex mt-4">
        <span>选中:</span>
        <div class="flex flex-wrap gap-3 ml-3">
          <template v-for="(item, index) in list_select_option_value" :key="index">
            <el-tag type="success" size="small">{{ item.label }}:{{ item.value.text }}</el-tag>
          </template>
        </div>
      </div>
    </div>
    <!--  sku列表-->
    <div class="mt-3">
      <pure-table
        :data="list_skus"
        :columns="columns"
        :border="true"
        align-whole="center"
        size="small"
        :loading="loading"
        row-key="id" />
    </div>
  </div>
</template>

<style scoped lang="scss">
.aaa {
  :deep(.el-button + .el-button) {
    margin-left: 0;
  }
}
:deep(.el-input__wrapper) {
  box-shadow: none;
}
</style>
