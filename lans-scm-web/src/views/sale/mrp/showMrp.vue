<script setup lang="ts">
import { PureTableBar } from "@/components/RePureTableBar";
import { onMounted, ref } from "vue";
import { http_get, http_post } from "@/api/system";
import { useHook } from "./mrp2hooks";
import PureTable from "@pureadmin/table";
import { Search } from "@element-plus/icons-vue";
import PreInput from "@/components/preinput.vue";
import { ArrowDown } from "@element-plus/icons-vue";
import { message } from "@/utils/message";
import { ElMessageBox } from "element-plus";
import { MaterilialTypes } from "@/utils/Common";

defineOptions({
  name: "ShowMrp"
});

const { list_data, list_data_all, loading, columns, order, onSearch } = useHook();

const materialAtt = ref(0);
const changeAttr = val => {
  console.log(list_data_all.value);
  if (val == 0) {
    list_data.value = list_data_all.value;
  } else if (val == 1) {
    //采购
    list_data.value = list_data_all.value.filter(item => item.materialTypes.includes(MaterilialTypes.PURCHASE));
  } else if (val == 2) {
    //生产
    list_data.value = list_data_all.value.filter(
      item =>
        item.materialTypes.includes(MaterilialTypes.PROCESSSELF) ||
        item.materialTypes.includes(MaterilialTypes.PROCESSOUT)
    );
  } else if (val == 3) {
    //配件
    list_data.value = list_data_all.value.filter(item => item.materialTypes.includes(MaterilialTypes.SALE_ATTACH));
  } else {
    list_data.value = [];
  }
};
const dialogDetailVisible = ref(false);
const list_children = ref([]);
const table_title = ref("");
const curr_row = ref();

const openDetailDialog = row => {
  row.list_children.forEach(item => {
    item.temp_lyCount = item.lyCount;
  });
  curr_row.value = row;
  table_title.value = row.goodsName + "(库存可用量: " + row.inventoryCount + ")";
  dialogDetailVisible.value = true;
  list_children.value = row.list_children;
};
const onSureLyDialog = () => {
  //进行校验数据
  const list_children = curr_row.value.list_children;

  //1.领用量 不能大于需求量
  let list_error1 = list_children.filter(item => item.temp_lyCount > item.noOutCount);
  if (list_error1.length > 0) {
    return message(list_error1[0].customerName + ":领用量不能大于需求量", { type: "warning" });
  }

  //2.所有数据的领用量 加起来  不能大于 curr_row中的库存可用量
  const total_count_ly = list_children.reduce((pre, curr) => {
    pre += curr.temp_lyCount;
    return pre;
  }, 0);
  if (total_count_ly > curr_row.value.inventoryAvailableCount) {
    return message("累计领用量超出了总的可用量", { type: "warning" });
  }
  //通过校验---那么详单进行赋值
  list_children.forEach(item => {
    item.lyCount = item.temp_lyCount;
  });
  curr_row.value.lyCount = total_count_ly;

  //需要动态计算一下需要的计划生产量或者计划采购量
  const count_remain_count = curr_row.value.noOutCount - curr_row.value.lyCount;
  if (
    curr_row.value.materialTypes.includes(MaterilialTypes.PROCESSSELF) ||
    curr_row.value.materialTypes.includes(MaterilialTypes.PROCESSOUT)
  ) {
    curr_row.value.suggestProcessCount = count_remain_count;
  } else if (curr_row.value.materialTypes.includes(MaterilialTypes.PURCHASE)) {
    curr_row.value.suggestPurchaseCount = count_remain_count;
  }

  dialogDetailVisible.value = false;
};
</script>

<template>
  <div>
    <div class="grid grid-cols-4 text-[13px] bg-white p-4 gap-y-4">
      <PreInput v-model="order.name" title="Mrp项目名" :edited="false" />
      <PreInput v-model="order.code" title="订单编码:" :edited="false" />
      <PreInput v-model="order.createTime" title="订单日期:" :edited="false" />
      <PreInput v-model="order.saleOrderCount" title="销售订单数:" :edited="false" />
    </div>
    <div class="h-[1px] bg-blue-400" />

    <PureTableBar :columns="columns" title="MRP明细" @refresh="onSearch">
      <template #buttons>
        <div class="flex align-middle">
          <div class="flex items-center mr-2">
            <span class="text-[14px]">物料属性:</span>
            <el-select
              v-model="materialAtt"
              size="small"
              placeholder="物料属性"
              style="width: 180px"
              @change="changeAttr">
              <el-option label="全部" :value="0" />
              <el-option label="采购属性" :value="1" />
              <el-option label="生产属性" :value="2" />
              <el-option label="配件属性" :value="3" />
            </el-select>
          </div>
        </div>
      </template>
      <template v-slot="{ dynamicColumns }">
        <pure-table
          ref="tableRef"
          :border="true"
          adaptive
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
          <template #billCount="{ row }">
            <div>
              <span class="cursor-pointer select-none" @click="openDetailDialog(row)">{{
                row.list_children.length
              }}</span>
            </div>
          </template>

          <template #suggestProcessCount="{ row }">
            <div>
              <div
                v-if="
                  row.materialTypes.includes(MaterilialTypes.PROCESSSELF) ||
                  row.materialTypes.includes(MaterilialTypes.PROCESSOUT)
                "
                class="cursor-pointer select-none">
                <span>{{ row.suggestProcessCount }}</span>
              </div>
              <span v-else> - </span>
            </div>
          </template>

          <template #suggestPurchaseCount="{ row }">
            <div>
              <div v-if="row.materialTypes.includes(MaterilialTypes.PURCHASE)" class="cursor-pointer select-none">
                <span>{{ row.suggestPurchaseCount }}</span>
              </div>
              <span v-else> - </span>
            </div>
          </template>

          <template #lyCount="{ row }">
            <div>
              <span class="cursor-pointer select-none" @click="openDetailDialog(row)">{{ row.lyCount }}</span>
            </div>
          </template>
        </pure-table>
      </template>
    </PureTableBar>
    <!--    dialog-->
    <el-dialog v-model="dialogDetailVisible" style="padding: 20px" :title="table_title" width="900" :draggable="true">
      <div class="flex items-center">
        <el-table :data="list_children" class="flex-1">
          <el-table-column type="index" label="序号" width="80" />
          <el-table-column property="customerName" label="客户名称" width="220" showOverflowTooltip />
          <el-table-column property="mrpRequireCount" label="需求量" align="center" width="100" />
          <el-table-column property="lyCount" label="领用量" width="150" align="center" />
        </el-table>
        <div>
          <div class="text-center text-[18sp] text-blue-500 font-bold">库存可用量</div>
          <div class="text-center text-[18sp] text-blue-500 font-bold">{{ curr_row.inventoryAvailableCount }}</div>
        </div>
      </div>
      <template #footer>
        <div class="flex justify-center mt-2">
          <el-button @click="dialogDetailVisible = false">取消</el-button>
          <el-button type="primary" @click="onSureLyDialog"> 确定</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped lang="scss">
:deep(.el-table th.el-table__cell) {
  background-color: transparent;
}

:deep(.el-input__prefix) {
  display: none;
}

:deep(.el-input__wrapper) {
  box-shadow: none;
}
</style>
