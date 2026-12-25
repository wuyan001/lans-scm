import { reactive, h, ref, onMounted } from "vue";
import dayjs from "dayjs";
import type { PaginationProps, AdaptiveConfig, LoadingConfig } from "@pureadmin/table";
import { addDialog } from "@/components/ReDialog";
import type { GoodsItemFormProps } from "./types";
// import Add from "../add.vue";
import Add from "../add.vue";
import { getPageList, saveOrUpdate, delById } from "@/api/system";
import { usePublicHooks } from "../../../../system/hooks";
import { message } from "@/utils/message";
import ExcelJS from "exceljs";
import { saveAs } from "file-saver";
import { SaleTypes } from "@/utils/Common";
// import { MaterilialType, convertMaterialType } from "@/utils/Common";

export function useColumns() {
  const formRef = ref();
  const loading = ref(true);
  const { tagStyle } = usePublicHooks();
  const columns: TableColumnList = [
    {
      label: "物料编码",
      prop: "code",
      fixed: true,
      minWidth: 100
    },
    {
      label: "物料名称",
      prop: "name",
      fixed: true,
      showOverflowTooltip: true,
      align: "left",
      minWidth: 220
    },
    {
      label: "规格",
      prop: "spec",
      align: "left",
      showOverflowTooltip: true,
      fixed: true,
      minWidth: 120
    },
    // {
    //   label: "单价",
    //   prop: "price",
    //   minWidth: 130
    // },
    {
      label: "主计量单位",
      prop: "unit_base",
      minWidth: 100
    },
    {
      label: "多计量",
      minWidth: 100,
      formatter: row => (row.multiUnit ? "是" : "")
    },

    {
      label: "物料属性",
      prop: "materialTypesStr",
      align: "left",
      minWidth: 130
    },
    {
      label: "状态",
      prop: "status",
      minWidth: 130,
      cellRenderer: ({ row, props }) => (
        <el-tag size={props.size} style={tagStyle.value(row.status)}>
          {row.status === 1 ? "启用" : "停用"}
        </el-tag>
      )
    },
    {
      label: "类别",
      prop: "goodsType",
      showOverflowTooltip: true,
      minWidth: 130
    },
    // {
    //   label: "订货单位",
    //   prop: "unit_order",
    //   minWidth: 100
    // },
    // {
    //   label: "验收单位",
    //   prop: "unit_weight",
    //   minWidth: 100
    // },
    {
      label: "更新时间",
      prop: "updateTime",
      minWidth: 200,
      formatter: ({ updateTime }) => dayjs(updateTime).format("YYYY-MM-DD HH:mm:ss")
    },
    // {
    //   label: "创建人",
    //   prop: "createBy",
    //   minWidth: 130
    // },
    // {
    //   label: "更新人",
    //   prop: "updateBy",
    //   minWidth: 130,
    //   showOverflowTooltip: true
    // },
    {
      label: "操作",
      fixed: "right",
      align: "center",
      width: 180,
      slot: "operation"
    }
  ];

  /** 撑满内容区自适应高度相关配置 */
  const adaptiveConfig: AdaptiveConfig = {
    /** 表格距离页面底部的偏移量，默认值为 `96` */
    offsetBottom: 56,
    /** 是否固定表头，默认值为 `true`（如果不想固定表头，fixHeader设置为false并且表格要设置table-layout="auto"） */
    fixHeader: true
    /** 页面 `resize` 时的防抖时间，默认值为 `60` ms */
    // timeout: 60
    /** 表头的 `z-index`，默认值为 `100` */
    // zIndex: 100
  };
  const pagination = reactive<PaginationProps>({
    total: 0,
    pageSize: 50,
    pageSizes: [50, 100, 150, 200],
    currentPage: 1,
    background: true,
    align: "center",
    size: "small"
  });
  const form = reactive({
    goodsName: null,
    barCode: null,
    goodsCode: null,
    goodsTypeId: null,
    materialTypes: null //全部
  });
  const listData = ref([]);

  async function onSearch() {
    console.log(form.materialTypes);

    loading.value = true;
    // console.log(pagination.pageSize);
    const { data } = await getPageList("/goods/page", {
      currentPage: pagination.currentPage,
      pageSize: pagination.pageSize,
      goodsName: form.goodsName,
      goodsCode: form.goodsCode,
      barCode: form.barCode,
      goodsTypeId: form.goodsTypeId,
      materialTypes: form.materialTypes?.join(",")
    });
    pagination.total = data.total;
    pagination.pageSize = data.size;
    pagination.currentPage = data.current;

    data.records?.forEach(item => {
      item.unit_base = item.list_units.find(unit => unit.type == 1)?.currUnitName ?? "";
      item.unit_order = item.list_units.find(unit => unit.type == 3)?.currUnitName ?? "";
      item.unit_weight = item.list_units.find(unit => unit.type == 4)?.currUnitName ?? "";
    });

    listData.value = data.records;
    loading.value = false;
  }

  onMounted(() => {
    onSearch();
  });

  //上次商品的类别--默认类别是上次的
  const last_goodsTypeId = ref(null);

  function openDialog(title = "创建物料主数据", row?: GoodsItemFormProps) {
    // console.log(row.list_mdSupplier_ids);
    // console.log(row.list_zbSupplier_ids);
    addDialog({
      title: `${title}主数据`,
      props: {
        formInline: {
          id: row?.id ?? 0,
          name: row?.name ?? "",
          code: row?.code ?? "",
          goodsTypeId: row?.goodsTypeId ?? last_goodsTypeId.value,
          goodsTypeName: row?.goodsTypeName ?? "",
          updateTime: row?.updateTime ?? "",
          updateBy: row?.updateBy ?? "",
          barCode: row?.barCode ?? "",
          order_num: row?.order_num ?? "",
          expiration: row?.expiration ?? 0,
          workHour: row?.workHour ?? null,
          // spuId: row?.spuId ?? "",
          sn: row?.sn ?? false,
          materialTypesArr: row?.materialTypes?.split(",")?.map(Number) ?? [],
          saleType: row?.saleType ?? SaleTypes.CCP,
          taxrate: row?.taxrate ?? "",
          // list_supplier_ids: row?.list_supplier_ids ?? [],
          list_mdSupplier_ids: row?.list_mdSupplier_ids ?? [],
          list_zbSupplier_ids: row?.list_zbSupplier_ids ?? [],
          pi: row?.pi ?? "",
          sm: row?.sm ?? "",
          spec: row?.spec ?? "",
          // price: row?.price ?? 0,
          status: row?.status ?? 1,
          list_units: row?.list_units ?? [{ unitId: null, currUnitName: "", ratio: 1, type: 1 }],
          daycare: row?.daycare ?? false,
          listSaleAttachGoods: [{}, {}, {}],
          spuProduct: row?.spuProduct ?? false,
          pid: row?.pid ?? null,
          list_skus: []
        }
      },
      width: "40%",
      draggable: true,
      fullscreenIcon: true,
      // fullscreen: true,
      center: true,
      closeOnClickModal: false,
      contentRenderer: () => h(Add, { ref: formRef }),
      beforeSure: (done, { options }) => {
        const FormRef = formRef.value.getRef();
        const curData = options.props.formInline as GoodsItemFormProps;
        if (curData.goodsTypeId == undefined) {
          return message("请选择商品类型", { type: "warning" });
        }

        if (curData.materialTypesArr.length > 0) {
          curData.materialTypes = curData.materialTypesArr.sort((a, b) => a - b).join(",");
        }
        // console.log(curData);

        curData.listSaleAttachGoods = curData.listSaleAttachGoods.filter(item => item.attachGoodsId != null);

        FormRef.validate(valid => {
          if (valid) {
            chores();
          }
        });

        function chores() {
          curData.list_supplier_ids = [...curData.list_mdSupplier_ids, ...curData.list_zbSupplier_ids];
          saveOrUpdate("/goods/saveOrUpdate", curData).then(() => {
            last_goodsTypeId.value = curData.goodsTypeId;
            message(`您${title}了名称为${curData.name}的这条数据`, {
              type: "success"
            });
            done(); // 关闭弹框
            onSearch(); // 刷新表格数据
          });
        }
      }
    });
  }

  function handleDelete(row) {
    delById("/goods/delById", { id: row.id }).then(res => {
      if (res.code != 200) {
        message(res.msg + "", { type: "error" });
      } else {
        message(`您删除了ID为${row.id}的这条数据`, { type: "success" });
        onSearch();
      }
    });
  }

  /** 加载动画配置 */
  const loadingConfig = reactive<LoadingConfig>({
    text: "正在加载第一页...",
    viewBox: "-10, -10, 50, 50",
    spinner: `
        <path class="path" d="
          M 30 15
          L 28 17
          M 25.61 25.61
          A 15 15, 0, 0, 1, 15 30
          A 15 15, 0, 1, 1, 27.99 7.5
          L 15 15
        " style="stroke-width: 4px; fill: rgba(0, 0, 0, 0)"/>
      `
  });

  function onSizeChange(val) {
    pagination.pageSize = val;
    onSearch();
  }

  function onCurrentChange(val) {
    loadingConfig.text = `正在加载第${val}页...`;
    pagination.currentPage = val;
    onSearch();
  }

  const resetForm = formRef => {
    if (!formRef) return;
    formRef.resetFields();
    pagination.currentPage = 1;
    onSearch();
  };
  const exportItems = async () => {
    //导出所有货品资料
    loading.value = true;
    const { data } = await getPageList("/goods/page", {
      currentPage: 1,
      pageSize: 6666,
      goodsName: "",
      goodsCode: "",
      barCode: "",
      goodsTypeId: null
    });
    data.records?.forEach(item => {
      item.unit_base = item.list_units.find(unit => unit.type == 1)?.currUnitName ?? "";
      item.unit_order = item.list_units.find(unit => unit.type == 3)?.currUnitName ?? "";
      item.unit_weight = item.list_units.find(unit => unit.type == 4)?.currUnitName ?? "";
    });
    loading.value = false;
    //导出excel
    message("正在导出货品列表...", { type: "info" });
    const work = new ExcelJS.Workbook();

    const sheet = work.addWorksheet("货品列表");
    sheet.columns = [
      { header: "序号", width: 10 },
      { header: "名称", key: "name", width: 32 },
      { header: "规格", key: "spec", width: 32 },
      { header: "类别", key: "goodsType", width: 32 },
      { header: "财务单位", key: "unit_base", width: 18 },
      { header: "订货单位", key: "unit_order", width: 18 },
      { header: "验收单位", key: "unit_weight", width: 18 }
    ];
    let title = "货品明细";
    let titleRow = sheet.getRow(1);
    sheet.spliceRows(1, 0, [title]);
    titleRow.height = 30;
    titleRow.font = { size: 20, bold: true };

    let titleRow2 = sheet.getRow(2);
    titleRow2.font = { bold: true };

    sheet.getCell("A1").alignment = {
      horizontal: "center",
      vertical: "middle"
    };
    sheet.mergeCells(1, 1, 1, 6);
    sheet.addRows(data.records);

    sheet.eachRow((row, rowNumber) => {
      //序号
      if (rowNumber >= 3) {
        row.getCell(1).value = rowNumber - 2;
        row.getCell(1).alignment = { horizontal: "center", vertical: "middle" };
      }
    });

    const file_name = dayjs().format("YYYYMMDDHHmmss") + "供货明细.xlsx";
    work.xlsx.writeBuffer().then(buffer => {
      let blob = new Blob([buffer], { type: "text/plain;charset=utf-8" });
      saveAs(blob, file_name);
    });
  };
  return {
    columns,
    pagination,
    adaptiveConfig,
    loading,
    listData,
    form,
    exportItems,
    resetForm,
    onSizeChange,
    onCurrentChange,
    onSearch,
    openDialog,
    handleDelete
  };
}
