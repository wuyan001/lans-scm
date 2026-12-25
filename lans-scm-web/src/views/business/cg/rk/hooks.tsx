import { onMounted, reactive, ref } from "vue";
import type { PaginationProps } from "@pureadmin/table";
import { getPageList } from "@/api/system";
import { useDetail } from "@/utils/routerskip";
import dayjs from "dayjs";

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
  const startTime = dayjs().subtract(1, "day").format("YYYY-MM-DD");
  const endTime = dayjs().add(1, "day").format("YYYY-MM-DD");
  const formdata = reactive({
    createTime: [startTime, endTime],
    supplierName: ""
  });
  onMounted(() => {
    onSearch();
  });
  const onSearch = async () => {
    loading.value = true;
    const { data } = await getPageList("/pszx/ruku/list_pszx_ruku", {
      currentPage: pagination.currentPage,
      pageSize: pagination.pageSize,
      startTime: formdata.createTime[0],
      endTime: formdata.createTime[1],
      supplierName: formdata.supplierName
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
      label: "创建日期",
      prop: "createTime",
      minWidth: 120
    },
    {
      label: "数量",
      prop: "count",
      width: 80,
      align: "center"
    },
    {
      label: "供应商",
      prop: "orderYs.supplierName",
      minWidth: 120,
      align: "left"
    },
    {
      label: "是否已入库",
      width: 80,
      formatter: row => {
        return row.inboundTime != null ? "是" : "";
      }
    },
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
    toDetail({ orderId: row.id }, "query", "EditOrdertail", "/business/cg/rk/editorder", "编辑入库单");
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
    loading,
    columns,
    dataList,
    pagination,
    onSearch,
    formdata,
    onSizeChange,
    onCurrentChange,
    skip
  };
}
