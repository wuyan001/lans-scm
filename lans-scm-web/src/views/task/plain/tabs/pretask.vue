<script setup lang="ts">
import { useHooks } from "../hooks/pretaskhooks";
import { useDetail } from "@/utils/routerskip";
import { message } from "@/utils/message";
import { ref, h } from "vue";
import { ElMessageBox } from "element-plus";
import { http_get, http_get_array, http_post } from "@/api/system";
import PureTable from "@pureadmin/table";
import { getUrgentLevelStr, OrderExecuteState, UrgentLevel } from "@/utils/Common";

defineOptions({ name: "PlainList" });
const { toDetail } = useDetail();
const {
  list_data,
  columns,
  openAddSkuDialog,
  openAddSkuDialog2,
  columns_level,
  openEditSkuDialog,
  pagination,
  loading,
  onSearch,
  formdata
} = useHooks();

function onSizeChange(val) {
  pagination.pageSize = val;
  onSearch();
}

function onCurrentChange(val) {
  pagination.currentPage = val;
  onSearch();
}
const gotoPage = pretaskId => {
  toDetail({ pretaskId }, "params", "PlainEdit", "/task/plain/edit/:pretaskId", "加工计划单-编辑");
};

const list_select = ref([]);
const handleSelectionChange = val => {
  list_select.value = val;
};
const editSpuTask = () => {
  if (list_select.value.length == 0) {
    return message("请选择一条数据", { type: "warning" });
  } else if (list_select.value.length > 1) {
    return message("只能选择一条数据", { type: "warning" });
  }
  openEditSkuDialog(list_select.value[0]);
};
const deletePretasks = () => {
  if (list_select.value.length == 0) {
    return message("请选择要删除的数据", { type: "warning" });
  }
  //检查已经开始执行的任务
  const list_error = list_select.value.filter(item => item.executeState != OrderExecuteState.NOT);
  if (list_error.length > 0) {
    return message("请勿删除正在执行的任务:" + list_error[0].goodsName, { type: "warning" });
  }
  ElMessageBox.confirm("此操作将永久删除该数据, 是否继续?", "提示", {
    confirmButtonText: "确定",
    cancelButtonText: "取消",
    type: "warning"
  })
    .then(() => {
      http_post(
        "/pretask/deletePreTasks",
        list_select.value.map(item => item.id)
      ).then(res => {
        if (res.code == 200) {
          message("删除成功", { type: "success" });
          onSearch();
        }
      });
    })
    .catch(() => {});
};
const deleteOrder = row => {
  if (row.executeState != OrderExecuteState.NOT) {
    return message("请勿删除正在执行的任务", { type: "warning" });
  }
  //1.如果做了mrp运算,或者部分出库了,就不可以删除了
  ElMessageBox.confirm("确认将删除该数据, 是否继续?", "提示", {
    confirmButtonText: "确定",
    cancelButtonText: "取消",
    type: "warning"
  }).then(() => {
    http_post("/pretask/deletePreTasks", [row.id]).then(res => {
      if (res.code == 200) {
        message("删除成功", { type: "success" });
        onSearch();
      }
    });
  });
};

const getRowClass = ({ row }) => {
  if (!row.list_pretask_bomitems || row.list_pretask_bomitems.length == 0) {
    return "row-no-expand-cover";
  }
};
const combinPretask = () => {
  if (list_select.value.length <= 1) {
    return message("请最少选择两条数据", { type: "warning" });
  }
  //2.---已经选择了的就不能再选择
  const list_exists = list_select.value.filter(item => item.mainId != null);
  if (list_exists.length > 0) {
    return message("请勿重复组合", { type: "warning" });
  }
  //进行弹窗
  ElMessageBox.prompt("请输入组计划名称", "提示", {
    confirmButtonText: "确定",
    cancelButtonText: "取消",
    inputPattern: /\S+/, // 匹配至少一个任意字符（非空）
    inputErrorMessage: "组计划名称属于必填项", // 自定义错误提示
    draggable: true
  }).then(({ value }) => {
    loading.value = true;
    //1.---进行组合
    const pretaskmain = {
      name: value,
      list_pretasks: list_select.value
    };

    http_post("/pretaskmain/addPretaskMain", pretaskmain)
      .then(res => {
        if (res.code == 200) {
          message("组合成功", { type: "success" });
        }
      })
      .finally(() => {
        loading.value = false;
        onSearch();
      });
  });
};
const mrptasks = () => {
  if (list_select.value.length == 0) {
    return message("请选择一条数据", { type: "warning" });
  } else if (list_select.value.length > 1) {
    return message("只能选择一条数据", { type: "warning" });
  }
  const currRow = list_select.value[0];
  //必须是确认了bom的,才可以进行mrp运算
  if (!currRow.bomSureTime) {
    return message("请先确认BOM", { type: "warning" });
  }
  toDetail({ ptmId: -1, ptId: currRow.id }, "params", "MrpDetail", "/task/mrp/mrpdetail/:ptmId/:ptId", "MRP运算");
};
const dialogVisible = ref(false);
const handlerUrgentLevel = () => {
  if (list_select.value.length == 0) {
    return message("请选择一条数据", { type: "warning" });
  }
  dialogVisible.value = true;
};
const setUrgentLevel = urgentLevel => {
  let urgentLevelStr = getUrgentLevelStr(urgentLevel);
  // ElMessageBox.confirm("确认将任务设置为" + urgentLevelStr + "级别吗, 是否继续?", "提示", {
  //   confirmButtonText: "确定",
  //   cancelButtonText: "取消",
  //   type: "warning"
  // }).then(() => {});

  ElMessageBox({
    title: "提示",
    message: h("p", null, [
      h("span", null, "确认将任务设置为"),
      h("span", { style: "color: red" }, urgentLevelStr),
      h("span", null, "吗,是否继续?")
    ])
  }).then(() => {
    // list_select.value.forEach(pretask => {
    //   pretask.urgentLevel = urgentLevel;
    // });
    let url = "/pretask/updateUrgentLevel?urgentLevel=" + urgentLevel;
    let list_pretaskIds = list_select.value.map(item => item.id);
    http_post(url, list_pretaskIds).then(res => {
      if (res.code == 200) {
        dialogVisible.value = false;
        message("设置成功", { type: "success" });
        onSearch();
      }
    });
  });
};

//关联销售订单弹窗
const saleDialogVisible = ref(false);
const loading_sale = ref(false);
const list_sale_orders = ref([]);
const openSaleOrderDialog = (orderSaleIds: string) => {
  saleDialogVisible.value = true;
  loading_sale.value = true;
  list_sale_orders.value = [];
  http_get_array("/sale/getOrdersByIds", { orderSaleIds })
    .then(res => {
      if (res.code == 200) {
        list_sale_orders.value = res.data || [];
      }
    })
    .finally(() => {
      loading_sale.value = false;
    });
};
</script>
<template>
  <div class="container2">
    <div class="header bg-white px-4 py-2">
      <div class="flex items-center justify-between">
        <el-form ref="formRef" inline :model="formdata">
          <el-form-item label="业务时间：" prop="createTime">
            <el-date-picker
              v-model="formdata.createTime"
              type="daterange"
              style="width: 260px"
              size="small"
              :clearable="false"
              range-separator="到"
              format="YYYY-MM-DD"
              value-format="YYYY-MM-DD"
              start-placeholder="起始时间"
              end-placeholder="结束时间" />
          </el-form-item>
          <el-form-item label="执行进度：" prop="executeState">
            <el-select
              v-model="formdata.executeState"
              style="width: 140px"
              size="small"
              :clearable="false"
              :empty-values="[undefined, null]">
              <el-option label="全部" value="" />
              <el-option label="未执行" :value="OrderExecuteState.NOT" />
              <el-option label="执行中" :value="OrderExecuteState.executing" />
              <el-option label="已完成" :value="OrderExecuteState.executed" />
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-button size="small" type="primary" @click="onSearch">查询</el-button>
            <el-button size="small" type="primary" @click="onSearch">重置</el-button>
          </el-form-item>
        </el-form>
      </div>
      <div class="mt-4" style="display: flex; align-items: center">
        <span style="font-size: 12px; margin-right: 12px; color: #a6a1a1"
          >已选:{{ list_select.length }} / {{ list_data.length }}条
        </span>
        <el-button type="primary" plain @click="editSpuTask">编辑</el-button>
        <el-button type="danger" plain @click="deletePretasks">删除</el-button>
        <el-button type="primary" plain @click="combinPretask">组合需求</el-button>
        <el-button type="danger" plain @click="handlerUrgentLevel">紧急程度</el-button>
        <!--        <el-dropdown style="margin-left: 12px; margin-right: 12px">-->
        <!--          <el-button type="danger" plain>紧急程度</el-button>-->
        <!--          <template #dropdown>-->
        <!--            <el-dropdown-menu>-->
        <!--              <el-dropdown-item @click="openAddSkuDialog">普通</el-dropdown-item>-->
        <!--              <el-dropdown-item @click="openAddSkuDialog2">加急</el-dropdown-item>-->
        <!--              <el-dropdown-item @click="openAddSkuDialog2">特急</el-dropdown-item>-->
        <!--            </el-dropdown-menu>-->
        <!--          </template>-->
        <!--        </el-dropdown>-->
        <el-button type="primary" plain @click="mrptasks">MRP运算</el-button>

        <el-button style="margin-left: auto" type="primary" @click="openAddSkuDialog2">新建</el-button>

        <!--        <el-dropdown placement="bottom-end" style="margin-left: auto">-->
        <!--          <el-button type="primary">新建</el-button>-->
        <!--          <template #dropdown>-->
        <!--            <el-dropdown-menu>-->
        <!--              <el-dropdown-item @click="openAddSkuDialog">从spu新建</el-dropdown-item>-->
        <!--              <el-dropdown-item @click="openAddSkuDialog2">从sku新建</el-dropdown-item>-->
        <!--            </el-dropdown-menu>-->
        <!--          </template>-->
        <!--        </el-dropdown>-->
      </div>
    </div>

    <div style="width: 100%">
      <pure-table
        ref="tableRef"
        :data="list_data"
        :columns="columns"
        adaptive
        :border="true"
        align-whole="center"
        size="small"
        :row-class-name="getRowClass"
        :loading="loading"
        row-key="id"
        :pagination="pagination"
        :header-cell-style="{
          background: 'var(--el-fill-color-light)',
          color: 'var(--el-text-color-primary)'
        }"
        @selection-change="handleSelectionChange"
        @page-size-change="onSizeChange"
        @page-current-change="onCurrentChange">
        <template #operation="{ row }">
          <el-button
            v-if="row.orderSaleIds"
            size="small"
            type="primary"
            link
            @click="openSaleOrderDialog(row.orderSaleIds)">
            销售
          </el-button>
          <el-button size="small" type="primary" link @click="deleteOrder(row)">删除</el-button>
        </template>
        <!-- 子部件-->
        <template #expand="{ row }">
          <pure-table
            :data="row.list_pretask_bomitems"
            :border="true"
            size="small"
            row-key="id"
            :columns="columns_level" />
        </template>
      </pure-table>
    </div>

    <el-dialog v-model="saleDialogVisible" title="销售订单" width="40%" draggable>
      <el-table v-loading="loading_sale" :data="list_sale_orders" border max-height="480">
        <el-table-column type="index" label="序号" width="60" align="center" />
        <el-table-column property="customerName" label="客户名称" min-width="220" show-overflow-tooltip />
        <el-table-column property="linkman" label="联系人" width="140" show-overflow-tooltip />
        <el-table-column property="count" label="销售量" width="120" align="center" />
        <el-table-column property="sum" label="订单金额" width="140" align="right" />
      </el-table>
    </el-dialog>

    <el-dialog v-model="dialogVisible" title="紧急程度" width="300">
      <div
        class="hover:bg-blue-300 hover:cursor-pointer active:bg-blue-400 h-[32px] flex justify-center items-center text-[16px]"
        @click="setUrgentLevel(UrgentLevel.normal)">
        1.普通
      </div>
      <div
        class="hover:bg-blue-300 hover:cursor-pointer active:bg-blue-400 h-[32px] flex justify-center items-center text-[16px]"
        @click="setUrgentLevel(UrgentLevel.urgent)">
        2.加急
      </div>
      <div
        class="hover:bg-blue-300 hover:cursor-pointer active:bg-blue-400 h-[32px] flex justify-center items-center text-[16px]"
        @click="setUrgentLevel(UrgentLevel.highurgent)">
        3.特急
      </div>
      <!--      <template #footer>-->
      <!--        <div class="dialog-footer">-->
      <!--          <el-button @click="dialogVisible = false">取消</el-button>-->
      <!--          <el-button type="primary" @click="dialogVisible = false"> 确认 </el-button>-->
      <!--        </div>-->
      <!--      </template>-->
    </el-dialog>
  </div>
</template>

<style scoped lang="scss">
:deep(.el-form-item) {
  margin-bottom: 0;
}
:deep(.el-form-item__label) {
  font-weight: 400;
}
:deep(.el-table__row.row-no-expand-cover .cell .el-table__expand-icon) {
  display: none;
}
</style>
