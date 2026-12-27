import { onMounted, ref, reactive, onBeforeMount, onBeforeUnmount } from "vue";
import { http_get_array_page } from "@/api/system";
import dayjs from "dayjs";
import type { PaginationProps } from "@pureadmin/table";
import { getSaleType } from "@/utils/Common";

export function useGoodsReportHook() {
  const list_data = ref([]);
  const currentDetailRow = ref(null);
  const detailDialogVisible = ref(false);

  // 列配置 - 序号,货品名称,规格,数量,均价,客户数量,金额
  const columns: TableColumnList = [
    {
      type: "expand",
      width: 80,
      slot: "expand",
      align: "center",
      fixed: "left"
    },
    {
      type: "index",
      label: "序号",
      width: 80,
      align: "center",
      fixed: "left"
    },
    {
      label: "货品名称",
      align: "left",
      width: 220,
      prop: "goodsName",
      showOverflowTooltip: true,
      fixed: "left"
    },
    {
      label: "货品规格",
      align: "left",
      width: 160,
      prop: "goodsSpec",
      showOverflowTooltip: true
    },
    {
      label: "销售属性",
      align: "left",
      width: 160,
      formatter: row => getSaleType(row.saleType)
    },
    {
      label: "数量",
      prop: "orderCount",
      width: 120,
      sortable: true,
      align: "center"
    },
    {
      label: "均价",
      prop: "price",
      width: 120,
      align: "center"
    },
    {
      label: "客户数量",
      prop: "customerCount",
      width: 100,
      sortable: true,
      align: "center"
    },
    {
      label: "金额",
      prop: "itemSum",
      width: 120,
      sortable: true,
      align: "center"
    }
  ];
  const ref_table = ref();
  const tableRef = ref();

  const pagination = reactive<PaginationProps>({
    currentPage: 1,
    pageSize: 100,
    pageSizes: [100, 150, 200, 300],
    total: 0,
    size: "small"
  });

  const loading = ref(false);
  const start_date = dayjs().add(-1, "month").format("YYYY-MM-DD");
  const end_date = dayjs().add(1, "day").format("YYYY-MM-DD");
  const form = reactive({
    date: [start_date, end_date] as [string, string],
    custName: "",
    settleCustName: "",
    custTypeName: "",
    goodsName: "",
    saleType: null as number | null
  });

  onMounted(() => {
    onSearch();
  });
  onBeforeMount(() => {
    let dateRange =
      sessionStorage
        .getItem("dateRange4")
        ?.split(",")
        .filter(item => item && item.length > 0) || [];
    if (dateRange.length == 0) {
      form.date = [start_date, end_date] as [string, string];
    } else {
      form.date = dateRange as [string, string];
    }
  });
  onBeforeUnmount(() => {
    //存储时间
    sessionStorage.setItem("dateRange4", form.date.join(","));
  });
  const onSearch = async () => {
    loading.value = true;
    try {
      // 使用合并报表接口，数据已按货品合并
      const { data } = await http_get_array_page("/sale/report/listGoodsReport", {
        currentPage: pagination.currentPage,
        pageSize: pagination.pageSize,
        startDate: form.date[0],
        endDate: form.date[1],
        customerName: form.custName,
        settleCustomerName: form.settleCustName,
        custTypeName: form.custTypeName,
        goodsName: form.goodsName,
        saleType: form.saleType
      });
      list_data.value = data.records;
      pagination.total = data.total;
      pagination.pageSize = data.size;
    } finally {
      loading.value = false;
    }
  };

  // 显示详情
  const showDetail = (row: any) => {
    currentDetailRow.value = row;
    detailDialogVisible.value = true;
  };

  // 关闭详情
  const closeDetail = () => {
    detailDialogVisible.value = false;
    currentDetailRow.value = null;
  };

  return {
    list_data,
    columns,
    pagination,
    loading,
    form,
    onSearch,
    tableRef,
    ref_table,
    currentDetailRow,
    detailDialogVisible,
    showDetail,
    closeDetail
  };
}
