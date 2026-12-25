<script setup lang="ts">
import { nextTick, ref } from "vue";
import { useHooks } from "./bomlisthook";
import { BomItemType, EnterpriseType, list_bom_item_types, list_material_types } from "@/utils/Common";

import { http_get, http_get_array, http_post } from "@/api/system";
import { handleTree } from "@/utils/tree";
import { VueDraggable } from "vue-draggable-plus";
import { message } from "@/utils/message";
import { downloadByUrl } from "@pureadmin/utils";
import ExcelJS from "exceljs";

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
  enterpriseType,
  // list_spu,
  onCurrentChange,
  columns_right,
  onSearch,
  form,
  adaptiveConfig,
  attrDialog,
  confirmAttr,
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
    //新增item默认净料率100,属性主料
    listbom_detai.value.unshift({
      ...goods,
      netRate: 100,
      type: BomItemType.MAIN
    });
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
  //餐饮企业---净料率必填---后端据此计算毛料量
  if (enterpriseType == EnterpriseType.CANYIN) {
    for (let i = 0; i < listbom_detai.value.length; i++) {
      const netRate = Number(listbom_detai.value[i].netRate);
      if (!listbom_detai.value[i].netRate || Number.isNaN(netRate) || netRate <= 0 || netRate > 100) {
        return message(`请填写第${i + 1}行的净料率(1~100)`, { type: "warning" });
      }
    }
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

// ===== 导入Excel弹窗 =====
const importVisible = ref(false);
const importing = ref(false);
// 导入/解析过程中的状态提示文案
const importingText = ref("");
const ref_input_file = ref();
const importForm = ref({
  fileName: "",
  list_items: [] as any[]
});

const openImport = () => {
  importForm.value = {
    fileName: "",
    list_items: []
  };
  importingText.value = "";
  if (ref_input_file.value) {
    ref_input_file.value.value = "";
  }
  importVisible.value = true;
};

const triggerSelectFile = () => {
  if (importing.value) {
    return;
  }
  ref_input_file.value?.click();
};

const getCellText = (value: any): string => {
  if (value === null || value === undefined) {
    return "";
  }
  if (typeof value === "object") {
    if (value instanceof Date) {
      return value.toISOString().slice(0, 10);
    }
    if ("richText" in value && Array.isArray(value.richText)) {
      return value.richText.map(item => item.text ?? "").join("");
    }
    if ("text" in value) {
      return String(value.text ?? "");
    }
    if ("result" in value) {
      return String(value.result ?? "");
    }
  }
  return String(value).trim();
};

const parseWorkbook = async (file: File) => {
  const arrayBuffer = await file.arrayBuffer();
  const workbook = new ExcelJS.Workbook();
  await workbook.xlsx.load(arrayBuffer);
  const worksheet = workbook.getWorksheet(1);
  if (!worksheet) {
    throw new Error("未找到工作表");
  }

  // 定位表头行---包含「菜名」的那一行
  let headerRowNumber = -1;
  let colGoodsName = -1;
  let colMaterialType = -1;
  let colMaterialName = -1;
  let colCount = -1;
  worksheet.eachRow((row, rowNumber) => {
    if (headerRowNumber > 0) {
      return;
    }
    let hasGoodsName = false;
    row.eachCell({ includeEmpty: true }, cell => {
      if (getCellText(cell.value) === "菜名") {
        hasGoodsName = true;
      }
    });
    if (hasGoodsName) {
      headerRowNumber = rowNumber;
      row.eachCell({ includeEmpty: true }, (cell, colNumber) => {
        const text = getCellText(cell.value);
        if (text === "菜名") {
          colGoodsName = colNumber;
        } else if (text === "类型") {
          colMaterialType = colNumber;
        } else if (text === "原料名称") {
          colMaterialName = colNumber;
        } else if (text.startsWith("份量")) {
          colCount = colNumber;
        }
      });
    }
  });

  if (headerRowNumber < 0 || colGoodsName < 0) {
    throw new Error("未找到表头行（需包含「菜名」）");
  }
  if (colMaterialName < 0 || colCount < 0) {
    throw new Error("表头缺少必要列：原料名称/份量(单位)");
  }

  const list_items: any[] = [];
  for (let rowNumber = headerRowNumber + 1; rowNumber <= worksheet.rowCount; rowNumber++) {
    const row = worksheet.getRow(rowNumber);
    const goodsName = getCellText(row.getCell(colGoodsName).value);
    const materialName = getCellText(row.getCell(colMaterialName).value);
    // 菜名或原料名称为空的行跳过
    if (!goodsName || !materialName) {
      continue;
    }
    const materialType = colMaterialType > 0 ? getCellText(row.getCell(colMaterialType).value) : "";
    const rawCount = getCellText(row.getCell(colCount).value).replace(/[,，\s]/g, "");
    // 份量为空默认按1处理;填写了但非数字或<=0的行跳过
    let count = 1;
    if (rawCount !== "") {
      const num = Number(rawCount);
      if (Number.isNaN(num) || num <= 0) {
        continue;
      }
      count = num;
    }
    list_items.push({
      goodsName,
      materialType,
      materialName,
      count
    });
  }
  return list_items;
};
//模板下载
const downloadfile = () => {
  downloadByUrl("https://www.lansdata.online:3000/lans_bom_template.xlsx", "BOM模板.xlsx");
};
const handlerFile = async (e: any) => {
  const file = e.target.files?.[0];
  if (!file) {
    return;
  }
  importing.value = true;
  importingText.value = `正在解析 ${file.name}，请稍后...`;
  importForm.value.fileName = "";
  importForm.value.list_items = [];
  // 先让弹窗把「解析中」的 loading 状态渲染并绘制出来，再执行 ExcelJS 解析（解析为同步耗时操作，会阻塞渲染）
  await nextTick();
  await new Promise(resolve => setTimeout(resolve, 100));
  try {
    const list_items = await parseWorkbook(file);
    if (list_items.length === 0) {
      message("未解析到有效的BOM数据，请检查文件内容", { type: "warning" });
      return;
    }
    importForm.value.fileName = file.name;
    importForm.value.list_items = list_items;
    message(`已解析 ${list_items.length} 条BOM原料数据`, { type: "success" });
  } catch (error: any) {
    message("文件解析失败：" + (error?.message ?? error?.toString()), { type: "error" });
  } finally {
    importing.value = false;
    importingText.value = "";
  }
};

// ===== 缺失货品创建弹窗 =====
const missingVisible = ref(false);
const missingSubmitting = ref(false);
const missingRows = ref<any[]>([]);
const list_units_tree = ref<any[]>([]);
const list_goodsTypes_tree = ref<any[]>([]);
const batchUnitId = ref<any>(null);
const batchGoodsTypeId = ref<any>(null);
// 缺失货品表格勾选的行---批量设置仅作用于勾选的货品
const selectedMissingRows = ref<any[]>([]);
const missingTableRef = ref();

const formatHigherDeptOptions = (treeList: any[]): any[] => {
  if (!treeList || !treeList.length) return [];
  for (let i = 0; i < treeList.length; i++) {
    treeList[i].disabled = treeList[i].status === 0;
    if (treeList[i].children) {
      formatHigherDeptOptions(treeList[i].children);
    }
  }
  return treeList;
};

const finishImportSuccess = (count: number) => {
  message(`导入成功，共处理 ${count} 道菜品`, { type: "success" });
  missingVisible.value = false;
  importVisible.value = false;
  if (ref_input_file.value) {
    ref_input_file.value.value = "";
  }
  onSearch();
  // 当前右侧选中的组件若存在则刷新其BOM
  if (select_sku_left.value?.id) {
    loadingRight.value = true;
    http_get_array("/bom/getBomByGoodsId", { goodsId: select_sku_left.value.id })
      .then(res => {
        listbom_detai.value = res.data;
      })
      .finally(() => (loadingRight.value = false));
  }
};

const openMissingDialog = async (goodsNames: string[]) => {
  missingRows.value = goodsNames.map(goodsName => ({
    goodsName,
    unitId: null,
    goodsTypeId: null
  }));
  batchUnitId.value = null;
  batchGoodsTypeId.value = null;
  selectedMissingRows.value = [];
  missingVisible.value = true;
  if (list_units_tree.value.length > 0 && list_goodsTypes_tree.value.length > 0) {
    return;
  }
  try {
    const res: any = await http_get("/goods/getGoodsAttrInfo", {});
    const data = res?.data ?? {};
    list_units_tree.value = handleTree(data.list_unit ?? []);
    list_goodsTypes_tree.value = formatHigherDeptOptions(handleTree(data.list_goodsType ?? []));
  } catch {
    // 非200时 http 封装已统一弹出错误信息
  }
};

const onMissingSelectionChange = (rows: any[]) => {
  selectedMissingRows.value = rows;
};

const onMissingDialogOpened = () => {
  missingTableRef.value?.clearSelection();
};

const applyBatchSetting = () => {
  if (selectedMissingRows.value.length === 0) {
    message("请先在表格中勾选需要批量设置的货品", { type: "warning" });
    return;
  }
  if (!batchUnitId.value && !batchGoodsTypeId.value) {
    message("请先选择要批量设置的类别或基础单位", { type: "warning" });
    return;
  }
  selectedMissingRows.value.forEach(row => {
    if (batchGoodsTypeId.value) {
      row.goodsTypeId = batchGoodsTypeId.value;
    }
    if (batchUnitId.value) {
      row.unitId = batchUnitId.value;
    }
  });
  message(`已为勾选的 ${selectedMissingRows.value.length} 个货品批量设置`, { type: "success" });
};

const confirmCreateMissing = async () => {
  const list_create_goods = missingRows.value.map(row => ({
    goodsName: row.goodsName,
    unitId: row.unitId,
    goodsTypeId: row.goodsTypeId
  }));
  const list_incomplete = list_create_goods.filter(item => !item.unitId || !item.goodsTypeId);
  if (list_incomplete.length > 0) {
    message(`请为以下货品选择类别与基础单位：${list_incomplete.map(item => item.goodsName).join("、")}`, {
      type: "warning"
    });
    return;
  }
  missingSubmitting.value = true;
  try {
    const res: any = await http_post("/bom/import", {
      list_items: importForm.value.list_items,
      list_create_goods
    });
    const data = res?.data ?? {};
    if (!data.imported && data.missingGoods?.length > 0) {
      message("仍存在未匹配的货品，请重新选择文件后再导入", { type: "warning" });
      return;
    }
    finishImportSuccess(data.count ?? 0);
  } catch {
    // 非200时 http 封装已统一弹出后端 msg，此处保持弹窗打开便于修正
  } finally {
    missingSubmitting.value = false;
  }
};

const submitImport = async () => {
  if (importForm.value.list_items.length === 0) {
    message("请先选择并解析 Excel 文件", { type: "warning" });
    return;
  }
  importing.value = true;
  importingText.value = "正在导入数据，请稍后...";
  try {
    const res: any = await http_post("/bom/import", {
      list_items: importForm.value.list_items
    });
    const data = res?.data ?? {};
    if (!data.imported && data.missingGoods?.length > 0) {
      await openMissingDialog(data.missingGoods);
      return;
    }
    finishImportSuccess(data.count ?? 0);
  } catch {
    // 非200时 http 封装已统一弹出后端 msg，此处保持弹窗打开便于修正
  } finally {
    importing.value = false;
    importingText.value = "";
  }
};
</script>

<template>
  <div class="flex">
    <div class="w-[50%]">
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
            <el-button plain size="small" @click="downloadfile"> 模板下载</el-button>
            <el-button type="primary" size="small" @click="openImport">导入Excel</el-button>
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
    <div class="w-[50%]">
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
              v-if="enterpriseType == EnterpriseType.ZHIZAO"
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

    <el-dialog
      v-model="importVisible"
      title="导入BOM清单"
      width="480px"
      draggable
      append-to-body
      destroy-on-close
      :close-on-click-modal="!importing"
      :close-on-press-escape="!importing"
      :show-close="!importing">
      <div v-loading="importing" :element-loading-text="importingText">
        <el-form label-width="90px">
          <el-form-item label="Excel文件" required>
            <div class="flex items-center">
              <el-button type="primary" plain size="small" :loading="importing" @click="triggerSelectFile">
                选择文件
              </el-button>
              <input ref="ref_input_file" type="file" hidden accept=".xlsx" @change="handlerFile" />
              <span style="margin-left: 10px; font-size: 13px; color: #909399">
                {{ importing ? importingText : importForm.fileName ? importForm.fileName : "未选择文件" }}
              </span>
            </div>
          </el-form-item>
          <el-form-item v-if="importForm.list_items.length > 0" label="解析结果">
            <span style="font-size: 13px">已解析 {{ importForm.list_items.length }} 条BOM原料数据</span>
          </el-form-item>
          <el-form-item label="说明">
            <span style="font-size: 13px; color: #909399">
              列格式：序号、菜名、类型、原料名称、份量(单位)；份量为空时默认按1处理；已有BOM的菜品将被本次导入替换。
            </span>
          </el-form-item>
        </el-form>
      </div>
      <template #footer>
        <el-button size="small" :disabled="importing" @click="importVisible = false">取消</el-button>
        <el-button type="primary" size="small" :loading="importing" @click="submitImport">确认导入</el-button>
      </template>
    </el-dialog>

    <el-dialog
      v-model="missingVisible"
      title="创建缺失货品"
      width="680px"
      draggable
      append-to-body
      destroy-on-close
      :close-on-click-modal="!missingSubmitting"
      :close-on-press-escape="!missingSubmitting"
      :show-close="!missingSubmitting"
      @opened="onMissingDialogOpened">
      <div v-loading="missingSubmitting" element-loading-text="正在创建货品并导入，请稍后...">
        <div style="font-size: 13px; color: #e6a23c; margin-bottom: 10px">
          以下货品不在资料库中，请为每个货品选择类别与基础单位，确认后将自动创建货品并继续导入。
        </div>
        <div class="flex items-center" style="margin-bottom: 10px">
          <span style="font-size: 13px; white-space: nowrap">批量设置：</span>
          <el-cascader
            v-model="batchGoodsTypeId"
            style="width: 190px; margin-right: 8px"
            size="small"
            :options="list_goodsTypes_tree"
            :props="{ value: 'id', label: 'name', emitPath: false }"
            :show-all-levels="false"
            :disabled="missingSubmitting"
            placeholder="选择类别"
            clearable
            filterable />
          <el-cascader
            v-model="batchUnitId"
            style="width: 170px; margin-right: 8px"
            size="small"
            :options="list_units_tree"
            :props="{ value: 'id', label: 'name', emitPath: false }"
            :show-all-levels="false"
            :disabled="missingSubmitting"
            placeholder="选择基础单位"
            clearable
            filterable />
          <el-button type="primary" plain size="small" :disabled="missingSubmitting" @click="applyBatchSetting">
            应用到所选({{ selectedMissingRows.length }})
          </el-button>
        </div>
        <el-table
          ref="missingTableRef"
          :data="missingRows"
          size="small"
          border
          max-height="360"
          @selection-change="onMissingSelectionChange">
          <el-table-column type="selection" width="45" align="center" :selectable="() => !missingSubmitting" />
          <el-table-column type="index" label="序号" width="60" align="center" />
          <el-table-column prop="goodsName" label="缺失货品名称" min-width="160" show-overflow-tooltip />
          <el-table-column label="类别" min-width="195">
            <template #default="{ row }">
              <el-cascader
                v-model="row.goodsTypeId"
                class="w-full"
                size="small"
                :options="list_goodsTypes_tree"
                :props="{ value: 'id', label: 'name', emitPath: false }"
                :show-all-levels="false"
                :disabled="missingSubmitting"
                placeholder="请选择类别"
                clearable
                filterable />
            </template>
          </el-table-column>
          <el-table-column label="基础单位" min-width="175">
            <template #default="{ row }">
              <el-cascader
                v-model="row.unitId"
                class="w-full"
                size="small"
                :options="list_units_tree"
                :props="{ value: 'id', label: 'name', emitPath: false }"
                :show-all-levels="false"
                :disabled="missingSubmitting"
                placeholder="请选择单位"
                clearable
                filterable />
            </template>
          </el-table-column>
        </el-table>
      </div>
      <template #footer>
        <el-button size="small" :disabled="missingSubmitting" @click="missingVisible = false">取消导入</el-button>
        <el-button type="primary" size="small" :loading="missingSubmitting" @click="confirmCreateMissing">
          确认创建并导入
        </el-button>
      </template>
    </el-dialog>

    <el-dialog
      v-model="attrDialog.visible"
      :title="`物料属性 - ${attrDialog.goodsName}`"
      width="360px"
      draggable
      append-to-body
      destroy-on-close>
      <div style="font-size: 13px; color: #909399; margin-bottom: 10px">物料名称：{{ attrDialog.goodsName }}</div>
      <el-radio-group v-model="attrDialog.type">
        <el-radio v-for="item in list_bom_item_types" :key="item.value" :value="item.value">
          {{ item.label }}
        </el-radio>
      </el-radio-group>
      <template #footer>
        <el-button size="small" @click="attrDialog.visible = false">取消</el-button>
        <el-button type="primary" size="small" @click="confirmAttr">确定</el-button>
      </template>
    </el-dialog>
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
