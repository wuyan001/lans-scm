<script setup lang="ts">
import tree from "./tree.vue";
import { PureTableBar } from "@/components/RePureTableBar";
import { useColumns } from "./utils/hook";
import Plus from "@iconify-icons/ep/plus";
import Import from "@/assets/svg/import.svg";
import Delete from "@iconify-icons/ep/delete";
import EditPen from "@iconify-icons/ep/edit-pen";
import Export from "@iconify-icons/ep/expand";
import { useRenderIcon } from "@/components/ReIcon/src/hooks";
import { ref } from "vue";
import { downloadByUrl } from "@pureadmin/utils";
import ExcelJS from "exceljs";
import { http_post, saveOrUpdate } from "@/api/system";
import { message } from "@/utils/message";
import { list_material_types } from "@/utils/Common";

const formRef = ref();
// const list_material_types2 = ref([...list_material_types]);
//
// list_material_types2.value.unshift({
//   label: "全部",
//   value: 0
// });
defineOptions({
  name: "GoodsHandle"
});

const {
  columns,
  pagination,
  adaptiveConfig,
  loading,
  listData,
  form,
  onSearch,
  resetForm,
  onSizeChange,
  onCurrentChange,
  openDialog,
  exportItems,
  handleDelete
} = useColumns();

const onSearch2 = () => {
  form.goodsTypeId = null;
  onSearch();
};

const page = goodsTypeId => {
  form.goodsTypeId = goodsTypeId;
  onSearch();
};
const downloadfile = () => {
  downloadByUrl("https://www.lansdata.online:3000/lans_goods_template.xlsx", "货品模板.xlsx");
};
const ref_input_file = ref();
const importGoodsFile = () => {
  ref_input_file.value.click();
};
const upload_goods = ref([]);
const handlerFile = async e => {
  upload_goods.value = [];
  const file = e.target.files[0];
  loading.value = true;
  if (file) {
    const arrayBuffer = await file.arrayBuffer();
    const workbook = new ExcelJS.Workbook();
    try {
      await workbook.xlsx.load(arrayBuffer);
      // 获取第一个工作表
      const worksheet = workbook.getWorksheet(1);
      message("资料解析中，请稍后...", { type: "info" });
      worksheet?.eachRow((row, rowNumber) => {
        if (rowNumber > 1) {
          //第一行是title
          const goodsName = row.values[1];
          const goodsCode = row.values[2];
          const goodsSpec = row.values[3];
          const goodsUnit = row.values[4];
          const goodsType = row.values[5] || "未知";
          const supplierName = row.values[6] || "";
          const price = row.values[7] || "";

          //必须是有名称,有单位才可以导入
          if (goodsName && goodsUnit) {
            const goods = {
              name: goodsName,
              code: goodsCode,
              spec: goodsSpec,
              unit_base: goodsUnit,
              goodsType: goodsType,
              supplierName: supplierName,
              price: price
            };
            upload_goods.value.push(goods);
          }
        }
      });
      if (upload_goods.value.length == 0) {
        return message("商品列表不可为空！", { type: "error" });
      }
      message("资料上传中，请稍后...", { type: "info" });
      http_post("/goods/uploadGoodsFile", upload_goods.value)
        .then(res => {
          if (res.code == 200) {
            ref_input_file.value.value = "";
            message("共获取" + upload_goods.value.length + "条数据", {
              type: "success"
            });
            onSearch2();
          }
        })
        .finally(() => (loading.value = false));
    } catch (e) {
      loading.value = false;
      message("文件解析失败:" + e.toString(), { type: "error" });
    }
  } else {
    loading.value = false;
  }
};
</script>

<template>
  <div>
    <div class="flex justify-between items-center bg-white mt-2 py-3 pl-2">
      <div class="flex items-center">
        <el-form ref="formRef" :model="form" inline>
          <el-form-item prop="goodsName">
            <el-input
              v-model="form.goodsName"
              size="small"
              class="!w-[200px] mr-3"
              placeholder="物料名称/简拼"
              clearable
              @keyup.enter="onSearch2" />
            <el-input
              v-model="form.barCode"
              size="small"
              class="!w-[200px] mr-3"
              placeholder="物料条码"
              clearable
              @keyup.enter="onSearch2" />

            <el-select
              v-model="form.materialTypes"
              collapse-tags
              :max-collapse-tags="1"
              multiple
              clearable
              placeholder="请选择"
              class="!w-[200px] mr-3">
              <el-option
                v-for="item in list_material_types"
                :key="item.value"
                :label="item.label"
                :value="item.value" />
            </el-select>

            <el-input
              v-model="form.goodsCode"
              size="small"
              class="!w-[200px] mr-3"
              placeholder="物料编码"
              clearable
              @keyup.enter="onSearch2" />
            <el-button type="primary" size="small" @click="onSearch2">搜索</el-button>
            <el-button plain size="small" @click="resetForm(formRef)"> 重置</el-button>
          </el-form-item>
        </el-form>
      </div>
      <div class="flex items-center">
        <div class="flex justify-start items-center">
          <!--          class="!text-white !bg-fuchsia-400"-->

          <el-button
            size="small"
            style="background-color: #fc8416; color: white"
            :icon="useRenderIcon(Plus)"
            @click="openDialog('创建物料')"
            >新建
          </el-button>
          <el-button
            size="small"
            class="box-border !bg-transparent !border-0 hover:!border-[1px]"
            :icon="useRenderIcon(Import)"
            @click="downloadfile"
            >模板下载
          </el-button>
          <el-button
            size="small"
            class="box-border !bg-transparent !border-0 hover:!border-[1px]"
            :icon="useRenderIcon(Import)"
            @click="importGoodsFile"
            >数据导入
          </el-button>
          <input ref="ref_input_file" type="file" hidden accept=".xlsx" @change="handlerFile" />
          <el-button
            size="small"
            class="box-border !bg-transparent !border-0 hover:!border-[1px]"
            :icon="useRenderIcon(Export)"
            @click="exportItems"
            >数据导出
          </el-button>
        </div>
      </div>
    </div>
    <tree ref="treeRef" class="w-[24%] float-left mt-2 h-[100%]" @page="page" />
    <div class="float-right w-[75%] h-[100%]">
      <pure-table
        ref="tableRef"
        :data="listData"
        :columns="columns"
        adaptive
        :border="true"
        align-whole="center"
        size="small"
        :loading="loading"
        :adaptiveConfig="adaptiveConfig"
        row-key="id"
        :pagination="pagination"
        :header-cell-style="{
          background: 'var(--el-table-row-hover-bg-color)',
          color: 'var(--el-text-color-primary)'
        }"
        @page-size-change="onSizeChange"
        @page-current-change="onCurrentChange">
        <template #operation="{ row }">
          <el-button
            class="reset-margin"
            link
            type="primary"
            size="small"
            :icon="useRenderIcon(EditPen)"
            @click="openDialog('编辑物料', row)">
            修改
          </el-button>
          <el-popconfirm title="是否确认删除?" @confirm="handleDelete(row)">
            <template #reference>
              <el-button class="reset-margin" link type="primary" size="small" :icon="useRenderIcon(Delete)">
                删除
              </el-button>
            </template>
          </el-popconfirm>
        </template>
      </pure-table>
    </div>
  </div>
</template>
<style lang="scss" scoped>
:deep(.el-form--inline .el-form-item) {
  margin-bottom: 0px !important;
}
:deep(.el-select__wrapper) {
  min-height: 24px;
  padding: 2px 6px;
  font-size: 12px;
  color: var(--el-input-text-color, var(--el-text-color-regular));
}
</style>
