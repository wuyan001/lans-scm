import { onMounted, ref, reactive } from "vue";
import { http_get_array_page } from "@/api/system";
import dayjs from "dayjs";
import type { PaginationProps } from "@pureadmin/table";

/** 时长转可读文案 */
const humanDuration = (ms: number) => {
  const totalMinutes = Math.floor(ms / 60000);
  const days = Math.floor(totalMinutes / (60 * 24));
  const hours = Math.floor((totalMinutes % (60 * 24)) / 60);
  const minutes = totalMinutes % 60;
  if (days > 0) {
    return `${days}天${hours}小时`;
  }
  if (hours > 0) {
    return `${hours}小时${minutes}分`;
  }
  return `${minutes}分`;
};

/** 已借出时间：已归还按归还时间定格，未归还按当前时间动态计算 */
const lendTimeText = row => {
  if (!row?.createTime) {
    return "-";
  }
  const end = row.returnTime ? dayjs(row.returnTime) : dayjs();
  const diff = end.diff(dayjs(row.createTime));
  return humanDuration(diff < 0 ? 0 : diff);
};

/** 剩余借出时间：超过预计归还时间显示已超期 */
const remainTimeText = row => {
  if (!row?.expectedReturnTime) {
    return "-";
  }
  const end = row.returnTime ? dayjs(row.returnTime) : dayjs();
  const diff = dayjs(row.expectedReturnTime).diff(end);
  if (diff < 0) {
    return `已超期 ${humanDuration(-diff)}`;
  }
  return humanDuration(diff);
};

export function useHook() {
  const list_data = ref([]);
  const loading = ref(false);
  const pagination = reactive<PaginationProps>({
    total: 0,
    pageSize: 50,
    currentPage: 1,
    background: true
  });

  const columns: TableColumnList = [
    {
      type: "selection",
      width: 60,
      align: "center",
      fixed: "left"
    },
    {
      label: "序号",
      type: "index",
      width: 60,
      align: "center",
      fixed: "left"
    },
    // {
    //   label: "借出单号",
    //   prop: "code",
    //   width: 180,
    //   showOverflowTooltip: true,
    //   fixed: "left"
    // },
    {
      label: "客户名称",
      prop: "customerName",
      minWidth: 180,
      fixed: "left",
      showOverflowTooltip: true
    },
    {
      label: "联系人",
      prop: "linkman",
      width: 110,
      fixed: "left"
    },
    {
      label: "借出日期",
      prop: "createTime",
      width: 160,
      formatter: row => (row.createTime ? dayjs(row.createTime).format("YYYY-MM-DD HH:mm") : "-")
    },
    {
      label: "预计归还时间",
      prop: "expectedReturnTime",
      width: 160,
      formatter: row => (row.expectedReturnTime ? dayjs(row.expectedReturnTime).format("YYYY-MM-DD HH:mm") : "-")
    },
    {
      label: "借出数量",
      prop: "count",
      width: 110,
      align: "center"
    },
    {
      label: "借出金额",
      prop: "sum",
      width: 110,
      align: "center"
    },
    {
      label: "已借出时间",
      slot: "lendTime",
      width: 140,
      align: "center"
    },
    {
      label: "剩余借出时间",
      slot: "remainTime",
      width: 150,
      align: "center"
    },
    {
      label: "状态",
      prop: "state",
      width: 90,
      align: "center",
      formatter: row => (row.state == 1 ? "已归还" : "未归还")
    },
    {
      label: "归还时间",
      prop: "returnTime",
      width: 160,
      formatter: row => (row.returnTime ? dayjs(row.returnTime).format("YYYY-MM-DD HH:mm") : "-")
    },
    {
      label: "备注",
      prop: "ps",
      fixed: "right",
      minWidth: 160,
      showOverflowTooltip: true
    },
    {
      label: "操作",
      slot: "operation",
      width: 140,
      fixed: "right"
    }
  ];

  const start_date = dayjs().add(-1, "month").format("YYYY-MM-DD");
  const end_date = dayjs().format("YYYY-MM-DD");
  const form = reactive({
    date: [start_date, end_date] as [string, string],
    custName: "",
    goodsName: "",
    serialCode: "",
    state: null as number | null
  });

  const onSearch = async () => {
    loading.value = true;
    try {
      const { data } = await http_get_array_page("/lend/list", {
        currentPage: pagination.currentPage,
        pageSize: pagination.pageSize,
        startDate: form.date?.[0],
        endDate: form.date?.[1],
        custName: form.custName,
        goodsName: form.goodsName,
        serialCode: form.serialCode,
        state: form.state
      });
      list_data.value = data.records;
      pagination.total = data.total;
      pagination.pageSize = data.size;
    } finally {
      loading.value = false;
    }
  };

  onMounted(() => {
    onSearch();
  });

  return {
    list_data,
    columns,
    pagination,
    loading,
    form,
    onSearch,
    lendTimeText,
    remainTimeText
  };
}
