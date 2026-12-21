<script setup lang="ts">
import { ref } from "vue";
import { PureTableBar } from "@/components/RePureTableBar";
import { useHook } from "./hooks/listhooks";
import { useDetail } from "@/utils/routerskip";
import { message } from "@/utils/message";
import { ElMessageBox } from "element-plus";
import { http_post } from "@/api/system";

defineOptions({
  name: "LendOrderList"
});

const { list_data, loading, columns, onSearch, pagination, form, lendTimeText, remainTimeText } = useHook();
const ref_form = ref();
const { toDetail } = useDetail();
const list_select = ref<any[]>([]);
const handleSelectionChange = val => {
  list_select.value = val;
};

const resetForm = formRef => {
  if (!formRef) return;
  formRef.resetFields();
  pagination.currentPage = 1;
  onSearch();
};

const onSizeChange = val => {
  pagination.pageSize = val;
  onSearch();
};
const onCurrentChange = val => {
  pagination.currentPage = val;
  onSearch();
};

//创建借出单
const gotoCreate = () => {
  toDetail({}, "params", "LendOrderCreate", "/lend/create", "创建借出单");
};
//查看借出单
const gotoDetail = row => {
  toDetail({ lendOrderId: row.id }, "params", "LendOrderDetail", "/lend/view/:lendOrderId", "借出单详情");
};

//归还---一次性全量归还,回归原借出仓库
const return_visible = ref(false);
const return_row = ref<any>({});
const return_ps = ref("");
const returning = ref(false);
const openReturn = row => {
  if (row.state == 1) {
    return message("该借出单已归还", { type: "warning" });
  }
  return_row.value = row;
  return_ps.value = "";
  return_visible.value = true;
};
const onSureReturn = () => {
  ElMessageBox.confirm("确认归还该借出单的全部货品吗?归还后库存将回滚到原借出仓库。", "提示", {
    confirmButtonText: "确定",
    cancelButtonText: "取消",
    type: "warning"
  }).then(async () => {
    returning.value = true;
    try {
      const res = await http_post("/lend/return", {
        id: return_row.value.id,
        returnPs: return_ps.value
      });
      if (res.code == 200) {
        message("归还成功", { type: "success" });
        return_visible.value = false;
        onSearch();
      }
    } catch (error: any) {
      message(error?.msg || "归还失败", { type: "warning" });
    } finally {
      returning.value = false;
    }
  });
};
</script>

<template>
  <div>
    <PureTableBar title="借出单列表" :columns="columns" @refresh="onSearch">
      <template #buttons>
        <el-form ref="ref_form" :model="form" inline style="margin-right: 8px" @submit.prevent="onSearch">
          <el-form-item prop="custName">
            <span style="font-size: 13px; width: 60px">客户:</span>
            <el-input v-model="form.custName" style="width: 160px" size="small" clearable />
          </el-form-item>
          <el-form-item prop="date">
            <span style="font-size: 13px; width: 60px">借出日期:</span>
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
          <el-form-item prop="goodsName">
            <span style="font-size: 13px; width: 60px">货品:</span>
            <el-input v-model="form.goodsName" style="width: 150px" size="small" clearable placeholder="货品名称" />
          </el-form-item>
          <el-form-item prop="serialCode">
            <span style="font-size: 13px; width: 60px">序列号:</span>
            <el-input v-model="form.serialCode" style="width: 150px" size="small" clearable placeholder="序列号" />
          </el-form-item>
          <el-form-item prop="state">
            <span style="font-size: 13px; width: 60px">状态:</span>
            <el-select v-model="form.state" style="width: 120px" size="small" clearable placeholder="全部">
              <el-option label="未归还" :value="0" />
              <el-option label="已归还" :value="1" />
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" native-type="submit" size="small" plain>搜索</el-button>
            <el-button plain size="small" @click="resetForm(ref_form)">重置</el-button>
            <el-button type="primary" size="small" @click="gotoCreate()">创建借出单</el-button>
          </el-form-item>
        </el-form>
      </template>
      <template v-slot="{ dynamicColumns }">
        <pure-table
          :border="true"
          adaptive
          size="small"
          highlight-current-row
          :data="list_data"
          :columns="dynamicColumns"
          :loading="loading"
          row-key="id"
          :header-cell-style="{
            background: 'var(--el-table-row-hover-bg-color)',
            color: 'var(--el-text-color-primary)'
          }"
          :pagination="pagination"
          :paginationSmall="true"
          @selection-change="handleSelectionChange"
          @page-size-change="onSizeChange"
          @page-current-change="onCurrentChange">
          <template #lendTime="{ row }">
            <span>{{ lendTimeText(row) }}</span>
          </template>
          <template #remainTime="{ row }">
            <span :class="row.state == 1 ? '' : 'text-red-500'">{{ remainTimeText(row) }}</span>
          </template>
          <template #operation="{ row }">
            <el-button type="primary" link size="small" @click="gotoDetail(row)">查看</el-button>
            <el-button v-if="row.state != 1" type="primary" link size="small" @click="openReturn(row)">归还</el-button>
          </template>
        </pure-table>
      </template>
    </PureTableBar>

    <!-- 归还确认 -->
    <el-dialog v-model="return_visible" title="借出单归还" width="560" :draggable="true">
      <el-descriptions :column="1" border size="small">
        <el-descriptions-item label="借出单号">{{ return_row.code }}</el-descriptions-item>
        <el-descriptions-item label="客户名称">{{ return_row.customerName }}</el-descriptions-item>
        <el-descriptions-item label="借出数量">{{ return_row.count }}</el-descriptions-item>
        <el-descriptions-item label="借出金额">{{ return_row.sum }}</el-descriptions-item>
      </el-descriptions>
      <div class="mt-2 text-[12px] text-[var(--el-text-color-secondary)]">
        归还为一次性全量归还，各明细将回归各自原借出仓库，不可修改。
      </div>
      <el-input v-model="return_ps" class="mt-2" size="small" type="textarea" :rows="2" placeholder="归还备注" />
      <template #footer>
        <div class="flex justify-center">
          <el-button @click="return_visible = false">取消</el-button>
          <el-button type="primary" :loading="returning" @click="onSureReturn">确认归还</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped lang="scss">
:deep(.el-form-item) {
  margin-bottom: 0;
}
</style>
