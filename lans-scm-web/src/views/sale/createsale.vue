<script setup lang="ts">
import { PureTableBar } from "@/components/RePureTableBar";
import { useHook } from "./hooks/createhooks";
import Preinput from "@/components/preinput.vue";
import { useRenderIcon } from "@/components/ReIcon/src/hooks";
import AddFill from "@iconify-icons/ri/add-circle-line";
import { onMounted, ref } from "vue";
import { ElMessageBox } from "element-plus";
import { message } from "@/utils/message";
import { http_get_array, http_post } from "@/api/system";
import dayjs from "dayjs";
import Plus from "@iconify-icons/ep/plus";
import { SaleTypes } from "@/utils/Common";
defineOptions({
  name: "CreateSale"
});
const { loading, columns, columns2, list_data, list_data2, order, openCustomerDialog } = useHook();
onMounted(() => {});
const onAdd = (type: number, saleType: number) => {
  if (type == 1) {
    let obj = { saleType };
    if (saleType == SaleTypes.GIFT) {
      obj.price = "0.0";
    }
    list_data.value.push(obj);
  } else if (type == 2) {
    list_data2.value.push({ saleType, price: "0.0" }); //赠品的价格就是0
  }
};
const remove = (type: number, index: number) => {
  if (type == SaleTypes.CCP || type == SaleTypes.BCP || type == SaleTypes.GIFT) {
    list_data2.value = list_data2.value.filter(item => item.tempPid != list_data.value[index].tempId);
    list_data.value.splice(index, 1);
  } else if (type == SaleTypes.ATTACH) {
    list_data2.value.splice(index, 1);
  }
};
const submit = () => {
  //1.校验数据
  const list_result = list_data.value.filter(item => item.id && item.id > 0);
  if (list_result.length == 0) {
    return message("请选择一条数据", { type: "warning" });
  }
  if (!order.value.customerName) {
    return message("请选择客户名称", { type: "warning" });
  }
  if (!order.value.deliveryDate) {
    return message("请选交付日期", { type: "warning" });
  }
  //2.过滤数据
  //2.价格,数量判断
  let list_error = list_result.filter(item => !item.price || item.price < 0 || !item.order_count);
  if (list_error.length > 0) {
    return message(list_result[0].name + "请填写价格或者数量", { type: "warning" });
  }
  //判断是否有结算客户
  if (!order.value.settleCustomerId) {
    return message("请绑定结算客户", { type: "warning" });
  }

  //3.重复数据进行校验
  const map_id_goods = new Map();
  for (let item of list_result) {
    //saleType也需要一致才可以
    const key = `${item.id}_${item.saleType}`;
    if (map_id_goods.has(key)) {
      return message(item.name + "有重复请校验", { type: "warning" });
    }
    map_id_goods.set(key, item);
  }
  ElMessageBox.confirm("确认创建此销售订单吗, 是否继续?", "提示", {
    confirmButtonText: "确定",
    cancelButtonText: "取消",
    draggable: true,
    type: "warning"
  }).then(() => {
    loading.value = true;
    // order.value.count = list_result.length;
    order.value.list_items_goods = list_result;
    //这里应当是两个集合的合集
    let list_result2 = list_data2.value.filter(item => item.id);
    if (list_data2.value.length > 0) {
      order.value.list_items_goods = list_result.concat(list_result2);
    }
    order.value.countTotal = order.value.list_items_goods.length; //品种数

    http_post("/sale/createSaleOrder", order.value)
      .then(res => {
        if (res.code == 200) {
          message("提交成功", { type: "success" });
          const time = dayjs().format("YYYYMMDDHHmmss");
          const date = dayjs().format("YYYY-MM-DD HH:mm:ss");
          order.value = {
            code: "XSDD" + time,
            createTime: date
          };
          list_data.value = [];
          list_data2.value = []; //两个都复位
        }
      })
      .finally(() => {
        loading.value = false;
      });
  });
};
const disabledBeforeToday = time => {
  const today = new Date();
  today.setHours(0, 0, 0, 0); // 清除时间部分，只比较日期
  return time.getTime() < today.getTime();
};
const curr_attach_temp_pid = ref();
const tableRowClassName = ({ row, rowIndex }) => {
  if (curr_attach_temp_pid.value != null && row.tempPid == curr_attach_temp_pid.value) {
    return "success-row";
  } else {
    return "";
  }
};
const list_customer = ref([]);
const queryCustomerDim = val => {
  http_get_array("/customer/getByNameDimWithSettle", { name: val }).then(res => {
    if (res.code == 200) {
      list_customer.value = res.data;
    }
  });
};
const list_settle_customer = ref([]);
const seletCustomer = customerId => {
  let select_customer = list_customer.value.find(item => item.id == customerId);

  list_settle_customer.value = select_customer.list_settle_customer;
  if (list_settle_customer.value.length > 0) {
    //默认是自己
    let settle_self = list_settle_customer.value.find(item => item.settleCustomerId == select_customer.id);
    if (settle_self) {
      order.value.settleCustomerId = settle_self.settleCustomerId;
      order.value.settleCustomerName = settle_self.settleCustomerName;
    } else {
      order.value.settleCustomerId = list_settle_customer.value[0].settleCustomerId;
      order.value.settleCustomerName = list_settle_customer.value[0].settleCustomerName;
    }
  } else {
    order.value.settleCustomerId = null;
  }
  order.value.customerName = select_customer.name;
  order.value.customerId = select_customer.id;
  order.value.saleToDeptName = select_customer.deptName;
  let detailAddress = "";
  if (select_customer.address && select_customer.address.length > 0) {
    detailAddress = select_customer.address;
    if (select_customer.detailAddress && select_customer.detailAddress.length > 0) {
      detailAddress = detailAddress + "," + select_customer.detailAddress;
    }
  }
  // order.value.customerAddress = select_customer.address + "," + select_customer.detailAddress;
  order.value.customerAddress = detailAddress;
  order.value.linkphone = select_customer.mobile;
  order.value.linkman = select_customer.linkman;
  order.value.saleToDeptId = select_customer.deptId;
};
</script>

<template>
  <div class="bg-white">
    <div class="pl-5 flex items-center pt-[8px]">
      <span class="h-[14px] w-[4px] bg-blue-500 inline-block mr-[4px]" />
      <span class="text-blue-500 font-bold">单据信息</span>
    </div>
    <div class="grid grid-cols-4 text-[13px] ml-[8px] p-4 gap-y-4">
      <Preinput v-model="order.code" :edited="false" title="订单编码:" />
      <Preinput v-model="order.createTime" :edited="false" title="订单日期:" />
      <Preinput v-model="order.sum" :edited="false" title="订单金额:" />
      <!--      <Preinput v-model="order.customerName" title="客户名称:" required @callback="openCustomerDialog" />-->
      <div style="width: 220px; display: flex; flex-wrap: nowrap; overflow: hidden">
        <span style="font-family: monospace; color: red; margin-right: 4px">*</span>
        <span>客户名称:</span>
        <el-select
          v-model="order.customerName"
          filterable
          clearable
          placeholder=""
          remote
          :remote-method="queryCustomerDim"
          size="small"
          style="border-bottom: 2px solid gray; flex: 1; margin-left: 8px"
          @change="seletCustomer">
          <el-option v-for="customer in list_customer" :key="customer.id" :label="customer.name" :value="customer.id" />
        </el-select>
      </div>

      <Preinput v-model="order.linkman" :edited="false" title="联系人:" />
      <Preinput v-model="order.customerAddress" :edited="false" title="客户地址:" />
      <Preinput v-model="order.linkphone" :edited="false" title="客户电话:" />
      <div style="width: 220px; display: flex; flex-wrap: nowrap; overflow: hidden">
        <span style="font-family: monospace; color: red; margin-right: 4px">*</span>
        <span>交付日期:</span>
        <el-date-picker
          v-model="order.deliveryDate"
          style="border-bottom: 2px solid gray; flex: 1; margin-left: 8px"
          :disabled-date="disabledBeforeToday"
          type="date"
          size="small" />
      </div>
      <div style="width: 220px; display: flex; flex-wrap: nowrap; overflow: hidden">
        <span style="font-family: monospace; color: red; margin-right: 4px">*</span>
        <span>结算客户:</span>
        <el-select
          v-model="order.settleCustomerId"
          placeholder=""
          size="small"
          style="border-bottom: 2px solid gray; flex: 1; margin-left: 8px">
          <el-option
            v-for="settle in list_settle_customer"
            :key="settle.id"
            :label="settle.settleCustomerName"
            :value="settle.settleCustomerId" />
        </el-select>
      </div>
      <Preinput v-model="order.ps" title="备注:" :showIcon="false" :width="500" />
    </div>

    <div class="h-[1px] bg-blue-400" />

    <PureTableBar :columns="columns" title="销售列表" @refresh="onSearch">
      <template #title>
        <div class="font-bold">
          <span class="text-blue-500 border-b-blue-500 border-b-2 pb-[4px]">销售列表</span>
          <el-button
            class="ml-[8px]"
            type="primary"
            size="small"
            :icon="useRenderIcon(Plus)"
            @click="onAdd(1, SaleTypes.CCP)">
            增加行
          </el-button>
          <el-button
            class="ml-[8px]"
            type="primary"
            size="small"
            :icon="useRenderIcon(Plus)"
            @click="onAdd(1, SaleTypes.GIFT)">
            赠品
          </el-button>
        </div>
      </template>
      <template #buttons>
        <el-button type="primary" size="small" plain @click="submit">提交</el-button>
      </template>
      <template v-slot="{ size, dynamicColumns }">
        <pure-table
          ref="tableRef"
          :border="true"
          :columns="dynamicColumns"
          style="height: 30vh"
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
          <!--          <template #append>-->
          <!--            <el-button plain class="w-full my-2" :icon="useRenderIcon(AddFill)" @click="onAdd">-->
          <!--              添加一行数据-->
          <!--            </el-button>-->
          <!--          </template>-->
          <template #operation="{ row, index }">
            <el-button plain link size="small" type="primary" @click="remove(1, index)">移除</el-button>
            <el-button plain link size="small" type="success" @click="() => (curr_attach_temp_pid = index)"
              >配件</el-button
            >
            <!--            <el-button plain link size="small" type="success" @click="() => showPeijian(index)">配件</el-button>-->
          </template>
        </pure-table>
      </template>
    </PureTableBar>
    <div class="bg-white mt-[8px] p-4">
      <div class="font-bold pb-4">
        <span class="text-blue-500 border-b-blue-500 border-b-2 pb-[4px]">配件列表</span>
        <!--        <el-button class="ml-[8px]" type="primary" size="small" :icon="useRenderIcon(Plus)" @click="onAdd(2)">-->
        <!--          新增行-->
        <!--        </el-button>-->
      </div>
      <pure-table
        ref="tableRef"
        :border="true"
        adaptive
        style="height: 40vh; width: 100%"
        :columns="columns2"
        showOverflowTooltip
        align-whole="center"
        :loading="loading"
        :row-class-name="tableRowClassName"
        row-key="id"
        size="small"
        :data="list_data2"
        :header-cell-style="{
          background: 'var(--el-table-row-hover-bg-color)',
          color: 'var(--el-text-color-primary)'
        }">
        <!--        <template #operation="{ _, index }">-->
        <!--          <el-button plain link size="small" type="primary" @click="remove(2, index)">移除</el-button>-->
        <!--        </template>-->
      </pure-table>
    </div>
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
:deep(.el-input__prefix) {
  display: none;
}
:deep(.el-input__wrapper) {
  box-shadow: none;
  font-size: 13px !important;
}
:deep(.el-input__inner) {
  color: black !important;
  box-shadow: none !important;
}
:deep(.el-table td.el-table__cell div) {
  box-shadow: none;
}
:deep(.el-table) {
  --el-table-row-hover-bg-color: transparent !important;
}
:deep(.el-popper) {
  display: none;
}
:deep(.el-table .success-row) {
  --el-table-tr-bg-color: var(--el-color-success-light-9);
}
:deep(.el-cascader:not(.is-disabled):hover .el-input__wrapper) {
  box-shadow: none;
}
:deep(.el-select__wrapper.is-hovering:not(.is-focused)) {
  box-shadow: none;
}
</style>
