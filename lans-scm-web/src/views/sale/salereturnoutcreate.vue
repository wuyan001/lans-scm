<script setup lang="ts">
import { nextTick, onMounted, ref } from "vue";
import { useRoute, useRouter } from "vue-router";
import { PureTableBar } from "@/components/RePureTableBar";
import { useDetail } from "@/utils/routerskip";
import { useMultiTagsStoreHook } from "@/store/modules/multiTags";
import { http_get, http_post } from "@/api/system";
import { message } from "@/utils/message";
import { getSaleType } from "@/utils/Common";

defineOptions({
  name: "SaleOutReturn"
});

const route = useRoute();
const router = useRouter();
const { getParameter, initToDetail } = useDetail();
initToDetail("params");
const outinvId = getParameter.orderoutinvId;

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
const submitting = ref(false);
const out_order = ref<any>({});
const order = ref<any>({});
const list_items = ref<any[]>([]);
const list_inventories = ref<any[]>([]);
const form = ref({
  inventoryId: null as number | null,
  reason: ""
});

const ref_table = ref();
const list_select = ref<any[]>([]);
const handleSelectionChange = val => {
  list_select.value = val;
};

//获取退货页面数据---销售出库单 + 关联销售订单 + 出库明细
const loadData = async () => {
  loading.value = true;
  try {
    const { data } = await http_get("/saleReturn/getReturnPageDataByOut", { orderOutinvId: outinvId });
    if (!data) {
      return message("未查询到销售出库单", { type: "warning" });
    }
    out_order.value = data.outOrder || {};
    order.value = data.saleOrder || {};
    list_items.value = (data.list_items || []).map(item => ({
      ...item,
      //本次退货数量默认是可退数量
      temp_returnCount: Number(item.returnableCount || 0),
      temp_ps: "",
      temp_serial_ids: [],
      temp_serial_codes: []
    }));
    await nextTick();
    //默认全选可退的货品
    const table = ref_table.value?.getTableRef?.();
    list_items.value.forEach(row => {
      if (Number(row.returnableCount) > 0) {
        table?.toggleRowSelection?.(row, true);
      }
    });
  } catch (error: any) {
    //出库单不存在等情况由后端返回提示
    message(error?.msg || "获取退货数据失败", { type: "warning" });
  } finally {
    loading.value = false;
  }
};

//入库仓库
const loadInventories = async () => {
  const { data } = await http_get("/saleReturn/listInventories");
  list_inventories.value = data || [];
};

onMounted(() => {
  loadData();
  loadInventories();
});

const columns: TableColumnList = [
  { type: "selection", width: 50, align: "center", fixed: "left" },
  { label: "序号", type: "index", width: 60, align: "center", fixed: "left" },
  { label: "货品名称", prop: "goodsName", minWidth: 200, fixed: "left" },
  { label: "规格", prop: "goodsSpec", width: 120, showOverflowTooltip: true },
  { label: "销售属性", width: 100, formatter: row => getSaleType(row.saleType) },
  { label: "订货单位", prop: "goodsUnit", width: 90 },
  { label: "单价", prop: "price", width: 90 },
  { label: "出库数量", prop: "invOutCount", width: 100 },
  { label: "历史退货数量", prop: "returnCount", width: 120 },
  { label: "可退数量", prop: "returnableCount", width: 100 },
  { label: "本次退货数量", slot: "returnCount", width: 150 },
  { label: "序列号", slot: "serialcode", width: 110 },
  { label: "备注", slot: "ps", minWidth: 180 }
];

//序列号选择
const dialog_serial_visible = ref(false);
const curr_serial_row = ref<any>(null);
const ref_serial_table = ref();
const list_serial_select = ref<any[]>([]);
const handleSerialSelectionChange = val => {
  list_serial_select.value = val;
};
const openSerialDialog = row => {
  if (!row.list_returnable_serials || row.list_returnable_serials.length == 0) {
    return message("该货品没有可退的序列号", { type: "warning" });
  }
  curr_serial_row.value = row;
  list_serial_select.value = [];
  dialog_serial_visible.value = true;
};
//回显已选择的序列号
const onSerialDialogOpened = () => {
  const row = curr_serial_row.value;
  const table = ref_serial_table.value;
  if (!row || !table) return;
  const list_ids = row.temp_serial_ids || [];
  (row.list_returnable_serials || []).forEach(item => {
    table.toggleRowSelection(item, list_ids.includes(item.id));
  });
};
const onSureSerialDialog = () => {
  const row = curr_serial_row.value;
  const count = Number(row.temp_returnCount);
  if (count <= 0) {
    return message("请先填写本次退货数量", { type: "warning" });
  }
  if (list_serial_select.value.length != count) {
    return message("已选序列号数量必须等于本次退货数量(" + count + ")", { type: "warning" });
  }
  row.temp_serial_ids = list_serial_select.value.map(item => item.id);
  row.temp_serial_codes = list_serial_select.value.map(item => item.serialCode);
  dialog_serial_visible.value = false;
};

//提交
const onSubmit = async () => {
  if (!form.value.inventoryId) {
    return message("请选择入库仓库", { type: "warning" });
  }
  if (!form.value.reason || form.value.reason.trim().length == 0) {
    return message("请填写退货原因", { type: "warning" });
  }
  if (list_select.value.length == 0) {
    return message("请选择需要退货的货品", { type: "warning" });
  }
  for (const row of list_select.value) {
    const count = Number(row.temp_returnCount);
    if (!count || count <= 0) {
      return message("[" + row.goodsName + "]本次退货数量必须大于0", { type: "warning" });
    }
    if (count > Number(row.returnableCount)) {
      return message("[" + row.goodsName + "]本次退货数量不能超过可退数量" + row.returnableCount, {
        type: "warning"
      });
    }
    if (row.sn && (row.temp_serial_ids || []).length != count) {
      return message("[" + row.goodsName + "]请选择" + count + "个退货序列号", { type: "warning" });
    }
  }
  const list_submit = list_select.value.map(row => ({
    saleOutItemId: row.id,
    saleItemId: row.saleItemId,
    count: Number(row.temp_returnCount),
    ps: row.temp_ps,
    list_serial_product_ids: row.sn ? row.temp_serial_ids : []
  }));
  submitting.value = true;
  try {
    const res = await http_post("/saleReturn/submitByOut", {
      orderoutinvId: outinvId,
      inventoryId: form.value.inventoryId,
      reason: form.value.reason,
      list_items: list_submit
    });
    if (res.code == 200) {
      message("退货成功", { type: "success" });
      closepage();
    }
  } catch (error: any) {
    //出库单不存在、可退数量不足等由后端返回提示
    message(error?.msg || "退货失败", { type: "warning" });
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
      <div>品种数量：{{ out_order.count }}</div>
      <div>
        出库金额：
        <span class="text-red-500">{{ out_order.sum }}</span>
      </div>
      <div>结算客户：{{ order.settleCustomerName }}</div>
      <div>历史退货数量：{{ out_order.returnCount ?? 0 }}</div>
      <div class="col-span-2">备注：{{ order.ps }}</div>
    </div>

    <div class="ml-4 flex items-center pt-[8px] pb-[8px]">
      <span class="h-[14px] w-[4px] bg-blue-500 inline-block mr-[4px]" />
      <span class="text-blue-500 font-bold">退货信息</span>
    </div>
    <el-form inline class="ml-2 text-[13px]" style="margin-bottom: 8px">
      <el-form-item label="入库仓库" required>
        <el-select v-model="form.inventoryId" size="small" placeholder="请选择入库仓库" style="width: 240px">
          <el-option v-for="item in list_inventories" :key="item.id" :label="item.inventoryName" :value="item.id" />
        </el-select>
      </el-form-item>
      <el-form-item label="退货原因" required>
        <el-input
          v-model="form.reason"
          size="small"
          type="textarea"
          :rows="1"
          placeholder="请手动输入退货原因"
          style="width: 420px" />
      </el-form-item>
    </el-form>

    <div class="h-[1px] bg-blue-400" />

    <PureTableBar :columns="columns" title="退货货品" @refresh="loadData">
      <template #title>
        <div class="font-bold">
          <span class="text-blue-500 border-b-blue-500 border-b-2 pb-[4px]">退货货品</span>
        </div>
      </template>
      <template #buttons>
        <el-button type="primary" size="small" :loading="submitting" @click="onSubmit">提交退货</el-button>
      </template>
      <template v-slot="{ dynamicColumns }">
        <div class="mb-2 text-[12px] text-[var(--el-text-color-secondary)]">
          已选择 {{ list_select.length }} 条货品，勾选的货品才会退货
        </div>
        <pure-table
          ref="ref_table"
          :border="true"
          style="height: 46vh"
          class="table"
          :columns="dynamicColumns"
          align-whole="center"
          :loading="loading"
          row-key="id"
          size="small"
          :data="list_items"
          :header-cell-style="{
            background: 'var(--el-table-row-hover-bg-color)',
            color: 'var(--el-text-color-primary)'
          }"
          @selection-change="handleSelectionChange">
          <template #returnCount="{ row }">
            <el-input-number
              v-model="row.temp_returnCount"
              size="small"
              :min="0"
              :controls="false"
              :max="Number(row.returnableCount)"
              :step="1"
              :precision="2"
              controls-position="right"
              style="width: 120px" />
          </template>
          <template #serialcode="{ row }">
            <el-button v-if="row.sn" type="primary" link size="small" @click="openSerialDialog(row)">
              选择({{ (row.temp_serial_ids || []).length }})
            </el-button>
            <span v-else>-</span>
          </template>
          <template #ps="{ row }">
            <el-input v-model="row.temp_ps" size="small" placeholder="备注" />
          </template>
        </pure-table>
      </template>
    </PureTableBar>

    <!-- 序列号选择 -->
    <el-dialog
      v-model="dialog_serial_visible"
      :title="curr_serial_row?.goodsName ?? '选择序列号'"
      width="560"
      :draggable="true"
      @opened="onSerialDialogOpened">
      <div class="mb-2 text-[12px] text-[var(--el-text-color-secondary)]">
        本次退货数量 {{ curr_serial_row?.temp_returnCount ?? 0 }}，已选 {{ list_serial_select.length }} 个序列号
      </div>
      <el-table
        ref="ref_serial_table"
        :data="curr_serial_row?.list_returnable_serials ?? []"
        border
        size="small"
        max-height="360"
        row-key="id"
        empty-text="暂无可退序列号"
        @selection-change="handleSerialSelectionChange">
        <el-table-column type="selection" width="50" align="center" />
        <el-table-column type="index" label="序号" width="60" align="center" />
        <el-table-column prop="serialCode" label="序列号" min-width="200" show-overflow-tooltip />
      </el-table>
      <template #footer>
        <div class="flex justify-center">
          <el-button @click="dialog_serial_visible = false">取消</el-button>
          <el-button type="primary" @click="onSureSerialDialog">确定</el-button>
        </div>
      </template>
    </el-dialog>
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
}
</style>
