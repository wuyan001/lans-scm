import { onMounted, ref, reactive, h, onBeforeMount, onBeforeUnmount } from "vue";
import { http_get, http_get_array_page } from "@/api/system";
import dayjs from "dayjs";
import type { PaginationProps } from "@pureadmin/table";
import { addDialog } from "@/components/ReDialog";
import OrderSaleDialog from "@/views/sale/saleoutinv/ordersaledialog.vue";
import { message } from "@/utils/message";
import { useDetail } from "@/utils/routerskip";

export function useHook() {
  const list_data = ref([]);
  const { toDetail } = useDetail();

  const columns: TableColumnList = [
    {
      type: "selection",
      width: 80,
      align: "center"
    },
    {
      label: "序号",
      type: "index",
      width: 80,
      align: "center"
    },

    {
      label: "客户名称",
      prop: "customerName",
      width: 180,
      sortable: true,
      showOverflowTooltip: true
    },
    // {
    //   label: "销售订单编号",
    //   prop: "orderSaleCodes"
    // },
    {
      label: "销售出库单编号",
      prop: "code",
      width: 180,
      showOverflowTooltip: true
    },
    {
      label: "订单时间",
      prop: "createTime",
      sortable: true,
      width: 180,
      showOverflowTooltip: true
    },
    {
      label: "出库量",
      prop: "count",
      width: 120,
      sortable: true
    },
    {
      label: "金额",
      prop: "sum",
      width: 120,
      sortable: true
    },
    {
      label: "退货数量",
      slot: "returnCount",
      width: 110,
      align: "center"
    },
    {
      label: "换货数量",
      slot: "exchangeCount",
      width: 110,
      align: "center"
    },
    {
      label: "联系电话",
      width: 160,
      prop: "linkphone"
    },
    {
      label: "操作",
      slot: "operation",
      width: 120
    }
  ];
  const pagination = reactive<PaginationProps>({
    currentPage: 1,
    pageSize: 100,
    pageSizes: [100, 150, 200, 300],
    total: 0,
    size: "small"
  });

  const loading = ref(false);
  const start_date = dayjs().add(-1, "month").format("YYYY-MM-DD");
  const end_date = dayjs().format("YYYY-MM-DD");
  const form = reactive({
    date: [start_date, end_date] as [string, string]
  });
  onBeforeMount(() => {
    let dateRange =
      sessionStorage
        .getItem("dateRange2")
        ?.split(",")
        .filter(item => item && item.length > 0) || [];
    if (dateRange.length == 0) {
      form.date = [start_date, end_date] as [string, string];
    } else {
      form.date = dateRange;
    }
  });
  onBeforeUnmount(() => {
    //存储时间
    sessionStorage.setItem("dateRange2", form.date.join(","));
  });
  onMounted(() => {
    onSearch();
  });
  const onSearch = async () => {
    const { data } = await http_get_array_page("/saleOut/list", {
      currentPage: pagination.currentPage,
      pageSize: pagination.pageSize,
      startDate: form.date[0],
      endDate: form.date[1]
    });
    list_data.value = data.records;
    pagination.total = data.total;
    pagination.pageSize = data.size;
    loading.value = false;
    loadExchangeCounts();
  };
  //批量回填各出库单换货单数量
  const loadExchangeCounts = async () => {
    const ids = (list_data.value || []).map(item => item.id);
    if (ids.length == 0) return;
    const res: any = await http_get("/saleExchange/listOutExchangeCounts", {
      orderoutinvIds: ids.join(",")
    }).catch(err => err);
    if (res?.code != 200) return;
    const map_count = res.data || {};
    list_data.value.forEach(item => {
      item.exchangeCount = Number(map_count[String(item.id)] ?? 0);
    });
  };
  const ref_dialog = ref();
  const openSaleOrderDialog = () => {
    addDialog({
      title: "选择销售订单",
      props: {
        itemIds: list_data.value.map(item => item.id)
        // showDetails: true
      },
      width: "60vw",
      draggable: true,
      fullscreenIcon: true,
      closeOnClickModal: false,
      contentRenderer: () => h(OrderSaleDialog, { ref: ref_dialog }),
      beforeSure: done => {
        let list_select_orderIds = ref_dialog.value.list_data;
        if (list_select_orderIds.length == 0) {
          return message("请选择销售订单", {
            type: "error"
          });
        }
        let orderIds = list_select_orderIds.join(",");
        //进行页面跳转
        toDetail(
          { orderIds: orderIds },
          "params",
          "SaleOutDetail",
          "/sale/saleoutinv/outitem/:orderIds",
          "创建销售出库单"
        );
        done();
      }
    });
  };
  return {
    list_data,
    openSaleOrderDialog,
    columns,
    pagination,
    loading,
    form,
    onSearch
  };
}
