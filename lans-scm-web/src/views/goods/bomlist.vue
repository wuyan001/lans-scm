<script setup lang="ts">
import { ref } from "vue";
import { useHooks } from "./bomlisthook";
import { list_material_types } from "@/utils/Common";

import { http_get, http_get_array, http_post } from "@/api/system";
import { VueDraggable } from "vue-draggable-plus";
import { message } from "@/utils/message";

defineOptions({
  name: "BomList"
});
// const list_material_types2 = ref(
//   list_material_types.filter(item => item.value != MaterilialType.MATERIAL && item.value != MaterilialType.SUBSTANCE)
// );
// list_material_types2.value.unshift({
//   label: "全部",
//   value: 0
// });
// const list_material_types = [
//   {
//     label: "全部",
//     value: 0
//   },
//   {
//     label: "半成品",
//     value: MaterilialType.MIDDLEWARE
//   },
//   {
//     label: "成品",
//     value: MaterilialType.FINALPRODUCT
//   }
// ];
const {
  formRef,
  loading,
  list_left_data,
  columns,
  resetForm,
  onSizeChange,
  openReplaceDialog,
  // list_spu,
  onCurrentChange,
  columns_right,
  onSearch,
  form,
  adaptiveConfig,
  pagination
} = useHooks();
const tableRef = ref();
const select_sku_left = ref();

const handleCurrentChange = row => {
  //点击左边--可以传过来对象
  //但是--当有分页时,直接跳转分页---会传过来分页的序号
  console.log(row);
  if (!row || !row.id) return;
  select_sku_left.value = row;

  loadingRight.value = true;
  //查询他的bom
  http_get_array("/bom/getBomByGoodsId", { goodsId: select_sku_left.value.id })
    .then(res => {
      listbom_detai.value = res.data;
    })
    .finally(() => (loadingRight.value = false));
};
const list_bom_goods = ref([]);
const copyBomGoodsId = ref();
const listbom_detai = ref([]);
const loadingRight = ref(false);
const list_dim_goods = ref([]);
const select_goodsId = ref();
const loading_search_goods = ref(false);
let debounceTimer;
const dimSearchGoods = async val => {
  // console.log(val);
  clearTimeout(debounceTimer);
  if (!val) {
    // list_dim_goods.value = [];
    return;
  }
  debounceTimer = setTimeout(() => {
    http_get_array("/bom/searchGoodsDim", { goodsName: val }).then(res => {
      if (res.code == 200) {
        list_dim_goods.value = res.data;
      }
    });
  }, 500);
};
const addGoods = () => {
  const goods = list_dim_goods.value.find(item => item.goods.id === select_goodsId.value);
  if (goods) {
    listbom_detai.value.unshift(goods);
  }
};
const removeGoods = (index, row) => {
  console.log(row);
  //如果id存在---并且替换物数量>0,那么就需要同步服务器
  // if (row.id && row.replaceCount > 0) {
  //   http_get("/bom/removeBomReplace", { goodsBomId: select_sku_left.value.id, goods1Id: row.goods.id }).then(res => {
  //     if (res.code == 200) {
  //       listbom_detai.value.splice(index, 1);
  //     }
  //   });
  // } else {
  //   listbom_detai.value.splice(index, 1);
  // }

  listbom_detai.value.splice(index, 1);
};
const saveBom = () => {
  if (!select_sku_left.value) return message("请选择一个组件", { type: "warning" });
  // if (listbom_detai.value.length === 0) { //等于0为删除
  //   return message("至少需要一个bom项", { type: "warning" });
  // }
  //查找数量是否都有了
  let noCount = listbom_detai.value.filter(item => !item.count);
  if (noCount.length > 0) {
    return message("数量属于必填项", { type: "warning" });
  }
  // const list_bom_detail = [...listbom_detai.value];
  // list_bom_detail.forEach(item => {
  //   item.goodsId = item.id;
  // });

  loadingRight.value = true;
  //进行保存
  const bom = {
    goodsId: select_sku_left.value.id,
    list_items: listbom_detai.value
  };
  http_post("/bom/saveOrUpdate", bom)
    .then(res => {
      if (res.code == 200) {
        select_sku_left.value.hasBom = listbom_detai.value.length != 0; //不等于0为删除--没有bom了
        message("保存成功", { type: "success" });
      }
    })
    .finally(() => (loadingRight.value = false));
};
const loading_bom_goods = ref(false);
const searchBomByGoodsNameDim = val => {
  // console.log(val);
  clearTimeout(debounceTimer);
  if (!val) {
    // list_dim_goods.value = [];
    return;
  }
  debounceTimer = setTimeout(() => {
    http_get_array("/bom/searchBomByGoodsNameDim", { goodsName: val }).then(res => {
      if (res.code == 200) {
        list_bom_goods.value = res.data;
      }
    });
  }, 500);
};
const copybom = () => {
  if (!copyBomGoodsId.value) return message("请选择被拷贝的组件", { type: "warning" });

  loadingRight.value = true;
  //查询他的bom
  http_get_array("/bom/getBomByGoodsId", { goodsId: copyBomGoodsId.value })
    .then(res => {
      listbom_detai.value = res.data;
    })
    .finally(() => (loadingRight.value = false));
};
</script>

<template>
  <div class="flex">
    <div class="w-[60%]">
      <div class="h-[70px] flex items-center">
        <el-form ref="formRef" :model="form" inline>
          <el-form-item prop="goodsName">
            <el-input
              v-model="form.goodsName"
              size="small"
              class="!w-[200px] mr-3"
              placeholder="组件名称/简拼"
              clearable
              @keyup.enter="onSearch" />
            <!--            <el-select v-model="form.materialType" class="!w-[200px] mr-3">-->
            <!--              <el-option-->
            <!--                v-for="item in list_material_types"-->
            <!--                :key="item.value"-->
            <!--                :label="item.label"-->
            <!--                :value="item.value" />-->
            <!--            </el-select>-->
            <!--            <el-select v-model="form.spuId" clearable class="!w-[200px] mr-3">-->
            <!--              <el-option v-for="item in list_spu" :key="item.id" :label="item.name" :value="item.id" />-->
            <!--            </el-select>-->
            <el-button type="primary" size="small" @click="onSearch">搜索</el-button>
            <el-button plain size="small" @click="resetForm(formRef)"> 重置</el-button>
          </el-form-item>
        </el-form>
      </div>

      <pure-table
        ref="tableRef"
        :data="list_left_data"
        :columns="columns"
        adaptive
        :border="true"
        highlight-current-row
        align-whole="center"
        size="small"
        :loading="loading"
        :adaptiveConfig="adaptiveConfig"
        row-key="id"
        :pagination="pagination"
        :header-cell-style="{
          background: '#dcdcdc',
          color: '#000',
          borderColor: '#a29e9e'
        }"
        :cell-style="{
          borderColor: '#dcd7d7'
        }"
        @current-change="handleCurrentChange"
        @page-size-change="onSizeChange"
        @page-current-change="onCurrentChange">
        <!--        <template #operation="{ row }">-->
        <!--          <el-button-->
        <!--            class="reset-margin"-->
        <!--            link-->
        <!--            type="primary"-->
        <!--            size="small"-->
        <!--            :icon="useRenderIcon(EditPen)"-->
        <!--            @click="openDialog('编辑物料', row)">-->
        <!--            修改-->
        <!--          </el-button>-->
        <!--          <el-popconfirm title="是否确认删除?" @confirm="handleDelete(row)">-->
        <!--            <template #reference>-->
        <!--              <el-button class="reset-margin" link type="primary" size="small" :icon="useRenderIcon(Delete)">-->
        <!--                删除-->
        <!--              </el-button>-->
        <!--            </template>-->
        <!--          </el-popconfirm>-->
        <!--        </template>-->
      </pure-table>
    </div>
    <div class="w-[40%]">
      <div class="pr-4 h-[70px] flex flex-col align-middle">
        <div class="flex">
          <el-select
            v-model="copyBomGoodsId"
            remote
            clearable
            :remote-method="searchBomByGoodsNameDim"
            :loading="loading_bom_goods"
            class="!w-[240px] mr-3"
            filterable
            size="small">
            <el-option v-for="item in list_bom_goods" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
          <el-button plain size="small" @click="copybom"> 拷贝BOM</el-button>
        </div>
        <div class="mt-2">
          <el-select
            v-model="select_goodsId"
            filterable
            remote
            clearable
            size="small"
            reserve-keyword
            placeholder="请输入bom项"
            :remote-method="dimSearchGoods"
            :loading="loading_search_goods"
            style="width: 240px">
            <el-option
              v-for="(item, index) in list_dim_goods"
              :key="index"
              :label="item.goods.name"
              :value="item.goods.id" />
          </el-select>
          <el-button type="primary" class="ml-4" size="small" @click="addGoods">添加</el-button>
          <el-button type="primary" class="ml-4" size="small" @click="saveBom">保存</el-button>
        </div>
      </div>
      <VueDraggable v-model="listbom_detai" target="tbody" :animation="150">
        <pure-table
          :data="listbom_detai"
          :columns="columns_right"
          row-key="id"
          border
          align-whole="center"
          size="small"
          :loading="loadingRight"
          :header-cell-style="{
            background: '#dcdcdc',
            color: '#000',
            borderColor: '#a29e9e'
          }"
          :cell-style="{
            borderColor: '#dcd7d7'
          }"
          :tree-props="{
            hasChildren: 'hasChildren',
            children: 'children'
          }">
          <template #operation="{ row, index }">
            <el-popconfirm title="是否确认移除?" @confirm="removeGoods(index, row)">
              <template #reference>
                <el-button class="reset-margin" link type="primary" size="small">移除</el-button>
              </template>
            </el-popconfirm>

            <el-button
              class="reset-margin"
              link
              type="primary"
              size="small"
              @click="openReplaceDialog(select_sku_left, row)"
              >替换</el-button
            >
          </template>
        </pure-table>
      </VueDraggable>
    </div>
  </div>
</template>

<style scoped lang="scss">
:deep(.el-form--inline .el-form-item) {
  margin-bottom: 0px !important;
}

:deep(.el-select__wrapper) {
  min-height: 24px;
  padding: 2px 6px;
  font-size: 12px;
  color: var(--el-input-text-color, var(--el-text-color-regular));
}

:deep(.el-input__wrapper) {
  box-shadow: none;
}
</style>
