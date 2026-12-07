<script setup lang="ts">
import { onBeforeMount, onUnmounted, reactive, ref } from "vue";
import dayjs from "dayjs";
import { useHooks } from "./hooks/hooks";
import PureTable from "@pureadmin/table";
import { http_get_array, http_post } from "@/api/system";
import { message } from "@/utils/message";
import { ElMessageBox } from "element-plus";
import { useDetail } from "@/utils/routerskip";

defineOptions({
  name: "ProcessList"
});
const { toDetail } = useDetail();
const selectionMap = new Map<number, any[]>();
const {
  loading,
  list_data,
  columns,
  columns_level,
  list_all_select,
  openDispatchOperatorDialog,
  pagination,
  formdata,
  onSearch
} = useHooks();
const handleSelectionChange = (selection, rowId) => {
  //1. 不能跨级选择---选择了的话
  if (selection.length == 0) {
    //移除
    selectionMap.delete(rowId);
  } else {
    selectionMap.set(rowId, selection);
  }
  list_all_select.value = Array.from(selectionMap.values()).flat();
};

function onSizeChange(val) {
  pagination.pageSize = val;
  onSearch();
}

function onCurrentChange(val) {
  pagination.currentPage = val;
  onSearch();
}

const tableRef = ref();
const dispathOperator = () => {
  if (list_all_select.value.length == 0) {
    return message("请选择一条数据", { type: "warning" });
  }
  //2.已经派了工的--并且已经有报工,不能再派工
  let list_error = list_all_select.value.filter(item => item.workerUid && item.producedCount > 0);
  if (list_error.length > 0) {
    return message("工单:" + list_error[0].goodsName + "已有报工,不可重新指定!", { type: "warning" });
  }

  openDispatchOperatorDialog();
};
const pushTask = () => {
  if (list_all_select.value.length == 0) {
    return message("请选择一条数据", { type: "warning" });
  }
  //2.必须指派了人员才可以
  let list_error = list_all_select.value.filter(item => !item.workerUid);
  if (list_error.length > 0) {
    return message("工单:" + list_error[0].goodsName + "不可下发:未指派操作人员", { type: "warning" });
  }
  //3.已经下推的不能再下推---就是不能再选择了
  let list_error2 = list_all_select.value.filter(item => item.pushDownTime);
  if (list_error2.length > 0) {
    return message("工单:" + list_error2[0].goodsName + "已下推,不可重复下推", { type: "warning" });
  }
  ElMessageBox.confirm("确认任务下发吗, 是否继续?", "提示", {
    confirmButtonText: "确定",
    cancelButtonText: "取消",
    draggable: true,
    type: "warning"
  }).then(() => {
    //4.更改数量
    //5.可以下推工单了
    //给task绑定userId与加工车间
    http_post("/task/pushDownTasks", list_all_select.value)
      .then(res => {
        if (res.code == 200) {
          message("任务下推成功", { type: "success" });
          onSearch();
        }
      })
      .catch(error => {
        message(error.message, { type: "error" });
      });
  });
};
const gotoPagePick = () => {
  if (list_all_select.value.length == 0) {
    // if (list_all_select.value.length != 1) {
    return message("请选择一条数据", { type: "warning" });
  }
  //2.已经领料的不能再领料
  let list_error = list_all_select.value.filter(item => item.pickedCount >= item.taskCount && item.pickedCount != 0); //全部领用的话--那么两个都是0是相等的
  if (list_error.length > 0) {
    return message("工单:" + list_error[0].goodsName + "已领料,不可重复领料", { type: "warning" });
  }
  //3.必须是派工后,才可以进行领料
  let list_error_worker = list_all_select.value.filter(item => !item.workerUid);
  if (list_error_worker.length > 0) {
    return message("工单:" + list_error_worker[0].code + "未指派操作人员,不可进行领料", { type: "warning" });
  }

  const list_tids = list_all_select.value.map(item => item.id);
  toDetail({ tids: list_tids }, "params", "ScPickList", "/task/pick/picklist2/:tids", "领料单");
};

const gotoPageRk = () => {
  if (list_all_select.value.length == 0) {
    return message("请选择一条数据", { type: "warning" });
  }
  //2.没有可入库单--不能进行入库
  console.log(list_all_select.value);
  let list_error = list_all_select.value.filter(item => !item.canInboundCount && item.canInboundCount <= 0);
  if (list_error.length > 0) {
    return message("工单:" + list_error[0].goodsName + "没有可入库数量", { type: "warning" });
  }
  const list_tids = list_all_select.value.map(item => item.id);
  toDetail({ tids: list_tids }, "params", "RkListEdit", "/task/rk/rklistedit/:tids", "入库单");
};
const list_expand_ids = ref([]);
const handlerExpandHange = (row, expandedRows) => {
  list_expand_ids.value = expandedRows.map(item => item.id);

  // console.log(row);
  // console.log(expandedRows);
  // console.log(list_expand_ids.value);
};
onBeforeMount(() => {
  let ids = sessionStorage.getItem("list_expand_ids");
  if (ids && ids.length > 0) {
    list_expand_ids.value = ids.split(",");
  }
});
onUnmounted(() => {
  //存起来
  if (list_expand_ids.value.length > 0) {
    let ids = list_expand_ids.value.join(",");
    sessionStorage.setItem("list_expand_ids", ids);
  } else {
    sessionStorage.setItem("list_expand_ids", "");
  }
});

const dialogTableVisible = ref(false);
const list_serialCode = ref([]);
const loading_serial = ref(false);
const querySerialCode = async row => {
  dialogTableVisible.value = true;
  loading_serial.value = true;
  const { data } = await http_get_array("/scrk/getSerialCodeByTid", { tid: row.id });
  list_serialCode.value = data;
  loading_serial.value = false;
};
const formRef = ref();
const resetForm = formRef => {
  if (!formRef) return;
  formRef.resetFields();
  pagination.currentPage = 1;
  onSearch();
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
          <el-form-item>
            <el-button size="small" type="primary" @click="onSearch">查询</el-button>
            <el-button size="small" type="primary" @click="resetForm(formRef)">重置</el-button>
          </el-form-item>
        </el-form>
      </div>
      <div class="mt-4" style="display: flex; align-items: center">
        <span style="font-size: 12px; margin-right: 12px; color: #a6a1a1">已选:{{ list_all_select.length }}条 </span>
        <el-button type="primary" plain @click="dispathOperator">派工</el-button>
        <el-button type="primary" plain @click="gotoPagePick">领料</el-button>
        <el-button type="primary" plain @click="pushTask">下推</el-button>
        <el-button type="primary" plain @click="gotoPageRk">生产入库</el-button>
      </div>
    </div>

    <div style="width: 100%">
      <pure-table
        ref="tableRef"
        :data="list_data"
        :columns="columns"
        adaptive
        :expand-row-keys="list_expand_ids"
        row-key="id"
        :border="true"
        align-whole="center"
        size="small"
        :loading="loading"
        :pagination="pagination"
        @expand-change="handlerExpandHange"
        @page-size-change="onSizeChange"
        @page-current-change="onCurrentChange">
        <!-- 子部件-->
        <template #expand="{ row, index }">
          <pure-table
            :data="row.list_tasks"
            :border="true"
            size="small"
            row-key="id"
            :columns="columns_level"
            @selection-change="selection => handleSelectionChange(selection, index)">
            <template #inboundCount="{ row }">
              <span
                v-if="row.totalNeedInboundCount && row.totalNeedInboundCount > 0"
                class="cursor-pointer select-none"
                @click="querySerialCode(row)"
                >{{ row.inboundCount }}</span
              >
              <span v-else> - </span>
            </template>
          </pure-table>
        </template>
      </pure-table>
    </div>
    <el-dialog v-model="dialogTableVisible" title="序列号" width="500" draggable>
      <el-table :data="list_serialCode">
        <el-table-column type="index" label="序号" width="90" align="center" />
        <el-table-column property="serialCode" label="序列号" align="center" width="160" />
        <el-table-column label="状态" align="center" width="100">
          <template #default="{ row }">
            <span v-if="row.canuse">可用</span>
            <span v-else> - </span>
          </template>
        </el-table-column>
      </el-table>
    </el-dialog>
  </div>
</template>

<style scoped lang="scss">
:deep(.el-form-item) {
  margin-bottom: 0;
}
</style>
