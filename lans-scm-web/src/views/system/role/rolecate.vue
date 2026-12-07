<script setup lang="ts">
import { onMounted, reactive, ref } from "vue";
import { FormRules } from "element-plus";
import { http_get_array, http_post } from "@/api/system";
import { handleTree } from "@/utils/tree";

const loading = ref(false);
const list_data = ref([]);
const ref_table = ref();
const columns: TableColumnList = [
  {
    type: "index",
    label: "序号",
    align: "left",
    width: 80
  },
  {
    label: "名称",
    prop: "name",
    width: 200
  },
  {
    label: "描述",
    prop: "ps"
  },
  {
    label: "更新时间",
    prop: "updateTime",
    width: 200
  },
  {
    label: "操作",
    fixed: "right",
    width: 200,
    slot: "operation"
  }
];
const edit = row => {
  editFormData.value = row;
  dialogVisible.value = true;
  setTimeout(() => {
    ref_tree.value.setCheckedKeys([row.parentId]);
  }, 200);
};
const dialogVisible = ref(false);
const editFormData = ref<any>({});

const editFormRules = reactive<FormRules>({
  name: [
    { required: true, message: "名称不能为空", trigger: "blur" },
    { min: 2, max: 10, message: "名称在 2 到 10 个字符", trigger: "blur" }
  ]
});
const dialog_cancel = () => {
  dialogVisible.value = false;
};
const dialog_submit = () => {
  console.log(editFormData.value);
  loading.value = true;
  http_post("/roleCate/saveOrUpdate", editFormData.value).then(res => {
    if (res.code == 200) {
      ref_tree.value.setCheckedKeys([]);
      loading.value = false;
      dialogVisible.value = false;
      onSearch();
    }
  });
};
const createBean = () => {
  editFormData.value = {};
  dialogVisible.value = true;
};
onMounted(() => {
  onSearch();
});
const onSearch = async () => {
  loading.value = true;
  const { data } = await http_get_array("/roleCate/list");
  list_data.value = handleTree(data);
  loading.value = false;
};
const ref_tree = ref();
const handleCheckChange = (row, checked) => {
  // console.log(row,checked)
  //会进来两次
  if (checked) {
    //只能选择一个
    ref_tree.value.setCheckedKeys([row.id]); //会触发进来一次
    editFormData.value.parentId = row.id;
  }

  if (!checked && editFormData.value.parentId == row.id) {
    editFormData.value.parentId = 0;
  }
};
const defaultProps = {
  children: "children",
  label: "name"
};
</script>

<template>
  <div class="bg-white p-2">
    <el-button type="primary" size="small" @click="createBean">新建</el-button>
    <pure-table
      ref="ref_table"
      :border="true"
      adaptive
      :adaptiveConfig="{ offsetBottom: 32 }"
      align-whole="center"
      row-key="id"
      showOverflowTooltip
      table-layout="auto"
      default-expand-all
      :loading="loading"
      size="small"
      :data="list_data"
      :columns="columns"
      :header-cell-style="{
        background: 'var(--el-table-row-hover-bg-color)',
        color: 'var(--el-text-color-primary)'
      }">
      <template #operation="{ row }">
        <el-button link size="small" @click="() => edit(row)">编辑</el-button>
      </template>
    </pure-table>

    <!--编辑的dialog-->
    <el-dialog title="门店信息" v-model="dialogVisible" width="40%">
      <el-form :model="editFormData" ref="ref_editForm" :rules="editFormRules" label-width="82px">
        <el-form-item label="名称" prop="name">
          <el-input v-model="editFormData.name" clearable placeholder="请输入名称"></el-input>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="editFormData.ps" clearable placeholder="请输入联系人"></el-input>
        </el-form-item>
        <el-form-item label="父级">
          <el-tree
            ref="ref_tree"
            style="max-width: 600px"
            :props="defaultProps"
            :check-strictly="true"
            node-key="id"
            :data="list_data"
            show-checkbox
            @check-change="handleCheckChange" />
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
