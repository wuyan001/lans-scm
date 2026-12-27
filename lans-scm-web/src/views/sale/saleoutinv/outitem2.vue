<script setup lang="ts">
import { PureTableBar } from "@/components/RePureTableBar";
import { onMounted, ref } from "vue";
import { http_get, http_post } from "@/api/system";
import { useDetail } from "@/utils/routerskip";
import PureTable from "@pureadmin/table";
import PreInput from "@/components/preinput.vue";
import { SaleTypes } from "@/utils/Common";
import { message } from "@/utils/message";

defineOptions({
  name: "OutItem2"
});
const list_data = ref([]);
const list_data2 = ref([]);
const order = ref<any>({});
const loading = ref(false);
const { getParameter, initToDetail } = useDetail();
const orderoutId = parseInt(getParameter.orderId as string);
initToDetail("params");
const columns: TableColumnList = [
  {
    label: "序号",
    type: "index",
    width: 80,
    align: "center",
    fixed: "left"
  },
  {
    label: "客户名称",
    prop: "customerName",
    minWidth: 160,
    showOverflowTooltip: true
  },
  {
    label: "仓库名称",
    prop: "inventoryName"
  },
  {
    label: "货品名称",
    prop: "goodsName"
  },
  {
    label: "货品规格",
    prop: "goodsSpec"
  },
  {
    label: "销售单位",
    align: "left",
    prop: "goodsUnit"
  },
  {
    label: "销售数量",
    prop: "orderCount"
  },
  {
    label: "序列号",
    slot: "serialcode",
    width: 90
  },

  {
    label: "销售价格",
    prop: "price"
  },
  {
    label: "出库数量",
    prop: "invOutCount"
  },
  {
    label: "退货数量",
    prop: "returnCount"
  },
  {
    label: "退货序列号",
    slot: "returnserial",
    width: 90
  },
  {
    label: "金额",
    prop: "sum"
  },
  {
    label: "库存量",
    prop: "inventoryCount"
  },
  {
    label: "库存结余量",
    prop: "jyCount"
  },
  {
    label: "交货日期",
    prop: "deliveryDate"
  }
];
const columns2: TableColumnList = [
  {
    label: "序号",
    type: "index",
    width: 80,
    align: "center",
    fixed: "left"
  },
  {
    label: "客户名称",
    prop: "customerName",
    minWidth: 160,
    showOverflowTooltip: true
  },
  {
    label: "仓库名称",
    prop: "inventoryName"
  },
  {
    label: "货品名称",
    prop: "goodsName",
    showOverflowTooltip: true
  },
  {
    label: "货品规格",
    prop: "goodsSpec",
    showOverflowTooltip: true
  },
  {
    label: "销售单位",
    align: "left",
    prop: "goodsUnit"
  },
  {
    label: "销售数量",
    prop: "orderCount"
  },
  {
    label: "序列号",
    slot: "serialcode",
    width: 90
  },

  {
    label: "销售价格",
    prop: "price"
  },
  {
    label: "出库数量",
    prop: "invOutCount"
  },
  {
    label: "退货数量",
    prop: "returnCount"
  },
  {
    label: "退货序列号",
    slot: "returnserial",
    width: 90
  },
  {
    label: "金额",
    prop: "sum"
  },
  // {
  //   label: "库存量",
  //   prop: "inventoryCount"
  // },
  // {
  //   label: "库存结余量",
  //   prop: "jyCount"
  // },
  {
    label: "交货日期",
    prop: "deliveryDate"
  }
];
onMounted(() => {
  onSearch();
});
const onSearch = () => {
  loading.value = true;
  http_get("/saleOut/getWithItemsById", { id: orderoutId })
    .then(res => {
      if (res.code == 200) {
        order.value = res.data;
        // list_data.value = order.value.list_items;
        let list_items_all = res.data.list_items;
        //获取销售品和赠品
        list_data.value = list_items_all.filter(item => item.saleType != SaleTypes.ATTACH);
        //获取配件
        list_data2.value = list_items_all.filter(item => item.saleType == SaleTypes.ATTACH);
        loadReturnInfo();
      }
    })
    .finally(() => {
      loading.value = false;
    });
};
//合并退货数量与退货序列号(从出库单入口产生的退货)
const loadReturnInfo = () => {
  http_get("/saleReturn/getOutReturnInfoByOutinvId", { orderOutinvId: orderoutId })
    .then(res => {
      if (res.code != 200) return;
      const map_return: Record<string, any> = {};
      (res.data || []).forEach((item: any) => {
        map_return[item.id] = item;
      });
      [list_data.value as any[], list_data2.value as any[]].forEach(list => {
        list.forEach(row => {
          const info = map_return[row.id];
          if (info) {
            row.returnCount = info.returnCount;
            row.list_return_serials = info.list_return_serials || [];
          }
        });
      });
    })
    .catch(() => {
      //退货信息查询失败不影响出库单详情展示
    });
};
const dialogTableVisible = ref(false);
const list_serail_codes = ref([]);
const dialogTitle = ref();
const openSerialDialog = row => {
  dialogTitle.value = row.goodsName;
  dialogTableVisible.value = true;
  list_serail_codes.value = row.list_serial_products;
  // dialogTableVisible.value = false;
};
//查看退货序列号
const openReturnSerialDialog = row => {
  if (!row.list_return_serials || row.list_return_serials.length == 0) {
    return message("暂无退货序列号", { type: "warning" });
  }
  dialogTitle.value = row.goodsName + "(退货序列号)";
  dialogTableVisible.value = true;
  list_serail_codes.value = row.list_return_serials;
};
</script>

<template>
  <div class="bg-white">
    <div class="ml-4 flex items-center pt-[8px]">
      <span class="h-[14px] w-[4px] bg-blue-500 inline-block mr-[4px]" />
      <span class="text-blue-500 font-bold">单据信息</span>
    </div>
    <div class="grid ml-2 grid-cols-4 text-[13px] bg-white p-4 gap-y-4">
      <div>订单日期：{{ order.dbilldate }}</div>
      <div>创建日期：{{ order.createTime }}</div>
      <div>订单编码：{{ order.code }}</div>
      <!--      <div>客户名称：{{ order.customerName }}</div>-->
      <!--      <div>订单金额：{{ order.customerName }}</div>-->
      <!--      <div>仓库：{{ order.saleToDeptName }}</div>-->
      <!--      <div>品种数量：{{ order.count }}</div>-->

      <PreInput v-model="order.operatorName" title="联系人" :edited="false" />
      <PreInput v-model="order.operatorPhone" title="联系电话" :edited="false" />
    </div>
    <div class="h-[1px] bg-blue-400" />

    <PureTableBar :columns="columns2" title="销售列表" @refresh="onSearch">
      <template #title>
        <div class="font-bold">
          <span class="text-blue-500 border-b-blue-500 border-b-2 pb-[4px]">销售列表</span>
        </div>
      </template>
      <template v-slot="{ dynamicColumns }">
        <pure-table
          ref="tableRef"
          :border="true"
          :data="list_data"
          :columns="dynamicColumns"
          showOverflowTooltip
          align-whole="center"
          :loading="loading"
          row-key="id"
          size="small"
          :header-cell-style="{
            background: 'var(--el-table-row-hover-bg-color)',
            color: 'var(--el-text-color-primary)'
          }">
          <template #serialcode="{ row }">
            <el-button v-if="row.sn" type="primary" size="small" plain link @click="openSerialDialog(row)"
              >查看</el-button
            >
            <span v-else>-</span>
          </template>
          <template #returnserial="{ row }">
            <el-button
              v-if="row.list_return_serials && row.list_return_serials.length > 0"
              type="primary"
              size="small"
              plain
              link
              @click="openReturnSerialDialog(row)"
              >查看</el-button
            >
            <span v-else>-</span>
          </template>
        </pure-table>
      </template>
    </PureTableBar>
    <div>
      <PureTableBar :columns="columns" title="配件列表" @refresh="onSearch">
        <template #title>
          <div class="font-bold">
            <span class="text-blue-500 border-b-blue-500 border-b-2 pb-[4px]">配件列表</span>
          </div>
        </template>
        <template v-slot="{ dynamicColumns }">
          <pure-table
            ref="tableRef"
            :border="true"
            :data="list_data2"
            :columns="dynamicColumns"
            showOverflowTooltip
            align-whole="center"
            :loading="loading"
            row-key="id"
            size="small"
            :header-cell-style="{
              background: 'var(--el-table-row-hover-bg-color)',
              color: 'var(--el-text-color-primary)'
            }">
            <template #serialcode="{ row }">
              <el-button v-if="row.sn" type="primary" size="small" plain link @click="openSerialDialog(row)"
                >查看</el-button
              >
              <span v-else>-</span>
            </template>
            <template #returnserial="{ row }">
              <el-button
                v-if="row.list_return_serials && row.list_return_serials.length > 0"
                type="primary"
                size="small"
                plain
                link
                @click="openReturnSerialDialog(row)"
                >查看</el-button
              >
              <span v-else>-</span>
            </template>
          </pure-table>
        </template>
      </PureTableBar>
    </div>

    <el-dialog v-model="dialogTableVisible" :title="dialogTitle" width="360">
      <el-table :data="list_serail_codes" border style="margin-bottom: 20px">
        <el-table-column type="index" label="序号" width="90" align="center" />
        <el-table-column property="serialCode" label="序列号" align="center" />
      </el-table>
    </el-dialog>
  </div>
</template>

<style scoped lang="scss">
:deep(.el-select__wrapper) {
  box-shadow: none;
}

:deep(.el-table th.el-table__cell) {
  background-color: transparent;
}
</style>
