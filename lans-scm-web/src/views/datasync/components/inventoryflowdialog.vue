<script setup lang="ts">
import { onMounted, reactive, ref } from "vue";
import dayjs from "dayjs";
import type { PaginationProps } from "@pureadmin/table";
import { http_get_array_page } from "@/api/system";

defineOptions({
  name: "InventoryFlowDialog"
});

const props = defineProps<{
  /** 库存明细id(inventory_items.id) */
  inventoryItemId: number;
}>();

//流水的时间
const start_date = dayjs().add(-1, "month").format("YYYY-MM-DD");
const end_date = dayjs().format("YYYY-MM-DD");
const form = reactive({
  date: [start_date, end_date] as [string, string]
});
const list_flow_detail = ref([]);
const loading_flow = ref(false);
const pagination = reactive<PaginationProps>({
  currentPage: 1,
  pageSize: 50,
  pageSizes: [50, 100, 200],
  total: 0,
  size: "small"
});

const getFlowDetail = () => {
  loading_flow.value = true;
  http_get_array_page("/inventoryFlower/listGoodsFlowerByInventoryItemId", {
    inventoryItemId: props.inventoryItemId,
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

const onSizeChange = (val: number) => {
  pagination.pageSize = val;
  getFlowDetail();
};

const onCurrentChange = (val: number) => {
  pagination.currentPage = val;
  getFlowDetail();
};

onMounted(() => {
  getFlowDetail();
});
</script>

<template>
  <div class="p-2">
    <el-form inline :model="form">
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

    <el-table v-loading="loading_flow" :data="list_flow_detail" border max-height="480">
      <el-table-column type="index" label="序号" width="60" align="center" />
      <el-table-column property="goodsName" label="名称" show-overflow-tooltip width="220" />
      <el-table-column property="goodsSpec" label="规格" width="180" show-overflow-tooltip />
      <el-table-column property="goodsUnit" label="单位" align="center" width="80" />

      <el-table-column property="typeStr" label="类型" show-overflow-tooltip width="120" />
      <el-table-column property="triggerSource" label="往来单位" width="180" show-overflow-tooltip />
      <el-table-column label="入库数量" width="100" align="center" fixed="right">
        <template #default="{ row }">
          <span v-if="row.afterStoreCount > row.beforeStoreCount">{{ row.count }}</span>
          <span v-else />
        </template>
      </el-table-column>
      <el-table-column label="出库数量" width="100" align="center" fixed="right">
        <template #default="{ row }">
          <span v-if="row.beforeStoreCount > row.afterStoreCount">{{ row.count }}</span>
          <span v-else />
        </template>
      </el-table-column>
      <el-table-column property="afterStoreCount" label="结余" width="80" align="center" fixed="right" />
      <el-table-column property="createTime" label="时间" width="140" show-overflow-tooltip fixed="right" />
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
</template>
