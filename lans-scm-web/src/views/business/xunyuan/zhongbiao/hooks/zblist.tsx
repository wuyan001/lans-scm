import type { PaginationProps } from "@pureadmin/table";
import { useDetail } from "@/utils/routerskip";
import dayjs from "dayjs";
import { ref, onMounted, reactive, onBeforeMount, onBeforeUnmount } from "vue";
import { http_get_array_page } from "@/api/system";

export function useHook() {
  const { toDetail } = useDetail();
  const skip = row => {
    toDetail({ orderId: row.id }, "params", "ZBItem", "/business/xunyuan/zhongbiao/zhongbiaoitem/:orderId", row.title);
  };
  const columns: TableColumnList = [
    {
      label: "序号",
      type: "index",
      align: "center",
      width: 60,
      fixed: "left"
    },
    {
      label: "标题",
      prop: "title",
      width: 260,
      fixed: "left",
      showOverflowTooltip: true
    },
    {
      label: "编码",
      prop: "code",
      width: 200,
      showOverflowTooltip: true,
      cellRenderer: ({ row }) => (
        <span class="hover:underline hover:cursor-pointer text-sky-500" onClick={() => skip(row)}>
          {row.code}
        </span>
      )
    },
    {
      label: "供应商",
      width: 100,
      align: "center",
      slot: "supplier"
    },
    {
      label: "货品数量",
      prop: "count",
      align: "center",
      width: 100
    },
    {
      label: "报价数量",
      prop: "count",
      align: "center",
      width: 120,
      formatter: row => row.quoteCount + "/" + row.count
    },
    {
      label: "中标单据金额",
      width: 120,
      align: "center",
      prop: "orderMoney"
    },
    {
      label: "中标单价金额",
      prop: "priceMoney",
      align: "center",
      width: 120
    },
    {
      label: "创建日期",
      prop: "createTime",
      width: 140
    },
    {
      label: "报价周期",
      formatter: (row: any) => {
        return row.quoteStartTime + " 至 " + row.quoteEndTime;
      },
      minWidth: 200,
      align: "center"
    },
    {
      label: "公布日期",
      prop: "publicTime",
      width: 120
    },
    {
      label: "全部报价",
      width: 100,
      align: "center",
      formatter: (row: any) => (row.allQuote ? "是" : "否")
    },
    {
      label: "密封报价",
      width: 100,
      align: "center",

      formatter: (row: any) => (row.sealQuote ? "是" : "否")
    },
    {
      label: "整单中标",
      width: 100,
      align: "center",

      formatter: (row: any) => (row.orderBid ? "是" : "否")
    },
    {
      label: "操作",
      slot: "operation",
      fixed: "right",
      align: "center",
      width: 140
    }
  ];
  const pagination = reactive<PaginationProps>({
    total: 0,
    pageSize: 100,
    pageSizes: [100, 150, 200, 300],
    currentPage: 1,
    background: true,
    align: "right",
    size: "small"
  });
  const start_date = dayjs().add(-14, "day").format("YYYY-MM-DD");
  const end_date = dayjs().format("YYYY-MM-DD");
  const form = reactive({
    date: [start_date, end_date] as [string, string]
  });
  onMounted(() => {
    onSearch();
  });
  const loading = ref(false);
  const list_data = ref([]);
  const onSearch = async () => {
    loading.value = true;
    const { data } = await http_get_array_page("/xyzb/list", {
      currentPage: pagination.currentPage,
      pageSize: pagination.pageSize,
      startDate: form.date[0],
      endDate: form.date[1]
    });
    list_data.value = data.records;
    pagination.total = data.total;
    pagination.pageSize = data.size;
    pagination.currentPage = data.current;
    loading.value = false;
  };
  onBeforeMount(() => {
    let dateRange =
      sessionStorage
        .getItem("dateRange10")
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
    sessionStorage.setItem("dateRange10", form.date.join(","));
  });
  return {
    columns,
    pagination,
    form,
    list_data,
    loading,
    onSearch,
    skip
  };
}
