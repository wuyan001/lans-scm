<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from "vue";
import { FormRules } from "element-plus";
import { getList, http_get, http_get_array } from "@/api/system";
import { handleTree } from "@/utils/tree";
import { checkMobile } from "@/utils/formValidate";
import { CodeToText, convertTextToCode, regionData } from "@/utils/chinaArea";
import { message } from "@/utils/message";

const props = defineProps({
  formInline: {
    type: Object,
    default: () => ({
      address: ""
    })
  }
});
const newFormInline = ref(props.formInline);

// console.log(props.formInline);
const listdata_tree_goodsTypes = ref([]);
const listdata_tree_customer = ref([]);
const addressArray = props.formInline.address?.split(",");
const selectedAreaOptions = ref(convertTextToCode(addressArray[0], addressArray[1], addressArray[2]).split(","));
const handleChange = value => {
  newFormInline.value.address = CodeToText[value[0]] + "," + CodeToText[value[1]] + "," + CodeToText[value[2]];
};
const formRules = reactive<FormRules>({
  custTypeId: [{ required: true, message: "请选择类别", trigger: "change" }],
  name: [{ required: true, message: "请输入名称", trigger: "blur" }],
  deptId: [{ required: true, message: "请选择机构", trigger: "blur" }],
  mobile: [
    { required: false, message: "请输入手机号", trigger: "blur" },
    {
      validator: checkMobile,
      trigger: "blur"
    }
  ]
});
const ruleFormRef = ref();
const dept_name_dim = ref("");
const tab_index_dept = ref(0);
const list_dept_default = ref([]);
const list_dept_md = ref([]);
const list_dept_ps = ref([]);
const list_dept_jgzx = ref([]);
// watch(
//   list_dept_md,
//   newVal => {
//     list_dept_default.value = [...newVal]; // 监听 list_dept_md 的变化并更新
//   },
//   { immediate: true }
// ); // immediate: true 确保初始赋值

const list_dept_filter = computed(() =>
  list_dept_default.value.filter(item => !dept_name_dim.value || item.deptName.includes(dept_name_dim.value))
);

// 区域属性相关
const list_area_property = ref([]);
const loadAreaProperty = async () => {
  const { data } = await getList("/customerAre/list");
  list_area_property.value = data || [];
};

onMounted(() => {
  onSearchTypes();
  loadOptionInfos();
  loadAreaProperty();
  loadCustomer();
});
const onSearchTypes = async () => {
  const { data } = await getList("/customerType/list");
  const newdata = handleTree(data);
  listdata_tree_goodsTypes.value = newdata;
};
const loadCustomer = async () => {
  const { data } = await getList("/customer/listAll", { id: newFormInline.value.id || -1 });
  const newdata = handleTree(data);
  listdata_tree_customer.value = newdata;
};
const loadOptionInfos = async () => {
  const { data } = await http_get("/glob/report/loadOptionInfos");
  list_dept_md.value = data.list_md;
  list_dept_ps.value = data.list_ps;
  list_dept_jgzx.value = data.list_jgzx;

  //判断当前传递过来的deptId属于哪一个部门
  let deptId = props.formInline.deptId;

  if (deptId && deptId > 0) {
    let index = list_dept_md.value.findIndex(item => item.id == deptId);
    if (index >= 0) {
      //门店
      tab_index_dept.value = 0;
      list_dept_default.value = list_dept_md.value;
      return;
    }
    let index2 = list_dept_ps.value.findIndex(item => item.id == deptId);
    let item = list_dept_ps.value.find(item => item.id == deptId);

    if (index2 >= 0) {
      //配送中心
      tab_index_dept.value = 1;
      list_dept_default.value = list_dept_ps.value;
      return;
    }
    let index3 = list_dept_jgzx.value.findIndex(item => item.id == deptId);

    if (index3 >= 0) {
      //加工中心
      tab_index_dept.value = 2;
      list_dept_default.value = list_dept_jgzx.value;
      return;
    }
  }
  list_dept_default.value = list_dept_md.value; //默认是门店数据
};

const tabClickDept = val => {
  if (val.index == 0) {
    list_dept_default.value = list_dept_md.value;
  } else if (val.index == 1) {
    list_dept_default.value = list_dept_ps.value;
  } else if (val.index == 2) {
    list_dept_default.value = list_dept_jgzx.value;
  }
};

function getRef() {
  return ruleFormRef.value;
}

const activeName = ref("one");
const list_customer_settle = ref([]);
const loading_customer_settle = ref(false);
const handleClick = (tab, event) => {
  if (tab.index == 1) {
    //结算单位
    queryCustomerSettle();
  }
};
const queryCustomerSettle = async () => {
  if (newFormInline.value.id) {
    //不是新建---才会进行查询------新建的话,肯定还没有结算单位了
    loading_customer_settle.value = true;
    console.log(newFormInline.value.id);
    const { data } = await http_get_array("/settle/listByCustomerId", { customerId: newFormInline.value.id });
    list_customer_settle.value = data;
    loading_customer_settle.value = false;
  }
};
const currSettleCustomerId = ref();

const list_dim_customer = ref([]);
const loading_dim_customer = ref(false);
const querySettleCustomerByNameDim = async custNameDim => {
  if (!custNameDim) {
    return;
  }
  loading_dim_customer.value = true;
  const { data } = await http_get_array("/customer/getByNameDim", { name: custNameDim });
  list_dim_customer.value = data;
  loading_dim_customer.value = false;
};
const addSettleCustomer = () => {
  //1.先判断左边是否已有此客户
  let left_customer = list_customer_settle.value.find(item => item.settleCustomerId == currSettleCustomerId.value);
  if (left_customer) {
    return message("此结算客户已存在,不需添加", { type: "warning" });
  }
  //2.然后再找到这个客户
  let findCustomer = list_dim_customer.value.find(item => item.id == currSettleCustomerId.value);

  list_customer_settle.value.unshift({
    settleCustomerId: findCustomer.id,
    settleCustomerName: findCustomer.name
  });
};
const removeSettleCustomer = index => {
  list_customer_settle.value.splice(index, 1);
};
defineExpose({ getRef, list_customer_settle });
</script>

<template>
  <div class="pb-8">
    <el-tabs v-model="activeName" @tab-click="handleClick">
      <el-tab-pane label="基础信息" name="one">
        <el-form ref="ruleFormRef" :model="newFormInline" class="mr-6" label-width="100px" :rules="formRules">
          <el-row>
            <el-col :span="24">
              <el-form-item label="名称" prop="name" autocom>
                <el-input v-model="newFormInline.name" size="small" clearable placeholder="请输入名称" />
              </el-form-item>
            </el-col>
          </el-row>
          <el-row>
            <el-col :span="12">
              <el-form-item label="联系人">
                <el-input v-model="newFormInline.linkman" size="small" clearable placeholder="请输入联系人" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="手机号" prop="mobile">
                <el-input v-model="newFormInline.mobile" size="small" clearable placeholder="请输入手机号" />
              </el-form-item>
            </el-col>
          </el-row>
          <el-row>
            <el-col :span="12">
              <el-form-item label="所属机构" prop="deptId" autocom>
                <el-select
                  v-model="newFormInline.deptId"
                  size="small"
                  clearable
                  popper-class="warehouse-select-dropdown"
                  placeholder="请选择">
                  <template #header>
                    <el-input v-model="dept_name_dim" style="width: 320px" placeholder="请输入" size="small" />
                    <el-tabs v-model="tab_index_dept" size="small" style="margin-top: 12px" @tab-click="tabClickDept">
                      <el-tab-pane label="门店" :name="0" />
                      <el-tab-pane label="配送中心" :name="1" />
                      <el-tab-pane label="加工中心" :name="2" />
                    </el-tabs>
                  </template>
                  <el-option v-for="item in list_dept_filter" :key="item.id" :label="item.deptName" :value="item.id" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="类别" prop="custTypeId" autocom>
                <el-cascader
                  v-model="newFormInline.custTypeId"
                  class="w-full"
                  size="small"
                  :options="listdata_tree_goodsTypes"
                  :props="{
                    value: 'id',
                    label: 'name',
                    emitPath: false
                  }"
                  clearable
                  placeholder="请选择类别">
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
                  size="small"
                  :options="regionData"
                  @change="handleChange" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="详细地址" autocom>
                <el-input v-model="newFormInline.detailAddress" size="small" clearable placeholder="请输入详细地址" />
              </el-form-item>
            </el-col>
          </el-row>
          <el-row>
            <el-col :span="24">
              <el-form-item label="客户属性">
                <el-radio-group v-model="newFormInline.custAttr" size="small">
                  <el-radio label="终端客户" :value="1" />
                  <el-radio label="渠道客户" :value="2" />
                  <el-radio label="合作伙伴" :value="3" />
                </el-radio-group>
              </el-form-item>
            </el-col>
          </el-row>
          <el-row>
            <el-col :span="12">
              <el-form-item label="区域属性">
                <el-select v-model="newFormInline.custAreId" size="small" clearable placeholder="请选择区域属性">
                  <el-option v-for="item in list_area_property" :key="item.id" :label="item.name" :value="item.id" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="上级客户" autocom>
                <el-cascader
                  v-model="newFormInline.parentId"
                  class="w-full"
                  size="small"
                  filterable
                  :options="listdata_tree_customer"
                  :props="{
                    value: 'id',
                    label: 'name',
                    emitPath: false,
                    checkStrictly: true
                  }"
                  clearable
                  placeholder="请选择父级">
                  <template #default="{ node, data }">
                    <span>{{ data.name }}</span>
                    <span v-if="!node.isLeaf"> ({{ data.children.length }}) </span>
                  </template>
                </el-cascader>
              </el-form-item>
            </el-col>
          </el-row>
        </el-form>
      </el-tab-pane>
      <el-tab-pane label="结算单位" name="two">
        <div class="flex justify-between">
          <div>
            <el-table :data="list_customer_settle" style="width: 100%" :loading="loading_customer_settle">
              <el-table-column type="index" label="序号" align="center" width="90" />
              <el-table-column prop="settleCustomerName" label="结算客户" width="240" showOverflowTooltip />
              <el-table-column label="操作" width="120">
                <template #default="{ index }">
                  <el-button size="small" plain link type="primary" @click="removeSettleCustomer(index)"
                    >移除
                  </el-button>
                </template>
              </el-table-column>
            </el-table>
          </div>
          <div>
            <div>
              <el-select
                v-model="currSettleCustomerId"
                size="small"
                clearable
                style="width: 220px; margin-bottom: 12px"
                placeholder="请选择结算客户"
                :loading="loading_dim_customer"
                filterable
                reserve-keyword
                :remote-method="querySettleCustomerByNameDim"
                :remote="true">
                <el-option v-for="item in list_dim_customer" :key="item.id" :label="item.name" :value="item.id" />
              </el-select>
            </div>
            <el-button size="small" style="float: right" @click="addSettleCustomer">添加</el-button>
          </div>
        </div>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<style scoped lang="scss">
:deep(.el-form-item) {
  margin-bottom: 0;
}
</style>
<!--全局样式-->
<style lang="scss">
.warehouse-select-dropdown {
  .el-select-dropdown__header {
    border-bottom: none !important;
    font-size: 12px;
  }

  .el-select-dropdown__item {
    font-size: 12px;
  }
}

.el-cascader-panel {
  font-size: 12px;
}
</style>
