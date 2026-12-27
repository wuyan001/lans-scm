<script setup lang="ts">
import { PureTableBar } from "@/components/RePureTableBar";
import { useUsageListHook } from "./hooks/listhooks";
import { nextTick, ref, watch } from "vue";
import { http_get, http_post } from "@/api/system";
import { handleTree } from "@/utils/tree";
import dayjs from "dayjs";
import { downloadByUrl } from "@pureadmin/utils";
import { message } from "@/utils/message";
import ExcelJS from "exceljs";

defineOptions({
  name: "UsageList"
});

const { list_data, loading, columns, pagination, form, onSearch, onSizeChange, onCurrentChange, resetForm } =
  useUsageListHook();

// 表格底部合计---销售额/菜品收入/菜品优惠
const getSummaries = (param: any) => {
  const { columns, data } = param;
  const sums: any[] = [];
  const summaryProps = ["saleAmount", "goodsIncome", "goodsDiscount"];
  columns.forEach((column: any, index: number) => {
    if (index === 0) {
      sums[index] = "合计";
      return;
    }
    const propName = column.property ?? column.prop;
    if (summaryProps.includes(propName)) {
      const total = data.reduce((prev: number, item: any) => {
        const value = Number(item[propName]);
        return Number.isNaN(value) ? prev : prev + value;
      }, 0);
      sums[index] = total.toFixed(2);
      return;
    }
    sums[index] = "";
  });
  return sums;
};

// ===== 右侧理论耗用明细(item_usage_detail) =====
const selectedUsage = ref<any>(null);
const list_detail = ref<any[]>([]);
const loadingDetail = ref(false);

const formatDetailRatio = (value: any) => {
  const num = Number(value);
  if (Number.isNaN(num)) return "";
  return num.toFixed(6).replace(/\.?0+$/, "");
};

const formatDetailCount = (value: any) => {
  const num = Number(value ?? 0);
  return Number.isNaN(num) ? "0.00" : num.toFixed(2);
};

const clearDetail = () => {
  selectedUsage.value = null;
  list_detail.value = [];
  loadingDetail.value = false;
};

const onRowClick = async (row: any) => {
  if (!row?.id) return;
  selectedUsage.value = row;
  list_detail.value = [];
  loadingDetail.value = true;
  try {
    const res: any = await http_get("/orderUsage/details", { usageId: row.id });
    // 防止快速切换行时旧响应覆盖新选中行的明细
    if (selectedUsage.value?.id !== row.id) return;
    list_detail.value = res?.data ?? [];
  } catch {
    if (selectedUsage.value?.id === row.id) list_detail.value = [];
  } finally {
    if (selectedUsage.value?.id === row.id) loadingDetail.value = false;
  }
};

// 列表刷新后若当前选中的菜品不在当前页数据中则清空右侧明细
watch(list_data, list => {
  if (!selectedUsage.value) return;
  const exists = (list ?? []).some((item: any) => item.id === selectedUsage.value.id);
  if (!exists) {
    clearDetail();
  }
});

// ===== 导入弹窗 =====
const importVisible = ref(false);
const importing = ref(false);
// 导入/解析过程中的状态提示文案
const importingText = ref("");
const ref_input_file = ref();
const importForm = ref({
  saleDate: dayjs().format("YYYY-MM-DD"),
  fileName: "",
  list_items: [] as any[]
});

// 该销售日期是否已有数据---打开导入弹窗/切换日期时到后台校验
const dateHasData = ref(false);
const dateChecking = ref(false);
// 已有数据时的处理方式: add=直接追加不删旧数据, replace=删除该日期已有数据后重新插入
const importMode = ref<"" | "add" | "replace">("");
let checkDateSeq = 0;

const checkDateExists = async () => {
  const seq = ++checkDateSeq;
  if (!importForm.value.saleDate) {
    dateHasData.value = false;
    importMode.value = "";
    dateChecking.value = false;
    return;
  }
  dateChecking.value = true;
  try {
    const res: any = await http_get("/orderUsage/checkDate", {
      saleDate: importForm.value.saleDate
    });
    if (seq !== checkDateSeq) return;
    dateHasData.value = res?.data === true;
    importMode.value = "";
  } catch {
    if (seq !== checkDateSeq) return;
    // 非200时 http 封装已统一弹出错误信息
    dateHasData.value = false;
    importMode.value = "";
  } finally {
    if (seq === checkDateSeq) dateChecking.value = false;
  }
};

const openImport = () => {
  importForm.value = {
    saleDate: dayjs().format("YYYY-MM-DD"),
    fileName: "",
    list_items: []
  };
  dateHasData.value = false;
  dateChecking.value = false;
  importMode.value = "";
  importingText.value = "";
  if (ref_input_file.value) {
    ref_input_file.value.value = "";
  }
  importVisible.value = true;
  checkDateExists();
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
      return dayjs(value).format("YYYY-MM-DD");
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

const parseNumber = (value: any): number | null => {
  const text = getCellText(value).replace(/[,，¥￥\s]/g, "");
  if (text === "") {
    return null;
  }
  const num = Number(text);
  return Number.isNaN(num) ? null : num;
};

const parseWorkbook = async (file: File) => {
  const arrayBuffer = await file.arrayBuffer();
  const workbook = new ExcelJS.Workbook();
  await workbook.xlsx.load(arrayBuffer);
  const worksheet = workbook.getWorksheet(1);
  if (!worksheet) {
    throw new Error("未找到工作表");
  }

  // 定位表头行---包含「菜品名称」的那一行
  let headerRowNumber = -1;
  let colGoodsName = -1;
  let colSaleCount = -1;
  let colSaleAmount = -1;
  let colGoodsIncome = -1;
  let colGoodsDiscount = -1;
  worksheet.eachRow((row, rowNumber) => {
    if (headerRowNumber > 0) {
      return;
    }
    row.eachCell({ includeEmpty: true }, cell => {
      const text = getCellText(cell.value);
      if (text === "菜品名称") {
        headerRowNumber = rowNumber;
      }
    });
    if (headerRowNumber === rowNumber) {
      row.eachCell({ includeEmpty: true }, (cell, colNumber) => {
        const text = getCellText(cell.value);
        if (text === "菜品名称") {
          colGoodsName = colNumber;
        } else if (text === "销售数量") {
          colSaleCount = colNumber;
        } else if (text === "销售额(元)") {
          colSaleAmount = colNumber;
        } else if (text === "菜品收入(元)") {
          colGoodsIncome = colNumber;
        } else if (text === "菜品优惠(元)") {
          colGoodsDiscount = colNumber;
        }
      });
    }
  });

  if (headerRowNumber < 0 || colGoodsName < 0) {
    throw new Error("未找到表头行（需包含「菜品名称」）");
  }
  if (colSaleCount < 0 || colSaleAmount < 0 || colGoodsIncome < 0 || colGoodsDiscount < 0) {
    throw new Error("表头缺少必要列：销售数量/销售额(元)/菜品收入(元)/菜品优惠(元)");
  }

  const list_items: any[] = [];
  // 最后一行(通常是合计行)不算作菜品,需过滤掉
  const lastRowNumber = worksheet.rowCount;
  for (let rowNumber = headerRowNumber + 1; rowNumber < lastRowNumber; rowNumber++) {
    const row = worksheet.getRow(rowNumber);
    const goodsName = getCellText(row.getCell(colGoodsName).value);
    if (!goodsName) {
      continue;
    }
    const saleCount = parseNumber(row.getCell(colSaleCount).value);
    if (saleCount === null) {
      continue;
    }
    list_items.push({
      goodsName,
      saleCount,
      saleAmount: parseNumber(row.getCell(colSaleAmount).value) ?? 0,
      goodsIncome: parseNumber(row.getCell(colGoodsIncome).value) ?? 0,
      goodsDiscount: parseNumber(row.getCell(colGoodsDiscount).value) ?? 0
    });
  }
  return list_items;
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
      importForm.value.fileName = "";
      importForm.value.list_items = [];
      message("未解析到有效的菜品数据，请检查文件内容", { type: "warning" });
      return;
    }
    importForm.value.fileName = file.name;
    importForm.value.list_items = list_items;
    message(`已解析 ${list_items.length} 条菜品数据`, { type: "success" });
  } catch (error: any) {
    importForm.value.fileName = "";
    importForm.value.list_items = [];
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

const finishImportSuccess = () => {
  message("导入成功", { type: "success" });
  missingVisible.value = false;
  importVisible.value = false;
  clearDetail();
  if (ref_input_file.value) {
    ref_input_file.value.value = "";
  }
  onSearch();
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
//模板下载
const downloadfile = () => {
  downloadByUrl("https://www.lansdata.online:3000/lans_usage_template.xlsx", "耗用模板.xlsx");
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
    const res: any = await http_post("/orderUsage/import", {
      saleDate: importForm.value.saleDate,
      importMode: importMode.value || "add",
      list_items: importForm.value.list_items,
      list_create_goods
    });
    const data = res?.data ?? {};
    if (!data.imported && data.missingGoods?.length > 0) {
      message("仍存在未匹配的菜品，请重新选择文件后再导入", { type: "warning" });
      return;
    }
    finishImportSuccess();
  } catch {
    // 非200时 http 封装已统一弹出后端 msg，此处保持弹窗打开便于修正
  } finally {
    missingSubmitting.value = false;
  }
};

const submitImport = async () => {
  if (!importForm.value.saleDate) {
    message("请选择销售日期", { type: "warning" });
    return;
  }
  if (dateChecking.value) {
    message("正在校验销售日期数据，请稍后", { type: "warning" });
    return;
  }
  if (dateHasData.value && !importMode.value) {
    message("该销售日期已存在销售数据，请选择增加或替换", { type: "warning" });
    return;
  }
  if (importForm.value.list_items.length === 0) {
    message("请先选择并解析 Excel 文件", { type: "warning" });
    return;
  }
  importing.value = true;
  importingText.value = "正在导入数据，请稍后...";
  try {
    const res: any = await http_post("/orderUsage/import", {
      saleDate: importForm.value.saleDate,
      importMode: importMode.value || "add",
      list_items: importForm.value.list_items
    });
    const data = res?.data ?? {};
    if (!data.imported && data.missingGoods?.length > 0) {
      await openMissingDialog(data.missingGoods);
      return;
    }
    finishImportSuccess();
  } catch {
    // 非200时 http 封装已统一弹出后端 msg，此处保持弹窗打开便于修正
  } finally {
    importing.value = false;
    importingText.value = "";
  }
};
// 初始为 0，即默认折叠
const leftPanelSize = ref("55%");
const rightPanelSize = ref(0);
</script>

<template>
  <div>
    <div class="usage-split">
      <el-splitter class="usage-splitter">
        <el-splitter-panel size="55%" min="55%">
          <div class="usage-left">
            <PureTableBar title="" :columns="columns" @refresh="onSearch">
              <template #buttons>
                <div class="flex items-center">
                  <el-form :model="form" inline style="margin-right: 8px">
                    <el-form-item prop="date">
                      <span style="font-size: 13px; width: 60px">销售日期:</span>
                      <el-date-picker
                        v-model="form.date"
                        style="width: 220px"
                        value-format="YYYY-MM-DD"
                        format="YYYY-MM-DD"
                        :clearable="false"
                        type="daterange"
                        range-separator="至"
                        size="small" />
                    </el-form-item>
                    <el-form-item prop="goodsName">
                      <span style="font-size: 13px; width: 60px">菜品:</span>
                      <el-input
                        v-model="form.goodsName"
                        style="width: 160px"
                        size="small"
                        class="inline-block"
                        placeholder="菜品名称"
                        clearable />
                    </el-form-item>
                    <el-form-item>
                      <el-button type="primary" plain size="small" @click="onSearch">查询</el-button>
                      <el-button plain size="small" @click="resetForm">重置</el-button>
                      <el-button plain size="small" @click="downloadfile"> 模板下载</el-button>
                      <el-button type="primary" size="small" @click="openImport">导入Excel</el-button>
                    </el-form-item>
                  </el-form>
                </div>
              </template>
              <template v-slot="{ dynamicColumns }">
                <div class="usage-left-table">
                  <pure-table
                    :columns="dynamicColumns"
                    size="small"
                    :data="list_data"
                    :loading="loading"
                    border
                    row-key="id"
                    highlight-current-row
                    show-summary
                    :summary-method="getSummaries"
                    :pagination="pagination"
                    @row-click="onRowClick"
                    @page-size-change="onSizeChange"
                    @page-current-change="onCurrentChange" />
                </div>
              </template>
            </PureTableBar>
          </div>
        </el-splitter-panel>
        <el-splitter-panel size="0%">
          <div class="usage-detail">
            <div class="usage-detail-header">
              <span class="usage-detail-title">理论耗用明细</span>
              <span v-if="selectedUsage" class="usage-detail-goods">{{ selectedUsage.goodsName }}</span>
              <span v-if="selectedUsage" class="usage-detail-info">
                销售日期：{{ selectedUsage.saleDate }}　销售数量：{{ formatDetailCount(selectedUsage.saleCount) }}
              </span>
            </div>
            <div class="usage-detail-table">
              <el-table
                v-loading="loadingDetail"
                :data="list_detail"
                size="small"
                border
                style="width: 100%"
                :header-cell-style="{ background: '#dcdcdc', color: '#000' }">
                <el-table-column type="index" label="序号" width="60" align="center" />
                <el-table-column prop="goodsName" label="物料名称" min-width="140" show-overflow-tooltip />
                <el-table-column prop="unit" label="基础单位" width="90" align="center" />
                <el-table-column prop="bomRatio" label="BOM比例" width="120" align="center">
                  <template #default="{ row }">{{ formatDetailRatio(row.bomRatio) }}</template>
                </el-table-column>
                <el-table-column prop="theoryCount" label="理论耗用量" width="110" align="center">
                  <template #default="{ row }">{{ formatDetailCount(row.theoryCount) }}</template>
                </el-table-column>
                <template #empty>
                  <span v-if="!selectedUsage">请点击左侧菜品查看BOM耗用明细</span>
                  <span v-else>该菜品暂无理论耗用明细（可能未配置BOM）</span>
                </template>
              </el-table>
            </div>
          </div>
        </el-splitter-panel>
      </el-splitter>
    </div>

    <el-dialog
      v-model="importVisible"
      title="导入菜品销售数据"
      width="480px"
      draggable
      destroy-on-close
      :close-on-click-modal="!importing"
      :close-on-press-escape="!importing"
      :show-close="!importing">
      <div v-loading="importing" :element-loading-text="importingText">
        <el-form label-width="90px">
          <el-form-item label="销售日期" required>
            <el-date-picker
              v-model="importForm.saleDate"
              style="width: 100%"
              value-format="YYYY-MM-DD"
              format="YYYY-MM-DD"
              :clearable="false"
              :disabled="importing"
              type="date"
              size="small"
              @change="checkDateExists" />
          </el-form-item>
          <el-form-item v-if="dateHasData" label="已有数据">
            <div style="width: 100%">
              <el-alert
                type="warning"
                :closable="false"
                show-icon
                title="该销售日期已存在销售数据，请选择处理方式"
                style="margin-bottom: 8px" />
              <el-radio-group
                v-model="importMode"
                :disabled="importing"
                style="display: flex; flex-direction: column; align-items: flex-start">
                <el-radio value="add">增加（直接追加，保留已有数据）</el-radio>
                <el-radio value="replace">替换（删除该日期已有数据后重新插入）</el-radio>
              </el-radio-group>
            </div>
          </el-form-item>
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
            <span style="font-size: 13px">已解析 {{ importForm.list_items.length }} 条菜品销售数据</span>
          </el-form-item>
        </el-form>
      </div>
      <template #footer>
        <el-button size="small" :disabled="importing" @click="importVisible = false">取消</el-button>
        <el-button type="primary" size="small" :loading="importing" :disabled="dateChecking" @click="submitImport">
          确认导入
        </el-button>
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
          以下菜品不在资料库中，请为每个货品选择类别与基础单位，确认后将自动创建货品并继续导入。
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
  </div>
</template>

<style scoped lang="scss">
:deep(.el-form-item) {
  margin-bottom: 0;
}

// 左右两栏共用同一高度容器，保证两侧面板/表格高度一致
.usage-split {
  height: calc(100vh - 120px);
}

.usage-splitter {
  height: 100%;

  :deep(.el-splitter-panel) {
    height: 100%;
    overflow: hidden;
  }
}

.usage-left {
  height: 100%;
  overflow: hidden;

  // PureTableBar 根节点撑满整个左栏
  > :deep(div) {
    display: flex;
    flex-direction: column;
    height: 100%;
    min-height: 0;
  }
}

.usage-left-table {
  display: flex;
  flex: 1;
  flex-direction: column;
  min-height: 0;

  :deep(.pure-table) {
    display: flex;
    flex: 1;
    flex-direction: column;
    min-height: 0;
  }

  :deep(.el-table) {
    flex: 1;
    min-height: 0;
  }
}

.usage-detail {
  display: flex;
  flex-direction: column;
  height: 100%;
  padding: 0 8px 8px;
  background: var(--el-bg-color);
  border-radius: 4px;
}

.usage-detail-header {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  min-height: 36px;
  margin-bottom: 8px;
  font-size: 13px;
}

.usage-detail-title {
  margin-right: 12px;
  font-weight: 600;
  color: var(--el-text-color-primary);
}

.usage-detail-info {
  color: var(--el-text-color-regular);
}

.usage-detail-goods {
  margin-right: 12px;
  font-size: 16px;
  font-weight: 700;
  color: var(--el-color-primary);
  word-break: break-all;
}

.usage-detail-table {
  flex: 1;
  min-height: 0;
}
</style>
