<script setup lang="ts">
import { onMounted, ref } from "vue";
import dayjs from "dayjs";
import PureTableBar from "@/components/RePureTableBar/src/bar";
import { http_get_array } from "@/api/system";
import { useDetail } from "@/utils/routerskip";

defineOptions({
  name: "ChuKuOrder"
});
const tomorrow = dayjs().add(1, "day").format("YYYY-MM-DD");
const plainTime = ref(tomorrow);
const loading = ref(false);
const list_data = ref([]);
const { toDetail } = useDetail();
const onSearch = async () => {
  loading.value = true;
  const { data } = await http_get_array("/psview/chuku/list_md_chuku", { plainTime: plainTime.value });
  list_data.value = data;
  loading.value = false;
};
const queryToday = () => {
  plainTime.value = dayjs().format("YYYY-MM-DD");
  onSearch();
};
onMounted(() => {
  onSearch();
});
const columns: TableColumnList = [
  {
    type: "index",
    label: "序号"
  },
  {
    label: "门店",
    prop: "mdName",
    align: "left",
    width: 120
  },

  {
    label: "单据条目",
    prop: "count",
    width: 80
  },
  {
    label: "订货金额",
    prop: "sum",
    width: 90
  },
  {
    label: "到货日期",
    prop: "plainTime"
  },
  {
    label: "出库进度",
    width: 120,
    formatter: row => {
      return row.countChuKu + "/" + row.count;
    }
  },
  {
    label: "操作",
    width: 120,
    slot: "operation"
  }
];
const gotopage = row => {
  toDetail(
    {
      orderId: row.id,
      shipped: row.shipped
    },
    "params",
    "ChuKuDetail",
    "/psviews/ck/cust/chukudetail/:orderId/:shipped",
    "单据"
  );
};
</script>

<template>
  <div>
    <PureTableBar title="" :columns="columns" @refresh="onSearch">
      <template #buttons>
        <div class="flex items-center">
          <span class="text-sm">到货日期:&emsp;</span>
          <el-date-picker v-model="plainTime" type="date" value-format="YYYY-MM-DD" format="YYYY-MM-DD" size="small" />
          <el-button type="primary" size="small" class="ml-20" @click="onSearch">查询</el-button>
          <el-button type="primary" size="small" class="ml-20" @click="queryToday">今天</el-button>
        </div>
      </template>
      <template v-slot="{ size, dynamicColumns }">
        <pure-table
          :border="true"
          adaptive
          :columns="dynamicColumns"
          showOverflowTooltip
          align-whole="center"
          :loading="loading"
          row-key="id"
          size="small"
          :data="list_data">
          <template #operation="{ row }">
            <el-button link type="primary" size="small" @click="gotopage(row)">查看</el-button>
          </template>
        </pure-table>
      </template>
    </PureTableBar>
  </div>
</template>

<style scoped lang="scss"></style>
