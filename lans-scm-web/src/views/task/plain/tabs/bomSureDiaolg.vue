<script setup lang="ts">
import PureTable from "@pureadmin/table";
import { PureTableBar } from "@/components/RePureTableBar";
import { computed, onMounted, ref } from "vue";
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
    slot: "count",
    minWidth: 200
  },
  {
    label: "替换性",
    slot: "operation",
    minWidth: 160
  }
];
//BOM已确认后----只读
const readOnly = computed(() => props.bomSureTime && props.bomSureTime.length > 0);
const list_data = ref([]);
const list_data_origin = ref([]);
const loading = ref(false);
const showlevel = ref(false);

const formatCount = val => Number(Number(val || 0).toFixed(2));

//当前行已分配的合计数量
const getSplitTotal = row => {
  return formatCount((row.splitList || []).reduce((sum, item) => sum + Number(item.taskCount || 0), 0));
};
//合计是否与原始数量一致
const isSplitTotalOk = row => getSplitTotal(row) == formatCount(row.originTaskCount);

const onSearch = async () => {
  //1.获取bom
  loading.value = true;
  const { data } = await http_get_array("pretask/getBomWithReplaceByPtId", { ptId: props.ptId });
  const list = data || [];
  list.forEach(row => {
    //原始总量----后端返回(原始行+已拆分行之和)----后续任何修改都以它为准
    row.originTaskCount = formatCount(row.originTaskCount ?? row.taskCount);
    if (!row.hasReplace) {
      row.splitList = [];
      row.selectedGoodsIds = [];
      return;
    }
    //第一个是原始行自身----其余是已经拆分出去的物料
    row.splitList = [
      { id: row.id, goodsId: row.goodsId, goodsName: row.goodsName, taskCount: formatCount(row.taskCount) },
      ...(row.list_replace_items || []).map(item => ({
        id: item.id,
        goodsId: item.goodsId,
        goodsName: item.goodsName,
        taskCount: formatCount(item.taskCount)
      }))
    ];
    row.selectedGoodsIds = row.splitList.map(item => item.goodsId);
  });
  list_data_origin.value = list;
  list_data.value = list;
  loading.value = false;
};
const changelevel = () => {
  if (showlevel.value) {
    //不再深拷贝----保证表格上的修改能写回提交的数据
    list_data.value = handleTree(list_data_origin.value, null, "pid");
  } else {
    list_data_origin.value.forEach(row => {
      delete row.children;
    });
    list_data.value = list_data_origin.value;
  }
};
//切换替换的物料----保留已分配的数量,新选的默认取剩余量
const onReplaceChange = (goodsIds, row) => {
  const originTaskCount = formatCount(row.originTaskCount);
  const splitList = [];
  (goodsIds || []).forEach(goodsId => {
    const exist = (row.splitList || []).find(item => item.goodsId == goodsId);
    if (exist) {
      splitList.push({ ...exist });
      return;
    }
    const usedCount = splitList.reduce((sum, item) => sum + Number(item.taskCount || 0), 0);
    const goods = (row.list_replace_goods || []).find(item => item.id == goodsId);
    splitList.push({
      id: null,
      goodsId,
      goodsName: goods?.name,
      taskCount: formatCount(Math.max(originTaskCount - usedCount, 0))
    });
  });
  //只选了一个物料----直接等于原始总量
  if (splitList.length == 1) {
    splitList[0].taskCount = originTaskCount;
  }
  row.splitList = splitList;
};
//提交前校验----可替换行的数量合计必须与原始数量一致
const validateBeforeSure = () => {
  const list_replace_row = list_data_origin.value.filter(row => row.hasReplace);
  for (const row of list_replace_row) {
    if (!row.splitList || row.splitList.length == 0) {
      return { ok: false, msg: `【${row.goodsName}】请选择替换的物料` };
    }
    if (!isSplitTotalOk(row)) {
      return {
        ok: false,
        msg: `【${row.goodsName}】替换数量合计 ${getSplitTotal(row)} 与原始数量 ${formatCount(row.originTaskCount)} 不一致`
      };
    }
  }
  return { ok: true, msg: "" };
};
//提交给后端的扁平数据----拆分出来的物料作为独立行,replaceGroupId指向原始行
const list_bom = computed(() => {
  const list = [];
  list_data_origin.value.forEach(row => {
    const { splitList, selectedGoodsIds, children, list_replace_goods, list_replace_items, originTaskCount, ...rest } =
      row;
    //数量为0的分配不回写数据库----直接在前端过滤掉
    const list_valid = (splitList || []).filter(item => formatCount(item.taskCount) > 0);
    if (!row.hasReplace || list_valid.length == 0) {
      list.push(rest);
      return;
    }
    const [first, ...parts] = list_valid;
    list.push({
      ...rest,
      hasReplace: true,
      replaceGroupId: null,
      id: row.id,
      goodsId: first.goodsId,
      goodsName: first.goodsName,
      taskCount: first.taskCount
    });
    parts.forEach(part => {
      list.push({
        ...rest,
        id: part.id ?? null,
        hasReplace: false,
        replaceGroupId: row.id,
        goodsId: part.goodsId,
        goodsName: part.goodsName,
        taskCount: part.taskCount
      });
    });
  });
  return list;
});
onMounted(() => {
  onSearch();
});
defineExpose({ list_bom, validateBeforeSure });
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
          <template #count="{ row }">
            <template v-if="row.hasReplace && row.splitList && row.splitList.length > 0">
              <div v-if="row.splitList.length == 1" class="text-sm">{{ formatCount(row.splitList[0].taskCount) }}</div>
              <div v-else class="replace-count-list">
                <div v-for="item in row.splitList" :key="item.goodsId" class="replace-count-item">
                  <span class="replace-count-name" :title="item.goodsName">{{ item.goodsName }}</span>
                  <el-input-number
                    v-model="item.taskCount"
                    :min="0"
                    :precision="2"
                    :controls="false"
                    :disabled="readOnly"
                    size="small"
                    style="width: 100px" />
                </div>
                <div class="replace-count-total" :class="{ 'is-error': !isSplitTotalOk(row) }">
                  合计 {{ getSplitTotal(row) }} / 原始 {{ formatCount(row.originTaskCount) }}
                </div>
              </div>
            </template>
            <span v-else>{{ row.taskCount }}</span>
          </template>
          <template #operation="{ row }">
            <el-select
              v-if="row.hasReplace"
              v-model="row.selectedGoodsIds"
              multiple
              collapse-tags
              collapse-tags-tooltip
              :disabled="readOnly"
              placeholder="请选择"
              size="small"
              @change="goodsIds => onReplaceChange(goodsIds, row)">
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
.replace-count-list {
  width: 100%;
}
.replace-count-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 6px;
}
.replace-count-name {
  flex: 1;
  overflow: hidden;
  font-size: 12px;
  white-space: nowrap;
  text-overflow: ellipsis;
}
.replace-count-total {
  margin-top: 2px;
  font-size: 12px;
  color: var(--el-text-color-secondary);
  text-align: right;
}
.replace-count-total.is-error {
  color: var(--el-color-danger);
}
:deep(.el-input__wrapper) {
  box-shadow: none !important; /* Element Plus 的边框由 box-shadow 绘制 */
  background-color: transparent !important; /* 可选：让背景透明 */
}
</style>
