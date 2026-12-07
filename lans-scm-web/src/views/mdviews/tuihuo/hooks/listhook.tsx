import { onMounted, reactive, ref } from "vue";
import { http_get_array, http_get_array_page } from "@/api/system";
import type { PaginationProps } from "@pureadmin/table";
import { useRouter } from "vue-router";
import { useDetail } from "@/utils/routerskip";
import { OrderState } from "@/utils/Common";

export function useRequest() {
  const list_data = ref([]);
  const loading = ref(false);

  // const router = useRouter()
  const { toDetail } = useDetail();
  const pagination = reactive<PaginationProps>({
    total: 0,
    pageSize: 100,
    pageSizes: [100, 150, 200, 300],
    currentPage: 1
  });
  const columns: TableColumnList = [
    {
      label: "序号",
      type: "index",
      width: 80
    },

    {
      label: "单据编号",
      prop: "code"
    },
    {
      label: "发起人",
      prop: "userName",
      width: "120"
    },
    {
      label: "创建时间",
      prop: "createTime"
    },
    {
      label: "品种数",
      width: 120,
      prop: "count"
    },
    {
      label: "金额",
      width: 120,
      prop: "sum"
    },
    {
      label: "退货机构",
      width: 120,
      prop: "supplierName"
    },
    {
      label: "操作",
      width: 120,
      slot: "operation"
    }
  ];
  onMounted(() => {
    onSearch();
  });

  const onSearch = async () => {
    loading.value = true;
    const { data } = await http_get_array_page("/mdview/tuihuo/listTuiHuo", {
      currentPage: pagination.currentPage,
      pageSize: pagination.pageSize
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
    // router.push({name:"MdReturnItems",params:{orderId:orderId}})
    toDetail({ orderId: orderId }, "params", "MdReturnItems", "/mdviews/tuihuo/returnitems/add/:orderId", "退货详单");
  };

  return { columns, list_data, loading, onSearch, pagination, onSizeChange, onCurrentChange, gotoPage };
}
