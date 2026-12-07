<script setup lang="ts">
import { ref, onMounted } from "vue";
import { formRules } from "./utils/rule";
import { FormRolePermProps } from "./utils/types";
import { getList } from "@/api/system";
import { handleTree } from "@/utils/tree";
import { ElTree } from "element-plus";

const props = withDefaults(defineProps<FormRolePermProps>(), {
  formInline: () => ({
    id: 0,
    role: "",
    perms: []
  })
});

const ruleFormRef = ref();
const newFormInline = ref(props.formInline);

const defaultProps = {
  children: "children",
  label: "name",
  disabled: "disabled"
};

// const selectedRoles = ref([]);
//const selectedPerms = ref([]);

const perms = ref([]);

let permIds = [];

onMounted(async () => {
  getList("/perm/list").then(p => {
    perms.value = handleTree(p.data);
    permIds = p.data.map(e => e.id);
  });

  getList("/perm/getPermListByRole", {
    roleId: newFormInline.value.id
  }).then(res => {
    newFormInline.value.perms = res.data.map(e => e.id);
  });
});

function checkedKeys(val, data) {
  newFormInline.value.perms = data.checkedKeys;
}

const permTree = ref<InstanceType<typeof ElTree>>();

const setAllPerms = () => {
  if (newFormInline.value.perms.length > 0) {
    newFormInline.value.perms = [];
    permTree.value.setCheckedKeys([]);
  } else {
    newFormInline.value.perms = permIds.filter(pid => pid < 10000);
    permTree.value.setCheckedKeys(permIds);
  }
};

const setExpandAll = () => {
  for (let i = 0; i < permIds.length; i++) {
    permTree.value.store.nodesMap[permIds[i]].expanded = !permTree.value.store.nodesMap[permIds[i]].expanded;
  }
};

function getRef() {
  return newFormInline.value;
}

defineExpose({ getRef });
</script>

<template>
  <el-form ref="ruleFormRef" :model="newFormInline" :rules="formRules" label-width="82px">
    <el-row>
      <el-col :span="12">
        <el-form-item label="角色" prop="role">
          <el-input v-model="newFormInline.role" clearable :disabled="true" placeholder="请输入角色名称" />
        </el-form-item>
      </el-col>
    </el-row>

    <el-row>
      <el-col :span="4">
        <el-form-item>
          <el-button type="success" @click="setAllPerms">全选/全不选</el-button>
        </el-form-item>
      </el-col>

      <el-col :span="4">
        <el-form-item>
          <el-button type="danger" @click="setExpandAll">展开/合并</el-button>
        </el-form-item>
      </el-col>
    </el-row>
    <el-row>
      <el-col :span="12">
        <el-form-item label="权限">
          <el-tree
            ref="permTree"
            :data="perms"
            show-checkbox
            node-key="id"
            :default-checked-keys="newFormInline.perms"
            :props="defaultProps"
            @check="checkedKeys" />
        </el-form-item>
      </el-col>
    </el-row>
  </el-form>
</template>
