<script setup lang="ts">
import { FormRules } from "element-plus";
import { reactive, ref, onMounted, h } from "vue";
import { SupplierFormProps } from "./types";
import { checkMobile, checkTelephone } from "@/utils/formValidate";

import { convertTextToCode, regionData, CodeToText } from "@/utils/chinaArea";
import { getList } from "@/api/system";
import { SupplierType } from "@/utils/Common";
import { handleTree } from "@/utils/tree";
import { message } from "@/utils/message";
import { addDialog, closeDialog } from "@/components/ReDialog";
import QrShow from "./qrshow.vue";

const props = withDefaults(defineProps<SupplierFormProps>(), {
  formInline: () => ({
    id: 0,
    supplierName: "",
    code: "",
    address: "",
    detailAddress: "",
    list_shop_ids: [],
    linkman: "",
    sex: 1,
    mobile: null,
    supplierTypeId: null,
    status: 1,
    type: SupplierType.NORMAL,
    ps: "",
    account: "",
    password: ""
  })
});
const newFormInline = ref(props.formInline);
const list_mds = ref([]);
const addressArray = props.formInline.address?.split(",");
const listdata_tree_supplierTypes = ref([]);
onMounted(async () => {
  const [result_mds, result_supplierTypes] = await Promise.all([
    getList("dept/getMdList"),
    getList("supplierType/list")
  ]);
  // const {data} = await getList("dept/getMdList");
  list_mds.value = result_mds.data;
  // const newSuppliertypeData = handleTree(result_supplierTypes.data);
  // listdata_tree_goodsTypes.value = formatHigherDeptOptions(newSuppliertypeData);
  listdata_tree_supplierTypes.value = handleTree(result_supplierTypes.data);
});

const selectedAreaOptions = ref(convertTextToCode(addressArray[0], addressArray[1], addressArray[2]).split(","));

const handleChange = value => {
  newFormInline.value.address = CodeToText[value[0]] + "," + CodeToText[value[1]] + "," + CodeToText[value[2]];
};

const checkCode = (rule, value, callback) => {
  if (!value) {
    callback();
  } else if (!isValidCode(value)) {
    callback(new Error("编码只能包含字母和数字"));
  } else {
    callback();
  }
};

const ruleFormRef = ref();
const formRules = reactive<FormRules>({
  supplierName: [{ required: true, message: "请输入企业名称", trigger: "blur" }],
  code: [{ required: false, validator: checkCode, trigger: "blur" }],
  address: [{ required: false, message: "请选择地址", trigger: "change" }],
  linkman: [{ required: false, message: "请输入联系人", trigger: "blur" }],

  mobile: [
    { required: false, message: "请输入手机号", trigger: "blur" },
    {
      validator: checkMobile,
      trigger: "blur"
    }
  ],

  account: [{ required: true, message: "请输入账号", trigger: "blur" }],
  password: [{ required: true, message: "请输入密码", trigger: "blur" }],
  telephone: [
    {
      required: false,
      validator: checkTelephone,
      trigger: "blur"
    }
  ]
});

const curr_supplierType = ref(SupplierType.NORMAL);
const switchChange = val => {
  if (val != SupplierType.NORMAL) {
    //清除已经选择的门店
    newFormInline.value.list_shop_ids = [];
  }
  curr_supplierType.value = val;
};

function getRef() {
  return ruleFormRef.value;
}
const ref_qr = ref();
const generateQr = () => {
  if (newFormInline.value.code) {
    if (isValidCode(newFormInline.value.code)) {
      addDialog({
        title: "身份信息",
        props: {
          code: newFormInline.value.code,
          name: newFormInline.value.supplierName
        },
        width: "30%",
        draggable: true,
        // fullscreenIcon: true,
        center: true,
        closeOnClickModal: false,
        contentRenderer: () => h(QrShow, { ref: ref_qr }),
        hideFooter: true,
        beforeSure: (done, { options }) => {}
        // footerButtons: [
        //   {
        //     label: "下载",
        //     type: "success",
        //     text: true,
        //     bg: true,
        //     btnClick: ({ dialog: { options, index }, button }) => {
        //       console.log(options, index, button);
        //       closeDialog(options, index);
        //     }
        //   },
        //   {
        //     label: "确定",
        //     text: true,
        //     type: "primary",
        //     bg: true,
        //     btnClick: ({ dialog: { options, index }, button }) => {
        //       closeDialog(options, index);
        //     }
        //   }
        // ]
      });
    } else {
      message("编码只能包含字母和数字", { type: "warning" });
    }
  } else {
    message("请先输入编码", { type: "warning" });
  }
};

function isValidCode(code) {
  return /^[a-zA-Z0-9]+$/.test(code);
}

defineExpose({ getRef });
</script>

<template>
  <div>
    <el-form ref="ruleFormRef" :model="newFormInline" class="mr-6" label-width="82px" :rules="formRules">
      <div class="flex items-center justify-between">
        <span class="font-bold text-black text-base">基本信息</span>
        <el-form-item label="类别" style="margin-bottom: 0px">
          <!--          <el-switch-->
          <!--            v-model="newFormInline.type"-->
          <!--            size="default"-->
          <!--            @change="switchChange"-->
          <!--            :active-value=SupplierType.CGSUPPLIER-->
          <!--            :inactive-value=SupplierType.NORMAL-->
          <!--            active-text="是"-->
          <!--            inactive-text="否"-->
          <!--            inline-prompt-->
          <!--          />-->
          <el-radio-group v-model="newFormInline.type" @change="switchChange">
            <el-radio :value="SupplierType.NORMAL" size="small">门店供应商</el-radio>
            <el-radio :value="SupplierType.ZB" size="small">总部供应商</el-radio>
            <el-radio :value="SupplierType.PSZX" size="small">配送中心</el-radio>
          </el-radio-group>
        </el-form-item>
      </div>

      <hr class="text-gray-200 my-3" />
      <el-row>
        <el-col :span="24">
          <el-form-item label="企业名称" prop="supplierName" autocom>
            <el-input v-model="newFormInline.supplierName" clearable placeholder="请输入企业名称" />
          </el-form-item>
        </el-col>
      </el-row>
      <el-row>
        <el-col :span="12">
          <el-form-item label="编码" prop="code" autocom>
            <div class="flex items-center">
              <el-input v-model="newFormInline.code" placeholder="请输入编码" />
              <el-button size="small" type="primary" class="ml-1" link plain @click="generateQr">二维码</el-button>
            </div>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="类别" prop="supplierTypeId" autocom>
            <el-cascader
              v-model="newFormInline.supplierTypeId"
              class="w-full"
              :options="listdata_tree_supplierTypes"
              :props="{
                value: 'id',
                label: 'name',
                emitPath: false
              }"
              clearable
              placeholder="请选择归属类别">
              <template #default="{ node, data }">
                <span>{{ data.name }}</span>
                <span v-if="!node.isLeaf"> ({{ data.children.length }}) </span>
              </template>
            </el-cascader>
          </el-form-item>
        </el-col>
      </el-row>

      <el-row>
        <el-col :span="12">
          <el-form-item label="地址" prop="address">
            <el-cascader
              v-model="selectedAreaOptions"
              placeholder="请选择地址"
              class="w-full"
              :options="regionData"
              @change="handleChange" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="详细地址" autocom>
            <el-input v-model="newFormInline.detailAddress" clearable placeholder="请输入详细地址" />
          </el-form-item>
        </el-col>
      </el-row>

      <el-row>
        <el-col :span="12">
          <el-form-item label="联系人" prop="linkman" autocom>
            <el-input v-model="newFormInline.linkman" clearable placeholder="请输入联系人" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="电话" prop="mobile" autocom>
            <el-input v-model="newFormInline.mobile" autocomplete="guan" clearable placeholder="请输入手机号" />
          </el-form-item>
        </el-col>
      </el-row>
      <el-form-item label="门店绑定">
        <el-select
          v-model="newFormInline.list_shop_ids"
          collapse-tags
          collapse-tags-tooltip
          multiple
          clearable
          :disabled="curr_supplierType != SupplierType.NORMAL"
          :max-collapse-tags="3"
          filterable
          placeholder="请选择">
          <el-option v-for="item in list_mds" :key="item.id" :label="item.deptName" :value="item.id" />
        </el-select>
      </el-form-item>
      <el-row>
        <el-col :span="12">
          <el-form-item label="账号" prop="account" autocom>
            <el-input v-model="newFormInline.account" clearable placeholder="请输入账号" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="密码" prop="password">
            <el-input v-model="newFormInline.password" clearable placeholder="请输入密码" />
          </el-form-item>
        </el-col>
      </el-row>
      <el-form-item label="备注">
        <el-input v-model="newFormInline.ps" clearable placeholder="请输入备注" />
      </el-form-item>
    </el-form>
  </div>
</template>
