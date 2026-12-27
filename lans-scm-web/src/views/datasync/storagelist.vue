<script setup lang="ts">
import { ref, computed, watch, h } from "vue";
import { useHooks } from "./hooks/storagehook";
import { http_get, http_get_array } from "@/api/system";
import { getInventoryFlowType, InventoryFlowType } from "@/utils/Common";

defineOptions({
  name: "StorageList"
});
const {
  form,
  loading,
  list_data,
  columns,
  pagination,
  list_inventory_mds,
  list_inventory_pszx,
  list_inventory_jgzx,
  list_inventoryflow_type,
  list_goodsType,
  onSearch
} = useHooks();

function onSizeChange(val) {
  pagination.pageSize = val;
  onSearch();
}

function onCurrentChange(val) {
  pagination.currentPage = val;
  onSearch();
}

const ref_form = ref();
const list_inventory_default = ref([]);
watch(
  list_inventory_mds,
  newVal => {
    if (newVal) {
      list_inventory_default.value = [...newVal]; // 监听 list_dept_md 的变化并更新
    }
  },
  { immediate: true }
); // immediate: true 确保初始赋值

const inventory_name_dim = ref("");
const list_inventory_filter = computed(() =>
  list_inventory_default.value?.filter(
    item => !inventory_name_dim.value || item.inventoryName.includes(inventory_name_dim.value)
  )
);

const tab_index_inventory = ref(0);
const tabClickInventory = val => {
  if (val.index == 0) {
    list_inventory_default.value = list_inventory_mds.value;
  } else if (val.index == 1) {
    list_inventory_default.value = list_inventory_pszx.value;
  } else if (val.index == 2) {
    list_inventory_default.value = list_inventory_jgzx.value;
  }
};

const selectAllInventory = () => {
  const list_inventoryIds = list_inventory_default.value.map(inventory => inventory.id);
  form.inventoryIds = [...form.inventoryIds, ...list_inventoryIds];
};
const cancelSelectInventory = () => {
  //只取消当前模块里的选择项
  const list_inventoryIds = list_inventory_default.value.map(item => item.id);
  form.inventoryIds = form.inventoryIds.filter(inventoryId => !list_inventoryIds.includes(inventoryId));
};
const order_type_dim = ref("");
const list_order_types = computed(() =>
  list_inventoryflow_type.value.filter(item => !order_type_dim.value || item.name.includes(order_type_dim.value))
);

const selectAllOrderType = () => {
  form.inventoryFlowTypes = list_inventoryflow_type.value.map(item => item.id);
};

const cancelSelectOrderType = () => {
  form.inventoryFlowTypes = [];
};

const list_goods = ref([]);
const loading_search_goods = ref(false);
const searchGoods = async val => {
  if (val == null || val.length == 0) {
    return;
  }
  loading_search_goods.value = true;
  const { data } = await http_get_array("/goods/listBygoodsNameDim", {
    goodsName: val
  });
  list_goods.value = data;
  loading_search_goods.value = false;
};
const dateChange = val => {
  console.log(val);
};

interface FlowDetail {
  flowId?: number;
  type?: number;
  saleOrder?: {
    createTime?: string;
    customerName?: string;
    linkman?: string;
    linkphone?: string;
    count?: number | string;
  } | null;
  /** 销售退货单 */
  saleReturn?: {
    code?: string;
    reason?: string;
    createTime?: string;
    inventoryName?: string;
    count?: number | string;
    sum?: number | string;
  } | null;
  task?: {
    goodsName?: string;
    spec?: string;
    unit?: string;
    taskCount?: number | string;
    producedCount?: number | string;
    inboundCount?: number | string;
  } | null;
  pretask?: { name?: string } | null;
  pretaskmain?: {
    name?: string;
    list_pretasks?: { name?: string; goodsName?: string; count?: number | string }[] | null;
  } | null;
  /** 生产入库对应的生产入库单，入库日期取 createTime */
  taskScRk?: { code?: string; count?: number | string; createTime?: string } | null;
  /** 借出出库/借出归还入库对应的借出单 */
  lendOrder?: {
    code?: string;
    customerName?: string;
    linkman?: string;
    linkphone?: string;
    expectedReturnTime?: string;
    returnTime?: string;
    createTime?: string;
    count?: number | string;
    sum?: number | string;
  } | null;
  /** 借出出库/借出归还入库对应的借出详单，仓库在行上 */
  lendItem?: {
    inventoryId?: number;
    inventoryName?: string;
  } | null;
  /** 领料出库对应的领料单 */
  pickOrder?: {
    code?: string;
    deptName?: string;
    createTime?: string;
    count?: number | string;
  } | null;
  /** 领料出库对应的领料详单 */
  pickItem?: {
    goodsName?: string;
    goodsSpec?: string;
    unit?: string;
    orderCount?: number | string;
    actualCount?: number | string;
  } | null;
  /** 领料退料入库对应的退料记录 */
  pickReturn?: {
    count?: number | string;
    ps?: string;
    createTime?: string;
  } | null;
  /** 换货退回入库/换货出库对应的换货单 */
  exchangeOrder?: {
    code?: string;
    reason?: string;
    createTime?: string;
    count?: number | string;
    sum?: number | string;
  } | null;
  /** 换货退回入库/换货出库对应的换货详单 */
  exchangeItem?: {
    oldGoodsName?: string;
    oldGoodsSpec?: string;
    oldSerialCode?: string;
    oldInventoryName?: string;
    goodsName?: string;
    goodsSpec?: string;
    serialCode?: string;
    inventoryName?: string;
    oldPrice?: number | string;
    oldSum?: number | string;
    price?: number | string;
    sum?: number | string;
  } | null;
  list_taskSerialProduct?: { goodsName?: string; serialCode?: string }[] | null;
  warnInfo?: string | null;
}

const detail_visible = ref(false);
const detail_loading = ref(false);
const detail = ref<FlowDetail | null>(null);

// null/空视为暂无，0 原样展示
const showValue = (value: unknown): string | number => {
  if (value === null || value === undefined || value === "") {
    return "暂无";
  }
  return value as string | number;
};
const currFlowType = ref();
const curr_goods_name = ref("");
// 弹窗标题：物料名称 + 来源单据类型
const detail_title = computed(() => {
  const goodsName = curr_goods_name.value || "未知物料";
  return `${goodsName} - ${getInventoryFlowType(currFlowType.value)}`;
});
const currRow = ref({});
const showDetail = async row => {
  detail.value = null;
  currRow.value = row;
  const flowId = row?.id;
  currFlowType.value = row.type;
  curr_goods_name.value = row?.goodsName ?? "";
  detail_visible.value = true;
  detail_loading.value = true;
  try {
    // 失败提示由 http 统一处理，这里只恢复状态，不保留旧数据
    const { data } = await http_get("/inventoryFlower/getFlowDetail", { flowId });
    detail.value = data;
  } catch {
    detail.value = null;
  } finally {
    detail_loading.value = false;
  }
};

const onDetailClosed = () => {
  detail.value = null;
  detail_loading.value = false;
};
</script>

<template>
  <div class="bg-white">
    <el-form ref="ref_form" :model="form" inline style="margin-bottom: 12px; padding: 12px">
      <el-form-item label="仓库名称:" prop="deptId">
        <el-select
          v-model="form.inventoryIds"
          size="small"
          :max-collapse-tags="1"
          multiple
          clearable
          collapse-tags-tooltip
          collapse-tags
          popper-class="warehouse-select-dropdown"
          placeholder="请选择"
          style="width: 220px">
          <template #header>
            <el-input style="width: 320px" placeholder="请输入" size="small" />
            <div style="margin-top: 4px">
              <el-button size="small" type="primary" @click="selectAllInventory">全选</el-button>
              <el-button size="small" plain @click="cancelSelectInventory">取消全选</el-button>
            </div>
            <el-tabs v-model="tab_index_inventory" size="small" style="margin-top: 12px" @tab-click="tabClickInventory">
              <el-tab-pane label="门店" :name="0" />
              <el-tab-pane label="配送中心" :name="1" />
              <el-tab-pane label="加工中心" :name="2" />
            </el-tabs>
          </template>
          <el-option
            v-for="item in list_inventory_filter"
            :key="item.id"
            :label="item.inventoryName"
            :value="item.id" />
        </el-select>
      </el-form-item>
      <el-form-item label="业务类型:" prop="deptId">
        <el-select
          v-model="form.inventoryFlowTypes"
          size="small"
          :max-collapse-tags="1"
          multiple
          clearable
          collapse-tags-tooltip
          collapse-tags
          placeholder="请选择"
          style="width: 220px">
          <template #header>
            <el-input v-model="order_type_dim" style="width: 320px" placeholder="请输入" size="small" />
            <div style="margin-top: 4px">
              <el-button size="small" type="primary" @click="selectAllOrderType">全选</el-button>
              <el-button size="small" plain @click="cancelSelectOrderType">取消全选</el-button>
            </div>
          </template>
          <el-option v-for="item in list_order_types" :key="item.id" :label="item.name" :value="item.id" />
        </el-select>
      </el-form-item>
      <el-form-item label="物料分类:" prop="deptId">
        <el-cascader
          v-model="form.goodsTypeIds"
          size="small"
          collapse-tags
          collapse-tags-tooltip
          :max-collapse-tags="1"
          :options="list_goodsType"
          :props="{
            value: 'id',
            label: 'name',
            emitPath: false,
            multiple: true
          }"
          clearable
          placeholder="请选择" />
      </el-form-item>

      <el-form-item label="物料名称:" prop="goodsId">
        <el-select
          v-model="form.goodsId"
          size="small"
          placeholder="请选择物料"
          style="width: 220px"
          remote
          :remote-method="searchGoods"
          :loading="loading_search_goods"
          filterable
          clearable
          reserve-keyword>
          <el-option v-for="item in list_goods" :key="item.id" :label="item.name" :value="item.id" />
        </el-select>
      </el-form-item>
      <el-form-item label="日期:" prop="dateRange">
        <el-date-picker
          v-model="form.dateRange"
          type="daterange"
          size="small"
          :clearable="false"
          style="width: 220px"
          format="YYYY-MM-DD"
          value-format="YYYY-MM-DD"
          date-format="YYYY-MM-DD"
          range-separator="-"
          start-placeholder="开始时间"
          end-placeholder="结束时间"
          @change="dateChange" />
      </el-form-item>
      <el-form-item>
        <el-button size="small" style="width: 80px" type="primary" @click="onSearch">查询</el-button>
      </el-form-item>
    </el-form>
    <!--    background: '#f3f3f3',-->

    <pure-table
      ref="tableRef"
      :data="list_data"
      :columns="columns"
      border
      adaptive
      class="elTable"
      align-whole="center"
      size="small"
      :loading="loading"
      row-key="id"
      :pagination="pagination"
      :header-cell-style="{
        background: 'var(--el-table-row-hover-bg-color)',
        color: 'var(--el-text-color-primary)'
      }"
      @page-size-change="onSizeChange"
      @page-current-change="onCurrentChange">
      <template #operation="{ row }">
        <el-button type="primary" size="small" link plain @click="showDetail(row)">详情</el-button>
      </template>
    </pure-table>

    <el-dialog
      v-model="detail_visible"
      :title="detail_title"
      width="520px"
      :draggable="true"
      :close-on-click-modal="false"
      @closed="onDetailClosed">
      <div v-loading="detail_loading" class="flow-detail">
        <div v-if="currFlowType == InventoryFlowType.SALECHUKU && detail">
          <el-descriptions :column="1" border size="small" class="flow-detail__aligned">
            <el-descriptions-item label="客户名称">{{
              showValue(detail.saleOrder?.customerName)
            }}</el-descriptions-item>

            <el-descriptions-item label="销售时间">
              {{ showValue(detail.saleOrder?.createTime) }}
            </el-descriptions-item>
          </el-descriptions>
          <el-descriptions :column="2" border size="small" class="flow-detail__aligned flow-detail__even">
            <el-descriptions-item label="销售数量">{{ showValue(detail.saleOrder?.count) }}</el-descriptions-item>
            <el-descriptions-item label="本次销售量">{{ showValue(currRow.count) }}</el-descriptions-item>
            <el-descriptions-item label="联系人">{{ showValue(detail.saleOrder?.linkman) }}</el-descriptions-item>
            <el-descriptions-item label="联系人电话">{{ showValue(detail.saleOrder?.linkphone) }}</el-descriptions-item>
          </el-descriptions>
          <div v-if="detail?.list_taskSerialProduct?.length" class="flow-detail__serial">
            <div class="flow-detail__serial-title">序列号</div>
            <el-table
              :data="detail?.list_taskSerialProduct ?? []"
              border
              size="small"
              max-height="220"
              empty-text="暂无序列产品">
              <el-table-column prop="goodsName" label="名称" min-width="240" show-overflow-tooltip />
              <el-table-column prop="serialCode" label="序列号" min-width="120" show-overflow-tooltip />
            </el-table>
          </div>
        </div>
        <div v-else-if="currFlowType == InventoryFlowType.SCRk && detail">
          <el-descriptions :column="1" border size="small" class="flow-detail__aligned">
            <el-descriptions-item label="生产计划">{{
              showValue(detail?.pretask?.name ?? detail?.pretaskmain?.name ?? null)
            }}</el-descriptions-item>
          </el-descriptions>
          <el-descriptions :column="2" border size="small" class="flow-detail__aligned flow-detail__even">
            <el-descriptions-item label="入库日期">{{ showValue(detail.taskScRk?.createTime) }}</el-descriptions-item>
            <el-descriptions-item label="本次入库数量">{{ showValue(currRow.count) }}</el-descriptions-item>
          </el-descriptions>

          <div v-if="detail?.pretaskmain" class="flow-detail__subplans">
            <div class="flow-detail__subplans-title">子计划</div>
            <el-table :data="detail?.pretaskmain?.list_pretasks ?? []" border size="small" empty-text="暂无子计划">
              <el-table-column prop="name" label="子计划名称" min-width="120" show-overflow-tooltip />
              <el-table-column prop="goodsName" label="加工品" min-width="120" show-overflow-tooltip />
              <el-table-column prop="count" label="任务量" width="90" />
            </el-table>
          </div>
          <div v-if="detail?.list_taskSerialProduct?.length" class="flow-detail__serial">
            <div class="flow-detail__serial-title">序列号</div>
            <el-table
              :data="detail?.list_taskSerialProduct ?? []"
              border
              size="small"
              max-height="220"
              empty-text="暂无序列产品">
              <el-table-column prop="goodsName" label="名称" min-width="240" show-overflow-tooltip />
              <el-table-column prop="serialCode" label="序列号" min-width="120" show-overflow-tooltip />
            </el-table>
          </div>
        </div>
        <div v-else-if="currFlowType == InventoryFlowType.SCLLCK && detail">
          <el-descriptions :column="1" border size="small" class="flow-detail__aligned">
            <el-descriptions-item label="生产计划">{{
              showValue(detail?.pretask?.name ?? detail?.pretaskmain?.name ?? null)
            }}</el-descriptions-item>
            <el-descriptions-item label="加工品">{{ showValue(detail.task?.goodsName) }}</el-descriptions-item>
            <el-descriptions-item label="规格">{{ showValue(detail.task?.spec) }}</el-descriptions-item>
          </el-descriptions>
          <el-descriptions
            :column="2"
            border
            size="small"
            class="flow-detail__metrics flow-detail__even flow-detail__aligned">
            <el-descriptions-item label="生产日期">{{
              showValue(detail.pretask?.createTime || detail.pretaskmain?.createTime || null)
            }}</el-descriptions-item>
            <el-descriptions-item label="本次领料量">{{ showValue(currRow.count) }}</el-descriptions-item>
            <el-descriptions-item label="单位">{{ showValue(detail.task?.unit) }}</el-descriptions-item>
            <el-descriptions-item label="任务量">{{ showValue(detail.task?.taskCount) }}</el-descriptions-item>
            <el-descriptions-item label="已生产数量">{{ showValue(detail.task?.producedCount) }}</el-descriptions-item>
            <el-descriptions-item label="已入库数量">{{ showValue(detail.task?.inboundCount) }}</el-descriptions-item>
            <el-descriptions-item v-if="detail.warnInfo" label="提示信息">{{ detail.warnInfo }}</el-descriptions-item>
          </el-descriptions>

          <div v-if="detail?.pretaskmain" class="flow-detail__subplans">
            <div class="flow-detail__subplans-title">子计划</div>
            <el-table :data="detail?.pretaskmain?.list_pretasks ?? []" border size="small" empty-text="暂无子计划">
              <el-table-column prop="name" label="子计划名称" min-width="120" show-overflow-tooltip />
              <el-table-column prop="goodsName" label="加工品" min-width="120" show-overflow-tooltip />
              <el-table-column prop="count" label="任务量" width="90" />
            </el-table>
          </div>
          <div v-if="detail?.list_taskSerialProduct?.length" class="flow-detail__serial">
            <div class="flow-detail__serial-title">序列号</div>
            <el-table
              :data="detail?.list_taskSerialProduct ?? []"
              border
              size="small"
              max-height="220"
              empty-text="暂无序列产品">
              <el-table-column prop="goodsName" label="名称" min-width="240" show-overflow-tooltip />
              <el-table-column prop="serialCode" label="序列号" min-width="120" show-overflow-tooltip />
            </el-table>
          </div>
        </div>

        <div v-else-if="currFlowType == InventoryFlowType.SALETUIHUO && detail">
          <el-descriptions :column="1" border size="small" class="flow-detail__aligned">
            <el-descriptions-item label="客户名称">{{
              showValue(detail.saleOrder?.customerName)
            }}</el-descriptions-item>
            <el-descriptions-item label="退货原因">{{ showValue(detail.saleReturn?.reason) }}</el-descriptions-item>
          </el-descriptions>
          <el-descriptions :column="2" border size="small" class="flow-detail__aligned flow-detail__even">
            <el-descriptions-item label="销售时间">{{ showValue(detail.saleOrder?.createTime) }}</el-descriptions-item>
            <el-descriptions-item label="本次退货量">{{ showValue(currRow.count) }}</el-descriptions-item>
            <el-descriptions-item label="联系人">{{ showValue(detail.saleOrder?.linkman) }}</el-descriptions-item>
            <el-descriptions-item label="联系人电话">{{ showValue(detail.saleOrder?.linkphone) }}</el-descriptions-item>
            <el-descriptions-item label="退货单号" :span="2">{{
              showValue(detail.saleReturn?.code)
            }}</el-descriptions-item>
          </el-descriptions>
          <div v-if="detail?.list_taskSerialProduct?.length" class="flow-detail__serial">
            <div class="flow-detail__serial-title">序列号</div>
            <el-table
              :data="detail?.list_taskSerialProduct ?? []"
              border
              size="small"
              max-height="220"
              empty-text="暂无序列产品">
              <el-table-column prop="goodsName" label="名称" min-width="240" show-overflow-tooltip />
              <el-table-column prop="serialCode" label="序列号" min-width="120" show-overflow-tooltip />
            </el-table>
          </div>
        </div>

        <div
          v-else-if="
            (currFlowType == InventoryFlowType.LENDCHUKU || currFlowType == InventoryFlowType.LENDRUKU) && detail
          ">
          <el-descriptions :column="1" border size="small" class="flow-detail__aligned">
            <el-descriptions-item label="客户名称">{{
              showValue(detail.lendOrder?.customerName)
            }}</el-descriptions-item>
            <el-descriptions-item label="借出单号">{{ showValue(detail.lendOrder?.code) }}</el-descriptions-item>
          </el-descriptions>
          <el-descriptions :column="2" border size="small" class="flow-detail__aligned flow-detail__even">
            <el-descriptions-item label="借出时间">{{ showValue(detail.lendOrder?.createTime) }}</el-descriptions-item>
            <el-descriptions-item label="本次数量">{{ showValue(currRow.count) }}</el-descriptions-item>
            <el-descriptions-item label="借出仓库">{{
              showValue(detail.lendItem?.inventoryName)
            }}</el-descriptions-item>
            <el-descriptions-item label="预计归还时间">{{
              showValue(detail.lendOrder?.expectedReturnTime)
            }}</el-descriptions-item>
            <el-descriptions-item v-if="currFlowType == InventoryFlowType.LENDRUKU" label="归还时间">{{
              showValue(detail.lendOrder?.returnTime)
            }}</el-descriptions-item>
            <el-descriptions-item v-if="currFlowType == InventoryFlowType.LENDRUKU" label="归还入库仓库">{{
              showValue(detail.lendItem?.inventoryName)
            }}</el-descriptions-item>
            <el-descriptions-item label="联系人">{{ showValue(detail.lendOrder?.linkman) }}</el-descriptions-item>
            <el-descriptions-item label="联系人电话">{{ showValue(detail.lendOrder?.linkphone) }}</el-descriptions-item>
          </el-descriptions>
          <div v-if="detail?.list_taskSerialProduct?.length" class="flow-detail__serial">
            <div class="flow-detail__serial-title">序列号</div>
            <el-table
              :data="detail?.list_taskSerialProduct ?? []"
              border
              size="small"
              max-height="220"
              empty-text="暂无序列产品">
              <el-table-column prop="goodsName" label="名称" min-width="240" show-overflow-tooltip />
              <el-table-column prop="serialCode" label="序列号" min-width="120" show-overflow-tooltip />
            </el-table>
          </div>
        </div>

        <div
          v-else-if="
            (currFlowType == InventoryFlowType.EXCHANGEIN || currFlowType == InventoryFlowType.EXCHANGEOUT) && detail
          ">
          <el-descriptions :column="1" border size="small" class="flow-detail__aligned">
            <el-descriptions-item label="客户名称">{{
              showValue(detail.saleOrder?.customerName)
            }}</el-descriptions-item>
            <el-descriptions-item label="换货单号">{{ showValue(detail.exchangeOrder?.code) }}</el-descriptions-item>
            <el-descriptions-item label="换货原因">{{ showValue(detail.exchangeOrder?.reason) }}</el-descriptions-item>
          </el-descriptions>
          <el-descriptions :column="2" border size="small" class="flow-detail__aligned flow-detail__even">
            <el-descriptions-item label="换货时间">{{
              showValue(detail.exchangeOrder?.createTime)
            }}</el-descriptions-item>
            <el-descriptions-item label="本次数量">{{ showValue(currRow.count) }}</el-descriptions-item>
            <template v-if="currFlowType == InventoryFlowType.EXCHANGEIN">
              <el-descriptions-item label="退回货品">{{
                showValue(detail.exchangeItem?.oldGoodsName)
              }}</el-descriptions-item>
              <el-descriptions-item label="规格">{{
                showValue(detail.exchangeItem?.oldGoodsSpec)
              }}</el-descriptions-item>
              <el-descriptions-item label="原序列号">{{
                showValue(detail.exchangeItem?.oldSerialCode)
              }}</el-descriptions-item>
              <el-descriptions-item label="入库仓库">{{
                showValue(detail.exchangeItem?.oldInventoryName)
              }}</el-descriptions-item>
            </template>
            <template v-else>
              <el-descriptions-item label="换出货品">{{
                showValue(detail.exchangeItem?.goodsName)
              }}</el-descriptions-item>
              <el-descriptions-item label="规格">{{ showValue(detail.exchangeItem?.goodsSpec) }}</el-descriptions-item>
              <el-descriptions-item label="新序列号">{{
                showValue(detail.exchangeItem?.serialCode)
              }}</el-descriptions-item>
              <el-descriptions-item label="出库仓库">{{
                showValue(detail.exchangeItem?.inventoryName)
              }}</el-descriptions-item>
            </template>
            <el-descriptions-item label="联系人">{{ showValue(detail.saleOrder?.linkman) }}</el-descriptions-item>
            <el-descriptions-item label="联系人电话">{{ showValue(detail.saleOrder?.linkphone) }}</el-descriptions-item>
          </el-descriptions>
          <div v-if="detail?.list_taskSerialProduct?.length" class="flow-detail__serial">
            <div class="flow-detail__serial-title">序列号</div>
            <el-table
              :data="detail?.list_taskSerialProduct ?? []"
              border
              size="small"
              max-height="220"
              empty-text="暂无序列产品">
              <el-table-column prop="goodsName" label="名称" min-width="240" show-overflow-tooltip />
              <el-table-column prop="serialCode" label="序列号" min-width="120" show-overflow-tooltip />
            </el-table>
          </div>
        </div>

        <div v-else-if="currFlowType == InventoryFlowType.PICK && detail">
          <el-descriptions :column="1" border size="small" class="flow-detail__aligned">
            <el-descriptions-item label="领料部门">{{ showValue(detail.pickOrder?.deptName) }}</el-descriptions-item>
            <el-descriptions-item label="领料单号">{{ showValue(detail.pickOrder?.code) }}</el-descriptions-item>
          </el-descriptions>
          <el-descriptions :column="2" border size="small" class="flow-detail__aligned flow-detail__even">
            <el-descriptions-item label="创建时间">{{ showValue(detail.pickOrder?.createTime) }}</el-descriptions-item>
            <el-descriptions-item label="本次领料量">{{ showValue(currRow.count) }}</el-descriptions-item>
            <el-descriptions-item label="货品名称">{{ showValue(detail.pickItem?.goodsName) }}</el-descriptions-item>
            <el-descriptions-item label="规格">{{ showValue(detail.pickItem?.goodsSpec) }}</el-descriptions-item>
            <el-descriptions-item label="申请数量">{{ showValue(detail.pickItem?.orderCount) }}</el-descriptions-item>
            <el-descriptions-item label="实收数量">{{ showValue(detail.pickItem?.actualCount) }}</el-descriptions-item>
          </el-descriptions>
        </div>

        <div v-else-if="currFlowType == InventoryFlowType.PICKRETURN && detail">
          <el-descriptions :column="1" border size="small" class="flow-detail__aligned">
            <el-descriptions-item label="领料部门">{{ showValue(detail.pickOrder?.deptName) }}</el-descriptions-item>
            <el-descriptions-item label="领料单号">{{ showValue(detail.pickOrder?.code) }}</el-descriptions-item>
          </el-descriptions>
          <el-descriptions :column="2" border size="small" class="flow-detail__aligned flow-detail__even">
            <el-descriptions-item label="退料时间">{{ showValue(detail.pickReturn?.createTime) }}</el-descriptions-item>
            <el-descriptions-item label="本次退料量">{{ showValue(currRow.count) }}</el-descriptions-item>
            <el-descriptions-item label="备注">{{ showValue(detail.pickReturn?.ps) }}</el-descriptions-item>
            <el-descriptions-item label="货品名称">{{ showValue(detail.pickItem?.goodsName) }}</el-descriptions-item>
            <el-descriptions-item label="规格">{{ showValue(detail.pickItem?.goodsSpec) }}</el-descriptions-item>
            <el-descriptions-item label="申请数量">{{ showValue(detail.pickItem?.orderCount) }}</el-descriptions-item>
            <el-descriptions-item label="实收数量">{{ showValue(detail.pickItem?.actualCount) }}</el-descriptions-item>
          </el-descriptions>
        </div>

        <el-empty v-else description="暂无详情" :image-size="60" />
      </div>
      <template #footer>
        <div class="flex justify-center">
          <el-button type="primary" plain @click="detail_visible = false">关闭</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped lang="scss">
.flow-detail {
  min-height: 80px;
}

.flow-detail__metrics {
  margin-top: 8px;
}

/* 紧贴上一个 el-descriptions，无间距 */
.flow-detail__even {
  margin-top: 0;
}

/* 同组多个 el-descriptions 使用相同的固定标签列宽，使灰色标签栏宽度上下对齐，且标签文字不换行 */
.flow-detail__aligned {
  :deep(.el-descriptions__table) {
    table-layout: fixed;
  }

  :deep(.el-descriptions__label) {
    width: 84px;
    white-space: nowrap;
  }
}

.flow-detail__subplans {
  margin-top: 12px;
}

.flow-detail__subplans-title {
  margin-bottom: 8px;
  font-size: 13px;
  color: var(--el-text-color-primary);
}

.flow-detail__serial {
  margin-top: 12px;
}

.flow-detail__serial-title {
  margin-bottom: 8px;
  font-size: 13px;
  color: var(--el-text-color-primary);
}

:deep(.el-form-item__label) {
  font-weight: normal !important;
  font-size: 12px;
}

:deep(.el-tabs__header) {
  margin: 0;
}

:deep(.el-form-item) {
  //margin-bottom: 0;
}

:deep(.el-form) {
  margin-bottom: 0 !important;
  padding-bottom: 0 !important;
}

:deep(.el-input__inner) {
  height: 24px !important;
}
</style>
<!--全局样式-->
<style lang="scss">
.warehouse-select-dropdown {
  .el-select-dropdown__header {
    border-bottom: none !important;
    font-size: 12px;
  }

  .el-select-dropdown__item {
    font-size: 12px;
  }
}

.el-cascader-panel {
  font-size: 12px;
}
</style>
