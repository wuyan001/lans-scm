import { onMounted, reactive, ref } from "vue";
import { http_get_array_page } from "@/api/system";
import dayjs from "dayjs";
import type { PaginationProps } from "@pureadmin/table";

export function useUsageListHook() {
  const formatNumber = (value: any) => {
    const num = Number(value ?? 0);
    return Number.isNaN(num) ? "0.00" : num.toFixed(2);
  };

  const list_data = ref([]);
  const loading = ref(false);

  const columns: TableColumnList = [
    {
      type: "index",
      label: "序号",
      width: 80,
      align: "center"
    },
    {
      label: "菜品名称",
      prop: "goodsName",
      width: 220,
      align: "left",
      showOverflowTooltip: true
    },
    {
      label: "销售数量",
      prop: "saleCount",
      sortable: true,
      width: 120,
      align: "center",
      formatter: row => formatNumber(row.saleCount)
    },
    {
      label: "销售额(元)",
      prop: "saleAmount",
      sortable: true,
      width: 140,
      align: "center",
      formatter: row => formatNumber(row.saleAmount)
    },
    {
      label: "菜品收入(元)",
      prop: "goodsIncome",
      width: 140,
      sortable: true,
      align: "center",
      formatter: row => formatNumber(row.goodsIncome)
    },
    {
      label: "菜品优惠(元)",
      prop: "goodsDiscount",
      sortable: true,
      width: 140,
      align: "center",
      formatter: row => formatNumber(row.goodsDiscount)
    }
  ];

  const pagination = reactive<PaginationProps>({
    currentPage: 1,
    pageSize: 50,
    pageSizes: [50, 100, 200, 300],
    total: 0,
    size: "small"
  });

  const start_date = dayjs().add(-30, "day").format("YYYY-MM-DD");
  const end_date = dayjs().format("YYYY-MM-DD");
  const form = reactive({
    date: [start_date, end_date] as [string, string],
    goodsName: ""
  });

  const onSearch = async () => {
    loading.value = true;
    try {
      const { data } = await http_get_array_page("/orderUsage/list", {
        currentPage: pagination.currentPage,
        pageSize: pagination.pageSize,
        startDate: form.date?.[0] ?? "",
        endDate: form.date?.[1] ?? "",
        goodsName: form.goodsName
      });
      list_data.value = data.records;
      pagination.total = data.total;
      pagination.pageSize = data.size;
      pagination.currentPage = data.current;
    } finally {
      loading.value = false;
    }
  };

  const onSizeChange = (val: number) => {
    pagination.pageSize = val;
    onSearch();
  };

  const onCurrentChange = (val: number) => {
    pagination.currentPage = val;
    onSearch();
  };

  const resetForm = () => {
    form.date = [start_date, end_date] as [string, string];
    form.goodsName = "";
    pagination.currentPage = 1;
    onSearch();
  };

  onMounted(() => {
    onSearch();
  });

  return {
    list_data,
    loading,
    columns,
    pagination,
    form,
    onSearch,
    onSizeChange,
    onCurrentChange,
    resetForm
  };
}
