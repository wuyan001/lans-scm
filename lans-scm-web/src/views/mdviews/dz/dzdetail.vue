<script setup lang="ts">
import { getType } from "@/utils/Common";
import { ref, onMounted } from "vue";
import { useItemDetail } from "./detailhook";
import { getList, getOne, http_post } from "@/api/system";
import { OrderInterface, OrderItemType } from "@/types/database";

import ExcelJS from "exceljs";
import { saveAs } from "file-saver";
import { message } from "@/utils/message";

defineOptions({
  name: "MdDzDetail"
});
const tableRef = ref();
const { columns_orderitem, adaptiveConfig, openDialog, order, loading, list_items } = useItemDetail();

//导出excel

const spanStyle = ["border-gray-400", "ml-1  ", "border-b-2 ", "flex-1 ", "pl-4 ", "truncate "];
const exportloading = ref(false);

const image_index = ref(1);
const image_src = ref("");
const preview = (row, index) => {
  image_src.value = row.image64;
  image_index.value = index;
  setTimeout(() => {
    const preview = (document.querySelector(".imgeview_preview") as HTMLElement) ?? null;
    const img = (preview?.children[0] as HTMLElement) ?? null;
    img?.click();
  }, 0);
};
</script>

<template>
  <div>
    <div v-if="order" class="text-sm">
      <el-card>
        <el-row>
          <el-col :span="5" class="flex items-center">
            <span>订单类型:</span>
            <span :class="spanStyle" class="text-red-600">{{ getType(order.type) }}</span>
          </el-col>
          <el-col :offset="1" :span="5" class="flex items-center">
            <span>门&emsp;&emsp;店:</span>
            <el-tooltip :content="order.deptName">
              <span :class="spanStyle">{{ order.deptName }}</span>
            </el-tooltip>
          </el-col>
          <el-col :offset="1" :span="5" class="flex items-center">
            <span>供应商:</span>
            <span :class="spanStyle">{{ order.supplierName }}</span>
          </el-col>
          <el-col :offset="1" :span="5" class="flex items-center">
            <span>订单数量:</span>
            <span :class="spanStyle">{{ order.count }}</span>
          </el-col>
        </el-row>
        <el-row class="mt-4">
          <el-col :span="5" class="flex items-center">
            <span>订货金额:</span>
            <span :class="spanStyle">{{ order.sum }}</span>
          </el-col>
          <el-col :offset="1" :span="5" class="flex items-center">
            <span>验收金额:</span>
            <span :class="spanStyle">{{ order.actualSum }}</span>
          </el-col>
          <el-col :offset="1" :span="5" class="flex items-center">
            <span>对账金额:</span>
            <span :class="spanStyle">{{ order.dzSum }}</span>
          </el-col>
          <el-col :offset="1" :span="5" class="flex items-center">
            <span>创建时间:</span>
            <span :class="spanStyle">{{ order.createTime }}</span>
          </el-col>
        </el-row>
        <el-row class="mt-4">
          <el-col :span="5" class="flex items-center">
            <span>更&nbsp;&nbsp;新&nbsp;&nbsp;人:</span>
            <span :class="spanStyle">{{ order.updateBy }}</span>
          </el-col>
          <el-col :span="5" :offset="1" class="flex items-center">
            <span>订&nbsp;&nbsp;单&nbsp;&nbsp;号:</span>
            <span :class="spanStyle">{{ order.code }}</span>
          </el-col>
        </el-row>
      </el-card>
    </div>
    <pure-table
      v-if="order"
      ref="tableRef"
      style="margin-top: 4px"
      :border="true"
      adaptive
      :columns="columns_orderitem"
      showOverflowTooltip
      align-whole="center"
      :adaptiveConfig="adaptiveConfig"
      :loading="loading"
      row-key="id"
      size="small"
      :data="list_items">
      <template #operation="{ row, index }">
        <el-button link :disabled="!row.image64" type="primary" size="small" @click="preview(row, index)">
          预览
        </el-button>
        <span>|</span>
        <el-button type="primary" size="small" link @click="openDialog(row)">详情</el-button>
      </template>
    </pure-table>
    <el-image
      v-if="image_src"
      style="display: none"
      preview-teleported
      loading="lazy"
      :src="image_src"
      :preview-src-list="order.list_items.map(v => v.image64)"
      :initial-index="image_index"
      fit="cover"
      class="w-[100px] h-[100px] imgeview_preview" />
  </div>
</template>

<style scoped lang="css">
:deep(.el-card__body) {
  padding: 20px 20px 0px 20px;
}
</style>
