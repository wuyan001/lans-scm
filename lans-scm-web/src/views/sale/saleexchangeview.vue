<script setup lang="ts">
import { computed, onMounted, ref } from "vue";
import { useRoute, useRouter } from "vue-router";
import { useDetail } from "@/utils/routerskip";
import { useMultiTagsStoreHook } from "@/store/modules/multiTags";
import { http_get } from "@/api/system";
import { message } from "@/utils/message";

defineOptions({
  name: "SaleExchangeDetail"
});

const route = useRoute();
const router = useRouter();
const { getParameter, initToDetail } = useDetail();
initToDetail("query");
const outinvId = getParameter.orderoutinvId;
const focusExchangeId = getParameter.exchangeId ? Number(getParameter.exchangeId) : null;

const multiTagsStore = useMultiTagsStoreHook();
//关闭当前标签页---回到上一个标签
const closepage = () => {
  const template_path = [...(route.matched || [])].reverse().find(item => item.path.includes(":"))?.path;
  const list_tags: any[] = multiTagsStore.multiTags ?? [];
  const current_index = list_tags.findIndex(
    item => item?.path && (item.path === route.path || (template_path && item.path === template_path))
  );
  multiTagsStore.handleTags("splice", route.path);
  if (template_path && template_path != route.path) {
    multiTagsStore.handleTags("splice", template_path);
  }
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
const out_order = ref<any>({});
const order = ref<any>({});
const list_exchanges = ref<any[]>([]);
const exchange_count = ref(0);
const exchange_total_count = ref(0);
const list_rows = ref<any[]>([]);

const focus_exchange = computed(() => {
  if (!focusExchangeId) return null;
  return list_exchanges.value.find(item => Number(item.id) === focusExchangeId) || null;
});

const loadData = async () => {
  if (!outinvId) return;
  loading.value = true;
  try {
    const params: any = {
      orderoutinvId: outinvId
    };
    if (focusExchangeId) {
      params.exchangeId = focusExchangeId;
    }
    const { data } = await http_get("/saleExchange/getExchangeViewData", params);
    if (!data) {
      return message("未查询到换货信息", { type: "warning" });
    }
    out_order.value = data.outOrder || {};
    order.value = data.saleOrder || {};
    list_exchanges.value = data.list_exchanges || [];
    exchange_count.value = Number(data.exchangeCount || 0);
    exchange_total_count.value = Number(data.exchangeTotalCount || 0);
    list_rows.value = (data.rows || []).map((row, index) => ({
      ...row,
      rowKey: `${row.outItemId}_${row.serialCodeId}_${index}`
    }));
  } catch (error: any) {
    message(error?.msg || "获取换货信息失败", { type: "warning" });
  } finally {
    loading.value = false;
  }
};

onMounted(() => {
  loadData();
});

//换货历史弹窗
const dialog_history_visible = ref(false);
const curr_row = ref<any>(null);
const history_list = computed(() => {
  const list = curr_row.value?.history || [];
  return [...list].reverse();
});
const openHistory = row => {
  if (!row.history || row.history.length == 0) {
    return message("该序列号暂无换货记录", { type: "warning" });
  }
  curr_row.value = row;
  dialog_history_visible.value = true;
};

const rowClassName = ({ row }) => {
  if (!focusExchangeId) return "";
  const history = row.history || [];
  if (history.some(item => Number(item.orderId) === focusExchangeId)) {
    return "row-focus";
  }
  return "";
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
      <div>订单编码：{{ order.code }}</div>
      <div>客户名称：{{ order.customerName }}</div>
      <div>联系人：{{ order.linkman }}</div>
      <div>品种数量：{{ order.count }}</div>
      <div>订单日期：{{ order.createTime }}</div>
      <div>客户地址：{{ order.customerAddress }}</div>
      <div>联系电话：{{ order.linkphone }}</div>
      <div>
        订单金额：
        <span class="text-red-500">{{ order.sum }}</span>
      </div>
      <div>结算客户：{{ order.settleCustomerName }}</div>
      <div class="col-span-3">备注：{{ order.ps }}</div>
    </div>

    <div class="ml-4 flex items-center pt-[4px]">
      <span class="h-[14px] w-[4px] bg-blue-500 inline-block mr-[4px]" />
      <span class="text-blue-500 font-bold">销售出库单信息</span>
    </div>
    <div class="grid ml-2 grid-cols-4 text-[13px] bg-white p-4 gap-y-4 w-[80%]">
      <div>出库单编码：{{ out_order.code }}</div>
      <div>出库日期：{{ out_order.createTime }}</div>
      <div>出库数量：{{ out_order.count }}</div>
      <div>
        出库金额：
        <span class="text-red-500">{{ out_order.sum }}</span>
      </div>
      <div>换货次数：{{ exchange_count }}</div>
      <div>换货数量合计：{{ exchange_total_count }}</div>
    </div>

    <div
      v-if="focus_exchange"
      class="mx-2 mb-2 rounded border border-[var(--el-color-primary-light-7)] bg-[var(--el-color-primary-light-9)] p-3 text-[13px]">
      <div class="grid grid-cols-4 gap-y-2">
        <div>当前查看换货单：{{ focus_exchange.code }}</div>
        <div>换货时间：{{ focus_exchange.createTime }}</div>
        <div>换货数量：{{ focus_exchange.count }}</div>
        <div>
          新货金额：<span class="text-red-500">{{ focus_exchange.sum }}</span>
        </div>
        <div class="col-span-4">换货原因：{{ focus_exchange.reason }}</div>
      </div>
    </div>

    <div class="h-[1px] bg-blue-400" />

    <div class="flex items-center justify-between px-4 py-2">
      <div class="font-bold">
        <span class="text-blue-500 border-b-blue-500 border-b-2 pb-[4px]">销售换货信息</span>
      </div>
      <span class="text-[12px] text-[var(--el-text-color-secondary)]">
        按序列号逐行展示，右侧为该序列号最近一次换货信息，点击换货次数可查看替换历史
      </span>
    </div>

    <div class="px-2 pb-4">
      <el-table
        v-loading="loading"
        :data="list_rows"
        :border="true"
        row-key="rowKey"
        size="small"
        align="center"
        style="height: 50vh"
        :row-class-name="rowClassName"
        :header-cell-style="{
          background: 'var(--el-table-row-hover-bg-color)',
          color: 'var(--el-text-color-primary)'
        }">
        <el-table-column type="index" label="序号" width="55" align="center" fixed="left" />
        <el-table-column label="当前货品">
          <el-table-column label="当前序列号" width="150" align="center">
            <template #default="{ row }">{{ row.serialCode }}</template>
          </el-table-column>
          <el-table-column label="货品名称 / 规格" min-width="190">
            <template #default="{ row }">
              <div>{{ row.goodsName }}</div>
              <div class="text-[12px] text-[var(--el-text-color-secondary)]">{{ row.goodsSpec }}</div>
            </template>
          </el-table-column>
          <el-table-column label="当前单价" width="90" align="center">
            <template #default="{ row }">{{ row.price ?? "-" }}</template>
          </el-table-column>
          <el-table-column label="当前金额" width="100" align="center">
            <template #default="{ row }">{{ row.sum ?? "-" }}</template>
          </el-table-column>
          <el-table-column label="换货次数" width="95" align="center">
            <template #default="{ row }">
              <el-button v-if="row.exchangeCount > 0" type="primary" link size="small" @click="openHistory(row)">{{
                row.exchangeCount
              }}</el-button>
              <span v-else>0</span>
            </template>
          </el-table-column>
        </el-table-column>

        <el-table-column label="上次换货信息">
          <el-table-column label="换货单号" min-width="160" align="center">
            <template #default="{ row }">
              <span v-if="row.lastExchange">{{ row.lastExchange.exchangeCode }}</span>
              <span v-else>-</span>
            </template>
          </el-table-column>
          <el-table-column label="换货时间" width="160" align="center">
            <template #default="{ row }">
              <span v-if="row.lastExchange">{{ row.lastExchange.exchangeTime }}</span>
              <span v-else>-</span>
            </template>
          </el-table-column>
          <el-table-column label="换入货品名称 / 规格" min-width="190">
            <template #default="{ row }">
              <template v-if="row.lastExchange">
                <div>{{ row.lastExchange.goodsName }}</div>
                <div class="text-[12px] text-[var(--el-text-color-secondary)]">
                  {{ row.lastExchange.goodsSpec }}
                </div>
              </template>
              <span v-else>-</span>
            </template>
          </el-table-column>
          <el-table-column label="新序列号" width="150" align="center">
            <template #default="{ row }">
              <span v-if="row.lastExchange">{{ row.lastExchange.serialCode }}</span>
              <span v-else>-</span>
            </template>
          </el-table-column>
          <el-table-column label="换货单价" width="90" align="center">
            <template #default="{ row }">
              <span v-if="row.lastExchange">{{ row.lastExchange.price ?? "-" }}</span>
              <span v-else>-</span>
            </template>
          </el-table-column>
          <el-table-column label="换货金额" width="100" align="center">
            <template #default="{ row }">
              <span v-if="row.lastExchange" class="text-red-500">{{ row.lastExchange.sum ?? "-" }}</span>
              <span v-else>-</span>
            </template>
          </el-table-column>
        </el-table-column>
      </el-table>
    </div>

    <!-- 换货历史记录弹窗 -->
    <el-dialog
      v-model="dialog_history_visible"
      :title="`${curr_row?.goodsName ?? ''} - 换货历史`"
      width="1100"
      :draggable="true">
      <div class="mb-2 text-[13px] text-[var(--el-text-color-secondary)]">
        序列号 {{ curr_row?.serialCode }} 共发生 {{ curr_row?.exchangeCount ?? 0 }} 次换货
      </div>
      <el-table :data="history_list" border size="small" max-height="420" empty-text="暂无换货记录">
        <el-table-column type="index" label="序号" width="55" align="center" />
        <el-table-column prop="exchangeCode" label="换货单号" min-width="160" show-overflow-tooltip />
        <el-table-column prop="exchangeTime" label="换货时间" width="160" align="center" />
        <el-table-column label="被换掉的原货品" min-width="170">
          <template #default="{ row }">
            <div>{{ row.oldGoodsName }}</div>
            <div class="text-[12px] text-[var(--el-text-color-secondary)]">{{ row.oldGoodsSpec }}</div>
          </template>
        </el-table-column>
        <el-table-column prop="oldSerialCode" label="原序列号" width="140" align="center" />
        <el-table-column prop="oldPrice" label="原单价" width="85" align="center" />
        <el-table-column prop="oldSum" label="原金额" width="90" align="center" />
        <el-table-column label="换入的新货品" min-width="170">
          <template #default="{ row }">
            <div>{{ row.goodsName }}</div>
            <div class="text-[12px] text-[var(--el-text-color-secondary)]">{{ row.goodsSpec }}</div>
          </template>
        </el-table-column>
        <el-table-column prop="serialCode" label="新序列号" width="140" align="center" />
        <el-table-column prop="price" label="新单价" width="85" align="center" />
        <el-table-column prop="sum" label="新金额" width="90" align="center" />
        <el-table-column prop="reason" label="换货原因" min-width="150" show-overflow-tooltip />
      </el-table>
      <template #footer>
        <div class="flex justify-center">
          <el-button type="primary" plain @click="dialog_history_visible = false">关闭</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped lang="scss">
:deep(.el-table th.el-table__cell) {
  background-color: transparent;
}
:deep(.row-focus td.el-table__cell) {
  background-color: var(--el-color-primary-light-9) !important;
}
</style>
