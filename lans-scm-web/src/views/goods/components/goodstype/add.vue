<script setup lang="ts">
import { ref, reactive } from "vue";
import type { FormRules } from "element-plus";
import { FormProps, FormItemProps } from "./types";
import { onMounted } from "vue";
import { getList } from "@/api/system";
import { handleTree } from "@/utils/tree";
import { usePublicHooks } from "../../../system/hooks";

const { switchStyle } = usePublicHooks();

const props = withDefaults(defineProps<FormProps>(), {
  formInline: () => ({
    id: 0,
    name: "",
    status: 1,
    parentId: 0,
    ps: ""
    // path:""
  })
});
const ruleFormRef = ref();
const formRules = reactive<FormRules>({
  name: [{ required: true, message: "请输入采购品类", trigger: "blur" }],
  parent: [{ required: true, message: "请选择所属品类", trigger: "blur" }]
});
const newFormInline = ref(props.formInline);

const datalist = ref<FormItemProps[]>([]);
onMounted(async () => {
  const { data } = await getList("/goodsType/list");
  //将自己以及自己下面的禁用掉
  // data.forEach((item) => {
  //   if (item.id == props.formInline.id) {
  //     item.disabled = true;
  //   }
  // })

  const newdata = handleTree(data);
  // datalist.value = newdata
  datalist.value = formatHigherDeptOptions(newdata, true);
});

function formatHigherDeptOptions(treeList, canselect) {
  // 根据返回数据的status字段值判断追加是否禁用disabled字段，返回处理后的树结构，用于上级部门级联选择器的展示（实际开发中也是如此，不可能前端需要的每个字段后端都会返回，这时需要前端自行根据后端返回的某些字段做逻辑处理）
  if (!treeList || !treeList.length) return;
  const newTreeList = [];
  for (let i = 0; i < treeList.length; i++) {
    const item = treeList[i];
    if (canselect) {
      //可选时候,进行判断----子级是否可选
      item.disabled = item.id == props.formInline.id;
    } else {
      item.disabled = true;
    }
    formatHigherDeptOptions(item.children, !item.disabled);
    newTreeList.push(item);
  }
  return newTreeList;
}

function getRef() {
  return ruleFormRef.value;
}

defineExpose({ getRef });

const ref_elcascader = ref();
// const elchange = (val)=>{
//   newFormInline.value.path=ref_elcascader.value.getCheckedNodes()[0].pathValues.join(",")
// }
</script>

<template>
  <el-form ref="ruleFormRef" :model="newFormInline" :rules="formRules" label-width="82px">
    <el-form-item label="采购品类" prop="name">
      <el-input v-model="newFormInline.name" clearable placeholder="请输入采购品类" />
    </el-form-item>
    <el-form-item label="所属品类">
      <!--      @change="elchange"-->
      <el-cascader
        ref="ref_elcascader"
        v-model="newFormInline.parentId"
        class="w-full"
        :options="datalist"
        :props="{
          value: 'id',
          label: 'name',
          emitPath: false,
          checkStrictly: true
        }"
        clearable
        filterable
        placeholder="请选择所属类别">
        <template #default="{ node, data }">
          <span>{{ data.name }}</span>
          <span v-if="!node.isLeaf"> ({{ data.children.length }}) </span>
        </template>
      </el-cascader>
    </el-form-item>
    <el-form-item label="状态">
      <el-switch
        v-model="newFormInline.status"
        inline-prompt
        :active-value="1"
        :inactive-value="0"
        active-text="启用"
        inactive-text="停用"
        :style="switchStyle" />
    </el-form-item>
    <el-form-item label="备注">
      <el-input v-model="newFormInline.ps" :rows="1" type="textarea" resize="none" placeholder="" />
    </el-form-item>
  </el-form>
</template>
