import { onMounted, reactive, ref } from "vue";
import type { PaginationProps } from "@pureadmin/table";
import { getList, http_get_array_page } from "@/api/system";
import { message } from "@/utils/message";

export function useInventoryHook() {
  const loading = ref(false);
  const list_data = ref([]);

  const form = reactive({
    goodsName: "", // 货品名称
    goodsSpec: "", // 规格
    warehouseName: "", // 仓库名称
    inventoryIds: [] // 仓库名称
  });

  const columns: TableColumnList = [
    {
      label: "序号",
      type: "index",
      width: 80,
      align: "center",
      fixed: "left"
    },
    {
      label: "货品名称",
      prop: "goods.name",
      align: "left",
      width: 220,
      showOverflowTooltip: true,
      fixed: "left"
    },
    {
      label: "规格",
      prop: "goods.spec",
      align: "left",
      width: 220,
      showOverflowTooltip: true
    },
    {
      label: "单位",
      prop: "goods.unit_base",
      align: "center",
      width: 100
    },
    {
      label: "库存量",
      prop: "count",
      align: "center",
      width: 120
    },
    {
      label: "阈值",
      prop: "threshold",
      align: "center",
      width: 120
    },
    {
      label: "仓库名称",
      prop: "inventoryName",
      align: "left",
      width: 180,
      showOverflowTooltip: true
    },
    {
      label: "操作",
      slot: "operation",
      width: 100,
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
    align: "right",
    size: "small"
  });
  const list_inventory_mds = ref([]);
  const list_inventory_pszx = ref([]);
  const list_inventory_jgzx = ref([]);
  onMounted(() => {
    // onSearch();
    loadOptionInfos();
  });

  const loadOptionInfos = async () => {
    const { data } = await getList("/glob/report/loadOptionInfos");
    list_inventory_mds.value = data.list_inventory_mds;
    list_inventory_pszx.value = data.list_inventory_pszx;
    list_inventory_jgzx.value = data.list_inventory_jgzx;
  };
  const onSearch = async () => {
    if (!form.inventoryIds || form.inventoryIds.length == 0) {
      return message("请选择仓库", { type: "warning" });
    }
    loading.value = true;
    try {
      // const url = "/datasync/inventory/list?currentPage=" + pagination.currentPage + "&pageSize=" + pagination.pageSize;
      const { data } = await http_get_array_page("/inventory/listItems_page", {
        // inventoryIds: form.inventoryIds,
        inventoryIds: form.inventoryIds?.join(","),
        goodsName: form.goodsName,
        pageSize: pagination.pageSize,
        currentPage: pagination.currentPage
      });

      pagination.total = data.total;
      pagination.pageSize = data.size;
      pagination.currentPage = data.current;
      list_data.value = data.records;
    } finally {
      loading.value = false;
    }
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
    onSearch
  };
}
