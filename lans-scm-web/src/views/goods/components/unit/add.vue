<script setup lang="ts">
import { ref, reactive } from "vue";
import type { FormRules } from "element-plus";
import { FormProps, FormItemProps } from "./types";
import { onMounted } from "vue";
import { getList } from "@/api/system";

const props = withDefaults(defineProps<FormProps>(), {
  formInline: () => ({
    id: 0,
    name: "",
    wd: "",
    parentId: 0
  })
});
const ruleFormRef = ref();
const formRules = reactive<FormRules>({
  name: [{ required: true, message: "请输入计量单位", trigger: "blur" }],
  wd: [{ required: true, message: "请选择维度", trigger: "blur" }]
});
const newFormInline = ref(props.formInline);

const datalist = ref<FormItemProps[]>([]);

onMounted(async () => {
  const { data } = await getList("/unit/list");
  datalist.value = data.filter(item => item.parentId === 0);
});

function getRef() {
  return ruleFormRef.value;
}
defineExpose({ getRef });
</script>

<template>
  <el-form ref="ruleFormRef" :model="newFormInline" :rules="formRules" label-width="82px">
    <el-form-item label="计量单位" prop="name">
      <el-input v-model="newFormInline.name" clearable placeholder="请输入计量单位" />
    </el-form-item>
    <el-form-item label="计量维度" prop="wd">
      <el-select v-model="newFormInline.wd" placeholder="维度">
        <el-option v-for="item in datalist" :key="item.id" :value="item.wd" :label="item.name" />
      </el-select>
    </el-form-item>
  </el-form>
</template>
