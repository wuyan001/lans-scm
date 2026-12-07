<script setup lang="ts">
import { onMounted, reactive, ref, watch } from "vue";
import { http_get, http_get_array, http_post } from "@/api/system";
import { message } from "@/utils/message";
import { FormRules } from "element-plus";
import { DeptType } from "@/utils/Common";
import dayjs from "dayjs";
const props = defineProps(["deptId", "type"]);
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
    label: "创建时间",
    width: 200,
    prop: "createTime"
  }
];
onMounted(() => {
  // console.log("deptId:"+props.deptId,"type:"+props.type)
  onSearch();
});
const onSearch = async () => {
  loading.value = true;
  const { data } = await http_get_array("/dept/getMdList2", {
    deptId: props.deptId
  });
  list_data.value = data;
  loading.value = false;
};
const handleCurrentChange = row => {
  // console.log('guolaile',row)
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
watch(
  () => props.deptId,
  () => {
    // console.log("数据改变了：："+props.deptId)
    onSearch();
  }
);
const onSave = () => {
  editFormData.value = { md2ZbSettleFlag: 1 };
  // ref_editForm.value.resetFields()
  dialogVisible.value = true;
};
const editFormData = ref<any>({ md2ZbSettleFlag: 1 });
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
  editFormData.value = { deptName: "", manager: "", phone: "", address: "" };
  ref_editForm.value.resetFields();
  ref_table.value.getTableRef().setCurrentRow();
};
const dialog_submit = () => {
  ref_editForm.value.validate(valid => {
    if (valid) {
      loading.value = true;
      // console.log("提交数据：：",editFormData.value)
      editFormData.value.type = DeptType.MD;
      http_post("/dept/saveOrUpdate", editFormData.value)
        .then(res => {
          message("更新修改成功", { type: "success" });
          dialog_cancel();
          onSearch();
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
      <el-button v-if="type == DeptType.QY" size="small" @click="onSave">新增</el-button>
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
    <el-dialog v-model="dialogVisible" title="门店信息" width="40%">
      <el-form ref="ref_editForm" :model="editFormData" :rules="editFormRules">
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

        <el-form-item label="门店与总部结算关系">
          <el-select v-model="editFormData.md2ZbSettleFlag" style="width: 260px">
            <el-option label="结算" :value="true" />
            <el-option label="非结算" :value="false" />
          </el-select>
        </el-form-item>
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
