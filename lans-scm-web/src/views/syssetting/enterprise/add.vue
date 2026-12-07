<script setup lang="ts">
import { ref, onMounted, reactive } from "vue";
import { getList } from "@/api/system";
import type { FormRules } from "element-plus";
import { ElTree } from "element-plus";
import { checkMobile } from "@/utils/formValidate";

interface FormItemProps {
  id: number;
  enterpriseName: string;
  linkman: string;
  mobile: string;
  createTime: string;
  expireTime: string;
  account: string;
  password: string;
  ps: string;
}

interface FormProps {
  formInline: FormItemProps;
}

const props = withDefaults(defineProps<FormProps>(), {
  formInline: () => ({
    id: 0,
    uid: 0,
    enterpriseName: "",
    linkman: "",
    mobile: "",
    createTime: "",
    expireTime: "",
    account: "",
    password: "",
    ps: ""
  })
});
const formRules = reactive<FormRules>({
  enterpriseName: [
    { required: true, message: "企业名称为必填项", trigger: "blur" },
    { min: 2, max: 50, message: "企业名称长度在3到50之间", trigger: "blur" }
  ],
  expireTime: [{ required: true, message: "到期时间为必填项", trigger: "blur" }],
  mobile: [
    { required: false, message: "请输入手机号", trigger: "blur" },
    {
      validator: checkMobile,
      trigger: "blur"
    }
  ],
  account: [{ required: true, message: "请输入账号", trigger: "blur" }],
  password: [{ required: true, message: "请输入密码", trigger: "blur" }]
});
const ruleFormRef = ref();
const newFormInline = ref(props.formInline);

onMounted(async () => {});

function getRef() {
  return ruleFormRef.value;
}
defineExpose({ getRef });
</script>

<template>
  <el-form ref="ruleFormRef" label-width="auto" :model="newFormInline" :rules="formRules">
    <el-form-item label="企业名称" prop="name">
      <el-input v-model="newFormInline.enterpriseName" clearable placeholder="请输入仓库名称" />
    </el-form-item>

    <el-row>
      <el-col :span="12">
        <el-form-item label="账号" prop="account">
          <el-input v-model="newFormInline.account" clearable placeholder="请输入账号" />
        </el-form-item>
      </el-col>
      <el-col :span="12">
        <el-form-item label="密码" prop="password">
          <el-input v-model="newFormInline.password" clearable placeholder="请输入密码" />
        </el-form-item>
      </el-col>
    </el-row>
    <el-row>
      <el-col :span="12">
        <el-form-item label="联系人">
          <el-input v-model="newFormInline.linkman" clearable placeholder="请输入联系人" />
        </el-form-item>
      </el-col>
      <el-col :span="12">
        <el-form-item label="电话" prop="mobile">
          <el-input v-model="newFormInline.mobile" clearable placeholder="请输入手机号" />
        </el-form-item>
      </el-col>
    </el-row>

    <el-form-item label="到期时间" prop="expireTime">
      <el-date-picker
        v-model="newFormInline.expireTime"
        type="datetime"
        placeholder="选择日期"
        value-format="YYYY-MM-DD HH:mm:ss" />
    </el-form-item>

    <el-form-item label="备注">
      <el-input v-model="newFormInline.ps" clearable placeholder="请输入备注" />
    </el-form-item>
  </el-form>
</template>
