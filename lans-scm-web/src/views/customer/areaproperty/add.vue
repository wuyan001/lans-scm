<script setup lang="ts">
import { ref, reactive } from "vue";
import type { FormRules } from "element-plus";

const props = defineProps({
  formInline: Object
});

const ruleFormRef = ref();
const formRules = reactive<FormRules>({
  name: [{ required: true, message: "请输入区域名称", trigger: "blur" }]
});
const newFormInline = ref(props.formInline);

function getRef() {
  return ruleFormRef.value;
}

defineExpose({ getRef });
</script>

<template>
  <el-form ref="ruleFormRef" :model="newFormInline" :rules="formRules" label-width="82px">
    <el-form-item label="区域名称" prop="name">
      <el-input v-model="newFormInline.name" clearable placeholder="请输入区域名称" />
    </el-form-item>
    <el-form-item label="备注">
      <el-input v-model="newFormInline.ps" :rows="3" type="textarea" resize="none" placeholder="请输入备注" />
    </el-form-item>
  </el-form>
</template>
