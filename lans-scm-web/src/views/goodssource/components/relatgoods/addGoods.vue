<script setup lang="ts">
import { handleTree } from "@/utils/tree";
import { getList } from "@/api/system";
import { onMounted, ref, nextTick, reactive } from "vue";
import MuLu from "@/assets/mulu.svg?component";

const props = defineProps(["result", "supplierId"]);
const supplierId = props.supplierId;
// const defaultProps = {
//   children: "children",
//   label: "name"
// };
const defaultProps = {
  children: "list_sub",
  label: "name"
};
const left_treedata = ref([]);
const rightTableRef = ref();
const bottomTableRef = ref();
const rightTableData = ref([]);
// const bottomTableData = ref([]);
const bottomTableData = ref(props.result);
const loading = ref(false);

function clicksingle(selection, row) {
  const index = bottomTableData.value.findIndex(item => item.id === row.id);
  if (index === -1) {
    bottomTableData.value.push(row);
  } else {
    bottomTableData.value.splice(index, 1);
  }
}
function selectAll(selection) {
  //删除
  if (selection.length === 0) {
    //提取相同的元素
    // const sameArr = bottomTableData.value.filter(item =>
    //   rightTableData.value.some(item_curr => item_curr.id === item.id)
    // );
    // //进行删除
    // bottomTableData.value = bottomTableData.value.filter(
    //   item => !sameArr.some(item_curr => item_curr.id === item.id)
    // );
    //不能直接赋值--要不props中的result是不会进行元素同步变化的
    rightTableData.value.forEach(obj => {
      const index = bottomTableData.value.findIndex(item => item.id === obj.id);
      bottomTableData.value.splice(index, 1);
    });
  } else {
    //添加
    selection.forEach(item => {
      const hasitem = bottomTableData.value.some(item_curr => item_curr.id === item.id);
      if (!hasitem) {
        bottomTableData.value.push(item);
      }
    });
  }
  // console.log(bottomTableData.value.length);
  // console.log(props.result.length);
}

onMounted(async () => {
  loading.value = true;

  // const { data } = await getList("/goodsType/list");
  const { data } = await getList("/goodsType/getListWithCount", { supplierId });
  // left_treedata.value = handleTree(data);
  left_treedata.value = data;

  const result_goods = await getList("/supplier/listGoods", {
    supplierId: props.supplierId
  });
  result_goods.data?.forEach(item => {
    item.unit_base = item.list_units.find(unit => unit.type == 1)?.currUnitName ?? "";

    item.unit_order = item.list_units.find(unit => unit.type == 3)?.currUnitName ?? "";
  });
  bottomTableData.value.push(...result_goods.data);

  // rightTableData.value = result_goods.data;
  loading.value = false;
});
const form = reactive({
  goodsName: null,
  barCode: null,
  goodsCode: null
});
async function getGoodsByType(goodsTypeId: number) {
  loading.value = true;
  const { data } = await getList("/goods/listByGoodsType", {
    goodsTypeId: goodsTypeId,
    goodsName: form.goodsName,
    goodsCode: form.goodsCode,
    barCode: form.barCode
  });
  data?.forEach(item => {
    item.unit_base = item.list_units.find(unit => unit.type == 1)?.currUnitName ?? "";

    item.unit_order = item.list_units.find(unit => unit.type == 3)?.currUnitName ?? "";
  });

  rightTableData.value = data;
  loading.value = false;
  //进行选中或者不选中
  const { toggleRowSelection } = rightTableRef.value.getTableRef();
  nextTick(() => {
    rightTableData.value.forEach(item_curr => {
      bottomTableData.value.forEach(item => {
        if (item_curr.id === item.id) {
          toggleRowSelection(item_curr, true);
        }
      });
    });
  });
}

function nodeClick(value) {
  resetForm(formRef.value);
  getGoodsByType(value.id);
}

const formRef = ref();
const resetForm = formRef => {
  if (!formRef) return;
  formRef.resetFields();
};
import { useGoods } from "./goodshook";
const { columns, columns_bottom } = useGoods();
</script>

<template>
  <div class="clear-both h-[70vh] overflow-hidden">
    <el-form ref="formRef" :model="form" inline>
      <el-form-item prop="goodsName">
        <el-input v-model="form.goodsName" size="small" class="!w-[200px] mr-3" placeholder="物料名称/简拼" clearable />
      </el-form-item>
      <el-form-item prop="barCode">
        <el-input v-model="form.barCode" size="small" class="!w-[200px] mr-3" placeholder="物料条码" clearable />
      </el-form-item>

      <el-form-item prop="goodsCode">
        <el-input v-model="form.goodsCode" size="small" class="!w-[200px] mr-3" placeholder="物料编码" clearable />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" size="small" @click="getGoodsByType(null)">搜索</el-button>
        <el-button plain size="small" @click="resetForm(formRef)"> 重置</el-button>
      </el-form-item>
    </el-form>

    <div class="flex h-[96%]">
      <div class="w-[20%] border border-gray-400 overflow-auto">
        <el-tree
          :data="left_treedata"
          :props="defaultProps"
          highlight-current
          :expand-on-click-node="false"
          @node-click="nodeClick">
          <template #default="{ node, data }">
            <span :class="['pl-1', 'pr-1', 'rounded', 'flex', 'items-center', 'select-none']">
              <MuLu />
              {{ node.label }}({{ data.count }})
            </span>
          </template>
        </el-tree>
      </div>
      <div class="flex-1 border border-gray-400 ml-4 overflow-auto">
        <pure-table
          ref="rightTableRef"
          :loading="loading"
          size="small"
          :data="rightTableData"
          :columns="columns"
          @select="clicksingle"
          @select-all="selectAll" />
      </div>
    </div>
    <!--    <div class="mt-2 h-[22vh] border overflow-auto border-gray-400">-->
    <!--      <pure-table-->
    <!--        ref="bottomTableRef"-->
    <!--        :data="bottomTableData"-->
    <!--        :loading="loading"-->
    <!--        size="small"-->
    <!--        :columns="columns_bottom"-->
    <!--      />-->
    <!--    </div>-->
  </div>
</template>
