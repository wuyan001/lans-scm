<script setup lang="ts">
import { FormRules } from "element-plus";
import { reactive, ref, onMounted, computed } from "vue";
import { GoodsFormProps } from "./utils/types";
import { handleTree } from "@/utils/tree";
import { getList, http_get, http_get_array, http_post } from "@/api/system";
import { MaterilialTypes, SupplierType, list_material_types, SaleTypes } from "@/utils/Common";
import { message } from "@/utils/message";

const props = withDefaults(defineProps<GoodsFormProps>(), {
  formInline: () => ({
    id: 0,
    name: "",
    code: "",
    materialTypes: "",
    materialTypesArr: [],
    saleType: SaleTypes.CCP,
    goodsTypeId: null,
    goodsTypeName: "",
    updateTime: "",
    updateBy: "",
    order_num: 1,
    workHour: null,
    sn: false,
    barCode: "",
    expiration: 0,
    // spuId: null,
    taxrate: "",
    pi: "",
    sm: "",
    spec: "",
    list_supplier_ids: [],
    list_zbSupplier_ids: [],
    list_mdSupplier_ids: [],
    list_suppliers_zb: [],
    // price: 0,
    status: 1,
    list_units: [{ unitId: null, currUnitName: "", ratio: 1, type: 1 }],
    unit_base_id: null,
    unit_order_id: null,
    // unit_weight_id: null,
    daycare: false,
    listSaleAttachGoods: [{}, {}, {}],
    spuProduct: false,
    pid: null,
    list_skus: []
  })
});
const newFormInline = ref(props.formInline);
//主计量单位（type=1）只有一条，其余均为辅计量单位
const unit_main = computed(() => newFormInline.value.list_units.find(item => item.type === 1));
const list_md_ids = ref([]);

// const list_sale_attach_goods = ref([{}, {}, {}]);

function changeUnit(row, unit_id) {
  //单位名称不能重复
  if (unit_id && newFormInline.value.list_units.some(item => item !== row && item.unitId === unit_id)) {
    message("该单位已存在,不能重复选择", { type: "warning" });
    row.unitId = null;
    row.currUnitName = "";
    return;
  }
  const unit = listdata_units.value.find(item => item.id === unit_id);
  row.currUnitName = unit ? unit.name : "";
  if (row.type === 1) {
    //主计量变化时同步基础单位字段
    newFormInline.value.unit_base_id = unit_id ?? null;
    newFormInline.value.unit_order_id = unit_id ?? null;
  }
}

const addUnit = () => {
  newFormInline.value.list_units.push({ unitId: null, currUnitName: "", ratio: 1, type: 3 });
};

const removeUnit = index => {
  const row = newFormInline.value.list_units[index];
  if (row.type === 1) {
    message("主计量单位不能删除", { type: "warning" });
    return;
  }
  newFormInline.value.list_units.splice(index, 1);
};

const ruleFormRef = ref();
const formRules = reactive<FormRules>({
  goodsTypeId: [{ required: true, message: "请选择类别", trigger: "change" }],
  name: [{ required: true, message: "请输入名称", trigger: "blur" }],
  unit_base_id: [{ required: true, message: "请选择主计量单位", trigger: "change" }],
  list_mdSupplier_ids: [{ required: true, message: "请选择供应商", trigger: "change" }]
});
const listdata_tree_units = ref([]);
const listdata_units = ref([]);
const listdata_tree_goodsTypes = ref([]);
const list_mds = ref([]);
const list_suppliers = ref([]);
const list_suppliers_md = ref([]);
const list_suppliers_zb = ref([]);
// const list_spus = ref([]);
onMounted(async () => {
  // const [result_units, result_goodstype, result_suppliers] = await Promise.all([
  //   getList("/unit/list"),
  //   getList("/goodsType/list"),
  //   getList("/supplier/list")
  // ]);

  const { data } = await http_get("/goods/getGoodsAttrInfo", { goodsId: props.formInline.id });

  let result_units = data.list_unit;
  let result_goodstype = data.list_goodsType;
  let result_suppliers = data.list_supplier;

  listdata_units.value = result_units;
  list_suppliers.value = result_suppliers;
  list_suppliers_md.value = result_suppliers.filter(
    item => item.type === SupplierType.NORMAL || item.type === SupplierType.PSZX
  );
  list_suppliers_zb.value = result_suppliers.filter(item => item.type === SupplierType.ZB);

  changeMdSuppliers(props.formInline.list_mdSupplier_ids);

  listdata_tree_units.value = handleTree(result_units);

  const newGoodstypeData = handleTree(result_goodstype);
  listdata_tree_goodsTypes.value = formatHigherDeptOptions(newGoodstypeData);

  //初始化--初始化--规则

  newFormInline.value.unit_base_id = unit_main.value?.unitId ?? null;
  newFormInline.value.unit_order_id = unit_main.value?.unitId ?? null;

  //获取配件包
  let list_sale_goods = data.list_sale_goods;
  if (list_sale_goods.length == 0) {
    newFormInline.value.listSaleAttachGoods = [{}, {}, {}];
  } else {
    newFormInline.value.listSaleAttachGoods = list_sale_goods;
  }
  //获取类别下的特征值
  list_optionSets.value = data.list_option_goodsType;
  //获取他下的skus
  newFormInline.value.list_skus = data.list_skus;
  //
  // if (newFormInline.value.id > 0) {
  //   http_get_array("/goodsSaleAttach/getAttachSaleGoodsBySaleGoodsId", {
  //     saleGoodsId: props.formInline.id
  //   }).then(res => {
  //     if (res.code == 200) {
  //       if (res.data.length == 0) {
  //         newFormInline.value.listSaleAttachGoods = [{}, {}, {}];
  //       } else {
  //         newFormInline.value.listSaleAttachGoods = res.data;
  //       }
  //     }
  //   });
  // }

  //获取类别下的特征值和skus
  // http_get_array("/optionSet/listByGoodsTypeId", { goodsTypeId: newFormInline.value.goodsTypeId }).then(res => {
  //   if (res.code == 200) {
  //     list_optionSets.value = res.data;
  //   } else {
  //     message(res.msg, { type: "warning" });
  //   }
  // });
  //获取他下的skus
  // http_get_array("/goods/getSkusByGoodsId", { goodsId: newFormInline.value.id }).then(res => {
  //   if (res.code == 200) {
  //     newFormInline.value.list_skus = res.data;
  //   } else {
  //     message(res.msg, { type: "warning" });
  //   }
  // });
});

const changeMdSuppliers = list_select_supplier_ids => {
  list_mds.value = [];
  list_md_ids.value = [];
  const list_select_suppliers = list_suppliers.value.filter(item => list_select_supplier_ids.includes(item.id));
  const list_result = list_select_suppliers.flatMap(item => item.list_shops);

  list_result.forEach(item => {
    if (!list_md_ids.value.includes(item.id)) {
      list_md_ids.value.unshift(item.id);
      list_mds.value.unshift(item);
    }
  });
};

function formatHigherDeptOptions(treeList) {
  // 根据返回数据的status字段值判断追加是否禁用disabled字段，返回处理后的树结构，用于上级部门级联选择器的展示（实际开发中也是如此，不可能前端需要的每个字段后端都会返回，这时需要前端自行根据后端返回的某些字段做逻辑处理）
  if (!treeList || !treeList.length) return;
  const newTreeList = [];
  for (let i = 0; i < treeList.length; i++) {
    treeList[i].disabled = treeList[i].status === 0 ? true : false;
    formatHigherDeptOptions(treeList[i].children);
    newTreeList.push(treeList[i]);
  }
  return newTreeList;
}

function getRef() {
  return ruleFormRef.value;
}

const handleProcessChange = val => {
  console.log(val);
};
defineExpose({ getRef });

const activeName = ref("first");
const loading_attach = ref(false);
const addAttach = () => {
  newFormInline.value.listSaleAttachGoods.push({});
};
const removeAttach = scope => {
  newFormInline.value.listSaleAttachGoods.splice(scope.$index, 1);
};
const changeTab = name => {
  if (name === "third" && newFormInline.value.id > 0) {
    // loading_attach.value = true;
    // http_get_array("/goodsSaleAttach/getAttachSaleGoodsBySaleGoodsId", {
    //   saleGoodsId: props.formInline.id
    // })
    //   .then(res => {
    //     if (res.code == 200) {
    //       if (res.data.length == 0) {
    //         newFormInline.value.listSaleAttachGoods = [{}, {}, {}];
    //       } else {
    //         newFormInline.value.listSaleAttachGoods = res.data;
    //       }
    //     }
    //   })
    //   .finally(() => {
    //     loading_attach.value = false;
    //   });
  } else if (name === "four") {
    //1.获取该类别下的所有标签和标签值
    http_get_array("/optionSet/listByGoodsTypeId", { goodsTypeId: newFormInline.value.goodsTypeId }).then(res => {
      if (res.code == 200) {
        list_optionSets.value = res.data;
      } else {
        message(res.msg, { type: "warning" });
      }
    });
  }
};
const loading_goods_search = ref(false);
const list_goods_items = ref([]);
const dimSearchGoods = async val => {
  if (val && val.length > 0) {
    loading_goods_search.value = true;
    const { data } = await http_get_array("/goods/listAttachGoodsByNameDim", {
      goodsName: val
    });
    list_goods_items.value = data;
    loading_goods_search.value = false;
  }
};
const changeGoods = (attachGoodsName, index) => {
  const selectGoods = list_goods_items.value.find(item => item.attachGoodsName == attachGoodsName);
  const item = newFormInline.value.listSaleAttachGoods[index];
  //将属性替换
  Object.assign(item, selectGoods);
};

const changeIsSpu = val => {
  //1.禁止嵌套多规格
  if (newFormInline.value.pid && newFormInline.value.pid > 0) {
    newFormInline.value.spuProduct = false;
    message("禁止嵌套多规格");
  }
  //前提是绑定了类别---需要进行限制吗?????
  if (newFormInline.value.goodsTypeId) {
    //可以获取对应类别绑定的标签了
  } else {
    newFormInline.value.spuProduct = false;
    message("请先选择类别");
  }
};
const list_optionSets = ref([]);
// const list_skus = ref([]);
const err_text = ref("");
const generateSku = () => {
  //1.获取选中的标签类
  let list_select_options = list_optionSets.value.filter(item => item.selectId);
  if (list_select_options.length == 0) {
    err_text.value = "请先选择标签类";
    return;
  }

  let optionValueIds = list_select_options.flatMap(item => item.id + ":" + item.selectId).join(",");
  //判断list_sku中是否已经存在了
  if (newFormInline.value.list_skus.some(item => item.optionValueIds == optionValueIds)) {
    err_text.value = "此规格已存在,无需重复创建";
    return;
  }

  err_text.value = "";
  // console.log(optionValueIds);
  //2.构建一个string类型的值
  let list_option_value = [];
  let list_option_value_simple = [];
  list_select_options.forEach(item => {
    let key = item.label;
    let value = item.values.find(item2 => item2.id == item.selectId);
    if (value) {
      let item_key_value = key + ":" + value.text;
      list_option_value.push(item_key_value);
      list_option_value_simple.push(value.text);
    }
  });
  let option_value_string = list_option_value.join(",");
  let option_value_simple_string = list_option_value_simple.join("/");
  // console.log(option_value_string);

  //2.生成一个sku
  newFormInline.value.list_skus.unshift({
    optionValueIds: optionValueIds,
    spec: option_value_simple_string,
    fullSpec: option_value_string
  });
};

const removeSku = index => {
  let item = newFormInline.value.list_skus[index];
  if (!item.id) {
    //id不存在---那么直接删除就可以
    newFormInline.value.list_skus.splice(index, 1);
  } else {
    //要是id存在----那么就需要去服务器上进行校验
    http_post("/goods/delById", item).then(res => {
      if (res.code == 200) {
        newFormInline.value.list_skus.splice(index, 1);
      } else {
        message(res.msg, { type: "warning" });
      }
    });
  }
};
const removeSelect = value => {
  //1.先找到他的标签值
  let option = list_optionSets.value.find(item => item.id == value.pid);
  if (option.selectId == value.id) {
    //取消选中
    option.selectId = null;
  } else {
    //进行选中
    err_text.value = "";
    option.selectId = value.id;
  }
};
</script>

<template>
  <div class="h-[50vh] overflow-y-auto">
    <el-form ref="ruleFormRef" :model="newFormInline" class="mr-6" label-width="100px" :rules="formRules">
      <el-tabs v-model="activeName" @tab-change="changeTab">
        <el-tab-pane label="基础信息" name="first">
          <el-row>
            <el-col :span="24">
              <el-form-item label="名称" prop="name" autocom>
                <el-input v-model="newFormInline.name" clearable placeholder="请输入名称" />
              </el-form-item>
            </el-col>
          </el-row>
          <el-row>
            <el-col :span="12">
              <el-form-item label="规格型号" autocom>
                <el-input
                  v-model="newFormInline.spec"
                  :rows="1"
                  maxlength="100"
                  :show-word-limit="true"
                  placeholder="" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="类别" prop="goodsTypeId" autocom>
                <el-cascader
                  v-model="newFormInline.goodsTypeId"
                  class="w-full"
                  :options="listdata_tree_goodsTypes"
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

          <span class="font-bold text-black text-base">单位管理</span>
          <hr class="text-gray-200 my-3" />
          <el-form-item prop="unit_base_id" label-width="0px">
            <el-table :data="newFormInline.list_units" class="unitTable" size="small" border style="width: 100%">
              <el-table-column type="index" label="序号" width="60" align="center" />
              <el-table-column label="类型" width="90" align="center">
                <template #default="{ row }">
                  <el-tag v-if="row.type === 1" size="small" type="primary">主计量</el-tag>
                  <el-tag v-else size="small" type="info">辅计量</el-tag>
                </template>
              </el-table-column>
              <el-table-column label="单位" min-width="140">
                <template #default="{ row }">
                  <el-cascader
                    v-model="row.unitId"
                    class="w-full"
                    :options="listdata_tree_units"
                    :show-all-levels="false"
                    :props="{
                      value: 'id',
                      label: 'name',
                      emitPath: false
                    }"
                    placeholder="请选择单位"
                    filterable
                    @change="val => changeUnit(row, val)">
                    <template #default="{ node, data }">
                      <span>{{ data.name }}</span>
                      <span v-if="!node.isLeaf"> ({{ data.children.length }}) </span>
                    </template>
                  </el-cascader>
                </template>
              </el-table-column>
              <el-table-column label="换算关系" min-width="220" align="center">
                <template #default="{ row }">
                  <span v-if="row.type === 1">标准单位</span>
                  <div v-else class="flex items-center justify-center">
                    <span class="whitespace-nowrap">1 {{ row.currUnitName || "辅计量" }} =</span>
                    <el-input-number
                      v-model="row.ratio"
                      class="mx-1"
                      style="width: 90px"
                      :min="0.01"
                      :controls="false"
                      :step="0.5"
                      :precision="2" />
                    <span class="whitespace-nowrap">{{ unit_main?.currUnitName || "主计量" }}</span>
                  </div>
                </template>
              </el-table-column>
              <el-table-column label="操作" width="90" align="center">
                <template #header>
                  <el-button type="primary" size="small" plain link @click="addUnit">新增</el-button>
                </template>
                <template #default="{ $index, row }">
                  <el-button v-if="row.type !== 1" type="primary" size="small" plain link @click="removeUnit($index)"
                    >移除</el-button
                  >
                </template>
              </el-table-column>
            </el-table>
          </el-form-item>

          <span class="font-bold text-black text-base">物料属性</span>
          <hr class="text-gray-200 my-3" />
          <!--          <el-row>-->
          <!--            <el-col :span="10">-->
          <!--              <el-form-item label="SPU" prop="materialType" autocom>-->
          <!--                <div class="flex items-center w-[100%]">-->
          <!--                  <el-select v-model="newFormInline.spuId" filterable clearable>-->
          <!--                    <el-option v-for="item in list_spus" :key="item.id" :label="item.name" :value="item.id" />-->
          <!--                  </el-select>-->
          <!--                  <el-tooltip-->
          <!--                    class="box-item"-->
          <!--                    effect="dark"-->
          <!--                    content="更换SPU后,选项值会被清空,请谨慎操作!"-->
          <!--                    placement="top-end">-->
          <!--                    <IconifyIconOnline icon="iconoir:warning-triangle-solid" width="70px" height="20px" />-->
          <!--                  </el-tooltip>-->
          <!--                </div>-->
          <!--              </el-form-item>-->
          <!--            </el-col>-->
          <!--            <el-col-->
          <!--              v-if="-->
          <!--                newFormInline.materialTypesArr.includes(MaterilialTypes.PROCESSSELF) ||-->
          <!--                newFormInline.materialTypesArr.includes(MaterilialTypes.PROCESSOUT)-->
          <!--              "-->
          <!--              :span="4">-->
          <!--              <el-form-item label="序列号" prop="sn" autocom>-->
          <!--                <el-switch-->
          <!--                  v-model="newFormInline.sn"-->
          <!--                  inline-prompt-->
          <!--                  :active-value="true"-->
          <!--                  :inactive-value="false"-->
          <!--                  active-text="是"-->
          <!--                  inactive-text="否" />-->
          <!--              </el-form-item>-->
          <!--            </el-col>-->
          <!--            <el-col-->
          <!--              v-if="-->
          <!--                newFormInline.materialTypesArr.includes(MaterilialTypes.PROCESSSELF) ||-->
          <!--                newFormInline.materialTypesArr.includes(MaterilialTypes.PROCESSOUT)-->
          <!--              "-->
          <!--              :span="8"-->
          <!--              :offset="2">-->
          <!--              <el-form-item label="工时" prop="sn" autocom>-->
          <!--                <el-input-number-->
          <!--                  v-model="newFormInline.workHour"-->
          <!--                  controls-position="right"-->
          <!--                  size="small"-->
          <!--                  style="width: 90px; margin-right: 12px"-->
          <!--                  :min="0"-->
          <!--                  :max="999"-->
          <!--                  :step="0" />-->
          <!--                <span>(h)</span>-->
          <!--              </el-form-item>-->
          <!--            </el-col>-->
          <!--          </el-row>-->
          <el-form-item label="存货属性" autocom>
            <el-checkbox-group v-model="newFormInline.materialTypesArr">
              <el-checkbox
                v-for="item in list_material_types"
                :key="item.value"
                :label="item.label"
                :value="item.value" />
            </el-checkbox-group>
          </el-form-item>
          <el-form-item v-if="newFormInline.materialTypesArr.includes(MaterilialTypes.SALE)" label="销售属性" autocom>
            <el-radio-group v-model="newFormInline.saleType" size="small">
              <el-radio :value="SaleTypes.CCP">产成品</el-radio>
              <el-radio :value="SaleTypes.BCP">半成品</el-radio>
              <el-radio :value="SaleTypes.OTHER">其他</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-row>
            <el-col :span="8">
              <el-form-item label="辅助属性" autocom>
                <el-checkbox v-model="newFormInline.spuProduct" label="多规格" @change="changeIsSpu" />
              </el-form-item>
            </el-col>
            <el-col
              v-if="
                newFormInline.materialTypesArr.includes(MaterilialTypes.PROCESSSELF) ||
                newFormInline.materialTypesArr.includes(MaterilialTypes.PROCESSOUT)
              "
              :span="4">
              <el-form-item label="序列号" prop="sn" autocom>
                <el-switch
                  v-model="newFormInline.sn"
                  inline-prompt
                  :active-value="true"
                  :inactive-value="false"
                  active-text="是"
                  inactive-text="否" />
              </el-form-item>
            </el-col>
            <el-col
              v-if="
                newFormInline.materialTypesArr.includes(MaterilialTypes.PROCESSSELF) ||
                newFormInline.materialTypesArr.includes(MaterilialTypes.PROCESSOUT)
              "
              :span="10"
              :offset="2">
              <el-form-item label="工时" prop="sn" autocom>
                <el-input-number
                  v-model="newFormInline.workHour"
                  controls-position="right"
                  size="small"
                  style="width: 90px; margin-right: 12px"
                  :min="0"
                  :step="1" />
                <span>(分钟)</span>
              </el-form-item>
            </el-col>
          </el-row>

          <span class="font-bold text-black text-base">物流属性</span>
          <hr class="text-gray-200 my-3" />
          <el-form-item label="日配" autocom>
            <el-radio-group v-model="newFormInline.daycare">
              <el-radio :value="false">否</el-radio>
              <el-radio :value="true">是</el-radio>
            </el-radio-group>
          </el-form-item>
          <span class="font-bold text-black text-base">储存管理</span>
          <hr class="text-gray-200 my-3" />
          <el-form-item label="存储方式" autocom>
            <el-input v-model="newFormInline.sm" clearable placeholder="请输入存储方式" />
          </el-form-item>
          <el-form-item label="条码" autocom>
            <el-input v-model="newFormInline.barCode" clearable placeholder="请输入条码" />
          </el-form-item>
          <el-form-item label="保质天数" autocom>
            <el-input-number v-model="newFormInline.expiration" :step="0.5" :min="0.5" controls-position="right" />
          </el-form-item>
        </el-tab-pane>
        <el-tab-pane label="供货关系" name="second">
          <el-form-item label="自采供应商" prop="list_mdSupplier_ids">
            <el-select
              v-model="newFormInline.list_mdSupplier_ids"
              clearable
              multiple
              collapse-tags
              collapse-tags-tooltip
              :max-collapse-tags="1"
              placeholder="请选择"
              filterable
              @change="changeMdSuppliers">
              <el-option v-for="item in list_suppliers_md" :key="item.id" :label="item.supplierName" :value="item.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="集采供应商">
            <el-select
              v-model="newFormInline.list_zbSupplier_ids"
              clearable
              multiple
              collapse-tags
              collapse-tags-tooltip
              :max-collapse-tags="1"
              placeholder="请选择"
              filterable
              @change="changeMdSuppliers">
              <el-option v-for="item in list_suppliers_zb" :key="item.id" :label="item.supplierName" :value="item.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="采购门店">
            <el-select
              v-model="list_md_ids"
              :disabled="true"
              collapse-tags
              collapse-tags-tooltip
              multiple
              clearable
              :max-collapse-tags="3"
              filterable
              placeholder="采购门店">
              <el-option v-for="item in list_mds" :key="item.id" :label="item.deptName" :value="item.id" />
            </el-select>
          </el-form-item>
        </el-tab-pane>
        <el-tab-pane label="配件" name="third">
          <el-table
            v-loading="loading_attach"
            :data="newFormInline.listSaleAttachGoods"
            class="saleTable"
            size="small"
            border
            style="width: 100%">
            <el-table-column type="index" label="序号" width="90" align="center" />
            <el-table-column prop="name" label="配件名称">
              <!--              <template #default="scope">-->
              <template #default="{ row, $index }">
                <el-select
                  v-model="row.attachGoodsName"
                  v-loading="loading_goods_search"
                  size="small"
                  placeholder="请输入配件名称"
                  clearable
                  filterable
                  remote
                  :remote-method="dimSearchGoods"
                  @change="val => changeGoods(val, $index)">
                  <el-option
                    v-for="item in list_goods_items"
                    :key="item.attachGoodsId"
                    :label="item.attachGoodsName"
                    :value="item.attachGoodsName" />
                </el-select>
              </template>
            </el-table-column>

            <el-table-column label="规格" prop="attachGoodsSpec" width="90" align="center" />
            <el-table-column label="单位" prop="attachGoodsUnit" width="90" align="center" />
            <el-table-column prop="attachGoodsCount" label="数量" width="90" align="center">
              <template #default="scope">
                <el-input-number
                  v-model="scope.row.attachGoodsCount"
                  controls-position="right"
                  size="small"
                  style="width: 100%"
                  :min="0"
                  :max="999"
                  :step="1" />
              </template>
            </el-table-column>
            <el-table-column label="操作" width="90" align="center">
              <template #header>
                <el-button type="primary" size="small" plain link @click="addAttach">新增</el-button>
              </template>
              <template #default="scope">
                <el-button type="primary" size="small" plain link @click="removeAttach(scope)">移除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <el-tab-pane v-if="newFormInline.spuProduct" label="辅助属性" name="four">
          <div>
            <div v-for="item in list_optionSets" :key="item.id">
              <div class="flex items-center">
                <!-- 固定 label 宽度 -->
                <span class="w-32 flex-shrink-0 font-medium">{{ item.label }}:</span>

                <!-- 横向滚动区域（关键修改） -->
                <div class="flex-1 min-w-0 overflow-x-auto">
                  <!-- 隐藏滚动条（可选） -->
                  <div class="inline-block whitespace-nowrap">
                    <!-- el-radio-group 必须是 inline-flex -->
                    <el-radio-group v-model="item.selectId" class="inline-flex">
                      <el-radio
                        v-for="item2 in item.values"
                        :key="item2.id"
                        size="small"
                        :value="item2.id"
                        class="w-24 flex-shrink-0"
                        @click.prevent="removeSelect(item2)">
                        {{ item2.text }}
                      </el-radio>
                    </el-radio-group>
                  </div>
                </div>
              </div>
            </div>
            <div class="mt-2 flex justify-end">
              <div class="flex items-center">
                <span class="text-red-500 text-[12px] mr-6">{{ err_text }}</span>
                <el-button type="primary" size="small" plain @click="generateSku">生成</el-button>
              </div>
            </div>
            <hr class="my-1 text-blue-500" />

            <el-table
              :data="newFormInline.list_skus"
              style="width: 100%; height: 40%"
              size="small"
              highlight-current-row
              border>
              <el-table-column type="index" label="序号" width="90" align="center" />
              <el-table-column prop="name" label="辅助属性">
                <template #default="{ row }">
                  <span>{{ row.spec }}</span>
                </template>
              </el-table-column>
              <el-table-column label="操作" width="90" align="center">
                <template #default="{ row, $index }">
                  <el-popconfirm title="确定删除吗？" @confirm="removeSku($index)">
                    <template #reference>
                      <el-button type="primary" size="small" plain link>删除</el-button>
                    </template>
                  </el-popconfirm>
                  <!--                  <el-button type="primary" size="small" plain link @click="removeSku($index)">移除</el-button>-->
                </template>
              </el-table-column>
            </el-table>
          </div>
        </el-tab-pane>
      </el-tabs>
    </el-form>
  </div>
</template>

<style lang="scss" scoped>
:deep(.cus-input .el-input__wrapper .el-input__inner) {
  text-align: center;
  //box-shadow: none;
}

.saleTable {
  :deep(.el-select__wrapper) {
    box-shadow: none !important;
  }

  :deep(.el-input__wrapper) {
    box-shadow: none !important;
  }
}
.unitTable {
  :deep(.el-select__wrapper) {
    box-shadow: none !important;
  }

  :deep(.el-input__wrapper) {
    box-shadow: none !important;
  }
}

.edittype {
  cursor: pointer;

  &:hover {
    color: #409eff;
  }
}
</style>
