<script setup lang="ts">
import { computed, onMounted, ref } from "vue";
import { useRoute, useRouter } from "vue-router";
import { useDetail } from "@/utils/routerskip";
import { useMultiTagsStoreHook } from "@/store/modules/multiTags";
import { http_get, http_post } from "@/api/system";
import { message } from "@/utils/message";

defineOptions({
  name: "SaleOutExchange"
});

const route = useRoute();
const router = useRouter();
const { getParameter, initToDetail } = useDetail();
initToDetail("params");
const outinvId = getParameter.orderoutinvId;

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
const submitting = ref(false);
const out_order = ref<any>({});
const order = ref<any>({});
const exchange_count = ref(0);
const list_rows = ref<any[]>([]);
const form = ref({
  reason: "",
  ps: ""
});

//可用序列号
const serial_options = ref<any[]>([]);
const serial_loading = ref(false);
const selected_serial_map = new Map<any, any>();

const mergeOptions = (list: any[]) => {
  const map = new Map<any, any>();
  list.forEach(item => map.set(item.serialCodeId, item));
  selected_serial_map.forEach((v, k) => {
    if (!map.has(k)) map.set(k, v);
  });
  serial_options.value = Array.from(map.values());
};

const searchSerials = async (keyword: string) => {
  serial_loading.value = true;
  try {
    const { data } = await http_get("/saleExchange/listCanUseSerialCode", { keyword: keyword || "" });
    mergeOptions(data || []);
  } catch (error: any) {
    message(error?.msg || "获取可用序列号失败", { type: "warning" });
  } finally {
    serial_loading.value = false;
  }
};

const loadData = async () => {
  loading.value = true;
  try {
    const { data } = await http_get("/saleExchange/getExchangePageData", { orderoutinvId: outinvId });
    if (!data) {
      return message("未查询到销售出库单", { type: "warning" });
    }
    out_order.value = data.outOrder || {};
    order.value = data.saleOrder || {};
    exchange_count.value = Number(data.exchangeCount || 0);
    list_rows.value = (data.list_source_rows || []).map(item => {
      const serial = item.list_serial_products?.[0] || {};
      return {
        ...item,
        rowKey: `${item.id}_${item.serialCodeIds}`,
        oldSerialCodeId: serial.id ?? Number(item.serialCodeIds),
        oldSerialCode: serial.serialCode ?? item.serialCodes,
        oldPrice: Number(item.price || 0),
        oldSum: Number(item.sum || 0),
        qty: 1,
        serialCodeId: null as any,
        newGoodsId: null as any,
        newGoodsName: "",
        newGoodsSpec: "",
        newGoodsUnit: "",
        newInventoryId: null as any,
        newInventoryName: "",
        newPrice: null as any,
        newSum: null as any
      };
    });
  } catch (error: any) {
    message(error?.msg || "获取换货数据失败", { type: "warning" });
  } finally {
    loading.value = false;
  }
};

onMounted(() => {
  loadData();
  searchSerials("");
});

//选择新序列号:自动带出仓库、货品名称、规格、单位
const onSerialChange = (row, val) => {
  if (!val) {
    row.newGoodsId = null;
    row.newGoodsName = "";
    row.newGoodsSpec = "";
    row.newGoodsUnit = "";
    row.newInventoryId = null;
    row.newInventoryName = "";
    return;
  }
  if (val == row.oldSerialCodeId) {
    message("新序列号不能与原序列号相同", { type: "warning" });
    row.serialCodeId = null;
    return;
  }
  const duplicated = list_rows.value.some(item => item.rowKey !== row.rowKey && item.serialCodeId == val);
  if (duplicated) {
    message("该序列号已在其他行选择", { type: "warning" });
    row.serialCodeId = null;
    return;
  }
  const option = serial_options.value.find(item => item.serialCodeId == val);
  if (!option) {
    return message("未找到对应序列号信息", { type: "warning" });
  }
  selected_serial_map.set(option.serialCodeId, option);
  row.newGoodsId = option.goodsId;
  row.newGoodsName = option.goodsName;
  row.newGoodsSpec = option.goodsSpec;
  row.newGoodsUnit = option.goodsUnit;
  row.newInventoryId = option.inventoryId;
  row.newInventoryName = option.inventoryName;
  calcSum(row);
};

const isOptionDisabled = (row, option) => {
  if (option.serialCodeId == row.oldSerialCodeId) return true;
  return list_rows.value.some(item => item.rowKey !== row.rowKey && item.serialCodeId == option.serialCodeId);
};

const calcSum = row => {
  if (row.newPrice === null || row.newPrice === undefined || row.newPrice === "") {
    row.newSum = null;
    return;
  }
  row.newSum = (Number(row.newPrice) * 1).toFixed(2);
};

const selected_rows = computed(() => list_rows.value.filter(row => !!row.serialCodeId));
const total_old_sum = computed(() =>
  selected_rows.value.reduce((prev, curr) => prev + Number(curr.oldSum || 0), 0).toFixed(2)
);
const total_new_sum = computed(() =>
  selected_rows.value
    .reduce((prev, curr) => prev + (curr.newSum === null || curr.newSum === "" ? 0 : Number(curr.newSum)), 0)
    .toFixed(2)
);

const onSubmit = async () => {
  if (!form.value.reason || form.value.reason.trim().length == 0) {
    return message("请填写换货原因", { type: "warning" });
  }
  const rows = selected_rows.value;
  if (rows.length == 0) {
    return message("请至少选择一行右侧的新序列号", { type: "warning" });
  }
  const serial_ids = new Set();
  for (const row of rows) {
    if (serial_ids.has(row.serialCodeId)) {
      return message("新序列号不能重复选择", { type: "warning" });
    }
    serial_ids.add(row.serialCodeId);
    if (row.newPrice === null || row.newPrice === undefined || row.newPrice === "" || Number(row.newPrice) < 0) {
      return message("请填写[" + row.goodsName + "]的换货单价", { type: "warning" });
    }
  }
  const list_submit = rows.map(row => ({
    saleOutItemId: row.id,
    saleItemId: row.saleItemId,
    oldSerialCodeId: row.oldSerialCodeId,
    serialCodeId: row.serialCodeId,
    price: Number(row.newPrice),
    count: 1,
    sum: Number((Number(row.newPrice) * 1).toFixed(2))
  }));
  submitting.value = true;
  try {
    const res = await http_post("/saleExchange/submit", {
      orderoutinvId: outinvId,
      reason: form.value.reason,
      ps: form.value.ps,
      list_items: list_submit
    });
    if (res.code == 200) {
      message("换货成功", { type: "success" });
      closepage();
    }
  } catch (error: any) {
    message(error?.msg || "换货失败", { type: "warning" });
  } finally {
    submitting.value = false;
  }
};
</script>

<template>
  <div class="bg-white">
    <div class="ml-4 flex items-center pt-[8px]">
      <span class="h-[14px] w-[4px] bg-blue-500 inline-block mr-[4px]" />
      <span class="text-blue-500 font-bold">销售出库单信息</span>
    </div>
    <div class="grid ml-2 grid-cols-4 text-[13px] bg-white p-4 gap-y-4 w-[80%]">
      <div>出库单编码：{{ out_order.code }}</div>
      <div>订单编码：{{ order.code }}</div>
      <div>客户名称：{{ order.customerName }}</div>
      <div>联系人：{{ order.linkman }}</div>
      <div>联系电话：{{ order.linkphone }}</div>
      <div>客户地址：{{ order.customerAddress }}</div>
      <div>出库日期：{{ out_order.createTime }}</div>
      <div>出库数量：{{ out_order.count }}</div>
      <div>
        出库金额：
        <span class="text-red-500">{{ out_order.sum }}</span>
      </div>
      <div>结算客户：{{ order.settleCustomerName }}</div>
      <div>历史换货次数：{{ exchange_count }}</div>
      <div class="col-span-2">备注：{{ order.ps }}</div>
    </div>

    <div class="ml-4 flex items-center pt-[8px] pb-[8px]">
      <span class="h-[14px] w-[4px] bg-blue-500 inline-block mr-[4px]" />
      <span class="text-blue-500 font-bold">换货信息</span>
    </div>
    <el-form inline class="ml-2 text-[13px]" style="margin-bottom: 8px">
      <el-form-item label="换货原因" required>
        <el-input
          v-model="form.reason"
          size="small"
          type="textarea"
          :rows="1"
          placeholder="请手动输入换货原因"
          style="width: 420px" />
      </el-form-item>
      <el-form-item label="备注">
        <el-input v-model="form.ps" size="small" placeholder="备注" style="width: 280px" />
      </el-form-item>
    </el-form>

    <div class="h-[1px] bg-blue-400" />

    <div class="flex items-center justify-between px-4 py-2">
      <div class="font-bold">
        <span class="text-blue-500 border-b-blue-500 border-b-2 pb-[4px]">换货货品明细</span>
      </div>
      <div class="flex items-center gap-4">
        <span class="text-[12px] text-[var(--el-text-color-secondary)]">
          已填写 {{ selected_rows.length }} 行，原货金额合计 {{ total_old_sum }}，新货金额合计 {{ total_new_sum }}
        </span>
        <el-button type="primary" size="small" :loading="submitting" @click="onSubmit">提交换货</el-button>
      </div>
    </div>

    <div class="px-2 pb-4">
      <el-table
        v-loading="loading"
        :data="list_rows"
        :border="true"
        row-key="rowKey"
        size="small"
        class="table"
        align="center"
        style="height: 52vh"
        :header-cell-style="{
          background: 'var(--el-table-row-hover-bg-color)',
          color: 'var(--el-text-color-primary)'
        }">
        <el-table-column type="index" label="序号" width="55" align="center" fixed="left" />
        <el-table-column label="原货品(源数据)">
          <el-table-column label="原序列号" width="150" align="center">
            <template #default="{ row }">{{ row.oldSerialCode }}</template>
          </el-table-column>
          <el-table-column label="货品名称 / 规格" min-width="200">
            <template #default="{ row }">
              <div>{{ row.goodsName }}</div>
              <div class="text-[12px] text-[var(--el-text-color-secondary)]">{{ row.goodsSpec }}</div>
            </template>
          </el-table-column>
          <el-table-column label="数量" width="70" align="center">
            <template #default="{ row }">{{ row.qty }}</template>
          </el-table-column>
          <el-table-column label="单价" width="90" align="center">
            <template #default="{ row }">{{ row.oldPrice }}</template>
          </el-table-column>
          <el-table-column label="金额" width="100" align="center">
            <template #default="{ row }">{{ row.oldSum.toFixed(2) }}</template>
          </el-table-column>
        </el-table-column>

        <el-table-column label="换货货品(新货)">
          <el-table-column label="新序列号" width="230" align="center">
            <template #default="{ row }">
              <el-select
                v-model="row.serialCodeId"
                size="small"
                filterable
                remote
                clearable
                :remote-method="searchSerials"
                :loading="serial_loading"
                placeholder="输入/选择可用序列号"
                style="width: 210px"
                @change="val => onSerialChange(row, val)">
                <el-option
                  v-for="item in serial_options"
                  :key="item.serialCodeId"
                  :label="item.serialCode"
                  :value="item.serialCodeId"
                  :disabled="isOptionDisabled(row, item)" />
              </el-select>
            </template>
          </el-table-column>
          <el-table-column label="仓库" width="140" align="center">
            <template #default="{ row }">
              <span v-if="row.newInventoryName">{{ row.newInventoryName }}</span>
              <span v-else>-</span>
            </template>
          </el-table-column>
          <el-table-column label="货品名称 / 规格" min-width="200">
            <template #default="{ row }">
              <template v-if="row.serialCodeId">
                <div>{{ row.newGoodsName }}</div>
                <div class="text-[12px] text-[var(--el-text-color-secondary)]">{{ row.newGoodsSpec }}</div>
              </template>
              <span v-else>-</span>
            </template>
          </el-table-column>
          <el-table-column label="数量" width="70" align="center">
            <template #default>1</template>
          </el-table-column>
          <el-table-column label="单价" width="130" align="center">
            <template #default="{ row }">
              <el-input-number
                v-model="row.newPrice"
                size="small"
                :min="0"
                :controls="false"
                :precision="2"
                :disabled="!row.serialCodeId"
                placeholder="填写单价"
                style="width: 105px"
                @change="calcSum(row)" />
            </template>
          </el-table-column>
          <el-table-column label="金额" width="110" align="center">
            <template #default="{ row }">
              <span v-if="row.newSum !== null && row.newSum !== ''" class="text-red-500">{{ row.newSum }}</span>
              <span v-else>-</span>
            </template>
          </el-table-column>
        </el-table-column>
      </el-table>
    </div>
  </div>
</template>

<style scoped lang="scss">
:deep(.el-table th.el-table__cell) {
  background-color: transparent;
}
.table {
  :deep(.el-input__wrapper) {
    box-shadow: none !important;
  }
  :deep(.el-select__wrapper) {
    box-shadow: none !important;
  }
}
</style>
