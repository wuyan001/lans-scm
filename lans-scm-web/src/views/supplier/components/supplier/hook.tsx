import { onMounted, reactive, ref, h } from "vue";
import dayjs from "dayjs";
import { addDialog } from "@/components/ReDialog";
import { getPageList, saveOrUpdate, delById, getList } from "@/api/system";
import { message } from "@/utils/message";
import { ElMessageBox } from "element-plus";
import type { PaginationProps, AdaptiveConfig } from "@pureadmin/table";
import type { SupplierItemFormProps } from "./types";
import { useRouter } from "vue-router";
import AddForm from "./add.vue";
import { SupplierType } from "@/utils/Common";
import { useDetail } from "@/utils/routerskip";
import ExcelJS from "exceljs";
import { saveAs } from "file-saver";

export function useSupplier() {
  const router = useRouter();
  const dataList = ref([]);
  const formRef = ref();
  const list_mds = ref([]);
  const loading = ref(false);
  const { toDetail } = useDetail();
  const pagination = reactive<PaginationProps>({
    total: 0,
    pageSize: 100,
    pageSizes: [100, 150, 200, 300],
    currentPage: 1,
    background: true,
    align: "center",
    size: "small"
  });
  const searchObj = reactive({
    supplierName: "",
    goodsName: "",
    mdId: "",
    type: "",
    supplierTypeId: null
  });
  const switchLoadMap = ref({});
  const onChange = function ({ row, index }) {
    ElMessageBox.confirm(
      `确认要<strong>${row.status === 0 ? "停用" : "启用"}</strong><strong style='color:var(--el-color-primary)'>${
        row.supplierName
      }</strong>供应商吗?`,
      "系统提示",
      {
        confirmButtonText: "确定",
        cancelButtonText: "取消",
        type: "warning",
        dangerouslyUseHTMLString: true,
        draggable: true
      }
    )
      .then(() => {
        switchLoadMap.value[index] = Object.assign({}, switchLoadMap.value[index], {
          loading: true
        });
        saveOrUpdate("/supplier/saveOrUpdate", row)
          .then(result => {
            if (result.code == 200) {
              message("已成功修改用户状态", {
                type: "success"
              });
            } else {
              message(result.msg, {
                type: "error"
              });
            }
          })
          .finally(() => {
            switchLoadMap.value[index] = Object.assign({}, switchLoadMap.value[index], {
              loading: false
            });
          });
      })
      .catch(() => {
        row.status === 0 ? (row.status = 1) : (row.status = 0);
      });
  };
  const toSupplierGoods = supplier => {
    router.push({
      name: "SupplierGoods",
      query: {
        supplierId: supplier.id,
        supplierName: supplier.supplierName,
        supplierType: supplier.type
      }
    });
  };
  const onChangeTab_shop = (supplier: any) => {
    if (supplier.type != SupplierType.NORMAL) {
      return message("关联门店为默认", { type: "warning" });
    }
    toDetail(
      { supplierId: supplier.id },
      "query",
      "SupplierShop",
      "/goodssource/cust/relatgoods/suppliershops",
      supplier.supplierName + "/门店"
    );
  };
  const columns: TableColumnList = [
    {
      label: "供应商名称",
      prop: "supplierName",
      fixed: true,
      showOverflowTooltip: true,
      align: "left",
      minWidth: 140
    },
    {
      label: "类别",
      prop: "supplierTypeName",
      showOverflowTooltip: true,
      fixed: true,
      minWidth: 120
    },
    {
      label: "联系人",
      prop: "linkman",
      fixed: true,
      minWidth: 120
    },
    {
      label: "供货方案",
      prop: "linkman",
      fixed: true,
      minWidth: 120,
      cellRenderer: ({ row }) => (
        <el-link onClick={() => toSupplierGoods(row)} type="primary" style={{ fontSize: "12px" }}>
          供货方案
        </el-link>
      )
    },
    {
      label: "供货门店",
      prop: "relaShopCount",
      minWidth: 120,
      cellRenderer: ({ row }) => (
        <span class="hover:underline hover:cursor-pointer text-sky-500" onClick={() => onChangeTab_shop(row)}>
          {row.type == SupplierType.ZB ? "-" : row.relaShopCount}
        </span>
      )
    },
    {
      label: "属性",
      prop: "tag",
      fixed: true,
      minWidth: 130,
      formatter: row => {
        return row.type == SupplierType.NORMAL
          ? "门店供应商"
          : row.type == SupplierType.PSZX
            ? "配 送 中 心 "
            : row.type == SupplierType.ZB
              ? "集团供应商"
              : row.type == SupplierType.TEMP
                ? "临时供应商"
                : "未知供应商";
      }
      // cellRenderer: ({row, props}) => (
      //   <el-tag
      //     type={row.type == SupplierType.NORMAL ? "info" :
      //       row.type == SupplierType.PSZX ? "success" :
      //         row.type == SupplierType.ZB ? "warning" : 'danger'
      //     }
      //     effect="dark"
      //   >
      //     {row.type == SupplierType.NORMAL ? "普通供应商" :
      //       row.type == SupplierType.PSZX ? "配 送 中 心 " :
      //         row.type == SupplierType.ZB ? "总部供应商" :
      //           row.type == SupplierType.TEMP ? "临时供应商" : "未知供应商"
      //     }
      //   </el-tag>
      // )
    },

    {
      label: "状态",
      prop: "status",
      minWidth: 90,
      cellRenderer: scope => (
        <el-switch
          size={scope.props.size === "small" ? "small" : "default"}
          loading={switchLoadMap.value[scope.index]?.loading}
          v-model={scope.row.status}
          active-value={1}
          inactive-value={0}
          active-text="已开启"
          inactive-text="已关闭"
          inline-prompt
          onChange={() => onChange(scope as any)}
        />
      )
    },
    {
      label: "电话",
      prop: "mobile",
      minWidth: 130
    },
    {
      label: "地址",
      prop: "address",
      minWidth: 160,
      showOverflowTooltip: true
    },
    {
      label: "级别",
      prop: "level",
      minWidth: 90
    },

    {
      label: "创建时间",
      minWidth: 200,
      prop: "createTime",
      formatter: ({ createTime }) => dayjs(createTime).format("YYYY-MM-DD HH:mm:ss")
    },
    {
      label: "更新时间",
      minWidth: 200,
      prop: "createTime",
      formatter: ({ createTime }) => dayjs(createTime).format("YYYY-MM-DD HH:mm:ss")
    },
    {
      label: "创建人",
      prop: "createBy",
      minWidth: 130,
      showOverflowTooltip: true
    },
    {
      label: "更新人",
      prop: "updateBy",
      minWidth: 130,
      showOverflowTooltip: true
    },

    {
      label: "操作",
      fixed: "right",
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

  onMounted(() => {
    onSearch();
    listMds();
  });
  const listMds = async () => {
    const { data } = await getList("/dept/getMdList");
    list_mds.value = data;
  };

  async function onSearch(filter: boolean = false) {
    loading.value = true;
    const { data } = await getPageList("/supplier/page", {
      currentPage: pagination.currentPage,
      pageSize: pagination.pageSize,
      supplierName: searchObj.supplierName,
      goodsName: searchObj.goodsName,
      supplierId: -1,
      filter: filter,
      mdId: searchObj.mdId == "" ? 0 : searchObj.mdId,
      type: searchObj.type == "" ? 0 : searchObj.type,
      supplierTypeId: searchObj.supplierTypeId || 0
    });
    pagination.total = data.total;
    pagination.pageSize = data.size;
    dataList.value = data.records;
    loading.value = false;
  }
  //上次商品的类别--默认类别是上次的
  const last_supplierTypeId = ref(null);
  function openDialog(title = "创建供应商主数据", row?: SupplierItemFormProps) {
    addDialog({
      title: `${title}主数据`,
      props: {
        formInline: {
          id: row?.id ?? 0,
          supplierName: row?.supplierName ?? "",
          code: row?.code ?? "",
          address: row?.address ?? "",
          detailAddress: row?.detailAddress ?? "",
          linkman: row?.linkman ?? "",
          supplierTypeId: row?.supplierTypeId ?? last_supplierTypeId.value,
          mobile: row?.mobile ?? "",
          type: row?.type ?? SupplierType.NORMAL,
          list_shop_ids: row?.list_shop_ids ?? [],
          status: row?.status ?? 1,
          ps: row?.ps ?? "",
          account: row?.account ?? "",
          password: row?.password ?? ""
        }
      },
      width: "40%",
      draggable: true,
      fullscreenIcon: true,
      center: true,
      closeOnClickModal: false,
      contentRenderer: () => h(AddForm, { ref: formRef }),
      beforeSure: (done, { options }) => {
        const FormRef = formRef.value.getRef();
        const curData = options.props.formInline as SupplierItemFormProps;

        FormRef.validate(valid => {
          if (valid) {
            chores();
          }
        });

        function chores() {
          saveOrUpdate("/supplier/saveOrUpdate", curData).then(() => {
            last_supplierTypeId.value = curData.supplierTypeId;
            message(`您${title}了名称为${curData.supplierName}的这条数据`, {
              type: "success"
            });
            done(); // 关闭弹框
            onSearch(); // 刷新表格数据
          });
        }
      }
    });
  }

  const handleDelete = row => {
    delById("/supplier/delById", { id: row.id }).then(() => {
      message(`您删除了名称为${row.supplierName}的这条数据`, {
        type: "success"
      });
      onSearch();
    });
  };

  function resetForm(formEl) {
    if (!formEl) return;
    // searchObj.supplierTypeId=null
    formEl.resetFields();
    onSearch();
  }
  const exportItems = async row => {
    loading.value = true;
    const { data } = await getList("/goodsSupplier/list", {
      supplierId: row.id
    });
    loading.value = false;
    //excel 进行导出
    const work = new ExcelJS.Workbook();

    const sheet = work.addWorksheet(row.supplierName);
    sheet.columns = [
      { header: "序号", width: 10 },
      { header: "名称", key: "goodsName", width: 32 },
      { header: "规格", key: "goodsSpec", width: 32 },
      { header: "单位", key: "goodsBaseUnit", width: 18 },
      { header: "采购单价", key: "goodsPrice", width: 18 }
    ];
    let title = row.supplierName + "供货清单明细";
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
    sheet.addRows(data);

    sheet.eachRow((row, rowNumber) => {
      //序号
      if (rowNumber >= 3) {
        row.getCell(1).value = rowNumber - 2;
        row.getCell(1).alignment = { horizontal: "center", vertical: "middle" };
      }
    });

    const file_name = row.supplierName + "供货明细.xlsx";
    work.xlsx.writeBuffer().then(buffer => {
      let blob = new Blob([buffer], { type: "text/plain;charset=utf-8" });
      saveAs(blob, file_name);
    });
  };
  return {
    pagination,
    searchObj,
    adaptiveConfig,
    columns,
    loading,
    dataList,
    openDialog,
    exportItems,
    list_mds,
    onSearch,
    resetForm,
    handleDelete
  };
}
