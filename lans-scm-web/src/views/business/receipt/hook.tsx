import { onMounted, reactive, ref } from "vue";
import type { PaginationProps } from "@pureadmin/table";
import { getPageList, http_get_array } from "@/api/system";
import { useDetail } from "@/utils/routerskip";
import dayjs from "dayjs";
import { message } from "@/utils/message";

export function useHomeHooks() {
  const loading = ref(false);
  const pagination = reactive<PaginationProps>({
    total: 0,
    pageSize: 100,
    pageSizes: [100, 150, 200, 300],
    currentPage: 1,
    background: true,
    align: "center",
    size: "small"
  });
  //设置默认开始结束时间----前一天和后一天
  const startTime = dayjs().subtract(1, "day").format("YYYY-MM-DD");
  const endTime = dayjs().add(1, "day").format("YYYY-MM-DD");
  const formdata = reactive({
    createTime: [startTime, endTime],
    // deptName: "",
    deptId: ""
  });
  const list_depts = ref([]);
  onMounted(() => {
    onSearch();
    onSearchDepts();
  });
  const onSearchDepts = async () => {
    const { data } = await http_get_array("/dept/getMdList");
    list_depts.value = data;
  };
  const onSearch = async () => {
    loading.value = true;
    const { data } = await getPageList("/pszx/chuku/list_pszx_chuku2", {
      currentPage: pagination.currentPage,
      pageSize: pagination.pageSize,
      startTime: formdata.createTime[0] || "",
      endTime: formdata.createTime[1] || "",
      // deptName: formdata.deptName,
      deptId: formdata.deptId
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
  const columns: TableColumnList = [
    {
      label: "选择",
      type: "selection",
      width: 60,
      align: "center"
    },
    {
      label: "序号",
      type: "index",
      width: 80,
      align: "center"
    },
    {
      label: "单据编号",
      prop: "code",
      align: "left",
      minWidth: 120,
      cellRenderer: ({ row }) => (
        <span class="hover:underline hover:cursor-pointer text-sky-500" onClick={() => skip(row)}>
          {row.code}
        </span>
      )
    },

    {
      label: "到货日期",
      prop: "plainTime",
      minWidth: 120
    },
    {
      label: "数量",
      prop: "count",
      width: 80,
      align: "center"
    },
    {
      label: "门店",
      // prop: "orderYs.deptName",
      prop: "deptName",
      minWidth: 120,
      align: "left"
    },
    // {
    //   label: "是否已出库",
    //   width: 80,
    //   formatter: row => {
    //     return row.outboundTime != null ? "是" : "";
    //   }
    // },
    {
      slot: "operation",
      label: "操作",
      width: 120,
      align: "center"
    }
  ];
  const dataList = ref([]);
  const { toDetail } = useDetail();
  const skip = row => {
    toDetail({ orderId: row.id }, "query", "OrderDetail", "/receipt/orderDetail", "编辑出库单");
  };

  function onSizeChange(val) {
    pagination.pageSize = val;
    onSearch();
  }

  function onCurrentChange(val) {
    pagination.currentPage = val;
    onSearch();
  }
  const list_selectOrders = ref([]);
  const handlerSelectionChange = val => {
    list_selectOrders.value = val;
  };
  const skipprint = row => {
    // toDetail({ receiptIds: row.orderYs.id }, "query", "PrintView", "/receipt/print/printview", "打印预览");
    toDetail({ receiptIds: row.id }, "query", "PrintView", "/receipt/print/printview", "打印预览");
  };
  const skipprints = () => {
    if (list_selectOrders.value.length == 0) {
      return message("至少需要选中一条数据");
    }
    // let set_mdId = new Set(list_selectOrders.value.map(chuku => chuku.orderYs.deptId));
    // let set_plainTime = new Set(list_selectOrders.value.map(chuku => chuku.orderYs.plainTime));

    let set_mdId = new Set(list_selectOrders.value.map(chuku => chuku.deptId));
    let set_plainTime = new Set(list_selectOrders.value.map(chuku => chuku.plainTime));
    if (set_mdId.size > 1) {
      return message("请选择相同门店的出库单");
    }
    if (set_plainTime.size > 1) {
      return message("请选择相同日期的出库单");
    }

    //获取orderIds
    // let orderIds = list_selectOrders.value.map(chuku => chuku.orderYs.id);
    let orderIds = list_selectOrders.value.map(chuku => chuku.id);

    toDetail({ receiptIds: orderIds }, "query", "PrintView", "/receipt/print/printview", "打印预览");
  };

  return {
    loading,
    columns,
    dataList,
    pagination,
    onSearch,
    formdata,
    onSizeChange,
    handlerSelectionChange,
    onCurrentChange,
    skip,
    list_depts,
    skipprint,
    skipprints
  };
}
