import { useDetail } from "@/utils/routerskip";
import { ref, reactive, onMounted } from "vue";
import type { PaginationProps, AdaptiveConfig } from "@pureadmin/table";
import { getPageList, removeById } from "@/api/system";
import { OrderState } from "@/utils/Common";
import dayjs from "dayjs";
import { message } from "@/utils/message";

export function useReceipt() {
  const { toDetail } = useDetail();

  const tableRef = ref();

  const loading = ref(false);
  const selectedNum = ref(0);
  const onChangeTab = (order: any) => {
    toDetail({ orderId: order.id }, "params", "TabYsDetail", "/mdviews/ys/tabYsDetail/:orderId", "单据");
  };
  const columns: TableColumnList = [
    {
      type: "selection",
      width: 40,
      align: "left",
      fixed: "left"
    },
    {
      type: "index",
      label: "序号"
    },
    {
      label: "单据编号",
      prop: "code",
      width: 180,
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
      width: 240,
      showOverflowTooltip: true,
      align: "left"
    },
    {
      label: "单据条目",
      prop: "count",
      sortable: true,
      width: 100
    },
    {
      label: "订货金额",
      prop: "sum",
      sortable: true,

      width: 100
    },
    {
      label: "验收金额",
      prop: "actualSum",
      sortable: true,

      width: 100
    },
    {
      label: "创建日期",
      prop: "createTime",
      sortable: true,

      width: 220
    },
    {
      label: "到货日期",
      prop: "plainTime",
      sortable: true,

      width: 220
    },
    // {
    //   label: "验收状态",
    //   width: 120,
    //   cellRenderer: ({ row }) => (
    //     <div>
    //       {row.state == OrderState.WEIGHTBACKDJ ? <span>已验收</span> : <span class="text-red-500">未验收</span>}
    //     </div>
    //   )
    // },
    {
      label: "单据状态",
      align: "left",
      width: 120,
      formatter: row => (row.ysTime == null ? "未执行" : row.orderRukuId ? "已入库" : "未入库")
      // cellRenderer: ({ row }) => (
      //   <div>{row.inbound ? <span>已入库</span> : <span class="text-red-500">未入库</span>}</div>
      // )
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

  const dataList = ref();

  const pagination = reactive<PaginationProps>({
    total: 0,
    pageSizes: [100, 200, 300, 400],
    pageSize: 100,
    currentPage: 1,
    background: true,
    align: "right",
    size: "small"
  });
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

  const start_date = dayjs().add(-7, "day").format("YYYY-MM-DD");
  const end_date = dayjs().format("YYYY-MM-DD");
  const form = reactive({
    orderCode: "",
    date: [start_date, end_date] as [string, string],
    supplierName: ""
  });
  onMounted(() => {
    onSearch();
  });
  const onSearch = async () => {
    loading.value = true;
    const { data } = await getPageList("/mdview/ys/getYsOrders", {
      currentPage: pagination.currentPage,
      pageSize: pagination.pageSize,
      orderCode: form.orderCode,
      startTime: form.date && form.date[0],
      endTime: form.date && form.date[1],
      supplierName: form.supplierName
    });
    dataList.value = data.records;
    pagination.total = data.total;
    pagination.pageSize = data.size;
    // pagination.currentPage = data.currentPage;
    pagination.currentPage = data.current;
    setTimeout(() => {
      loading.value = false;
    }, 500);
  };

  function onSizeChange(val) {
    pagination.pageSize = val;
    onSearch();
  }

  function onCurrentChange(val) {
    pagination.currentPage = val;
    onSearch();
  }
  return {
    columns,
    loading,
    onSearch,
    onSizeChange,
    onCurrentChange,
    form,
    adaptiveConfig,
    dataList,
    pagination,
    selectedNum,
    tableRef
  };
}
