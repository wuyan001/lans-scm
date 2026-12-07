<script setup lang="ts">
import { onMounted, ref } from "vue";
import { formRules } from "./utils/rule";
import { FormProps } from "./utils/types";
import { http_get_array } from "@/api/system";
import { DeptType } from "@/utils/Common";

const props = withDefaults(defineProps<FormProps>(), {
  formInline: () => ({
    id: 0,
    name: "",
    tag: "",
    createBy: "",
    updateBy: "",
    remark: "",
    editable: false,
    cateId: 0,
    deptTypes_int: []
  })
});

const ruleFormRef = ref();
const newFormInline = ref(props.formInline);
const list_roleCate = ref();
function getRef() {
  return ruleFormRef.value;
}
const defaultProps = {
  children: "children",
  label: "name"
};
const ref_tree = ref();
const list_role_dept = [
  {
    deptTypeId: DeptType.QY,
    name: "企业"
  },
  {
    deptTypeId: DeptType.PSZX,
    name: "配送中心"
  },
  {
    deptTypeId: DeptType.MD,
    name: "门店"
  },
  {
    deptTypeId: DeptType.DK,
    name: "档口"
  },
  {
    deptTypeId: DeptType.CK,
    name: "仓库"
  }
];
const handleCheckChange = (row, checked) => {
  //会进来两次
  // console.log(row,checked)
  if (checked) {
    //只能选择一个
    ref_tree.value.setCheckedKeys([row.id]); //会触发进来一次
    newFormInline.value.cateId = row.id;
  }

  if (!checked && newFormInline.value.cateId == row.id) {
    newFormInline.value.cateId = 0;
  }
};

onMounted(() => {
  http_get_array("/roleCate/list").then(res => {
    if (res.code == 200) {
      list_roleCate.value = res.data;
      setTimeout(() => {
        ref_tree.value.setCheckedKeys([newFormInline.value.cateId]);
      }, 200);
    }
  });
});

defineExpose({ getRef });
</script>

<template>
  <el-form ref="ruleFormRef" :model="newFormInline" :rules="formRules" label-width="82px">
    <el-form-item label="角色名称" prop="name">
      <el-input v-model="newFormInline.name" clearable placeholder="请输入角色名称" />
    </el-form-item>

    <el-form-item label="角色标签" prop="tag">
      <el-input v-model="newFormInline.tag" clearable placeholder="请输入角色标签" />
    </el-form-item>

    <el-form-item label="角色描述" prop="remark">
      <el-input
        v-model="newFormInline.remark"
        maxlength="100"
        showWordLimit
        type="textarea"
        placeholder="请输入角色描述" />
    </el-form-item>
    <el-form-item label="所属机构">
      <el-select v-model="newFormInline.deptTypes_int" multiple placeholder="请选择" clearable>
        <el-option
          v-for="item in list_role_dept"
          :key="item.deptTypeId"
          :label="item.name"
          :value="item.deptTypeId"></el-option>
      </el-select>
    </el-form-item>
    <el-form-item label="类别">
      <el-tree
        ref="ref_tree"
        style="max-width: 600px"
        :props="defaultProps"
        :check-strictly="true"
        node-key="id"
        :data="list_roleCate"
        show-checkbox
        @check-change="handleCheckChange" />
    </el-form-item>
  </el-form>
</template>
