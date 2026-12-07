<script setup lang="ts">
import { useInventoryItems } from "./tabhook";
import AddFill from "@iconify-icons/ri/add-circle-line";
import { computed, onMounted, reactive, ref } from "vue";
import { message } from "@/utils/message";
import { getList, http_get, http_get_array, http_get_array_page, http_post } from "@/api/system";
import { handleTree } from "@/utils/tree";
import dayjs from "dayjs";
import type { PaginationProps } from "@pureadmin/table";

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
const dialogTableVisible = ref(false);
const list_flow_detail = ref([]);
//流水的时间
const start_date = dayjs().add(-1, "month").format("YYYY-MM-DD");
const end_date = dayjs().format("YYYY-MM-DD");
const form = reactive({
  date: [start_date, end_date] as [string, string]
});
const loading_flow = ref(false);
const pagination = reactive<PaginationProps>({
  currentPage: 1,
  pageSize: 50,
  pageSizes: [50, 100, 200],
  total: 0,
  small: true
});
const curr_inventory_itemId = ref();
const openFlowDetail = inventoryItemId => {
  //1.先请求流水
  curr_inventory_itemId.value = inventoryItemId;
  dialogTableVisible.value = true;
  getFlowDetail();
};
const getFlowDetail = () => {
  loading_flow.value = true;
  http_get_array_page("/inventoryFlower/listGoodsFlowerByInventoryItemId", {
    inventoryItemId: curr_inventory_itemId.value,
    startDate: form.date[0],
    endDate: form.date[1],
    currPage: pagination.currentPage,
    pageSize: pagination.pageSize
  })
    .then(res => {
      if (res.code == 200) {
        list_flow_detail.value = res.data.records;
        pagination.total = res.data.total;
        pagination.pageSize = res.data.size;
      }
    })
    .finally(() => {
      loading_flow.value = false;
    });
};
function onSizeChange(val) {
  pagination.pageSize = val;
  getFlowDetail();
}

const onCurrentChange = val => {
  pagination.currentPage = val;
  getFlowDetail();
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
      <template #operation="{ row, size }">
        <el-popconfirm :title="`是否确认要重新定义名称为${row.goods?.name}的这条数据`" @confirm="unBindGoods(row)">
          <template #reference>
            <el-button class="reset-margin" link type="primary" size="small"> 解绑 </el-button>
          </template>
        </el-popconfirm>
        <el-button class="reset-margin" link type="primary" size="small" @click="openFlowDetail(row.id)">
          流水
        </el-button>
      </template>
    </pure-table>

    <el-dialog v-model="dialogTableVisible" title="流水" draggable>
      <div class="p-2">
        <!--        增加一个时间过滤-->
        <el-form ref="formRef" inline :model="form">
          <el-form-item label="业务时间：" prop="createTime">
            <el-date-picker
              v-model="form.date"
              type="daterange"
              style="width: 260px"
              size="small"
              :clearable="false"
              range-separator="到"
              format="YYYY-MM-DD"
              value-format="YYYY-MM-DD"
              start-placeholder="起始时间"
              end-placeholder="结束时间" />
          </el-form-item>
          <el-form-item>
            <el-button size="small" type="primary" @click="getFlowDetail">查询</el-button>
          </el-form-item>
        </el-form>

        <el-table :data="list_flow_detail" border>
          <el-table-column type="index" label="序号" width="60" align="center" />
          <el-table-column property="goodsName" label="名称" show-overflow-tooltip width="150" />
          <el-table-column property="goodsSpec" label="规格" width="80" show-overflow-tooltip />
          <el-table-column property="goodsUnit" label="单位" align="center" />
          <!--          <el-table-column property="count" label="数量" />-->
          <el-table-column label="入库数量" width="100" align="center">
            <template #default="{ row }">
              <span v-if="row.afterStoreCount > row.beforeStoreCount">{{ row.count }}</span>
              <span v-else />
            </template>
          </el-table-column>
          <el-table-column property="count" label="出库数量" width="100" align="center">
            <template #default="{ row }">
              <span v-if="row.beforeStoreCount > row.afterStoreCount">{{ row.count }}</span>
              <span v-else />
            </template>
          </el-table-column>
          <el-table-column property="afterStoreCount" label="结余" align="center" />
          <el-table-column property="typeStr" label="类型" show-overflow-tooltip />
          <el-table-column property="triggerSource" label="往来单位" width="100" show-overflow-tooltip />
          <el-table-column property="createTime" label="时间" width="100" show-overflow-tooltip />
        </el-table>
        <div class="flex justify-center">
          <el-pagination
            v-model:current-page="pagination.currentPage"
            v-model:page-size="pagination.pageSize"
            style="margin-top: 8px"
            :page-sizes="pagination.pageSizes"
            size="small"
            layout="sizes, prev, pager, next"
            :total="pagination.total"
            @size-change="onSizeChange"
            @current-change="onCurrentChange" />
        </div>
      </div>
    </el-dialog>
  </div>
</template>
