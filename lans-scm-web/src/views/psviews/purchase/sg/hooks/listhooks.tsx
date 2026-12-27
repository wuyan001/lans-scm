import { onBeforeMount, onBeforeUnmount, onMounted, reactive, ref } from "vue";
import type { PaginationProps } from "@pureadmin/table";
import dayjs from "dayjs";
import { http_get_array_page } from "@/api/system";

export function useHook() {
  const list_data = ref([]);
  const columns: TableColumnList = [
    {
      type: "selection",
      width: 40,
      align: "center",
      fixed: "left"
    },
    {
      label: "序号",
      type: "index",
      width: 80,
      align: "center",
      fixed: "left"
    },
    {
      label: "创建时间",
      prop: "createTime",
      width: 120,
      fixed: "left",
      showOverflowTooltip: true,
      formatter: row => dayjs(row.createTime).format("YYYY年MM月DD日")
    },
    {
      label: "采购申请单编号",
      prop: "code",
      showOverflowTooltip: true,
      width: 180
    },
    {
      label: "单据来源",
      width: 180,
      showOverflowTooltip: true,
      align: "center",
      prop: "fromType",
      fixed: "left"
    },
    // {
    //   label: "来源订单号",
    //   width: 180,
    //   align: "left",
    //   prop: "fromCodes",
    //   showOverflowTooltip: true
    // },
    {
      label: "单据状态",
      showOverflowTooltip: true,
      width: 100,
      align: "center",
      fixed: "left",
      prop: "purchaseState"
    },

    {
      label: "品种数",
      prop: "count",
      width: 80
    },

    // {
    //   label: "转单时间",
    //   prop: "convertNextOrderTime",
    //   width: 180,
    //   showOverflowTooltip: true
    // },
    {
      label: "制单人",
      prop: "createBy",
      width: 180,
      showOverflowTooltip: true
    },
    {
      label: "操作",
      slot: "operation",
      width: 120,
      fixed: "right"
    }
  ];
  const pagination = reactive<PaginationProps>({
    currentPage: 1,
    pageSize: 100,
    pageSizes: [100, 150, 200, 300],
    total: 0,
    size: "small"
  });

  const loading = ref(false);
  const start_date = dayjs().add(-1, "month").format("YYYY-MM-DD");
  const end_date = dayjs().format("YYYY-MM-DD");
  const form = reactive({
    date: [start_date, end_date] as [string, string],
    purchaseType: "全部"
  });

  onBeforeMount(() => {
    let dateRange =
      sessionStorage
        .getItem("dateRange1")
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
    sessionStorage.setItem("dateRange1", form.date.join(","));
  });

  onMounted(() => {
    onSearch();
  });
  const list_all = ref([]);
  const onSearch = async () => {
    const { data } = await http_get_array_page("/sg/list", {
      currentPage: pagination.currentPage,
      pageSize: pagination.pageSize,
      startDate: form.date[0],
      endDate: form.date[1]
      // purchaseType: form.purchaseType
    });
    list_all.value = data.records;
    changePurchaseType(form.purchaseType);
    pagination.total = data.total;
    pagination.pageSize = data.size;
    loading.value = false;
  };
  const changePurchaseType = purchaseState => {
    if (purchaseState == "全部") {
      list_data.value = list_all.value;
    } else {
      list_data.value = list_all.value.filter(item => item.purchaseState == purchaseState);
    }
  };
  return {
    list_data,
    columns,
    changePurchaseType,
    pagination,
    loading,
    form,
    onSearch
  };
}
