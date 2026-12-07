<script setup lang="ts">
import { ref, onMounted } from "vue";
import { formRules } from "./rule";
import { FormUserRolePermProps } from "./types";
import { getList } from "@/api/system";

const props = withDefaults(defineProps<FormUserRolePermProps>(), {
  formInline: () => ({
    id: 0,
    roles: [],
    username: "",
    nickname: ""
  })
});

const ruleFormRef = ref();
const newFormInline = ref(props.formInline);

const roles = ref([]);

onMounted(async () => {
  const { data } = await getList("/role/list");
  roles.value = data;
  getList("/role/getRolesByUserId", {
    userId: newFormInline.value.id
  }).then(res => {
    newFormInline.value.roles = res.data.map(e => e.id);
  });
});

function getRef() {
  return newFormInline.value;
}

defineExpose({ getRef });
</script>

<template>
  <el-form ref="ruleFormRef" :model="newFormInline" :rules="formRules" label-width="82px">
    <el-row>
      <el-col>
        <el-form-item label="用户名">
          <el-input v-model="newFormInline.username" clearable placeholder="请输入用户名" disabled />
        </el-form-item>
      </el-col>
    </el-row>

    <el-col>
      <el-form-item label="角色">
        <el-select v-model="newFormInline.roles" class="w-full" multiple placeholder="请选择">
          <el-option v-for="item in roles" :key="item.id" :label="item.name" :value="item.id" />
        </el-select>
      </el-form-item>
    </el-col>
  </el-form>
</template>
