import { onBeforeMount, onBeforeUnmount, onMounted, reactive, ref } from "vue";
import type { PaginationProps } from "@pureadmin/table";
import { getList, http_post } from "@/api/system";
import { handleTree } from "@/utils/tree";
import dayjs from "dayjs";
import { getInventoryFlowType } from "@/utils/Common";

export function useHooks() {
  const loading = ref(false);
  const list_data = ref([]);
  const list_inventory_mds = ref([]);
  const list_inventory_pszx = ref([]);
  const list_inventory_jgzx = ref([]);
  const list_goodsType = ref([]);
  const list_inventoryflow_type = ref([
    { id: 1, name: "验收入库" },
    { id: 2, name: "领料出库" }, //领料出库-----门店内部领料出库
    { id: 3, name: "盘点" },
    { id: 4, name: "退货" },
    { id: 5, name: "越库" }, //日配的自动出库---门店的
    { id: 6, name: "销售出库" },
    { id: 7, name: "采购入库" },
    { id: 8, name: "生产领料出库" },
    { id: 9, name: "生产入库" },
    { id: 10, name: "销售退货" },
    { id: 11, name: "借出出库" },
    { id: 12, name: "借出归还入库" },
    { id: 13, name: "换货退回入库" },
    { id: 14, name: "换货出库" },
    { id: 15, name: "领料退料入库" }
  ]);
  const startOfMonth = dayjs().startOf("month").format("YYYY-MM-DD"); // 当月 1 号
  const endOfMonth = dayjs().endOf("month").format("YYYY-MM-DD"); // 当月月底
  const form = reactive({
    inventoryIds: [], //仓库
    inventoryFlowTypes: [], //库存流水类型
    goodsTypeIds: [],
    dateRange: [startOfMonth, endOfMonth],
    goodsId: ""
  });
  const columns: TableColumnList = [
    {
      label: "序号",
      type: "index",
      fixed: "left",
      width: 50,
      align: "center"
    },
    {
      label: "物料名称",
      prop: "goodsName",
      fixed: "left",
      align: "left",
      minWidth: 220,
      showOverflowTooltip: true
    },
    {
      label: "规格",
      prop: "goodsSpec",
      minWidth: 120,
      showOverflowTooltip: true,
      fixed: "left"
    },
    {
      label: "物料编码",
      prop: "goodsCode",
      align: "left",
      fixed: "left"
    },
    {
      label: "仓库",
      prop: "inventoryName",
      minWidth: 180,
      fixed: "left"
    },
    {
      label: "日期",
      prop: "createTime",
      minWidth: 180,
      fixed: "left"
      // formatter: row => {
      //   return row.createTime?.split(" ")[0] || "";
      // }
    },

    {
      label: "出入库类型",
      minWidth: 120,
      fixed: "left",
      formatter: row => {
        if (parseFloat(row.afterStoreCount) > parseFloat(row.beforeStoreCount)) {
          return "入库";
        } else {
          return "出库";
        }
      }
    },
    {
      label: "变动前",
      prop: "beforeStoreCount",
      minWidth: 80
    },

    {
      label: "变动数值",
      prop: "count",
      minWidth: 80
    },
    {
      label: "变动后",
      minWidth: 80,
      prop: "afterStoreCount",
      cellRenderer: ({ row }) => <span class="text-blue-500">{row.afterStoreCount}</span>
    },
    {
      label: "单位",
      prop: "goodsUnit",
      minWidth: 80
    },
    {
      label: "变动前单价",
      prop: "beforeCostPrice",
      minWidth: 80
    },
    {
      label: "变动前库存金额",
      prop: "afterCostPrice",
      minWidth: 120,
      formatter: row => {
        return (row.beforeStoreCount * row.beforeCostPrice).toFixed(2);
      }
    },
    {
      label: "变动单价",
      prop: "price",
      minWidth: 80
    },
    {
      label: "变动金额",
      prop: "afterCostPrice",
      minWidth: 80,
      formatter: row => {
        return (row.count * row.price).toFixed(2);
      }
    },
    {
      label: "变动后单价",
      prop: "afterCostPrice",
      minWidth: 80
    },
    {
      label: "变动后库存金额",
      prop: "afterCostPrice",
      minWidth: 120,
      formatter: row => {
        return (row.afterStoreCount * row.afterCostPrice).toFixed(2);
      }
    },

    {
      label: "单据编号",
      prop: "triggerOrderCode",
      showOverflowTooltip: true,
      align: "left",

      minWidth: 180
    },
    {
      label: "变更人",
      prop: "triggerSource",
      minWidth: 150,
      showOverflowTooltip: true
    },
    {
      label: "来源单据类型",
      prop: "type",
      minWidth: 120,
      formatter: row => {
        return getInventoryFlowType(row.type);
      },
      fixed: "right"
    },
    {
      label: "操作",
      width: 80,
      slot: "operation",
      fixed: "right"
    }
  ];
  const pagination = reactive<PaginationProps>({
    pageSize: 100,
    pageSizes: [100, 150, 200, 250, 300],
    currentPage: 1,
    total: 0,
    background: true,
    style: { paddingRight: "12px" },
    align: "center",
    size: "small"
  });
  onMounted(() => {
    // setDefaultDateRange();
    loadOptionInfos();
    onSearch();
  });

  // const setDefaultDateRange = () => {
  //   const startOfMonth = dayjs().startOf("month").format("YYYY-MM-DD"); // 当月 1 号
  //   const endOfMonth = dayjs().endOf("month").format("YYYY-MM-DD"); // 当月月底
  //   form.dateRange = [startOfMonth, endOfMonth];
  // };
  const loadOptionInfos = async () => {
    const { data } = await getList("/glob/report/loadOptionInfos");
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
  onBeforeMount(() => {
    let dateRange =
      sessionStorage
        .getItem("dateRange9")
        ?.split(",")
        .filter(item => item && item.length > 0) || [];
    if (dateRange.length == 0) {
      form.dateRange = [startOfMonth, endOfMonth] as [string, string];
    } else {
      form.dateRange = dateRange as [string, string];
    }
  });
  onBeforeUnmount(() => {
    //存储时间
    sessionStorage.setItem("dateRange9", form.dateRange.join(","));
  });
  const onSearch = async () => {
    loading.value = true;
    // console.log(form)
    const url =
      "/inventoryFlower/loadInventoryFlows?currentPage=" + pagination.currentPage + "&pageSize=" + pagination.pageSize;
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
    list_inventory_mds,
    list_inventory_pszx,
    list_inventory_jgzx,
    onSearch,
    list_goodsType,
    list_inventoryflow_type
  };
}
