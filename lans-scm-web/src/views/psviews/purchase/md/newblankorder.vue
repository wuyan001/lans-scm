<script setup lang="ts">
import { PureTableBar } from "@/components/RePureTableBar";
import { useHook } from "./hooks/blankhooks";
import Preinput from "@/components/preinput.vue";
import { useRenderIcon } from "@/components/ReIcon/src/hooks";
import AddFill from "@iconify-icons/ri/add-circle-line";
import { onMounted, ref } from "vue";
import { ElMessageBox } from "element-plus";
import { message } from "@/utils/message";
import { http_get_array, http_post } from "@/api/system";
import dayjs from "dayjs";
defineOptions({
  name: "NewBlankOrder"
});
const { loading, columns, list_data, order, openSupplierDialog } = useHook();
onMounted(() => {
  for (let i = 0; i < 18; i++) {
    list_data.value.push({});
  }
});
const onAdd = () => {
  list_data.value.push({});
};
const remove = index => {
  list_data.value.splice(index, 1);
};
const submit = () => {
  //1.校验数据
  const list_result = list_data.value.filter(item => item.id && item.id > 0);
  if (list_result.length == 0) {
    return message("请选择一条数据", { type: "warning" });
  }
  if (!order.value.supplierName) {
    return message("请选择供应商", { type: "warning" });
  }
  if (!order.value.plainTime) {
    return message("请选到货日期", { type: "warning" });
  }
  //2.过滤数据
  //2.价格,数量判断
  let list_error = list_result.filter(item => !item.price || item.price <= 0 || !item.order_count);
  if (list_error.length > 0) {
    return message(list_error[0].name + "请填写价格或者数量", { type: "warning" });
  }
  //3.重复数据进行校验
  const map_id_goods = new Map();
  for (let item of list_result) {
    if (map_id_goods.has(item.id)) {
      return message(item.name + "有重复请校验", { type: "warning" });
    }
    map_id_goods.set(item.id, item);
  }
  // // ElMessageBox.prompt("请输入采购申请单名称", "提示", {
  // ElMessageBox.confirm("确定生成采购订单吗", "提示", {
  //   confirmButtonText: "确定",
  //   cancelButtonText: "取消",
  //   // inputPattern: /\S+/, // 匹配至少一个任意字符（非空）
  //   // inputErrorMessage: "采购申请单名称属于必填项", // 自定义错误提示
  //   draggable: true
  // }).then(({ value }) => {
  //   loading.value = true;
  //   order.value.count = list_result.length;
  //   // order.value.fromProductName = value;
  //   order.value.list_items_goods = list_result;
  //   http_post("/sale/createPurchaseOrderByGoods", order.value)
  //     // http_post("/sale/createPurchaseOrderByGoods", list_result)
  //     .then(res => {
  //       if (res.code == 200) {
  //         message("提交成功", { type: "success" });
  //         const time = dayjs().format("YYYYMMDDHHmmss");
  //         const date = dayjs().format("YYYY-MM-DD HH:mm:ss");
  //         order.value = {
  //           code: "CGDD" + time,
  //           createTime: date
  //         };
  //         list_data.value = [];
  //         for (let i = 0; i < 18; i++) {
  //           list_data.value.push({});
  //         }
  //       }
  //     })
  //     .finally(() => {
  //       loading.value = false;
  //     });
  // });
  order.value.count = list_result.length;
  order.value.list_items_goods = list_result;
  let syncGoodsPrice = false;
  ElMessageBox.confirm("提交采购订单,需要同步合同价格吗?", "提示", {
    confirmButtonText: "需要",
    cancelButtonText: "不需要",
    showClose: true,
    distinguishCancelAndClose: true,
    draggable: true
  })
    .then(({ value }) => {
      syncGoodsPrice = true;
      createZbPurchaseOrderByGoods(syncGoodsPrice);
    })
    .catch(action => {
      if (action === "cancel") {
        syncGoodsPrice = false;
        createZbPurchaseOrderByGoods(syncGoodsPrice);
      }
    });
  // .finally(() => {
  // loading.value = true;
  // order.value.count = list_result.length;
  // order.value.list_items_goods = list_result;
  // http_post("/sale/createZbPurchaseOrderByGoods?syncGoodsPrice=" + syncGoodsPrice, order.value)
  //   .then(res => {
  //     if (res.code == 200) {
  //       message("提交成功", { type: "success" });
  //       const time = dayjs().format("YYYYMMDDHHmmss");
  //       const date = dayjs().format("YYYY-MM-DD HH:mm:ss");
  //       order.value = {
  //         code: "CGDD" + time,
  //         createTime: date
  //       };
  //       list_data.value = [];
  //       for (let i = 0; i < 18; i++) {
  //         list_data.value.push({});
  //       }
  //     }
  //   })
  //   .finally(() => {
  //     loading.value = false;
  //   });
  // });
};
const createZbPurchaseOrderByGoods = syncGoodsPrice => {
  loading.value = true;

  http_post("/sale/createZbPurchaseOrderByGoods?syncGoodsPrice=" + syncGoodsPrice, order.value)
    .then(res => {
      if (res.code == 200) {
        message("提交成功", { type: "success" });
        const time = dayjs().format("YYYYMMDDHHmmss");
        const date = dayjs().format("YYYY-MM-DD HH:mm:ss");
        order.value = {
          code: "CGDD" + time,
          createTime: date
        };
        list_data.value = [];
        for (let i = 0; i < 18; i++) {
          list_data.value.push({});
        }
      }
    })
    .finally(() => {
      loading.value = false;
    });
};
const disabledBeforeToday = time => {
  const today = new Date();
  today.setHours(0, 0, 0, 0); // 清除时间部分，只比较日期
  return time.getTime() < today.getTime();
};
const list_suppliers = ref([]);
const queryZbSupplierDim = val => {
  http_get_array("/supplier/listBySupplierNameDim_pszx", { supplierName: val }).then(res => {
    if (res.code == 200) {
      list_suppliers.value = res.data;
    }
  });
};
const seletSupplier = supplierId => {
  const supplier = list_suppliers.value.find(item => item.id == supplierId);
  order.value.supplierId = supplier.id;
  order.value.supplierName = supplier.supplierName;
};
</script>

<template>
  <div>
    <div class="grid grid-cols-3 text-[13px] bg-white p-4 gap-y-4">
      <Preinput v-model="order.code" :edited="false" title="订单编码:" />
      <Preinput v-model="order.sum" :edited="false" title="订单金额:" />
      <!--      <Preinput v-model="order.supplierName" title="供应商名称:" required @callback="openSupplierDialog" />-->
      <div style="width: 220px; display: flex; flex-wrap: nowrap; overflow: hidden">
        <span style="font-family: monospace; color: red; margin-right: 4px">*</span>
        <span>供应商名称:</span>
        <el-select
          v-model="order.supplierName"
          filterable
          clearable
          placeholder=""
          remote
          :remote-method="queryZbSupplierDim"
          size="small"
          style="border-bottom: 2px solid gray; flex: 1; margin-left: 8px"
          @change="seletSupplier">
          <el-option
            v-for="supplier in list_suppliers"
            :key="supplier.id"
            :label="supplier.supplierName"
            :value="supplier.id" />
        </el-select>
      </div>

      <Preinput v-model="order.linkman" :edited="false" title="联系人:" />

      <Preinput v-model="order.linkphone" :edited="false" title="供应商电话:" />

      <div style="width: 220px; display: flex; flex-wrap: nowrap; overflow: hidden">
        <span style="font-family: monospace; color: red; margin-right: 4px">*</span>
        <span>到货日期:</span>
        <el-date-picker
          v-model="order.plainTime"
          :disabled-date="disabledBeforeToday"
          style="border-bottom: 2px solid gray; flex: 1; margin-left: 8px"
          type="date"
          size="small" />
      </div>
      <Preinput v-model="order.ps" title="备注:" :showIcon="false" :width="500" />
    </div>

    <div class="h-[1px] bg-blue-400" />

    <PureTableBar :columns="columns" title="采购列表" @refresh="onSearch">
      <template #buttons>
        <el-button type="primary" size="small" plain @click="submit">提交</el-button>
      </template>
      <template v-slot="{ size, dynamicColumns }">
        <pure-table
          ref="tableRef"
          :border="true"
          adaptive
          :columns="dynamicColumns"
          showOverflowTooltip
          align-whole="center"
          :loading="loading"
          row-key="id"
          size="small"
          :data="list_data"
          :header-cell-style="{
            background: 'var(--el-table-row-hover-bg-color)',
            color: 'var(--el-text-color-primary)'
          }">
          <template #append>
            <el-button plain class="w-full my-2" :icon="useRenderIcon(AddFill)" @click="onAdd">
              添加一行数据
            </el-button>
          </template>
          <template #operation="{ _, index }">
            <el-button plain link size="small" type="primary" @click="remove(index)">移除</el-button>
          </template>
        </pure-table>
      </template>
    </PureTableBar>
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
  font-size: 13px !important;
}
:deep(.el-input__inner) {
  color: black !important;
}
:deep(.el-table td.el-table__cell div) {
  box-shadow: none;
}
:deep(.el-table) {
  --el-table-row-hover-bg-color: transparent !important;
}
:deep(.el-select__wrapper.is-hovering:not(.is-focused)) {
  box-shadow: none;
}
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
</style>
