import { onMounted, ref, reactive, onBeforeMount, onBeforeUnmount } from "vue";
import { http_get_array_page } from "@/api/system";
import dayjs from "dayjs";
import type { PaginationProps } from "@pureadmin/table";

export function useSeriesReportHook() {
  const list_data = ref([]);
  const currentDetailRow = ref(null);
  const detailDialogVisible = ref(false);

  // 列配置 - 序号,系列名称,品种数,数量,金额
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
      label: "系列名称",
      align: "left",
      width: 240,
      prop: "spuName",
      showOverflowTooltip: true,
      fixed: "left"
    },
    {
      label: "品种数",
      prop: "goodsCount",
      width: 200,
      sortable: true,
      align: "center"
    },
    {
      label: "数量",
      prop: "orderCount",
      width: 200,
      sortable: true,
      align: "center"
    },
    {
      label: "金额",
      prop: "itemSum",
      width: 200,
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
    seriesName: ""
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
      const { data } = await http_get_array_page("/sale/report/listSeriesReport", {
        currentPage: pagination.currentPage,
        pageSize: pagination.pageSize,
        startDate: form.date[0],
        endDate: form.date[1],
        seriesName: form.seriesName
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
