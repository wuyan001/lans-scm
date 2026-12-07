<script setup lang="ts">
import { onMounted, ref } from "vue";
import { useDetail } from "@/utils/routerskip";
import { http_get, http_get_array, http_post } from "@/api/system";
import { message } from "@/utils/message";
import { handleTree } from "@/utils/tree";

defineOptions({
  name: "CgTemplateDetail"
});

const { getParameter, initToDetail } = useDetail();
const templateId = parseInt(getParameter.templateId as string);

const cgId = parseInt(getParameter.cgId as string);
initToDetail("query");

const columns: TableColumnList = [
  {
    label: "序号",
    type: "index",
    align: "center"
  },
  {
    prop: "goodsName",
    label: "商品名称"
  },
  {
    prop: "goodsSpec",
    label: "规格"
  },
  {
    prop: "goodsUnit",
    label: "单位"
  },
  {
    prop: "goodsTypeName",
    label: "类别"
  },
  {
    label: "操作",
    slot: "operation",
    fixed: "right"
  }
];
const loading = ref(false);
onMounted(() => {
  onSearch();
});

const dataList = ref([]);
const onSearch = async () => {
  loading.value = true;
  if (templateId && templateId > 0) {
    const { data } = await http_get_array("/cgTemplateDetail/getByTemplateId", { templateId });
    dataList.value = data;
  } else if (cgId && cgId > 0) {
    const { data } = await http_get_array("/cgTemplateDetail/getByCgId", { cgId });
    dataList.value = data;
  }
  //获取商品类别
  const { data } = await http_get_array("/goodsType/list");
  list_goodsType.value = handleTree(data);

  loading.value = false;
};
const searchLoading = ref(false);
const list_search_goods = ref([]);
const select_goods = ref();
const searchGoods = async (goodsName: string) => {
  list_search_goods.value = [];
  if (goodsName.trim() === "") return;
  searchLoading.value = true;
  const { data } = await http_get_array("/goods/listBygoodsNameDim", { goodsName });
  // const { data } = await http_get_array("/goods/listByGoodsNameDimWithTypeName", { goodsName });
  list_search_goods.value = data;
  searchLoading.value = false;
};
const select_goodsName = ref();
const seletGoods = (goodsId: number) => {
  let item_search = list_search_goods.value.find(item => item.id == goodsId);
  select_goods.value = item_search;
};

const addGoods = async () => {
  if (select_goods.value == null) return message("请选择商品", { type: "warning" });

  //先判断列表中是否已经存在
  if (dataList.value.some(item => item.goodsId == select_goods.value.id))
    return message("商品已经存在", { type: "warning" });

  loading.value = true;
  const { data } = await http_get("/cgTemplateDetail/addItem_pszx", {
    templateId: templateId || 0,
    cgId: cgId || 0,
    goodsId: select_goods.value.id
  });
  dataList.value.unshift(data);
  loading.value = false;
  select_goodsName.value = "";
  select_goods.value = null;
  message("添加成功", { type: "success" });
  //重置表格高度
  tabRef.value.setAdaptive();
};
const tabRef = ref();
const list_goodsType = ref([]);

const onDelete = async row => {
  loading.value = true;
  const { data } = await http_get("/cgTemplateDetail/delById_pszx", { itemId: row.id });
  //找到本地中的删除
  const index = dataList.value.findIndex(item => item.goodsId == row.goodsId);
  dataList.value.splice(index, 1);
  loading.value = false;
};
const goodsTypeId = ref(0);
const addGoodsBatch = async () => {
  let goodsTypeIds = goodsTypeId.value;
  if (goodsTypeIds && goodsTypeIds > 0) {
    loading.value = true;
    const { data } = await http_get("/cgTemplateDetail/addItems_pszx", {
      templateId: templateId || 0,
      cgId: cgId || 0,
      goodsTypeId: goodsTypeIds
    });
    message("添加成功", { type: "success" });
    goodsTypeId.value = 0;
    onSearch();
  } else {
    message("请选择商品类别", { type: "warning" });
  }
};
</script>

<template>
  <div class="bg-white w-[50%]">
    <div class="flex items-center py-2 px-4">
      <el-select
        v-model="select_goodsName"
        filterable
        remote
        style="width: 200px"
        placeholder="请输入商品名称"
        :loading="searchLoading"
        :remote-method="searchGoods"
        @change="seletGoods">
        <el-option
          v-for="item_search in list_search_goods"
          :key="item_search.id"
          :label="item_search.name"
          :value="item_search.id" />
      </el-select>
      <el-button class="ml-4" type="primary" size="small" @click="addGoods">添加</el-button>

      <el-cascader
        v-model="goodsTypeId"
        class="w-full"
        style="width: 300px; margin-left: 40px"
        :options="list_goodsType"
        :props="{
          value: 'id',
          label: 'name',
          emitPath: false
        }"
        clearable
        placeholder="请选择归属类别">
        <template #default="{ node, data }">
          <span>{{ data.name }}</span>
          <span v-if="!node.isLeaf"> ({{ data.children.length }}) </span>
        </template>
      </el-cascader>
      <el-button class="ml-4" type="primary" size="small" @click="addGoodsBatch">批量添加</el-button>
    </div>

    <pure-table
      ref="tabRef"
      :columns="columns"
      :loading="loading"
      :data="dataList"
      size="small"
      table-layout="auto"
      adaptive
      :adaptiveConfig="{ offsetBottom: 36 }"
      border>
      <template #operation="{ row }">
        <el-link type="danger" @click="onDelete(row)">移除</el-link>
      </template>
    </pure-table>
  </div>
</template>

<style scoped lang="scss"></style>
