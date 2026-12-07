<script setup lang="ts">
import { PureTableBar } from "@/components/RePureTableBar";
import { onMounted, ref, h } from "vue";
import { http_get, http_post } from "@/api/system";
import { useHook } from "./hooks/outhooks";
import PureTable from "@pureadmin/table";
import { Search } from "@element-plus/icons-vue";
import PreInput from "@/components/preinput.vue";
import { message } from "@/utils/message";
import { ElCheckbox, ElMessageBox } from "element-plus";
import { MaterilialTypes } from "@/utils/Common";

defineOptions({
  name: "SaleOutDetail"
});

const { list_data, list_data_all, loading, columns, order, onSearch, openSerailDialog2 } = useHook();

const materialAtt = ref(0);
const changeAttr = val => {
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
const curr_row = ref();
const table_title = ref("");
const openDetailDialog = row => {
  row.list_children.forEach(item => {
    item.temp_outCount = item.suggestInvOutCount;
  });
  curr_row.value = row;
  table_title.value = row.goodsName + "(库存可用量: " + row.inventoryCount + ")";
  dialogDetailVisible.value = true;
  list_children.value = row.list_children;
};

const onSureOutDialog = () => {
  //进行校验数据
  const list_children = curr_row.value.list_children;
  //出库量 不能大于需求量
  let list_error1 = list_children.filter(item => item.temp_outCount > item.noOutCount);
  if (list_error1.length > 0) {
    return message(list_error1[0].customerName + ":出库量不能大于待出库量", { type: "warning" });
  }
  //2.所有数据的出库量 加起来  不能大于 curr_row中的库存可用量
  const total_count_out = list_children.reduce((pre, curr) => {
    pre += curr.temp_outCount;
    return pre;
  }, 0);
  if (total_count_out > curr_row.value.inventoryAvailableCount) {
    return message("累计出库量超出了总的可用量", { type: "warning" });
  }

  //序列号检查---建议出库量是0---但是序列号是之前输入的2个---进行校验
  if (curr_row.value.sn) {
    let list_children = curr_row.value.list_children;
    for (let item of list_children) {
      if (item.temp_outCount != (item.list_serial_product_ids?.length || 0)) {
        return message(item.customerName + ":序列号数量与需求量不一致,请检查", { type: "warning" });
      }
    }
  }

  //通过校验---那么详单进行赋值
  list_children.forEach(item => {
    item.suggestInvOutCount = item.temp_outCount;
  });
  curr_row.value.suggestInvOutCount = total_count_out;
  dialogDetailVisible.value = false;
};

const openSerailDialog = row => {
  openSerailDialog2(curr_row.value, row);
};

const list_select = ref([]);
const handleSelectionChange = val => {
  list_select.value = val;
};
const closed = ref(false);
const dialogVisibleClosed = ref(false);
const openOutOrderDialog = () => {
  if (list_select.value.length == 0) {
    return message("请选择一条数据", { type: "warning" });
  }
  //此处选择的货品必须都是有出库量的
  let list_error = list_select.value.filter(item => item.suggestInvOutCount == 0);

  if (list_error.length > 0) {
    return message(list_error[0].goodsName + "出库量为0,无需选择", { type: "warning" });
  }
  //此处出库必须得是有库存的---选了库存的
  let list_error_inventory = list_select.value.filter(item => !item.inventoryId);
  if (list_error_inventory.length > 0) {
    return message(list_error_inventory[0].goodsName + "没有库存", { type: "warning" });
  }

  //序列号进行校验
  //c.序列产品检查----查看是否选上了序列号
  let list_sn = list_select.value.filter(item => item.sn);
  for (let item of list_sn) {
    let list_children = item.list_children;
    //需要再次校验---parent中的建议出库的数量---在内部是否真的绑定了对应数量的序列号
    let list_all_serial_product_ids = list_children
      .filter(item2 => item2.list_serial_product_ids)
      .flatMap(item2 => item2.list_serial_product_ids);
    if (list_all_serial_product_ids.length != item.suggestInvOutCount) {
      return message(item.goodsName + "序列产品检查---查看是否选上了序列号", { type: "warning" });
    }
  }
  dialogVisibleClosed.value = true;

  //进行弹窗
  // ElMessageBox.prompt("请输入出库项名称", "提示", {
  // ElMessageBox.confirm("确定生成出库项吗", "提示", {
  //   confirmButtonText: "确定",
  //   cancelButtonText: "取消",
  //   // inputPattern: /\S+/, // 匹配至少一个任意字符（非空）
  //   // inputErrorMessage: "出库项名称属于必填项", // 自定义错误提示
  //   draggable: true
  // }).then(({ value }) => {
  //   loading.value = true;
  //   //转出内部的具体详单
  //   let list_details = list_select.value.flatMap(item => item.list_children);
  //
  //   // http_post("/sale/mrp/generateInvOutOrder", list_select.value)
  //   http_post("/sale/mrp/generateInvOutOrder", list_details)
  //     .then(res => {
  //       if (res.code == 200) {
  //         onSearch();
  //       }
  //     })
  //     .finally(() => {
  //       loading.value = false;
  //     });
  // });
  // ElMessageBox({
  //   title: "提示",
  //   // 用函数形式返回 VNode，才能让 checkbox 响应式更新
  //   message: () => [
  //     h("div", { style: "margin-bottom: 12px" }, "确定生成出库项吗"),
  //     h(
  //       ElCheckbox,
  //       {
  //         modelValue: closed.value,
  //         "onUpdate:modelValue": v => (closed.value = v)
  //       },
  //       () => "同时关闭此订单"
  //     )
  //   ],
  //   confirmButtonText: "确定",
  //   cancelButtonText: "取消",
  //   draggable: true,
  //   showCancelButton: true
  // })
  //   .then(() => {
  //     const needClose = closed.value; // 读取 checkbox 的值
  //     loading.value = true;
  //
  //     const list_details = list_select.value.flatMap(item => item.list_children);
  //
  //     // 把是否关闭订单的标识一起传给后端，按你实际接口字段调整
  //     http_post("/sale/mrp/generateInvOutOrder", list_details, { closeOrder: needClose })
  //       .then(res => {
  //         if (res.code == 200) {
  //           onSearch();
  //         }
  //       })
  //       .finally(() => {
  //         loading.value = false;
  //       });
  //   })
  //   .catch(() => {
  //     // 用户点取消，无需处理
  //   });
};
const submitOrder = () => {
  loading.value = true;
  //转出内部的具体详单
  let list_details = list_select.value.flatMap(item => item.list_children);
  http_post("/sale/mrp/generateInvOutOrder?lineClosed=" + closed.value, list_details)
    .then(res => {
      if (res.code == 200) {
        onSearch();
      } else {
        message(res.msg, { type: "error" });
      }
    })
    .finally(() => {
      loading.value = false;
      dialogVisibleClosed.value = false;
    });
};
</script>

<template>
  <div>
    <div class="grid grid-cols-4 text-[13px] bg-white p-4 gap-y-4">
      <div>订单日期：{{ order.dbilldate }}</div>
      <div>订单编码：{{ order.code }}</div>

      <PreInput v-model="order.operatorName" title="联系人" />
      <PreInput v-model="order.operatorPhone" title="联系电话" />
    </div>
    <div class="h-[1px] bg-blue-400" />

    <PureTableBar :columns="columns" title="销售列表" @refresh="onSearch">
      <template #buttons>
        <div class="flex align-middle">
          <!--          过滤-->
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

          <el-button type="primary" size="small" plain @click="openOutOrderDialog"> 生成出库单</el-button>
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
          }"
          @selection-change="handleSelectionChange">
          <template #billCount="{ row }">
            <div>
              <span class="cursor-pointer select-none" @click="openDetailDialog(row)">{{
                row.list_children.length
              }}</span>
            </div>
          </template>

          <template #suggestInvOutCount="{ row }">
            <span class="cursor-pointer select-none" @click="openDetailDialog(row)">{{ row.suggestInvOutCount }}</span>
            <!--            <el-input-number-->
            <!--              v-model="row.suggestInvOutCount"-->
            <!--              :min="1"-->
            <!--              :controls="false"-->
            <!--              size="small"-->
            <!--              autocomplete="off" />-->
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
          <el-table-column property="noOutCount" label="待出库量" align="center" width="100" />
          <el-table-column property="temp_outCount" label="出库量" width="150" align="center">
            <template #default="{ row }">
              <el-input-number v-model="row.temp_outCount" size="small" :controls="false" :min="0" />
            </template>
          </el-table-column>
          <el-table-column v-if="curr_row.sn" label="序列号" align="center" width="100">
            <template #default="{ row }">
              <el-button type="primary" size="small" plain link @click="openSerailDialog(row)"> 查看 </el-button>
            </template>
          </el-table-column>
        </el-table>
        <div>
          <div class="text-center text-[18sp] text-blue-500 font-bold">库存可用量</div>
          <div class="text-center text-[18sp] text-blue-500 font-bold">{{ curr_row.inventoryAvailableCount }}</div>
        </div>
      </div>
      <template #footer>
        <div class="flex justify-center mt-2">
          <el-button @click="dialogDetailVisible = false">取消</el-button>
          <el-button type="primary" @click="onSureOutDialog"> 确定</el-button>
        </div>
      </template>
    </el-dialog>

    <el-dialog v-model="dialogVisibleClosed" title="提示" width="500">
      <div>确认生成出库单？</div>
      <div class="flex justify-end mr-6">
        <el-checkbox v-model="closed" label="关闭订单行" />
      </div>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="dialogVisibleClosed = false">取消</el-button>
          <el-button type="primary" @click="submitOrder"> 确定 </el-button>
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
