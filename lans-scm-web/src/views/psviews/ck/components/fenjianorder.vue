<script setup lang="ts">
import { computed, ref } from "vue";
import PureTableBar from "@/components/RePureTableBar/src/bar";
import { useFenjian } from "./fenjianhook";
import dayjs from "dayjs";

defineOptions({
  name: "FenJianOrder"
});
const {
  loading,
  list_md_data,
  list_goods_data,
  onSearch,
  ref_table_md,
  ref_table_goods,
  ref_table_user,
  columns_md,
  list_user_data,
  columns_user,
  columns_user_goods,
  columns_goods,
  plainTime,
  tab_index
} = useFenjian();
const changeTab = val => {
  tab_index.value = val;
  onSearch();
};
const onRefresh = () => {
  list_md_data.value = [];
  list_goods_data.value = [];
  list_user_data.value = [];
  onSearch();
};
const queryToday = () => {
  plainTime.value = dayjs().format("YYYY-MM-DD");
  onRefresh();
};
</script>

<template>
  <div>
    <PureTableBar title="" @refresh="onRefresh">
      <template #buttons>
        <div class="flex items-center">
          <span class="text-sm">到货日期:&emsp;</span>
          <el-date-picker type="date" v-model="plainTime" value-format="YYYY-MM-DD" format="YYYY-MM-DD" size="small" />
          <el-button type="primary" size="small" @click="onRefresh" class="ml-20">查询</el-button>
          <el-button type="primary" size="small" @click="queryToday" class="ml-20 mr-20">今天</el-button>

          <el-button :type="tab_index == 0 ? 'primary' : 'info'" size="small" @click="changeTab(0)" class="ml-20">
            按门店
          </el-button>
          <el-button :type="tab_index == 1 ? 'primary' : 'info'" @click="changeTab(1)" size="small" class="ml-20">
            按货品
          </el-button>
          <el-button :type="tab_index == 2 ? 'primary' : 'info'" @click="changeTab(2)" size="small" class="ml-20">
            按分拣人
          </el-button>
        </div>
      </template>
      <template v-slot="{ size, dynamicColumns }">
        <!--        按门店-->
        <pure-table
          :border="true"
          ref="ref_table_md"
          adaptive
          v-show="tab_index == 0"
          :columns="columns_md"
          showOverflowTooltip
          align-whole="center"
          :loading="loading"
          row-key="id"
          size="small"
          :data="list_md_data">
        </pure-table>
        <!--        按货品-->
        <pure-table
          :border="true"
          ref="ref_table_goods"
          adaptive
          v-show="tab_index == 1"
          :columns="columns_goods"
          showOverflowTooltip
          align-whole="center"
          :loading="loading"
          row-key="id"
          size="small"
          :data="list_goods_data">
        </pure-table>
        <!--        分拣人-->
        <div v-show="tab_index == 2">
          <pure-table
            ref="ref_table_user"
            :data="list_user_data"
            :columns="columns_user"
            adaptive
            size="small"
            :loading="loading"
            :border="true">
            <template #expand="{ row }">
              <div class="m-4">
                <!--              <p class="mb-2">State: {{ row.state }}</p>-->
                <!--              <p class="mb-2">City: {{ row.city }}</p>-->
                <!--              <p class="mb-2">Address: {{ row.address }}</p>-->
                <!--              <p class="mb-4">Zip: {{ row.zip }}</p>-->
                <!--              <h3>Family</h3>-->
                <pure-table :data="row.list_items" size="small" :columns="columns_user_goods" :border="false" />
              </div>
            </template>
          </pure-table>
        </div>
      </template>
    </PureTableBar>
  </div>
</template>

<style scoped lang="scss"></style>
