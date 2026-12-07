<script setup lang="ts">
import { ref, h } from "vue";
import dayjs from "dayjs";
import { useCustomerReportHook } from "../hooks/customerReport";
import { PureTableBar } from "@/components/RePureTableBar";
import PureTable from "@pureadmin/table";
import { getSaleType, list_sale_types } from "@/utils/Common";

defineOptions({
  name: "CustomerReport"
});

const {
  list_data,
  loading,
  columns,
  onSearch,
  list_area_property,
  customerAttrOptions,
  pagination,
  tableRef,
  form,
  ref_table
} = useCustomerReportHook();

// 弹窗相关状态
const dialogVisible = ref(false);
const dialogTitle = ref("");
const detailData = ref([]);

// 详情表格列配置
const detailColumns: TableColumnList = [
  {
    type: "index",
    label: "序号",
    width: 80,
    align: "center"
  },
  {
    label: "订单时间",
    prop: "createTime",
    minWidth: 160,
    align: "center",
    formatter: row => dayjs(row.createTime).format("YYYY年MM月DD日")
  },
  {
    label: "货品名称",
    prop: "goodsName",
    minWidth: 160,
    align: "left",
    showOverflowTooltip: true
  },
  {
    label: "货品规格",
    prop: "goodsSpec",
    minWidth: 120,
    align: "left",
    showOverflowTooltip: true
  },
  {
    label: "数量",
    prop: "orderCount",
    width: 100,
    align: "center"
  },
  {
    label: "单价",
    prop: "price",
    width: 100,
    align: "center"
  },
  {
    label: "金额",
    prop: "itemSum",
    width: 100,
    align: "center"
  }
];

// 打开详情弹窗
const openDetailDialog = (row: any, parentRow: any) => {
  dialogTitle.value = `${parentRow.customerName || ""} - ${row.goodsName || ""}`;
  // 使用子行的 list_children 作为详情数据
  detailData.value = row.list_children || [];
  dialogVisible.value = true;
};

const ref_from = ref();
const columns2 = ref(columns);

const resetForm = (formRef: any) => {
  if (!formRef) return;
  formRef.resetFields();
  pagination.currentPage = 1;
  onSearch();
};

function onSizeChange(val: number) {
  pagination.pageSize = val;
  onSearch();
}

const onCurrentChange = (val: number) => {
  pagination.currentPage = val;
  onSearch();
};

const getSummaries = (param: any) => {
  const { columns, data } = param;
  const sums = [];
  // 先计算总数量和总金额，用于计算均价
  const totalCount = data.reduce((prev, curr) => {
    const value = Number(curr.orderCount);
    return !isNaN(value) ? prev + value : prev;
  }, 0);
  const totalSum = data.reduce((prev, curr) => {
    const value = Number(curr.itemSum);
    return !isNaN(value) ? prev + value : prev;
  }, 0);

  columns.forEach((column: any, index: number) => {
    if (index === 0) {
      sums[index] = h("span", { style: { color: "red" } }, "合计");
      return;
    }

    if (column.property === "orderCount") {
      sums[index] = totalCount.toFixed(2);
    } else if (column.property === "itemSum") {
      sums[index] = totalSum.toFixed(2);
    } else if (column.property === "avgPrice") {
      // 计算均价 = 总金额 / 总数量
      if (totalCount > 0) {
        sums[index] = (totalSum / totalCount).toFixed(2);
      } else {
        sums[index] = "0.00";
      }
    }
  });
  return sums;
};

// 展开行表格列配置 - 序号,货品名称,规格,数量,均价,金额
const expandColumns = (parentRow: any) => [
  {
    type: "index",
    label: "序号",
    width: 80,
    align: "center"
  },
  {
    label: "单据数",
    prop: "orderReceiptCount",
    width: 100,
    align: "center",
    slot: "orderReceiptCount"
  },
  {
    label: "货品名称",
    prop: "goodsName",
    minWidth: 180,
    align: "left",
    showOverflowTooltip: true
  },
  {
    label: "规格",
    prop: "goodsSpec",
    width: 120,
    align: "left",
    showOverflowTooltip: true
  },
  {
    label: "销售属性",
    width: 120,
    formatter: row => getSaleType(row.saleType),
    showOverflowTooltip: true
  },
  {
    label: "数量",
    prop: "orderCount",
    width: 100,
    align: "center",
    sortable: true
  },
  {
    label: "均价",
    prop: "price",
    width: 100,
    align: "center"
  },
  {
    label: "金额",
    prop: "itemSum",
    width: 100,
    align: "center",
    sortable: true
  },
  {
    label: "操作",
    slot: "operation",
    width: 100,
    align: "center"
  }
];
</script>

<template>
  <div>
    <PureTableBar ref="tableRef" title="" :columns="columns2" @refresh="onSearch">
      <template #buttons>
        <div class="flex items-center">
          <el-form ref="ref_from" :model="form" inline style="margin-right: 8px">
            <el-form-item prop="custName">
              <span style="font-size: 13px; width: 60px">客户:</span>
              <el-input v-model="form.custName" style="width: 160px" size="small" class="inline-block" clearable />
            </el-form-item>
            <el-form-item prop="settleCustName">
              <span style="font-size: 13px; width: 60px">结算客户:</span>
              <el-input
                v-model="form.settleCustName"
                style="width: 160px"
                size="small"
                class="inline-block"
                clearable />
            </el-form-item>
            <el-form-item prop="custTypeName">
              <span style="font-size: 13px; width: 60px">客户类别:</span>
              <el-input v-model="form.custTypeName" style="width: 160px" size="small" class="inline-block" clearable />
            </el-form-item>
            <el-form-item prop="custAreId">
              <span style="font-size: 13px; width: 60px">客户区域:</span>
              <el-select v-model="form.custAreId" style="width: 160px" size="small" clearable placeholder="请选择">
                <el-option v-for="item in list_area_property" :key="item.id" :label="item.name" :value="item.id" />
              </el-select>
            </el-form-item>
            <el-form-item prop="custAttr">
              <span style="font-size: 13px; width: 60px">客户属性:</span>
              <el-select v-model="form.custAttr" style="width: 160px" size="small" clearable placeholder="请选择">
                <el-option
                  v-for="item in customerAttrOptions"
                  :key="item.value"
                  :label="item.label"
                  :value="item.value" />
              </el-select>
            </el-form-item>

            <el-form-item prop="goodsName">
              <span style="font-size: 13px; width: 60px">货品名称:</span>
              <el-input v-model="form.goodsName" style="width: 160px" size="small" class="inline-block" clearable />
            </el-form-item>
            <el-form-item prop="date">
              <span style="font-size: 13px; width: 60px">日期范围:</span>
              <el-date-picker
                v-model="form.date"
                style="width: 220px"
                value-format="YYYY-MM-DD"
                format="YYYY-MM-DD"
                :clearable="false"
                type="daterange"
                range-separator="至"
                size="small" />
            </el-form-item>
            <el-form-item prop="saleType">
              <span style="font-size: 13px; width: 60px">销售属性:</span>
              <el-select v-model="form.saleType" style="width: 160px" size="small" clearable placeholder="请选择">
                <el-option v-for="item in list_sale_types" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
            </el-form-item>
            <el-form-item>
              <el-button type="primary" size="small" plain @click="onSearch">搜索</el-button>
              <el-button plain size="small" @click="resetForm(ref_from)">重置</el-button>
            </el-form-item>
          </el-form>
        </div>
      </template>
      <template v-slot="{ dynamicColumns }">
        <pure-table
          ref="ref_table"
          :border="true"
          adaptive
          size="small"
          highlight-current-row
          :data="list_data"
          :pagination="pagination"
          showSummary
          :summary-method="getSummaries"
          :columns="dynamicColumns"
          :loading="loading"
          row-key="id"
          :header-cell-style="{
            background: 'var(--el-table-row-hover-bg-color)',
            color: 'var(--el-text-color-primary)'
          }"
          @page-size-change="onSizeChange"
          @page-current-change="onCurrentChange">
          <!-- 展开行内容 -->
          <template #expand="{ row }">
            <div class="expand-content">
              <pure-table :data="row.list_children || []" :columns="expandColumns(row)" :border="true" size="small">
                <!-- 单据数列自定义插槽 -->
                <template #orderReceiptCount="{ row: childRow }">
                  <el-link type="primary" @click="openDetailDialog(childRow, row)">
                    {{ childRow.orderReceiptCount }}
                  </el-link>
                </template>

                <template #operation="{ row: childRow }">
                  <el-button type="primary" size="small" link plain @click="openDetailDialog(childRow, row)">
                    详情
                  </el-button>
                </template>
              </pure-table>
            </div>
          </template>
        </pure-table>
      </template>
    </PureTableBar>

    <!-- 详情弹窗 -->
    <el-dialog
      v-model="dialogVisible"
      :title="dialogTitle"
      :draggable="true"
      width="900px"
      destroy-on-close
      append-to-body>
      <pure-table
        :data="detailData"
        :columns="detailColumns"
        :border="true"
        size="small"
        :header-cell-style="{
          background: 'var(--el-table-row-hover-bg-color)',
          color: 'var(--el-text-color-primary)'
        }" />
    </el-dialog>
  </div>
</template>

<style scoped lang="scss">
:deep(.el-form-item) {
  margin-bottom: 0;
}

.expand-content {
  padding: 10px 20px;
  background-color: #fafafa;
}
</style>
