<script setup lang="ts">
import { useRenderIcon } from "@/components/ReIcon/src/hooks";
import Search from "@iconify-icons/ep/search";
import Refresh from "@iconify-icons/ep/refresh";
import Delete from "@iconify-icons/ep/delete";
import EditPen from "@iconify-icons/ep/edit-pen";
import Export from "@iconify-icons/ep/expand";
import AddFill from "@iconify-icons/ri/add-circle-line";
import { PureTableBar } from "@/components/RePureTableBar";
import { ref } from "vue";
import tree from "./tree.vue";
import { useSupplier } from "./hook";
import { SupplierType } from "@/utils/Common";
import Import from "@/assets/svg/import.svg";
import { downloadByUrl } from "@pureadmin/utils";
import ExcelJS from "exceljs";
import { message } from "@/utils/message";
import { http_post } from "@/api/system";

defineOptions({
  name: "SupplierHandler"
});
const formRef = ref();
const {
  columns,
  adaptiveConfig,
  pagination,
  dataList,
  searchObj,
  loading,
  list_mds,
  handleDelete,
  exportItems,
  openDialog,
  resetForm,
  onSearch
} = useSupplier();

function onSizeChange(val) {
  pagination.pageSize = val;
  onSearch();
}
const list_types = [
  {
    label: "全部",
    value: 0
  },
  {
    label: "门店供应商",
    value: SupplierType.NORMAL
  },
  {
    label: "集团供应商",
    value: SupplierType.ZB
  },
  // {
  //   label: '配送中心',
  //   value: SupplierType.PSZX
  // },
  {
    label: "临时供应商",
    value: SupplierType.TEMP
  }
];
function onCurrentChange(val) {
  pagination.currentPage = val;
  onSearch();
}
const page = supplierTypeId => {
  searchObj.supplierTypeId = supplierTypeId;
  onSearch();
};
const downloadfile = () => {
  downloadByUrl("https://www.lansdata.online:3000/lans_supplier_template.xlsx", "供应商模板.xlsx");
  // downloadByUrl("http://192.168.0.106:3000/lans_supplier_template.xlsx", "供应商模板.xlsx");
};
const ref_input_file = ref();
const importGoodsFile = () => {
  ref_input_file.value.click();
};
const upload_suppliers = ref([]);
const handlerFile = async e => {
  upload_suppliers.value = [];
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
          const supplierName = row.values[1];
          const supplierCode = row.values[2];
          const supplierCategory = row.values[3];
          const linkman = row.values[4];
          const phone = row.values[5] || "";
          const address = row.values[6] || "";
          const account = row.values[7];
          const password = row.values[8];
          const ps = row.values[9] || "";

          //必须是有名称,有单位才可以导入
          if (supplierName) {
            const supplier = {
              supplierName: supplierName,
              code: supplierCode,
              supplierTypeName: supplierCategory,
              linkman: linkman,
              mobile: phone,
              account: account,
              password: password,
              address: address,
              ps: ps
            };
            upload_suppliers.value.push(supplier);
          }
        }
      });
      if (upload_suppliers.value.length == 0) {
        return message("供应商列表不可为空！", { type: "error" });
      }
      message("资料上传中，请稍后...", { type: "info" });
      http_post("/supplier/uploadSuppliersFile", upload_suppliers.value)
        .then(res => {
          if (res.code == 200) {
            ref_input_file.value.value = "";
            message("共获取" + upload_suppliers.value.length + "条数据", {
              type: "success"
            });
            onSearch();
          }
        })
        .finally(() => {
          loading.value = false;
          e.target.value = "";
        });
    } catch (e) {
      loading.value = false;
      message("文件解析失败:" + e.toString(), { type: "error" });
    }
  } else {
    loading.value = false;
    message("请选择文件！", { type: "error" });
  }
};
</script>

<template>
  <div class="mt-2">
    <div class="bg-white flex items-center justify-between px-4">
      <el-form ref="formRef" inline size="small" :model="searchObj">
        <el-form-item prop="supplierName">
          <el-input v-model="searchObj.supplierName" clearable placeholder="供应商名称" />
        </el-form-item>
        <el-form-item prop="goodsName">
          <el-input v-model="searchObj.goodsName" clearable placeholder="货品名称" />
        </el-form-item>
        <el-form-item prop="mdId">
          <el-select v-model="searchObj.mdId" clearable filterable placeholder="请选择门店" style="width: 180px">
            <el-option v-for="(item, index) in list_mds" :key="index" :label="item.deptName" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item prop="type">
          <el-select v-model="searchObj.type" clearable style="width: 180px" placeholder="请选择类型">
            <el-option v-for="(item, index) in list_types" :key="index" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>

        <el-button type="primary" :icon="useRenderIcon(Search)" :loading="loading" @click="onSearch(true)">
          搜索
        </el-button>
        <el-button :icon="useRenderIcon(Refresh)" @click="resetForm(formRef)"> 重置 </el-button>
      </el-form>
      <div>
        <el-button size="small" type="primary" :icon="useRenderIcon(AddFill)" @click="openDialog('新增')">
          新建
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
      </div>
    </div>
    <div>
      <tree ref="treeRef" class="w-[24%] float-left mt-2 h-[100%]" @page="page" />
      <div class="float-right w-[75%] h-[100%]">
        <pure-table
          ref="tableRef"
          :border="true"
          adaptive
          :adaptiveConfig="adaptiveConfig"
          align-whole="center"
          :loading="loading"
          row-key="id"
          size="small"
          :data="dataList"
          :columns="columns"
          :pagination="pagination"
          :paginationSmall="true"
          :header-cell-style="{
            background: '#dcdcdc',
            color: '#000',
            borderColor: '#a29e9e'
          }"
          :cell-style="{
            borderColor: '#dcd7d7'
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
              @click="openDialog('编辑', row)">
              修改
            </el-button>
            <el-button
              class="reset-margin"
              link
              type="primary"
              size="small"
              :icon="useRenderIcon(Export)"
              @click="exportItems(row)">
              导出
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

      <!--      <PureTableBar title="供应商管理" :columns="columns" @refresh="onSearch">-->
      <!--        <template #buttons>-->
      <!--          <el-button-->
      <!--            type="primary"-->
      <!--            :icon="useRenderIcon(AddFill)"-->
      <!--            @click="openDialog('新增')"-->
      <!--          >-->
      <!--            新增供应商-->
      <!--          </el-button>-->
      <!--        </template>-->
      <!--        <template v-slot="{ size, dynamicColumns }">-->
      <!--          <pure-table-->
      <!--            ref="tableRef"-->
      <!--            :border="true"-->
      <!--            adaptive-->
      <!--            :adaptiveConfig="adaptiveConfig"-->
      <!--            align-whole="center"-->
      <!--            :loading="loading"-->
      <!--            row-key="id"-->
      <!--            size="small"-->
      <!--            :data="dataList"-->
      <!--            :columns="dynamicColumns"-->
      <!--            :pagination="pagination"-->
      <!--            @page-size-change="onSizeChange"-->
      <!--            @page-current-change="onCurrentChange"-->
      <!--            :paginationSmall="size === 'small' ? true : false"-->
      <!--            :header-cell-style="{-->
      <!--            background: 'var(&#45;&#45;el-table-row-hover-bg-color)',-->
      <!--            color: 'var(&#45;&#45;el-text-color-primary)'-->
      <!--          }"-->
      <!--          >-->
      <!--            <template #operation="{ row }">-->
      <!--              <el-button-->
      <!--                class="reset-margin"-->
      <!--                link-->
      <!--                type="primary"-->
      <!--                size="small"-->
      <!--                :icon="useRenderIcon(EditPen)"-->
      <!--                @click="openDialog('编辑', row)"-->
      <!--              >-->
      <!--                修改-->
      <!--              </el-button>-->
      <!--              <el-popconfirm title="是否确认删除?" @confirm="handleDelete(row)">-->
      <!--                <template #reference>-->
      <!--                  <el-button-->
      <!--                    class="reset-margin"-->
      <!--                    link-->
      <!--                    type="primary"-->
      <!--                    size="small"-->
      <!--                    :icon="useRenderIcon(Delete)"-->
      <!--                  >-->
      <!--                    删除-->
      <!--                  </el-button>-->
      <!--                </template>-->
      <!--              </el-popconfirm>-->
      <!--            </template>-->
      <!--          </pure-table>-->
      <!--        </template>-->
      <!--      </PureTableBar>-->
    </div>
  </div>
</template>
<style scoped>
:deep(.el-form-item) {
  margin: 8px 16px;
}
:deep(.el-table th.el-table__cell) {
  background-color: transparent;
}
</style>
