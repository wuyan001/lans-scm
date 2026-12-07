<script setup lang="ts">
import { h, reactive, ref } from "vue";
import dayjs from "dayjs";
import { useHooks } from "../hooks/combinhooks";
import PureTable from "@pureadmin/table";
import { http_post } from "@/api/system";
import { message } from "@/utils/message";
import { ElMessageBox } from "element-plus";
import { useDetail } from "@/utils/routerskip";
import { getUrgentLevelStr, UrgentLevel } from "@/utils/Common";

const { toDetail } = useDetail();
const list_select = ref([]);
const { loading, list_data, columns, columns_level, pagination, formdata, onSearch } = useHooks();
const handleSelectionChange = val => {
  list_select.value = val;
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
const dialogFormVisible = ref(false);
const currRow = ref<any>({});
const editTask = () => {
  if (list_select.value.length == 0) {
    return message("请选择一条数据", { type: "warning" });
  } else if (list_select.value.length > 1) {
    return message("只能选择一条数据", { type: "warning" });
  }
  currRow.value = list_select.value[0];
  dialogFormVisible.value = true;
};
const updatePretaskMain = () => {
  if (currRow.value.name == null || currRow.value.name.trim() == "") {
    return message("请填写名称", { type: "warning" });
  }
  http_post("/pretaskmain/updatePretaskMain", currRow.value).then(res => {
    if (res.code == 200) {
      message("更新成功", { type: "success" });
      dialogFormVisible.value = false;
      onSearch();
    }
  });
};
const deletetasks = () => {
  if (list_select.value.length == 0) {
    return message("请选择要删除的数据", { type: "warning" });
  }
  ElMessageBox.confirm("此操作将永久删除该数据, 是否继续?", "提示", {
    confirmButtonText: "确定",
    cancelButtonText: "取消",
    type: "warning"
  })
    .then(() => {
      http_post(
        "/pretaskmain/deleteMainTaskByIds",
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
const mrptasks = () => {
  if (list_select.value.length == 0) {
    return message("请选择一条数据", { type: "warning" });
  } else if (list_select.value.length > 1) {
    return message("只能选择一条数据", { type: "warning" });
  }
  const currRow = list_select.value[0];

  //他下方的子任务的bom必须都进行确认后,才可以进行MRP运算
  let list_error = currRow.list_pretasks.filter(item => !item.bomSureTime);
  if (list_error.length > 0) {
    return message(list_error[0].code + "请先完成BOM确认", { type: "warning" });
  }

  // /task/mrp/mrpdetail/:ptmId/:ptId
  toDetail({ ptmId: currRow.id, ptId: -1 }, "params", "MrpDetail", "/task/mrp/mrpdetail/:ptmId/:ptId", "MRP运算");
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
  ElMessageBox({
    title: "提示",
    message: h("p", null, [
      h("span", null, "确认将任务设置为"),
      h("span", { style: "color: red" }, urgentLevelStr),
      h("span", null, "吗,是否继续?")
    ])
  }).then(() => {
    let url = "/pretaskmain/updateUrgentLevel?urgentLevel=" + urgentLevel;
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
            <el-button size="small" type="primary">重置</el-button>
          </el-form-item>
        </el-form>
      </div>
      <div class="mt-4" style="display: flex; align-items: center">
        <span style="font-size: 12px; margin-right: 12px; color: #a6a1a1"
          >已选:{{ list_select.length }} / {{ list_data.length }}条
        </span>
        <el-button type="primary" plain @click="editTask">编辑</el-button>
        <el-button type="danger" plain @click="deletetasks">删除</el-button>
        <el-button type="danger" plain @click="handlerUrgentLevel">紧急程度</el-button>

        <el-button type="primary" plain @click="mrptasks">MRP运算</el-button>
        <el-button type="primary" plain style="margin-left: auto">新建</el-button>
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
        :loading="loading"
        row-key="id"
        :pagination="pagination"
        @selection-change="handleSelectionChange"
        @page-size-change="onSizeChange"
        @page-current-change="onCurrentChange">
        <!-- 子部件-->
        <template #expand="{ row }">
          <pure-table :data="row.list_pretasks" :border="true" size="small" row-key="id" :columns="columns_level" />
        </template>
      </pure-table>
    </div>

    <!--    编辑的dialog-->
    <el-dialog v-model="dialogFormVisible" title="Shipping address" width="500">
      <el-form :model="currRow">
        <el-form-item label="名称">
          <el-input v-model="currRow.name" autocomplete="off" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="currRow.ps" autocomplete="off" />
        </el-form-item>
      </el-form>
      <template #footer>
        <div>
          <el-button @click="dialogFormVisible = false">取消</el-button>
          <el-button type="primary" @click="updatePretaskMain"> 确定 </el-button>
        </div>
      </template>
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
    </el-dialog>
  </div>
</template>

<style scoped lang="scss">
:deep(.el-form-item) {
  margin-bottom: 0;
}
</style>
