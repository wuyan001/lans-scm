import { onMounted, reactive, ref } from "vue";
import type { PaginationProps } from "@pureadmin/table";
import { getList, http_get, http_post } from "@/api/system";
import { handleTree } from "@/utils/tree";
import dayjs from "dayjs";
import { InventoryFlowType } from "@/utils/Common";

export function useGoodsHook() {
  const loading = ref(false);
  const list_data = ref([]);
  const list_dept_md = ref([]);
  const list_dept_ps = ref([]);
  const list_suppliers_mds = ref([]);
  const list_suppliers_pszx = ref([]);
  const list_goodsType = ref([]);

  const form = reactive({
    deptIds: [], //机构--门店
    supplierIds: [], //供应商
    goodsTypeIds: [],
    dateRange: [],
    goodsId: ""
  });
  const columns: TableColumnList = [
    {
      label: "序号",
      type: "index",
      fixed: true,
      width: 50,
      align: "center"
    },
    {
      label: "品项编码",
      prop: "goodsCode",
      align: "left",
      fixed: true
    },
    {
      label: "品项名称",
      prop: "goodsName",
      fixed: true,
      align: "left",
      minWidth: 220
    },
    {
      label: "机构名称",
      prop: "dept_name",
      minWidth: 180,
      showOverflowTooltip: true
    },
    {
      label: "供应商",
      prop: "supplierName",
      minWidth: 180,
      showOverflowTooltip: true
    },

    {
      label: "规格",
      prop: "goodsSpec",
      minWidth: 120
    },

    {
      label: "单位",
      prop: "unitWeight",
      minWidth: 100
    },
    {
      label: "品项类别",
      prop: "goodsType",
      minWidth: 130
    },
    {
      label: "采购单价",
      minWidth: 130,
      prop: "actualPrice",

      sortable: true
    },
    {
      label: "采购数量",
      minWidth: 130,
      sortable: true,
      prop: "actualCount"
    },
    {
      label: "采购金额",
      minWidth: 130,
      sortable: true,
      prop: "actualMoney"
    },

    {
      label: "采购日期",
      minWidth: 130,
      sortable: true,
      prop: "plainTime",
      showOverflowTooltip: true
    },
    {
      label: "单据编码",
      minWidth: 130,
      prop: "orderCode",
      showOverflowTooltip: true
    }
  ];

  const pagination = reactive<PaginationProps>({
    total: 0,
    pageSize: 100,
    pageSizes: [100, 150, 200, 250, 300],
    currentPage: 1,
    background: true,
    style: { paddingRight: "12px" },
    align: "right",
    size: "small"
  });
  onMounted(() => {
    setDefaultDateRange();
    loadOptionInfos();
  });
  const setDefaultDateRange = () => {
    const startOfMonth = dayjs().startOf("month").format("YYYY-MM-DD"); // 当月 1 号
    const endOfMonth = dayjs().endOf("month").format("YYYY-MM-DD"); // 当月月底
    form.dateRange = [startOfMonth, endOfMonth];
  };
  const loadOptionInfos = async () => {
    const { data } = await getList("/glob/report/loadOptionInfos");

    list_dept_md.value = data.list_md;
    list_dept_ps.value = data.list_ps;
    list_suppliers_mds.value = data.list_suppliers_mds;
    list_suppliers_pszx.value = data.list_suppliers_pszx;

    const goodsType = handleTree(data.list_goodsType);
    list_goodsType.value = formatHigherDeptOptions(goodsType);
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

  const onSearch = async () => {
    loading.value = true;
    // console.log(form)
    const url =
      "/glob/report/loadPurchaseGoodsReport?currentPage=" + pagination.currentPage + "&pageSize=" + pagination.pageSize;
    // const {data} = await http_post("/glob/report/loadInventoryReport", form)
    const { data } = await http_post(url, form);

    pagination.total = data.total;
    pagination.pageSize = data.size;
    pagination.currentPage = data.current;
    list_data.value = data.records;
    loading.value = false;

    // console.log(data)
  };
  return {
    form,
    loading,
    list_data,
    pagination,
    columns,
    list_dept_md,
    list_dept_ps,
    list_suppliers_mds,
    list_suppliers_pszx,
    onSearch,
    list_goodsType
  };
}
