import { onBeforeMount, onBeforeUnmount, onMounted, reactive, ref } from "vue";
import dayjs from "dayjs";
import { getRkList } from "@/api/task/rk";
import { http_get_array, http_get_array_page } from "@/api/system";

export function useList() {
  const start_date = dayjs().add(-1, "month").format("YYYY-MM-DD");
  const end_date = dayjs().format("YYYY-MM-DD");

  const form = reactive({
    date: [start_date, end_date] as [string, string]
  });

  const columns: TableColumnList = [
    {
      label: "序号",
      type: "index",
      width: 70,
      fixed: "left",
      align: "center"
    },
    {
      label: "入库单号",
      prop: "code",
      align: "left",
      minWidth: 160,
      showOverflowTooltip: true
    },
    {
      label: "生产工单号",
      prop: "taskCode",
      align: "left",
      minWidth: 160,
      showOverflowTooltip: true
    },
    {
      label: "产品名称",
      prop: "goodsName",
      align: "left",
      minWidth: 200,
      showOverflowTooltip: true
    },
    {
      label: "规格型号",
      prop: "specs",
      align: "left",
      minWidth: 120,
      showOverflowTooltip: true
    },
    {
      label: "单位",
      prop: "goodsUnit",
      align: "center",
      width: 80
    },
    {
      label: "入库数量",
      prop: "count",
      align: "center",
      width: 100
    },
    {
      label: "序列号",
      prop: "serialCode",
      align: "center",
      width: 100,
      slot: "serialCode"
    },
    {
      label: "仓库名称",
      prop: "inventoryName",
      align: "left",
      minWidth: 140,
      showOverflowTooltip: true
    },
    {
      label: "业务时间",
      prop: "createTime",
      align: "center",
      formatter: (row: any) => {
        return dayjs(row.createTime).format("YYYY年MM月DD日");
      },
      minWidth: 120
    }
  ];

  const loading = ref(false);
  const dataList = ref([]);
  const pagination = reactive({
    total: 0,
    pageSize: 10,
    currentPage: 1,
    pageSizes: [10, 20, 50, 100]
  });
  onBeforeMount(() => {
    let dateRange =
      sessionStorage
        .getItem("dateRange8")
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
    sessionStorage.setItem("dateRange8", form.date.join(","));
  });
  const onSearch = async () => {
    loading.value = true;
    try {
      const { data } = await http_get_array_page("/scrk/list", {
        currentPage: pagination.currentPage,
        pageSize: pagination.pageSize,
        startDate: form.date?.[0] || "",
        endDate: form.date?.[1] || ""
      });
      dataList.value = data?.records || [];
      pagination.total = data?.total || 0;
      pagination.pageSize = data?.size || pagination.pageSize;
      pagination.currentPage = data?.current || pagination.currentPage;
    } catch {
      dataList.value = [];
      pagination.total = 0;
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

  const resetForm = (formRef: any) => {
    if (!formRef) return;
    formRef.resetFields();
    form.date = [start_date, end_date];
    pagination.currentPage = 1;
    onSearch();
  };

  onMounted(() => {
    onSearch();
  });

  return {
    form,
    columns,
    loading,
    dataList,
    pagination,
    onSearch,
    onSizeChange,
    onCurrentChange,
    resetForm
  };
}
