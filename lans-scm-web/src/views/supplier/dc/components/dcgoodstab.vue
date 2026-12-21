<script setup lang="ts">
import { useInventoryItems } from "./tabhook";
import { onMounted, ref } from "vue";
import { message } from "@/utils/message";
import { http_get, http_get_array, http_post } from "@/api/system";
import { handleTree } from "@/utils/tree";
import { openInventoryFlowDialog } from "@/views/datasync/components/openinventoryflowdialog";

const tabRef = ref();
const {
  columns,
  onSearch,
  handleSelectionChange,
  delBatch,
  loading,
  filterTableData,
  goodsName_internal,
  inventoryId
} = useInventoryItems(tabRef);
defineOptions({
  name: "DcGoods"
});
const value_goodsTypeId = ref();
const value_goodsId = ref();
const searchLoading = ref(false);
const list_search_goods = ref([]);
const select_goods = ref();

const seletGoods = (goodsId: number) => {
  let item_search = list_search_goods.value.find(item => item.id == goodsId);
  select_goods.value = item_search;
};
const searchGoods = async (goodsName: string) => {
  list_search_goods.value = [];
  if (goodsName.trim() === "") return;
  searchLoading.value = true;
  const { data } = await http_get_array("/goods/listBygoodsNameDim", { goodsName });
  list_search_goods.value = data;
  searchLoading.value = false;
};

const list_goodsType = ref([]);
onMounted(() => {
  listGoodsType();
});
const listGoodsType = async () => {
  //获取商品类别
  const { data } = await http_get_array("/goodsType/list");
  list_goodsType.value = handleTree(data);
};

const bindGoods = async () => {
  if (select_goods.value == null) {
    message("请选择商品", { type: "warning" });
  } else {
    //判断是否已经绑定
    let isBind = filterTableData.value.some(item => item.goods?.id == select_goods.value.id);
    if (isBind) {
      message("该商品已绑定", { type: "warning" });
    } else {
      const bean = {
        goodsId: select_goods.value.id,
        inventoryId: inventoryId
      };

      http_post("/inventoryItem/bind_pszx", bean).then(res => {
        if (res.code == 200) {
          message("绑定成功", { type: "success" });
          onSearch();
        } else {
          message(res.msg, { type: "error" });
        }
      });
    }
  }
};
const unBindGoods = item => {
  http_get("/inventoryItem/unbind_pszx", { inventoryItemId: item.id }).then(res => {
    if (res.code == 200) {
      message(item.goods.name + "解绑成功", { type: "success" });
      onSearch();
    } else {
      message(res.msg, { type: "error" });
    }
  });
};

const bindGoodsBatch = () => {
  let goodsTypeId = value_goodsTypeId.value;
  if (goodsTypeId && goodsTypeId > 0) {
    http_get("/inventoryItem/bind_pszx_batch", { inventoryId, goodsTypeId }).then(res => {
      if (res.code == 200) {
        message("批量绑定成功", { type: "success" });
        value_goodsTypeId.value = 0;
        onSearch();
      } else {
        message(res.msg, { type: "error" });
      }
    });
  } else {
    message("请选择商品类别", { type: "warning" });
  }
};
</script>

<template>
  <div class="bg-white">
    <div class="flex items-center py-2 px-4 justify-between">
      <div>
        <el-select
          v-model="value_goodsId"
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
        <el-button class="ml-4" type="primary" size="small" @click="bindGoods">绑定</el-button>

        <el-cascader
          v-model="value_goodsTypeId"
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
        <el-button class="ml-4" type="primary" size="small" @click="bindGoodsBatch">批量绑定</el-button>

        <el-button class="ml-4" type="primary" size="small" @click="delBatch">批量解绑</el-button>
      </div>
      <el-input v-model="goodsName_internal" placeholder="内部搜索" style="width: 200px; margin-left: 40px" clearable />
    </div>
    <pure-table
      ref="tabRef"
      :border="true"
      adaptive
      :adaptive-config="{ offsetBottom: 46 }"
      align-whole="center"
      :loading="loading"
      row-key="goodsId"
      size="small"
      :data="filterTableData.reverse()"
      :columns="columns"
      :paginationSmall="true"
      @selection-change="handleSelectionChange">
      <template #operation="{ row }">
        <el-popconfirm :title="`是否确认要重新定义名称为${row.goods?.name}的这条数据`" @confirm="unBindGoods(row)">
          <template #reference>
            <el-button class="reset-margin" link type="primary" size="small"> 解绑 </el-button>
          </template>
        </el-popconfirm>
        <el-button class="reset-margin" link type="primary" size="small" @click="openInventoryFlowDialog(row.id)">
          流水
        </el-button>
      </template>
    </pure-table>
  </div>
</template>
