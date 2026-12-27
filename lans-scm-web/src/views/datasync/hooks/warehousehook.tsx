import { CSSProperties, onMounted, reactive, ref } from "vue";
import type { PaginationProps } from "@pureadmin/table";
import { getList, http_get, http_post } from "@/api/system";
import { handleTree } from "@/utils/tree";
import dayjs from "dayjs";
import { InventoryFlowType } from "@/utils/Common";

export function useWarehouseHook() {
  const loading = ref(false);
  const list_data = ref([]);
  const list_dept_md = ref([]);
  const list_dept_jgzx = ref([]);
  const list_dept_ps = ref([]);
  const list_inventory_mds = ref([]);
  const list_inventory_pszx = ref([]);
  const list_inventory_jgzx = ref([]);
  const list_goodsType = ref([]);
  const list_inventoryflow_type = ref([
    { id: 1, name: "验收入库" },
    { id: 2, name: "领料出库" },
    { id: 3, name: "盘点" },
    { id: 4, name: "退货" },
    { id: 5, name: "越库" },
    { id: 6, name: "销售出库" },
    { id: 7, name: "采购入库" },
    { id: 8, name: "生产领料出库" },
    { id: 9, name: "生产入库" }
  ]);
  const form = reactive({
    deptIds: [], //机构--门店
    inventoryIds: [], //仓库
    inventoryFlowTypes: [], //库存流水类型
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
      prop: "deptName",
      minWidth: 180,
      showOverflowTooltip: true
    },
    {
      label: "仓库名称",
      prop: "inventoryName",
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
      prop: "goodsUnit",
      minWidth: 100
    },
    {
      label: "品项类别",
      prop: "goodsType",
      minWidth: 130,
      showOverflowTooltip: true
    },
    {
      label: "入库数量",
      minWidth: 130,
      sortable: true,
      formatter: row => {
        const flow_current_flow = row.list_type_flow.find(
          item =>
            item.type === InventoryFlowType.YSRK ||
            item.type === InventoryFlowType.PURCHASERUKU ||
            item.type === InventoryFlowType.SCRk
        );
        if (flow_current_flow != null) {
          return flow_current_flow.totalCount;
        }
      }
    },
    {
      label: "入库金额",
      minWidth: 130,
      sortable: true,
      formatter: row => {
        const flow_current_flow = row.list_type_flow.find(
          item =>
            item.type === InventoryFlowType.YSRK ||
            item.type === InventoryFlowType.PURCHASERUKU ||
            item.type === InventoryFlowType.SCRk
        );
        if (flow_current_flow != null) {
          return flow_current_flow.totalMoney;
        }
      }
    },

    {
      label: "出库数量",
      minWidth: 130,
      sortable: true,
      formatter: row => {
        const flow_current_flow = row.list_type_flow.find(
          item =>
            item.type === InventoryFlowType.PICK ||
            item.type === InventoryFlowType.SALECHUKU ||
            item.type === InventoryFlowType.SCLLCK
        );
        if (flow_current_flow != null) {
          return flow_current_flow.totalCount;
        }
      }
    },
    {
      label: "出库金额",
      minWidth: 130,
      sortable: true,
      formatter: row => {
        const flow_current_flow = row.list_type_flow.find(
          item =>
            item.type === InventoryFlowType.PICK ||
            item.type === InventoryFlowType.SALECHUKU ||
            item.type === InventoryFlowType.SCLLCK
        );
        if (flow_current_flow != null) {
          return flow_current_flow.totalMoney;
        }
      }
    },
    {
      label: "当前结存数量",
      prop: "count",
      minWidth: 130,
      sortable: true
    },
    {
      label: "当前结存金额",
      prop: "costMoney",
      minWidth: 130,
      sortable: true
    }
  ];
  const pagination = reactive<PaginationProps>({
    pageSize: 100,
    pageSizes: [100, 150, 200, 250, 300],
    currentPage: 1,
    total: 0,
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
    list_dept_jgzx.value = data.list_jgzx;
    list_inventory_mds.value = data.list_inventory_mds;
    list_inventory_pszx.value = data.list_inventory_pszx;
    list_inventory_jgzx.value = data.list_inventory_jgzx;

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
      "/glob/report/loadInventoryReport?currentPage=" + pagination.currentPage + "&pageSize=" + pagination.pageSize;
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
    list_dept_jgzx,
    list_dept_ps,
    list_inventory_mds,
    list_inventory_pszx,
    list_inventory_jgzx,
    onSearch,
    list_goodsType,
    list_inventoryflow_type
  };
}
