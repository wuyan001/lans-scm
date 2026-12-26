import { useDetail } from "@/utils/routerskip";
import { ref, reactive, onMounted } from "vue";
import type { PaginationProps, AdaptiveConfig } from "@pureadmin/table";
import { getPageList, removeById } from "@/api/system";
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
    toDetail(
      // { orderId: order.id, shipped: order.shipped },
      { orderId: order.id, shipped: !!order.orderChukuId },
      "query",
      "TabPickDetail",
      "/mdviews/pick/tabPickDetail",
      "单据"
    );
  };
  const onReturn = (row: any) => {
    toDetail({ orderId: row.id }, "query", "TabPickReturn", "/mdviews/pick/return", `退料-${row.code ?? ""}`);
  };
  const onCreate = () => {
    toDetail({}, "query", "TabPickCreate", "/mdviews/pick/create", "新建领料单");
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
      width: 160,
      showOverflowTooltip: true,
      cellRenderer: ({ row }) => (
        <span class="hover:underline hover:cursor-pointer text-sky-500" onClick={() => onChangeTab(row)}>
          {row.code}
        </span>
      )
    },

    {
      label: "部门",
      prop: "deptName",
      align: "left",
      width: 120
    },
    {
      label: "创建人",
      prop: "createBy",
      align: "left",
      width: 120
    },
    {
      label: "创建日期",
      prop: "createTime",
      width: 160
    },
    {
      label: "单据条目",
      prop: "count",
      width: 80
    },
    {
      label: "出库状态",
      width: 120,
      formatter: row => {
        return row.orderChukuId ? "已出库" : "未出库";
      }
    },

    {
      label: "操作",
      slot: "operation",
      width: 180
    }
  ];

  const dataList = ref();

  const pagination = reactive<PaginationProps>({
    total: 0,
    pageSize: 100,
    pageSizes: [100, 150, 200, 300],
    currentPage: 1,
    background: true,
    align: "center",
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

  // orderType: null,
  const formdata = reactive({
    orderCode: "",
    time: [today, tomorrow]
  });
  onMounted(() => {
    onSearch();
  });
  const onSearch = async () => {
    loading.value = true;
    const { data } = await getPageList("/mdview/pick/getPickOrders", {
      currentPage: pagination.currentPage,
      pageSize: pagination.pageSize,
      orderCode: formdata.orderCode,
      startTime: formdata.time && formdata.time[0],
      endTime: formdata.time && formdata.time[1]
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

  const handleDelete = row => {
    if (row.orderChukuId) {
      return message("已出库的单据不能删除", { type: "warning" });
    }
    removeById("/mdview/pick/delById", { orderId: row.id })
      .then(res => {
        if (res.code == 200) {
          message("成功删除", { type: "success" });
          onSearch();
        } else {
          message(res.msg, { type: "error" });
        }
      })
      .catch(err => {
        message(err.toString(), { type: "error" });
      });
  };
  return {
    columns,
    loading,
    onSearch,
    onSizeChange,
    onCurrentChange,
    formdata,
    adaptiveConfig,
    dataList,
    handleDelete,
    onReturn,
    onCreate,
    pagination,
    selectedNum,
    tableRef
  };
}
