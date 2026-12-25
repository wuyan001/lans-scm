import { onMounted, reactive, ref } from "vue";
import { http_get_array, http_get_array_page } from "@/api/system";
import type { PaginationProps } from "@pureadmin/table";
import { useRouter } from "vue-router";
import { useDetail } from "@/utils/routerskip";
import { OrderState } from "@/utils/Common";
import dayjs from "dayjs";

export function useRequest() {
  const list_data = ref([]);
  const loading = ref(false);
  // const router = useRouter()
  const { toDetail, router } = useDetail();
  const pagination = reactive<PaginationProps>({
    total: 0,
    pageSize: 100,
    pageSizes: [100, 200, 300, 400],
    currentPage: 1
  });
  const columns: TableColumnList = [
    // {
    //   label: "-",
    //   type: "selection",
    //   width: 80,
    //   fixed: "left"
    // },
    {
      label: "单据序号",
      type: "index",
      width: 80
    },

    {
      label: "单据编号",
      prop: "code",
      width: 240
    },
    {
      label: "单据状态",
      width: 120,
      cellRenderer: ({ row }) => (
        <div>
          {row?.state == OrderState.INIT ? <span>原始单据</span> : <span class="text-green-500">已生成采购单</span>}
        </div>
      )
    },
    {
      label: "创建时间",
      prop: "createTime",
      width: 240
    },

    {
      label: "品种数",
      width: 120,
      prop: "count",
      sortable: true
    },
    {
      label: "订货金额",
      width: 120,
      prop: "sum",
      sortable: true
    },
    {
      label: "下单部门",
      width: 120,
      prop: "deptName"
    },
    {
      label: "下单人",
      width: 120,
      prop: "linkman"
    },
    {
      label: "预计到货时间",
      prop: "plainTime",
      width: 240
    },
    {
      label: "操作",
      width: 120,
      slot: "operation"
    }
  ];
  const start_date = dayjs().add(-7, "day").format("YYYY-MM-DD");
  const end_date = dayjs().format("YYYY-MM-DD");
  const form = reactive({
    date: [start_date, end_date] as [string, string]
  });
  onMounted(() => {
    onSearch();
  });
  const onSearch = async () => {
    loading.value = true;

    const { data } = await http_get_array_page("/requestOrder/list", {
      currentPage: pagination.currentPage,
      pageSize: pagination.pageSize,
      startDate: form.date[0],
      endDate: form.date[1]
    });
    pagination.total = data.total;
    pagination.pageSize = data.size;
    pagination.currentPage = data.current;
    list_data.value = data.records;
    loading.value = false;
  };
  function onSizeChange(val) {
    pagination.pageSize = val;
    onSearch();
  }

  function onCurrentChange(val) {
    pagination.currentPage = val;
    onSearch();
  }
  const gotoPage = (orderId = 0) => {
    // router.push({name:"TabAddRequestOrder",params:{orderId:'123'}})
    toDetail({ orderId: orderId }, "params", "TabAddRequestOrder", "/views/mdviews/request/add/:orderId", "单据");
  };

  return { columns, list_data, loading, onSearch, pagination, onSizeChange, onCurrentChange, gotoPage, form };
}
