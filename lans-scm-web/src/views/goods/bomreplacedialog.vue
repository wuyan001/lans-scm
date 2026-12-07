<script setup lang="ts">
const props = defineProps(["goodsBomId", "goods1Id"]);
import { onMounted, ref } from "vue";
import { http_get_array } from "@/api/system";
const loading_search_goods = ref(false);
const list_goods = ref([]);
const loading = ref(false);
const columns: TableColumnList = [
  {
    label: "名称",
    prop: "name",
    fixed: true,
    align: "left",
    minWidth: 120
  },

  {
    label: "规格",
    prop: "spec",
    fixed: true,
    minWidth: 120
  },
  // {
  //   label: "物料属性",
  //   fixed: true,
  //   minWidth: 90,
  //   formatter: row => {
  //     if (row.materialType === MaterilialType.MATERIAL) {
  //       return "物料";
  //     } else if (row.materialType === MaterilialType.FINALPRODUCT) {
  //       return "成品";
  //     } else if (row.materialType === MaterilialType.MIDDLEWARE) {
  //       return "半成品";
  //     } else if (row.materialType === MaterilialType.SUBSTANCE) {
  //       return "辅料";
  //     } else {
  //       return "未知";
  //     }
  //   }
  // },

  {
    label: "单位",
    prop: "unit_base",
    minWidth: 90
  },
  {
    label: "操作",
    fixed: "right",
    align: "center",
    width: 120,
    slot: "operation"
  }
];
const select_goodsId = ref();
const list_dim_goods = ref([]);
const dimSearchGoods = val => {
  if (!val) return;
  loading_search_goods.value = true;
  http_get_array("/bom/searchGoodsByGoodsNameDim", {
    goodsName: val
  })
    .then(res => {
      if (res.code == 200) {
        list_dim_goods.value = res.data;
      }
    })
    .finally(() => (loading_search_goods.value = false));
};
const addReplace = () => {
  const goods = list_dim_goods.value.find(item => item.id === select_goodsId.value);
  list_goods.value.unshift(goods);
};
const removeReplace = index => {
  list_goods.value.splice(index, 1);
};
onMounted(() => {
  onSearch();
});

const onSearch = () => {
  loading.value = true;
  http_get_array("/bom/getBomReplaceByGoodsBomId", {
    goodsBomId: props.goodsBomId,
    goods1Id: props.goods1Id
  })
    .then(res => {
      if (res.code == 200) {
        list_goods.value = res.data;
      }
    })
    .finally(() => {
      loading.value = false;
    });
};

defineExpose({ list_replace: list_goods });
</script>
<template>
  <div>
    <div class="header">
      <el-select
        v-model="select_goodsId"
        filterable
        remote
        clearable
        size="small"
        reserve-keyword
        placeholder="请输入bom项"
        :remote-method="dimSearchGoods"
        :loading="loading_search_goods"
        style="width: 240px">
        <el-option v-for="(item, index) in list_dim_goods" :key="index" :label="item.name" :value="item.id" />
      </el-select>
      <el-button type="primary" class="ml-4" size="small" @click="addReplace">添加</el-button>
    </div>
    <div class="mt-2 pb-4">
      <pure-table
        :data="list_goods"
        :columns="columns"
        row-key="id"
        border
        align-whole="center"
        size="small"
        :loading="loading"
        :header-cell-style="{
          background: '#dcdcdc',
          color: '#000',
          borderColor: '#a29e9e'
        }"
        :cell-style="{
          borderColor: '#dcd7d7'
        }"
        :tree-props="{
          hasChildren: 'hasChildren',
          children: 'children'
        }">
        <template #operation="{ row, index }">
          <el-popconfirm title="是否确认移除?" @confirm="removeReplace(index)">
            <template #reference>
              <el-button class="reset-margin" link type="primary" size="small">移除</el-button>
            </template>
          </el-popconfirm>
        </template>
      </pure-table>
    </div>
  </div>
</template>

<style scoped lang="scss"></style>
