import { useDetail } from "@/utils/routerskip";
import { ref, reactive, onMounted } from "vue";
import type { PaginationProps, AdaptiveConfig } from "@pureadmin/table";
import { getPageList, removeById } from "@/api/system";
import { OrderState } from "@/utils/Common";
import dayjs from "dayjs";
import { message } from "@/utils/message";

export function useReceipt() {
  const { toDetail } = useDetail();
  //今天的日期
  const today = dayjs().format("YYYY-MM-DD");
  //获取明天日期
  const tomorrow = dayjs().add(1, "day").format("YYYY-MM-DD");
  const tableRef = ref();

  const loading = ref(false);
  const selectedNum = ref(0);
  const onChangeTab = (order: any) => {
    toDetail({ orderId: order.id }, "params", "MdDzDetail", "/mdviews/dz/dzdetail/:orderId", "单据");
  };
  const columns: TableColumnList = [
    {
      type: "index",
      label: "序号"
    },
    {
      label: "单据编号",
      prop: "code",
      align: "left",
      showOverflowTooltip: true,
      cellRenderer: ({ row }) => (
        <span class="hover:underline hover:cursor-pointer text-sky-500" onClick={() => onChangeTab(row)}>
          {row.code}
        </span>
      )
    },

    {
      label: "供应商",
      prop: "supplierName",
      minWidth: 120,
      align: "left"
    },
    {
      label: "对账状态",
      cellRenderer: ({ row }) => <div>{getDzState(row.dzState)}</div>
    },
    {
      label: "到货日期",
      prop: "plainTime",
      width: 140
    },
    {
      label: "对账日期",
      prop: "dzTime",
      width: 140
    },
    {
      label: "单据条目",
      prop: "count",
      width: 80
    },
    {
      label: "订货金额",
      prop: "sum",
      width: 90
    },
    {
      label: "入库金额",
      prop: "actualSum",
      width: 90
    },
    {
      label: "采购员"
    },
    {
      label: "创建日期",
      prop: "createTime"
    },

    {
      label: "操作",
      slot: "operation",
      width: 120,
      cellRenderer: ({ row }) => (
        <el-button link type="primary" size="small" onClick={() => onChangeTab(row)}>
          查看
        </el-button>
      )
    }
  ];

  const getDzState = state => {
    if (state == 1) {
      return "未对账";
    } else if (state == 2) {
      return "对账中";
    } else if (state == 3) {
      return "已对账";
    } else if (state == 4) {
      return "有差异";
    }
  };

  const dataList = ref();

  /** 撑满内容区自适应高度相关配置 */
  const adaptiveConfig: AdaptiveConfig = {
    /** 表格距离页面底部的偏移量，默认值为 `96` */
    offsetBottom: 56,
    /** 是否固定表头，默认值为 `true`（如果不想固定表头，fixHeader设置为false并且表格要设置table-layout="auto"） */
    fixHeader: true
    /** 页面 `resize` 时的防抖时间，默认值为 `60` ms */
    // timeout: 60
    /** 表头的 `z-index`，默认值为 `100` */
    // zIndex: 100
  };

  // orderType: null,
  const formdata = reactive({
    orderCode: "",
    time: [today, tomorrow],
    supplierName: "",
    state: 0
  });
  onMounted(() => {
    onSearch();
  });
  const onSearch = async () => {
    loading.value = true;
    const { data } = await getPageList("/mddz/list", {
      orderCode: formdata.orderCode,
      startTime: formdata.time && formdata.time[0],
      endTime: formdata.time && formdata.time[1],
      supplierName: formdata.supplierName,
      state: formdata.state
    });
    dataList.value = data;
    setTimeout(() => {
      loading.value = false;
    }, 500);
  };

  return {
    columns,
    loading,
    onSearch,
    formdata,
    adaptiveConfig,
    dataList,
    selectedNum,
    tableRef
  };
}
