import { onBeforeMount, onBeforeUnmount, onMounted, reactive, ref } from "vue";
import dayjs from "dayjs";
import type { PaginationProps } from "@pureadmin/table";
import { http_get_array_page } from "@/api/system";
import { ReconcileOrderState } from "@/utils/Common";

export function useHooks() {
  const list_data = ref([]);
  const loading = ref(false);
  const columns: TableColumnList = [
    {
      type: "selection",
      width: 60,
      fixed: "left",
      align: "center"
    },
    {
      label: "序号",
      type: "index",
      width: 80,
      fixed: "left",
      align: "center"
    },
    {
      label: "编码",
      prop: "code",
      align: "left",
      showOverflowTooltip: true,
      width: 240
    },
    {
      label: "验收时间",
      prop: "ysTime",
      align: "center",
      formatter: row => dayjs(row.createTime).format("YYYY年MM月DD日"),
      width: 120
    },
    {
      label: "验收金额",
      prop: "ysMoney",
      align: "center",
      width: 120
    },
    {
      label: "对账时间",
      prop: "finishTime",
      align: "center",
      formatter: row => dayjs(row.createTime).format("YYYY年MM月DD日"),
      width: 120
    },
    {
      label: "对账金额",
      prop: "reconcileMoney",
      align: "center",
      width: 120
    },
    {
      label: "供应商",
      prop: "supplierName",
      align: "left",
      showOverflowTooltip: true,
      width: 240
    },
    {
      label: "数量",
      prop: "count",
      align: "center",
      showOverflowTooltip: true,
      width: 120
    },
    {
      label: "对账",
      width: 80,
      formatter: (row: any) => {
        if (row.reconcileState == ReconcileOrderState.UNSTART) {
          return "";
        } else if (row.reconcileState == ReconcileOrderState.DOING) {
          return "对账中";
        } else if (row.reconcileState == ReconcileOrderState.FINISHED) {
          return "已对账";
        }
      }
    },
    {
      label: "操作",
      slot: "operation",
      width: 120
    }
  ];
  const startTime = dayjs().subtract(7, "day").format("YYYY-MM-DD");
  const endTime = dayjs().add(1, "day").format("YYYY-MM-DD");
  const formdata = reactive({
    createTime: [startTime, endTime] as [string, string],
    supplierId: ""
  });
  const pagination = reactive<PaginationProps>({
    total: 0,
    pageSize: 100,
    pageSizes: [100, 150, 200, 300],
    currentPage: 1,
    background: true,
    align: "center",
    size: "small"
  });
  onMounted(() => {
    onSearch();
  });
  onBeforeMount(() => {
    let dateRange =
      sessionStorage
        .getItem("dateRange13")
        ?.split(",")
        .filter(item => item && item.length > 0) || [];
    if (dateRange.length == 0) {
      formdata.createTime = [startTime, endTime] as [string, string];
    } else {
      formdata.createTime = dateRange as [string, string];
    }
  });

  onBeforeUnmount(() => {
    //存储时间
    sessionStorage.setItem("dateRange13", formdata.createTime.join(","));
  });

  const onSearch = async () => {
    loading.value = true;
    const { data } = await http_get_array_page("/reconcile/list", {
      startTime: formdata.createTime[0],
      endTime: formdata.createTime[1],
      currentPage: pagination.currentPage,
      pageSize: pagination.pageSize
    });
    pagination.total = data.total;
    pagination.pageSize = data.size;
    pagination.currentPage = data.current;
    list_data.value = data.records;
    loading.value = false;
  };
  return {
    list_data,
    onSearch,
    loading,
    formdata,
    pagination,
    columns
  };
}
