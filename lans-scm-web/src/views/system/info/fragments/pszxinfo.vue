<script setup lang="ts">
import { onMounted, reactive, ref } from "vue";
import { http_get, http_post } from "@/api/system";
import { message } from "@/utils/message";
import { FormRules } from "element-plus";

const list_data = ref([]);
const loading = ref(false);
const columns: TableColumnList = [
  {
    label: "序号",
    type: "index",
    align: "left"
  },
  {
    label: "名称",
    prop: "deptName",
    minWidth: 120
  },
  {
    label: "联系人",
    prop: "manager",
    minWidth: 120
  },
  {
    label: "电话",
    prop: "phone",
    minWidth: 120
  },
  {
    label: "更新日期",
    prop: "updateTime",
    minWidth: 120
  }
];
onMounted(() => {
  onSearch();
});
const onSearch = async () => {
  loading.value = true;

  const { data } = await http_get("/dept/getPszx");
  list_data.value = [data];
  loading.value = false;
};
const handleCurrentChange = row => {
  if (row) {
    editFormData.value = row;
  }
};
const dialogVisible = ref(false);
const onEdit = () => {
  if (!editFormData.value.id) {
    message("请选择一条数据", { type: "warning" });
  } else {
    dialogVisible.value = true;
  }
};
const editFormData = ref<any>({});
const editFormRules = reactive<FormRules>({
  deptName: [
    { required: true, message: "名称不能为空", trigger: "blur" },
    { min: 2, max: 10, message: "名称在 2 到 10 个字符", trigger: "blur" }
  ]
});
const ref_editForm = ref();
const ref_table = ref();
const dialog_cancel = () => {
  dialogVisible.value = false;
  editFormData.value = {};
  ref_editForm.value.resetFields();
  ref_table.value.getTableRef().setCurrentRow();
};
const dialog_submit = () => {
  ref_editForm.value.validate(valid => {
    if (valid) {
      loading.value = true;
      http_post("/dept/saveOrUpdate", editFormData.value)
        .then(res => {
          dialog_cancel();
          message("更新修改成功", { type: "success" });
        })
        .finally(() => {
          loading.value = false;
        });
    }
  });
};
</script>

<template>
  <div class="bg-white">
    <div class="flex justify-end p-2">
      <el-button size="small" @click="onEdit">修改</el-button>
    </div>
    <pure-table
      ref="ref_table"
      :border="true"
      adaptive
      :adaptiveConfig="{ offsetBottom: 56 }"
      size="small"
      highlight-current-row
      :data="list_data"
      :columns="columns"
      :loading="loading"
      row-key="id"
      @current-change="handleCurrentChange" />
    <!--编辑的dialog-->
    <el-dialog v-model="dialogVisible" title="配送中心" width="40%">
      <el-form ref="ref_editForm" :model="editFormData" :rules="editFormRules" label-width="82px">
        <el-form-item label="名称" prop="deptName">
          <el-input v-model="editFormData.deptName" clearable placeholder="请输入名称" />
        </el-form-item>
        <el-row>
          <el-col :span="12">
            <el-form-item label="联系人">
              <el-input v-model="editFormData.manager" clearable placeholder="请输入联系人" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="电话">
              <el-input v-model="editFormData.phone" clearable placeholder="请输入电话" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item label="地址">
          <el-input v-model="editFormData.address" clearable placeholder="请输入地址" />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button type="primary" plain size="small" @click="dialog_cancel">取消</el-button>
        <el-button type="primary" size="small" @click="dialog_submit">修改</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped lang="scss"></style>
