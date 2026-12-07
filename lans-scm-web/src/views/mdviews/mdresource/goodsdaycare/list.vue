<script setup lang="ts">
import { ref } from "vue";
import { useList } from "@/views/mdviews/mdresource/goodsdaycare/listhook";
import { message } from "@/utils/message";
import { getOne, http_post } from "@/api/system";

defineOptions({
  name: "GoodsDaycare"
});
const {
  columns,
  onSearch,
  loading,
  filterTableData,
  searchLoading,
  searchGoods,
  list_search_goods,
  goodsName_internal
} = useList();
const select_goods = ref();
const value_goodsId = ref();
const seletGoods = (goodsId: number) => {
  let item_search = list_search_goods.value.find(item => item.id == goodsId);
  select_goods.value = item_search;
};
const bindGoods = async () => {
  if (select_goods.value == null) {
    message("请选择商品", { type: "warning" });
  } else {
    //判断是否已经绑定
    let isBind = filterTableData.value.some(item => item.id == select_goods.value.id);
    if (isBind) {
      message("请在列表中进行更改", { type: "warning" });
    } else {
      getOne("/mdview/goodsdaycare/bindGoods", { goodsId: select_goods.value.id }).then(res => {
        if (res.code == 200) {
          message("绑定成功", { type: "success" });
          select_goods.value = null;
          value_goodsId.value = "";
          onSearch();
        } else {
          message(res.msg, { type: "error" });
        }
      });
    }
  }
};
</script>

<template>
  <div class="bg-white rounded-lg w-[80%]">
    <div class="flex items-center justify-between py-2 px-4">
      <div>
        <el-select
          v-model="value_goodsId"
          @change="seletGoods"
          filterable
          remote
          clearable
          style="width: 200px"
          placeholder="请输入商品名称"
          :loading="searchLoading"
          :remote-method="searchGoods">
          <el-option
            v-for="item_search in list_search_goods"
            :key="item_search.id"
            :label="item_search.name"
            :value="item_search.id" />
        </el-select>
        <el-button class="ml-4" type="primary" size="small" @click="bindGoods">绑定</el-button>
      </div>
      <el-input v-model="goodsName_internal" placeholder="内部检索" style="width: 200px" clearable />
    </div>
    <pure-table
      ref="tabRef"
      :border="true"
      adaptive
      :adaptive-config="{ offsetBottom: 46 }"
      align-whole="center"
      table-layout="auto"
      :loading="loading"
      row-key="id"
      size="small"
      :data="filterTableData.reverse()"
      :columns="columns"
      :paginationSmall="true">
    </pure-table>
  </div>
</template>

<style scoped lang="scss"></style>
