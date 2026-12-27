<script setup lang="ts">
import { onMounted, ref } from "vue";
import { useRoute, useRouter } from "vue-router";
import { PureTableBar } from "@/components/RePureTableBar";
import { useDetail } from "@/utils/routerskip";
import { useMultiTagsStoreHook } from "@/store/modules/multiTags";
import { http_get } from "@/api/system";
import { message } from "@/utils/message";
import { getSaleType } from "@/utils/Common";

defineOptions({
  name: "SaleReturnDetail"
});

const route = useRoute();
const router = useRouter();
const { getParameter, initToDetail } = useDetail();
initToDetail("params");
const returnId = getParameter.returnId;

const multiTagsStore = useMultiTagsStoreHook();
//关闭当前标签页---回到上一个标签
const closepage = () => {
  //toDetail 写入标签的是路由模板path,故同时尝试真实path与模板path
  const template_path = [...(route.matched || [])].reverse().find(item => item.path.includes(":"))?.path;
  const list_tags: any[] = multiTagsStore.multiTags ?? [];
  //1.定位当前标签的下标----用于取上一个标签(未找到时退化为取剩余最后一个)
  const current_index = list_tags.findIndex(
    item => item?.path && (item.path === route.path || (template_path && item.path === template_path))
  );
  //2.删除当前标签(真实path与模板path都尝试删除)
  multiTagsStore.handleTags("splice", route.path);
  if (template_path && template_path != route.path) {
    multiTagsStore.handleTags("splice", template_path);
  }
  //3.取上一个标签----优先原位置的前一个,否则取剩余标签的最后一个
  const new_tags: any[] = multiTagsStore.multiTags ?? [];
  if (new_tags.length == 0) return;
  const prev_tag =
    current_index > 0 ? new_tags[Math.min(current_index - 1, new_tags.length - 1)] : new_tags[new_tags.length - 1];
  if (!prev_tag) return;
  if (prev_tag.query && prev_tag.name) {
    router.push({ name: prev_tag.name, query: prev_tag.query });
  } else if (prev_tag.params && prev_tag.name) {
    router.push({ name: prev_tag.name, params: prev_tag.params });
  } else {
    router.push({ path: prev_tag.path });
  }
};

const loading = ref(false);
const order = ref<any>({});
const saleOrder = ref<any>({});
const list_items = ref<any[]>([]);

const onSearch = async () => {
  loading.value = true;
  try {
    const { data } = await http_get("/saleReturn/getReturnDetailById", { returnId });
    if (!data) {
      return message("未查询到退货单", { type: "warning" });
    }
    order.value = data;
    saleOrder.value = data.saleOrder || {};
    list_items.value = data.list_items || [];
  } finally {
    loading.value = false;
  }
};

onMounted(() => {
  onSearch();
});

const columns: TableColumnList = [
  { label: "序号", type: "index", width: 70, align: "center" },
  { label: "货品名称", prop: "goodsName", minWidth: 220 },
  { label: "规格", prop: "goodsSpec", width: 140 },
  { label: "销售属性", width: 110, formatter: row => getSaleType(row.saleType) },
  { label: "订货单位", prop: "goodsUnit", width: 100 },
  { label: "单价", prop: "price", width: 100 },
  { label: "退货数量", prop: "count", width: 110 },
  { label: "金额", prop: "sum", width: 110 },
  { label: "序列号", slot: "serialcode", width: 100 },
  { label: "备注", prop: "ps", minWidth: 180 }
];

//序列号查看
const dialog_serial_visible = ref(false);
const dialog_serial_title = ref("");
const list_serial_codes = ref<any[]>([]);
const openSerialDialog = row => {
  const list = row.list_serial_products || [];
  if (list.length == 0) {
    return message("无序列号信息", { type: "warning" });
  }
  dialog_serial_title.value = row.goodsName;
  list_serial_codes.value = list;
  dialog_serial_visible.value = true;
};
</script>

<template>
  <div class="bg-white">
    <div class="ml-4 flex items-center justify-between pt-[8px] pr-4">
      <div class="flex items-center">
        <span class="h-[14px] w-[4px] bg-blue-500 inline-block mr-[4px]" />
        <span class="text-blue-500 font-bold">销售订单信息</span>
      </div>
      <el-button type="primary" plain size="small" @click="closepage">关闭</el-button>
    </div>
    <div class="grid ml-2 grid-cols-4 text-[13px] bg-white p-4 gap-y-4 w-[80%]">
      <div>订单编码：{{ saleOrder.code }}</div>
      <div>客户名称：{{ saleOrder.customerName }}</div>
      <div>联系人：{{ saleOrder.linkman }}</div>
      <div>品种数量：{{ saleOrder.count }}</div>
      <div>订单日期：{{ saleOrder.createTime }}</div>
      <div>客户地址：{{ saleOrder.customerAddress }}</div>
      <div>联系电话：{{ saleOrder.linkphone }}</div>
      <div>
        订单金额：
        <span class="text-red-500">{{ saleOrder.sum }}</span>
      </div>
      <div>结算客户：{{ saleOrder.settleCustomerName }}</div>
      <div class="col-span-3">备注：{{ saleOrder.ps }}</div>
    </div>

    <div class="ml-4 flex items-center pt-[8px]">
      <span class="h-[14px] w-[4px] bg-blue-500 inline-block mr-[4px]" />
      <span class="text-blue-500 font-bold">退货单信息</span>
    </div>
    <div class="grid ml-2 grid-cols-4 text-[13px] bg-white p-4 gap-y-4 w-[80%]">
      <div>退货单号：{{ order.code }}</div>
      <div>退货日期：{{ order.createTime }}</div>
      <div>入库仓库：{{ order.inventoryName }}</div>
      <div>退货数量：{{ order.count }}</div>
      <div>
        退货金额：
        <span class="text-red-500">{{ order.sum }}</span>
      </div>
      <div>制单人：{{ order.createBy }}</div>
      <div class="col-span-2">退货原因：{{ order.reason }}</div>
    </div>

    <div class="h-[1px] bg-blue-400" />

    <PureTableBar :columns="columns" title="退货列表" @refresh="onSearch">
      <template #title>
        <div class="font-bold">
          <span class="text-blue-500 border-b-blue-500 border-b-2 pb-[4px]">退货列表</span>
        </div>
      </template>
      <template v-slot="{ dynamicColumns }">
        <pure-table
          :border="true"
          style="height: 50vh"
          :columns="dynamicColumns"
          align-whole="center"
          :loading="loading"
          row-key="id"
          size="small"
          :data="list_items"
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
        </pure-table>
      </template>
    </PureTableBar>

    <el-dialog v-model="dialog_serial_visible" :title="dialog_serial_title" width="420" :draggable="true">
      <el-table :data="list_serial_codes" border size="small" max-height="360">
        <el-table-column type="index" label="序号" width="80" align="center" />
        <el-table-column property="serialCode" label="序列号" align="center" />
      </el-table>
      <template #footer>
        <div class="flex justify-center">
          <el-button type="primary" plain @click="dialog_serial_visible = false">关闭</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped lang="scss">
:deep(.el-table th.el-table__cell) {
  background-color: transparent;
}
</style>
