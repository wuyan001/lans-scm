<script setup lang="ts">
import { PureTableBar } from "@/components/RePureTableBar";
import { useTemplate } from "./templatehook";
import { onMounted, ref, reactive } from "vue";
import { http_get, http_get_array, http_post } from "@/api/system";
import { CgTemplate } from "@/types/database";
import { FormRules } from "element-plus";
import { message } from "@/utils/message";

const { columns } = useTemplate();
const loading = ref(false);
const dataList = ref([]);
const list_user_cg = ref([]);

onMounted(() => {
  onSearch();
});

const onSearch = async () => {
  loading.value = true;
  const [result_templates, result_cg_pszx] = await Promise.all([
    http_get_array("/cgTemplate/list_pszx"),
    http_get_array("/user/getUser_cg_pszx")
  ]);
  dataList.value = result_templates.data.reverse();
  list_user_cg.value = result_cg_pszx.data;
  loading.value = false;
};
const dialogVisible = ref(false);
const ref_addForm = ref();
const addFormData = ref<CgTemplate>({});
const addFormRules = reactive<FormRules>({
  name: [
    { required: true, message: "模板名称不能为空", trigger: "blur" },
    { min: 2, max: 10, message: "名称在 2 到 10 个字符", trigger: "blur" }
  ]
});
const dialog_cancel = () => {
  dialogVisible.value = false;
  addFormData.value = {};
  ref_addForm.value.resetFields();
};
const dialog_submit = () => {
  ref_addForm.value.validate(valid => {
    if (valid) {
      loading.value = true;
      http_post("/cgTemplate/saveOrUpdate_pszx", addFormData.value)
        .then(res => {
          if (res.code == 200) {
            message(addFormData.value.name + "保存成功", { type: "success" });
            dialog_cancel();
            onSearch();
          }
        })
        .finally(() => {
          loading.value = false;
        });
    }
  });
};
const onEdit = (row: CgTemplate) => {
  dialogVisible.value = true;
  addFormData.value = row;
};
const onDelete = async (row: CgTemplate) => {
  loading.value = true;
  const { data } = await http_get("/cgTemplate/delById", { templateId: row.id });
  message("删除模板" + row.name + "成功", { type: "success" });
  onSearch();
};
</script>

<template>
  <div>
    <PureTableBar title="采购模板" :columns="columns" @refresh="onSearch" style="margin-top: 0">
      <template #buttons>
        <el-button type="primary" size="small" @click="dialogVisible = true">新增模板</el-button>
      </template>
      <template v-slot="{ size, dynamicColumns }">
        <pure-table
          size="small"
          adaptive
          :border="true"
          :adaptiveConfig="{ offsetBottom: 56 }"
          :loading="loading"
          :data="dataList"
          :columns="dynamicColumns">
          <template #operation="{ row }">
            <el-button type="primary" link size="small" @click="onEdit(row)">编辑</el-button>
            <span class="text-gray-300">|</span>
            <el-popconfirm title="确认删除此模板吗" @confirm="onDelete(row)">
              <template #reference>
                <el-button type="primary" link size="small">删除</el-button>
              </template>
            </el-popconfirm>
          </template>
        </pure-table>
      </template>
    </PureTableBar>

    <!--新增的dialog-->
    <el-dialog title="新增模板" v-model="dialogVisible" width="40%">
      <el-form :model="addFormData" ref="ref_addForm" :rules="addFormRules" label-width="82px">
        <el-form-item label="模板名称" prop="name">
          <el-input v-model="addFormData.name" clearable placeholder="请输入模板名称"></el-input>
        </el-form-item>
        <el-form-item label="采购员">
          <el-select v-model="addFormData.cgId" placeholder="请选择采购员" clearable>
            <el-option v-for="item in list_user_cg" :key="item.id" :label="item.nickname" :value="item.id"></el-option>
          </el-select>
        </el-form-item>
        <el-form-item label="模板描述">
          <el-input v-model="addFormData.ps" clearable placeholder="请输入模板描述"></el-input>
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button type="primary" plain size="small" @click="dialog_cancel">取消</el-button>
        <el-button type="primary" size="small" @click="dialog_submit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped lang="scss">
:deep(.el-link__inner) {
  font-size: 11px;
}
</style>
