<script setup lang="ts">
import { onMounted, ref } from "vue";
import { useRouter } from "vue-router";
import { PureTableBar } from "@/components/RePureTableBar";
import { useDetail } from "@/utils/routerskip";
import { useMultiTagsStoreHook } from "@/store/modules/multiTags";
import { http_get } from "@/api/system";
import { message } from "@/utils/message";

defineOptions({
  name: "LendOrderDetail"
});

const router = useRouter();
const { getParameter, toDetail } = useDetail();
const lendOrderId = getParameter.lendOrderId;
//参数必须是数字id---历史错误跳转可能把路径模板当成参数(如":lendOrderId"),此时不能发请求
const id_valid = /^\d+$/.test(String(lendOrderId ?? ""));

//清理非法标签页(路径为空,或只有参数模板却丢失了params)
const removeInvalidTags = () => {
  const list_tags: any[] = useMultiTagsStoreHook()?.multiTags ?? [];
  const list_valid = list_tags.filter(
    item => item?.path && (!item.path.includes(":") || (item.params && Object.keys(item.params).length > 0))
  );
  if (list_valid.length != list_tags.length) {
    useMultiTagsStoreHook().handleTags("equal", list_valid);
  }
};

//关闭当前标签页---直接路由到借出单列表页
const closepage = () => {
  removeInvalidTags();
  router.push("/lend/list");
};

const loading = ref(false);
const order = ref<any>({});
const list_items = ref<any[]>([]);

const columns: TableColumnList = [
  { label: "序号", type: "index", width: 60, align: "center" },
  { label: "借出仓库", prop: "inventoryName", width: 180, showOverflowTooltip: true },
  { label: "货品名称", prop: "goodsName", minWidth: 220, showOverflowTooltip: true },
  { label: "规格", prop: "goodsSpec", width: 140, showOverflowTooltip: true },
  { label: "单位", prop: "goodsUnit", width: 80 },
  { label: "是否序列号", width: 100, formatter: row => (row.sn ? "是" : "否") },
  { label: "单价", prop: "price", width: 100, align: "center" },
  { label: "借出数量", prop: "count", width: 110, align: "center" },
  { label: "金额", prop: "sum", width: 110, align: "center" },
  { label: "序列号", slot: "serialcode", width: 100, align: "center" }
];

const onSearch = async () => {
  loading.value = true;
  try {
    const { data } = await http_get("/lend/getDetail", { id: lendOrderId });
    if (!data) {
      return message("未查询到借出单", { type: "warning" });
    }
    order.value = data;
    list_items.value = data.list_items || [];
  } catch (error: any) {
    message(error?.msg || "获取借出单失败", { type: "warning" });
  } finally {
    loading.value = false;
  }
};

onMounted(() => {
  //参数非法(如":lendOrderId")---不请求后端,清理非法标签后回列表页
  if (!id_valid) {
    message("借出单参数无效,已返回借出单列表", { type: "warning" });
    removeInvalidTags();
    router.replace("/lend/list");
    return;
  }
  //刷新页面时重建标签页信息---必须传全name/path/title,否则会生成路径为空的非法标签
  toDetail({ lendOrderId: String(lendOrderId) }, "params", "LendOrderDetail", "/lend/view/:lendOrderId", "借出单详情");
  onSearch();
});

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
    <div class="pl-5 flex items-center pt-[8px]">
      <span class="h-[14px] w-[4px] bg-blue-500 inline-block mr-[4px]" />
      <span class="text-blue-500 font-bold">借出单信息</span>
      <el-button class="ml-auto mr-4" size="small" plain @click="closepage()">关闭</el-button>
    </div>
    <div class="grid grid-cols-4 text-[13px] ml-[8px] p-4 gap-y-4 w-[90%]">
      <div>借出单号：{{ order.code }}</div>
      <div>客户名称：{{ order.customerName }}</div>
      <div>联系人：{{ order.linkman }}</div>
      <div>联系电话：{{ order.linkphone }}</div>
      <div>借出时间：{{ order.createTime }}</div>
      <div>预计归还时间：{{ order.expectedReturnTime }}</div>
      <div>
        状态：
        <span :class="order.state == 1 ? 'text-green-600' : 'text-red-500'">
          {{ order.state == 1 ? "已归还" : "未归还" }}
        </span>
      </div>
      <div>借出数量：{{ order.count }}</div>
      <div>
        借出金额：
        <span class="text-red-500">{{ order.sum }}</span>
      </div>
      <div>归还时间：{{ order.returnTime || "-" }}</div>
      <div class="col-span-2">借出备注：{{ order.ps || "-" }}</div>
      <div class="col-span-2">归还备注：{{ order.returnPs || "-" }}</div>
    </div>

    <div class="h-[1px] bg-blue-400" />

    <PureTableBar :columns="columns" title="借出货品" @refresh="onSearch">
      <template #title>
        <div class="font-bold">
          <span class="text-blue-500 border-b-blue-500 border-b-2 pb-[4px]">借出货品</span>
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
