<script setup lang="ts">
import PureTable from "@pureadmin/table";
import { PureTableBar } from "@/components/RePureTableBar";
import { onMounted, ref } from "vue";
import { http_get_array } from "@/api/system";
import { handleTree } from "@/utils/tree";

const props = defineProps(["ptId", "bomSureTime"]);
const columns = [
  {
    label: "序号",
    type: "index",
    width: 80,
    align: "center"
  },
  {
    label: "名称",
    prop: "goodsName",
    align: "left",
    showOverflowTooltip: true,
    minWidth: 140
  },

  {
    label: "规格",
    prop: "spec",
    minWidth: 120
  },
  {
    label: "单位",
    prop: "unit",
    width: 90
  },
  {
    label: "数量",
    prop: "taskCount",
    minWidth: 90
  },
  {
    label: "替换性",
    slot: "operation",
    minWidth: 120
  }
];
onMounted(() => {
  onSearch();
});
// console.log(props.bomSureTime);
// console.log(props.bomSureTime.length);
// console.log(props.bomSureTime.length > 0);
// console.log(props.bomSureTime && props.bomSureTime.length > 0);
// console.log("----------");
// console.log(typeof props.bomSureTime);
const list_data = ref([]);
const list_data_origin = ref([]);
const loading = ref(false);
const showlevel = ref(false);
const onSearch = async () => {
  //1.获取bom
  loading.value = true;
  const { data } = await http_get_array("pretask/getBomWithReplaceByPtId", { ptId: props.ptId });
  list_data_origin.value = data;
  list_data.value = data;
  loading.value = false;
};
const changelevel = val => {
  const dataCopy = JSON.parse(JSON.stringify(list_data_origin.value));
  if (showlevel.value) {
    list_data.value = handleTree(dataCopy, null, "pid");
  } else {
    list_data.value = dataCopy;
  }
};
const changeItem = (goodsId, row) => {
  // let curr_goods = row.list_replace.find(item => item.goodsId == val);
  //然后给他做替换
  row.replaceGoodsId = goodsId;
};
defineExpose({ list_bom: list_data_origin });
</script>

<template>
  <div>
    <PureTableBar :columns="columns" title="" @refresh="onSearch">
      <template #buttons>
        <div class="ml-8 inline-block">
          <span class="mr-2">层级显示:</span>
          <el-switch
            v-model="showlevel"
            inline-prompt
            active-text="&ensp;&ensp;开&ensp;&ensp;"
            inactive-text="&ensp;&ensp;关&ensp;&ensp;"
            @change="changelevel" />
        </div>
      </template>
      <template v-slot="{ dynamicColumns }">
        <pure-table
          ref="tableRef"
          :border="true"
          adaptive
          :data="list_data"
          :columns="dynamicColumns"
          style="height: 500px"
          showOverflowTooltip
          highlightCurrentRow
          align-whole="center"
          default-expand-all
          :loading="loading"
          row-key="id"
          size="small"
          :header-cell-style="{
            background: 'var(--el-table-row-hover-bg-color)',
            color: 'var(--el-text-color-primary)'
          }">
          <template #operation="{ row }">
            <el-select
              v-if="row.hasReplace"
              v-model="row.goodsId"
              :disabled="props.bomSureTime && props.bomSureTime.length > 0"
              placeholder="请选择"
              size="small"
              @change="goodsId => changeItem(goodsId, row)">
              <el-option v-for="item in row.list_replace_goods" :key="item.id" :label="item.name" :value="item.id" />
            </el-select>
          </template>
        </pure-table>
      </template>
    </PureTableBar>
  </div>
</template>

<style scoped lang="scss">
:deep(.el-select__wrapper) {
  box-shadow: none;
}
</style>
