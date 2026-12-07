<script setup lang="ts">
import { PureTableBar } from "@/components/RePureTableBar";
import { onMounted, ref } from "vue";
import { http_get, http_post } from "@/api/system";
import { useHook } from "./mrp1hooks";
import PureTable from "@pureadmin/table";
import { Search } from "@element-plus/icons-vue";
import PreInput from "@/components/preinput.vue";
import { ArrowDown } from "@element-plus/icons-vue";
import { message } from "@/utils/message";
import { ElMessageBox } from "element-plus";
import { MaterilialTypes } from "@/utils/Common";

defineOptions({
  name: "CreateMrp"
});

const { list_data, list_data_all, loading, columns, order, onSearch, getMrpBySaleOutItems, list_select_sale_ids } =
  useHook();

// const openOutOrderDialog = () => {
//   if (list_select.value.length == 0) {
//     return message("请选择一条数据", { type: "warning" });
//   }
//   //此处选择的货品必须都是有出库量的
//   let list_error = list_select.value.filter(item => item.currInvOutCount == 0);
//
//   if (list_error.length > 0) {
//     return message(list_error[0].goodsName + "没有可出库的库存", { type: "warning" });
//   }
//   //此处出库必须得是有库存的---选了库存的
//   let list_error_inventory = list_select.value.filter(item => !item.inventoryId);
//   if (list_error_inventory.length > 0) {
//     return message(list_error_inventory[0].goodsName + "没有库存", { type: "warning" });
//   }
//
//   //序列号进行校验
//   //c.序列产品检查----查看是否选上了序列号
//   let list_sn = list_select.value.filter(item => item.sn);
//   for (let item of list_sn) {
//     //校验他的序列号是否满足了
//     if (!item.list_serial_product_ids || item.list_serial_product_ids.length != item.currInvOutCount) {
//       return message(item.goodsName + "请选择序列号", { type: "warning" });
//     }
//   }
//
//   //进行弹窗
//   // ElMessageBox.prompt("请输入出库项名称", "提示", {
//   ElMessageBox.confirm("确定生成出库项吗", "提示", {
//     confirmButtonText: "确定",
//     cancelButtonText: "取消",
//     // inputPattern: /\S+/, // 匹配至少一个任意字符（非空）
//     // inputErrorMessage: "出库项名称属于必填项", // 自定义错误提示
//     draggable: true
//   }).then(({ value }) => {
//     loading.value = true;
//     // order.value.name = value;
//     // order.value.list_items_sale = list_select.value;
//     // http_post("/sale/mrp/generateInvOutOrder", order.value)
//     http_post("/sale/mrp/generateInvOutOrder", list_select.value)
//       .then(res => {
//         if (res.code == 200) {
//           // getMrpBySaleOutItems(list_data.value)
//           getMrpBySaleOutItems(list_select_sale_ids.value)
//             .then(data => {
//               list_data.value = data;
//             })
//             .catch(err => {
//               message(err, { type: "error" });
//             });
//         }
//       })
//       .finally(() => {
//         loading.value = false;
//       });
//   });
// };

const openCreateMrpDialog = () => {
  //校验数据是否正确----领用量+生产量/采购量必须得大于需求量
  const list_error = list_data.value.filter(
    item => item.suggestProcessCount + item.suggestPurchaseCount < item.nowCount
  );
  if (list_error.length > 0) {
    return message(list_error[0].goodsName + "需求量必须大于等于领用量+生产量/采购量", { type: "warning" });
  }
  //进行提交
  // ElMessageBox.prompt("请输入MRP名称", "提示", {
  ElMessageBox.confirm("确定生成MRP项目吗", "提示", {
    confirmButtonText: "确定",
    cancelButtonText: "取消",
    inputPattern: /\S+/, // 匹配至少一个任意字符（非空）
    // inputErrorMessage: "MRP名称属于必填项", // 自定义错误提示
    draggable: true
    // }).then(({ value }) => {
  }).then(() => {
    // http_post("/sale/mrp/generateMrpOrder?projectName=" + value, list_data.value)
    http_post("/sale/mrp/generateMrpOrder?projectName=" + "", list_data.value)
      .then(res => {
        if (res.code == 200) {
          message("Mrp生成成功", { type: "success" });
          //返回上个页面
          window.history.back();
        }
      })
      .finally(() => {
        loading.value = false;
      });
  });
};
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
const dialogLyVisible = ref(false);
const list_children = ref([]);
const table_title = ref("");
const curr_row = ref();

const openLyCountDialog = row => {
  row.list_children.forEach(item => {
    item.temp_lyCount = item.lyCount;
  });
  curr_row.value = row;
  table_title.value = row.goodsName + "(库存可用量: " + row.inventoryCount + ")";
  dialogLyVisible.value = true;
  list_children.value = row.list_children;
};
const onSureLyDialog = () => {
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

  dialogLyVisible.value = false;
};
</script>

<template>
  <div>
    <div class="grid grid-cols-4 text-[13px] bg-white p-4 gap-y-4">
      <div>订单日期：{{ order.dbilldate }}</div>
      <div>订单编码：{{ order.code }}</div>
      <!--      <div>客户名称：{{ order.customerName }}</div>-->
      <!--      <div>订单金额：{{ order.customerName }}</div>-->
      <!--      <div>仓库：{{ order.saleToDeptName }}</div>-->
      <!--      <div>品种数量：{{ order.count }}</div>-->

      <PreInput v-model="order.operatorName" title="联系人" />
      <PreInput v-model="order.operatorPhone" title="联系电话" />
    </div>
    <div class="h-[1px] bg-blue-400" />

    <!--    <PureTableBar :columns="columns" title="销售列表" @refresh="getMrpBySaleOutItems(list_data)">-->
    <PureTableBar :columns="columns" title="销售列表" @refresh="getMrpBySaleOutItems(list_select_sale_ids)">
      <template #buttons>
        <div class="flex align-middle">
          <!--          <el-dropdown>-->
          <!--            <span class="text-blue-500 flex items-center mr-8">选单</span>-->
          <!--            <template #dropdown>-->
          <!--              <el-dropdown-menu>-->
          <!--                <el-dropdown-item @click="openSaleOrderDialog">销售单</el-dropdown-item>-->
          <!--                <el-dropdown-item>销售单</el-dropdown-item>-->
          <!--                <el-dropdown-item>销售单</el-dropdown-item>-->
          <!--                <el-dropdown-item>销售单</el-dropdown-item>-->
          <!--              </el-dropdown-menu>-->
          <!--            </template>-->
          <!--          </el-dropdown>-->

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

          <!--          <el-button type="primary" size="small" plain @click="openOutOrderDialog"> 生成出库单</el-button>-->
          <el-button type="primary" size="small" plain @click="openCreateMrpDialog"> MRP生成</el-button>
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
              <span class="cursor-pointer select-none" @click="openLyCountDialog(row)">{{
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
                <el-input-number
                  v-model="row.suggestProcessCount"
                  :min="0"
                  :controls="false"
                  size="small"
                  autocomplete="off" />
              </div>
              <span v-else> - </span>
            </div>
          </template>

          <template #suggestPurchaseCount="{ row }">
            <div>
              <div v-if="row.materialTypes.includes(MaterilialTypes.PURCHASE)" class="cursor-pointer select-none">
                <el-input-number
                  v-model="row.suggestPurchaseCount"
                  :min="0"
                  :controls="false"
                  size="small"
                  autocomplete="off" />
              </div>
              <span v-else> - </span>
            </div>
          </template>

          <template #lyCount="{ row }">
            <div>
              <span class="cursor-pointer select-none" @click="openLyCountDialog(row)">{{ row.lyCount }}</span>
            </div>
          </template>
        </pure-table>
      </template>
    </PureTableBar>
    <!--    dialog-->
    <el-dialog v-model="dialogLyVisible" style="padding: 20px" :title="table_title" width="900" :draggable="true">
      <div class="flex items-center">
        <el-table :data="list_children" class="flex-1">
          <el-table-column type="index" label="序号" width="80" />
          <el-table-column property="customerName" label="客户名称" width="220" showOverflowTooltip />
          <el-table-column property="noOutCount" label="需求量" align="center" width="100" />
          <el-table-column property="temp_lyCount" label="领用量" width="150" align="center">
            <template #default="{ row }">
              <el-input-number v-model="row.temp_lyCount" size="small" :controls="false" :min="0" />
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
          <el-button @click="dialogLyVisible = false">取消</el-button>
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
