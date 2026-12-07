<script setup lang="ts">
import { ref, h, onMounted, nextTick } from "vue";
import { message } from "@/utils/message";
import { http_get } from "@/api/system";
import PureTable from "@pureadmin/table";
const loading = ref(false);
const list_data = ref([]);
const tableKey = ref(0);
let uidCounter = 0;
const genUid = () => `row_${uidCounter++}`;
const ensureUid = (item: any) => {
  if (!item._uid) item._uid = genUid();
  return item;
};
const props = defineProps(["goodsId", "serialcodes", "count", "tid"]);
// list_data.value = props.serialcodes || [];
list_data.value = (props.serialcodes ? [...props.serialcodes] : []).map(item => ensureUid({ ...item }));
const list_last_serialCodes = list_data.value.map(item => item.serialCode);
const tableRef = ref();
const columns = ref([
  {
    type: "index",
    width: 80,
    label: "序号",
    align: "center",
    fixed: "left"
  },
  {
    label: "序列号",
    prop: "serialCode",
    align: "center",
    minWidth: 220,
    slot: "serialcode"
  },
  {
    label: "操作",
    slot: "operation",
    width: 140,
    align: "center",
    fixed: "right"
  }
]);
onMounted(() => {
  onSearch();
});
let need_addCount = 0;
if (list_data.value && list_data.value.length > props.count) {
  //需要进行删除
  list_data.value = list_data.value.splice(0, props.count);
} else {
  need_addCount = props.count - list_data.value.length;
}
// let list_serialcodes = list_data.value.filter(item => item.serialCode && item.serialCode.length > 0);
// let need_count = props.count - list_serialcodes.length;

//遍历多少次
for (let i = 0; i < need_addCount; i++) {
  list_data.value.push(ensureUid({}));
}
const list_llitem_serialcodes = ref([]);
const list_select = ref([]);

const onSearch = async () => {
  loading.value = true;

  const { data } = await http_get("/scrk/getCanUseSerialCode", { goodsId: props.goodsId, tid: props.tid });
  list_llitem_serialcodes.value = data;

  //neddCount是8个---但是预定的(和其他任务合并了俄,但是仪表是一样的,预定了17个)---那么就需要多选了
  if (list_llitem_serialcodes.value.length > props.count) {
    //需要进行多选: selection 列禁止携带 label / slot 字段，否则 PureTable 会按普通插槽列渲染（这是出现“23”表头且复选框消失的根因）
    //同时整体替换 columns 引用，确保 el-table 重新计算 colgroup，避免列错位
    columns.value = [
      {
        type: "selection",
        width: 60,
        align: "center",
        fixed: "left"
      },
      ...columns.value
    ];

    //需要进行添加
    for (let i = props.count; i < list_llitem_serialcodes.value.length; i++) {
      list_data.value.push(ensureUid({}));
    }

    //强制 el-table 重新渲染列
    await nextTick();
    tableKey.value++;
  }
  //已经有了序列号的-----需要进行替换--并且是优先替换
  for (let i = 0; i < list_llitem_serialcodes.value.length; i++) {
    let serailCode = list_llitem_serialcodes.value[i];
    let bean = list_data.value[i];
    bean.serialCode = serailCode;
    bean.yudingCode = true;
  }
  loading.value = false;

  // 回填选中状态：仅在存在 selection 列（list_data 被扩展超过 props.count）且传入过原始序列号时执行
  // 必须先 nextTick 等 tableKey 变更导致的 pure-table 重建完成，再取 getTableRef，否则拿到的是即将被销毁的旧实例
  if (list_data.value.length > props.count && list_last_serialCodes.length > 0) {
    await nextTick();
    const tableInstance = tableRef.value?.getTableRef?.();
    if (tableInstance) {
      list_data.value.forEach(item => {
        if (item.serialCode && list_last_serialCodes.includes(item.serialCode)) {
          tableInstance.toggleRowSelection(item, true);
        }
      });
    }
  }
};
// const regex = /^(\D+)(\d+)$/;
const regex = /^(\D*)(\d*)$/;
const autoIncrease = (row, index) => {
  let serialCode = row.serialCode;
  if (serialCode) {
    const match = serialCode.match(regex);
    if (match) {
      const prefix = match[1];
      let number = parseInt(match[2]);
      if (number) {
        //设置后续的序列号
        for (let i = index + 1; i < list_data.value.length; i++) {
          //如果是预定的,那么就不能进行修改
          let bean = list_data.value[i];
          if (bean.yudingCode) {
            message(bean.serialCode + ":预定序列号不能进行修改:跳过", { type: "warning" });
            continue;
          }
          number++;
          let serialCode = prefix + number;
          list_data.value[i].serialCode = serialCode;
        }
      } else {
        message("序列号无递增条件,无法递增", { type: "warning" });
      }
    }
  } else {
    message("请输入序列号", { type: "warning" });
  }
};
const handleSelectionChange = selection => {
  list_select.value = selection;
};
const get_list_result = () => {
  return list_data.value.length > props.count ? list_select.value : list_data.value;
};
defineExpose({ list_data, get_list_result });
</script>

<template>
  <div>
    <!--    <div class="flex justify-center font-bold text-[16px]">-->
    <!--      <span class="text-blue-500 mb-2">{{ props.goodsName }}</span>-->
    <!--    </div>-->
    <pure-table
      ref="tableRef"
      :key="tableKey"
      :data="list_data"
      :columns="columns"
      adaptive
      :border="true"
      align-whole="center"
      style="height: 40vh"
      size="small"
      row-key="_uid"
      :loading="loading"
      :header-cell-style="{
        background: 'var(--el-table-row-hover-bg-color)',
        color: 'var(--el-text-color-primary)'
      }"
      @selection-change="selection => handleSelectionChange(selection)">
      <template #operation="{ row, index }">
        <el-button type="primary" size="small" plain link @click="autoIncrease(row, index)"> 后续序列递增 </el-button>
      </template>
      <template #serialcode="{ row }">
        <el-input v-model="row.serialCode" :disabled="row.yudingCode" size="small" placeholder="序列号" />
      </template>
    </pure-table>
  </div>
</template>

<style scoped lang="scss">
:deep(.el-input__wrapper) {
  box-shadow: none;
}
</style>
