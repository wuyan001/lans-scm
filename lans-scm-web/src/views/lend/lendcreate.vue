<script setup lang="ts">
import { nextTick, onMounted, ref } from "vue";
import Preinput from "@/components/preinput.vue";
import { PureTableBar } from "@/components/RePureTableBar";
import { useMultiTagsStoreHook } from "@/store/modules/multiTags";
import { useRoute, useRouter } from "vue-router";
import { http_get_array, http_post } from "@/api/system";
import { message } from "@/utils/message";
import { useHook } from "./hooks/createhooks";

defineOptions({
  name: "LendOrderCreate"
});

const route = useRoute();
const router = useRouter();
//关闭当前标签页---直接路由到借出单列表页
const closepage = () => {
  //先清理非法标签页(路径为空,或只有参数模板却丢失了params),避免标签栏再跳转到非法路径
  const list_tags: any[] = useMultiTagsStoreHook()?.multiTags ?? [];
  const list_valid = list_tags.filter(
    item => item?.path && (!item.path.includes(":") || (item.params && Object.keys(item.params).length > 0))
  );
  if (list_valid.length != list_tags.length) {
    useMultiTagsStoreHook().handleTags("equal", list_valid);
  }
  useMultiTagsStoreHook().handleTags("splice", route.path);
  router.push("/lend/list");
};

const {
  order,
  list_data,
  list_customer,
  columns,
  total_count,
  total_sum,
  loadInventories,
  queryCustomerDim,
  selectCustomer,
  onAdd,
  onRemove,
  reset
} = useHook();

onMounted(() => {
  loadInventories();
  if (list_data.value.length == 0) {
    onAdd();
  }
});

//序列号选择
const dialog_serial_visible = ref(false);
const serial_loading = ref(false);
const curr_serial_row = ref<any>(null);
const list_serial_options = ref<any[]>([]);
const ref_serial_table = ref();
const list_serial_select = ref<any[]>([]);
const handleSerialSelectionChange = val => {
  list_serial_select.value = val;
};
const openSerialDialog = async row => {
  if (!row.inventoryId) {
    return message("请先选择该行仓库", { type: "warning" });
  }
  if (!row.goodsId) {
    return message("请先选择货品", { type: "warning" });
  }
  if (!row.count || Number(row.count) <= 0) {
    return message("请先填写借出数量", { type: "warning" });
  }
  curr_serial_row.value = row;
  list_serial_select.value = [];
  dialog_serial_visible.value = true;
  serial_loading.value = true;
  try {
    const { data } = await http_get_array("/lend/listCanUseSerialCode", {
      goodsId: row.goodsId,
      inventoryId: row.inventoryId
    });
    list_serial_options.value = data || [];
    await nextTick();
    const table = ref_serial_table.value;
    const list_ids = row.list_serial_product_ids || [];
    list_serial_options.value.forEach(item => {
      table?.toggleRowSelection(item, list_ids.includes(item.id));
    });
  } catch (error: any) {
    message(error?.msg || "获取序列号失败", { type: "warning" });
  } finally {
    serial_loading.value = false;
  }
};
const onSureSerialDialog = () => {
  const row = curr_serial_row.value;
  const count = Number(row?.count || 0);
  if (list_serial_select.value.length != count) {
    return message("已选序列号数量必须等于借出数量(" + count + ")", { type: "warning" });
  }
  row.list_serial_product_ids = list_serial_select.value.map(item => item.id);
  row.list_serial_codes = list_serial_select.value.map(item => item.serialCode);
  dialog_serial_visible.value = false;
};

//提交
const submitting = ref(false);
const onSubmit = async () => {
  if (!order.value.customerId) {
    return message("请选择客户", { type: "warning" });
  }
  if (!order.value.expectedReturnTime) {
    return message("请设置预计归还时间", { type: "warning" });
  }
  if (!order.value.ps || !String(order.value.ps).trim()) {
    return message("请填写备注", { type: "warning" });
  }
  const list_valid = list_data.value.filter(item => item.goodsId);
  if (list_valid.length == 0) {
    return message("请选择需要借出的货品", { type: "warning" });
  }
  for (const row of list_valid) {
    if (!row.inventoryId) {
      return message("[" + row.goodsName + "]请选择所在仓库", { type: "warning" });
    }
    const count = Number(row.count || 0);
    if (count <= 0) {
      return message("[" + row.goodsName + "]借出数量必须大于0", { type: "warning" });
    }
    if (count > Number(row.storeCount || 0)) {
      return message("[" + row.goodsName + "]借出数量不能超过库存量" + row.storeCount, { type: "warning" });
    }
    if (row.price == null || row.price === "" || Number(row.price) < 0) {
      return message("[" + row.goodsName + "]请填写单价", { type: "warning" });
    }
    if (row.sn && (row.list_serial_product_ids || []).length != count) {
      return message("[" + row.goodsName + "]请选择" + count + "个序列号", { type: "warning" });
    }
  }
  const list_submit = list_valid.map(row => ({
    inventoryId: row.inventoryId,
    goodsId: row.goodsId,
    count: Number(row.count),
    price: Number(row.price),
    list_serial_product_ids: row.sn ? row.list_serial_product_ids : []
  }));
  submitting.value = true;
  try {
    const res = await http_post("/lend/create", {
      customerId: order.value.customerId,
      linkman: order.value.linkman,
      linkphone: order.value.linkphone,
      expectedReturnTime: order.value.expectedReturnTime,
      ps: order.value.ps,
      list_items: list_submit
    });
    if (res.code == 200) {
      message("创建成功", { type: "success" });
      reset();
      onAdd();
    }
  } catch (error: any) {
    message(error?.msg || "创建失败", { type: "warning" });
  } finally {
    submitting.value = false;
  }
};
</script>

<template>
  <div class="bg-white">
    <div class="pl-5 flex items-center pt-[8px]">
      <span class="h-[14px] w-[4px] bg-blue-500 inline-block mr-[4px]" />
      <span class="text-blue-500 font-bold">单据信息</span>
      <el-button class="ml-auto mr-4" size="small" plain @click="closepage()">关闭</el-button>
    </div>
    <div class="grid grid-cols-4 text-[13px] ml-[8px] p-4 gap-y-4">
      <Preinput v-model="order.code" :edited="false" title="借出单号:" />
      <Preinput v-model="order.createTime" :edited="false" title="借出时间:" />
      <div style="width: 220px; display: flex; flex-wrap: nowrap; overflow: hidden">
        <span style="font-family: monospace; color: red; margin-right: 4px">*</span>
        <span>客户名称:</span>
        <el-select
          v-model="order.customerId"
          filterable
          clearable
          remote
          placeholder=""
          :remote-method="queryCustomerDim"
          size="small"
          style="border-bottom: 2px solid gray; flex: 1; margin-left: 8px"
          @change="selectCustomer">
          <el-option v-for="customer in list_customer" :key="customer.id" :label="customer.name" :value="customer.id" />
        </el-select>
      </div>
      <Preinput v-model="order.linkman" :showIcon="false" title="联系人:" />
      <Preinput v-model="order.linkphone" :showIcon="false" title="联系电话:" />
      <div style="width: 220px; display: flex; flex-wrap: nowrap; overflow: hidden">
        <span style="font-family: monospace; color: red; margin-right: 4px">*</span>
        <span>预计归还:</span>
        <el-date-picker
          v-model="order.expectedReturnTime"
          style="border-bottom: 2px solid gray; flex: 1; margin-left: 8px"
          type="datetime"
          value-format="YYYY-MM-DD HH:mm:ss"
          format="YYYY-MM-DD HH:mm"
          size="small" />
      </div>
      <Preinput :model-value="String(total_count)" :edited="false" title="借出数量:" />
      <Preinput :model-value="total_sum.toFixed(2)" :edited="false" title="金额:" />
      <div style="width: 500px; display: flex; flex-wrap: nowrap; overflow: hidden">
        <span style="font-family: monospace; color: red; margin-right: 4px">*</span>
        <span>备注:</span>
        <el-input
          v-model="order.ps"
          placeholder=""
          size="small"
          style="border-bottom: 2px solid gray; flex: 1; margin-left: 8px" />
      </div>
    </div>

    <div class="h-[1px] bg-blue-400" />

    <PureTableBar :columns="columns" title="借出列表">
      <template #title>
        <div class="font-bold">
          <span class="text-blue-500 border-b-blue-500 border-b-2 pb-[4px]">借出列表</span>
          <el-button class="ml-[8px]" type="primary" size="small" @click="onAdd()">增加行</el-button>
        </div>
      </template>
      <template #buttons>
        <el-button type="primary" size="small" plain :loading="submitting" @click="onSubmit">提交</el-button>
      </template>
      <template v-slot="{ dynamicColumns }">
        <div class="mb-2 text-[12px] text-[var(--el-text-color-secondary)]">
          每一行需先选择仓库，货品只能从该行仓库有库存的货品中选择；单价手动输入、金额自动计算；序列号货品需选择与借出数量相等的序列号。
        </div>
        <pure-table
          :border="true"
          :columns="dynamicColumns"
          style="height: 46vh"
          showOverflowTooltip
          align-whole="center"
          row-key="tempId"
          size="small"
          :data="list_data"
          :header-cell-style="{
            background: 'var(--el-table-row-hover-bg-color)',
            color: 'var(--el-text-color-primary)'
          }">
          <template #serialcode="{ row }">
            <el-button v-if="row.sn" type="primary" link size="small" @click="openSerialDialog(row)">
              选择({{ (row.list_serial_product_ids || []).length }})
            </el-button>
            <span v-else>-</span>
          </template>
          <template #operation="{ $index }">
            <el-button type="primary" link size="small" @click="onRemove($index)">移除</el-button>
          </template>
        </pure-table>
      </template>
    </PureTableBar>

    <!-- 序列号选择 -->
    <el-dialog
      v-model="dialog_serial_visible"
      :title="curr_serial_row?.goodsName ?? '选择序列号'"
      width="560"
      :draggable="true">
      <div class="mb-2 text-[12px] text-[var(--el-text-color-secondary)]">
        借出数量 {{ curr_serial_row?.count ?? 0 }}，已选 {{ list_serial_select.length }} 个序列号
      </div>
      <el-table
        ref="ref_serial_table"
        v-loading="serial_loading"
        :data="list_serial_options"
        border
        size="small"
        max-height="360"
        row-key="id"
        empty-text="暂无可借出的序列号"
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
:deep(.el-select__wrapper) {
  box-shadow: none;
  line-height: normal;
  min-height: 0;
  padding: 0;
}
:deep(.el-select__placeholder) {
  color: black !important;
  font-size: 13px;
}
:deep(.el-table th.el-table__cell) {
  background-color: transparent;
}
:deep(.el-input__wrapper) {
  box-shadow: none;
  font-size: 13px !important;
}
:deep(.el-input__inner) {
  color: black !important;
  box-shadow: none !important;
}
:deep(.el-select__wrapper.is-hovering:not(.is-focused)) {
  box-shadow: none;
}
</style>
