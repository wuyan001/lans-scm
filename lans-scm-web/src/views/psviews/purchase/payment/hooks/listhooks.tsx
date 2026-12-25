import { onBeforeMount, onBeforeUnmount, onMounted, reactive, ref } from "vue";
import { http_get_array_page } from "@/api/system";
import dayjs from "dayjs";
import type { PaginationProps } from "@pureadmin/table";

export function useHook() {
  const list_data = ref<any[]>([]);
  const loading = ref(false);

  const columns: TableColumnList = [
    {
      label: "序号",
      type: "index",
      width: 70,
      align: "center",
      fixed: "left"
    },
    {
      label: "付款集合单编号",
      prop: "code",
      width: 190,
      showOverflowTooltip: true
    },
    {
      label: "创建时间",
      prop: "createTime",
      width: 150,
      showOverflowTooltip: true,
      formatter: row => (row.createTime ? dayjs(row.createTime).format("YYYY-MM-DD HH:mm") : "")
    },
    {
      label: "供应商名称",
      prop: "supplierName",
      width: 180,
      showOverflowTooltip: true
    },
    {
      label: "验收单数量",
      prop: "ysOrderCount",
      width: 110,
      align: "center"
    },
    {
      label: "品种数",
      prop: "count",
      width: 90,
      align: "center"
    },
    {
      label: "单据金额",
      prop: "sum",
      width: 110,
      align: "right"
    },
    {
      label: "付款金额",
      prop: "paySum",
      width: 110,
      align: "right"
    },
    {
      label: "付款时间",
      prop: "payTime",
      width: 160,
      showOverflowTooltip: true
    },
    {
      label: "备注",
      prop: "ps",
      minWidth: 160,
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
    currentPage: 1,
    pageSize: 30,
    pageSizes: [30, 50, 100, 200],
    total: 0,
    size: "small"
  });

  const start_date = dayjs().add(-1, "month").format("YYYY-MM-DD");
  const end_date = dayjs().format("YYYY-MM-DD");
  const form = reactive({
    date: [start_date, end_date] as [string, string],
    supplierName: ""
  });

  onMounted(() => {
    onSearch();
  });
  onBeforeMount(() => {
    const dateRange =
      sessionStorage
        .getItem("dateRange13")
        ?.split(",")
        .filter(item => item && item.length > 0) || [];
    if (dateRange.length == 0) {
      form.date = [start_date, end_date] as [string, string];
    } else {
      form.date = dateRange as [string, string];
    }
  });
  onBeforeUnmount(() => {
    sessionStorage.setItem("dateRange13", form.date.join(","));
  });

  const onSearch = async () => {
    loading.value = true;
    try {
      const { data } = await http_get_array_page("/orderPayment/list", {
        currentPage: pagination.currentPage,
        pageSize: pagination.pageSize,
        startDate: form.date[0],
        endDate: form.date[1],
        supplierName: form.supplierName
      });
      list_data.value = data.records;
      pagination.total = data.total;
      pagination.pageSize = data.size;
    } finally {
      loading.value = false;
    }
  };

  return {
    list_data,
    loading,
    columns,
    pagination,
    form,
    onSearch
  };
}
