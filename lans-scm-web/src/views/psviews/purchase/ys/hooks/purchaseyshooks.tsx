import { onMounted, ref, reactive, h, onBeforeMount, onBeforeUnmount } from "vue";
import { http_get, http_get_array_page } from "@/api/system";
import dayjs from "dayjs";
import type { PaginationProps } from "@pureadmin/table";
import { addDialog } from "@/components/ReDialog";
import OrderPurchaseDialog from "../purchaseorderdialog.vue";
import { message } from "@/utils/message";

export function useHook() {
  const list_data = ref([]);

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
      width: 80,
      align: "center",
      fixed: "left"
    },
    {
      label: "创建时间",
      prop: "createTime",
      width: 120,
      showOverflowTooltip: true,
      formatter: row => dayjs(row.createTime).format("YYYY年MM月DD日")
    },
    {
      label: "采购单编号",
      prop: "code",
      showOverflowTooltip: true,

      width: 190
    },
    {
      label: "供应商名称",
      prop: "supplierName",
      showOverflowTooltip: true,
      width: 180
    },
    {
      label: "单据状态",
      showOverflowTooltip: true,
      width: 140,
      align: "center",
      prop: "purchaseState"
    },
    {
      label: "对账状态",
      showOverflowTooltip: true,
      width: 140,
      align: "center",
      prop: "purchaseState",
      formatter: row => (row.orderReconcileId ? "对账单" : "未对账")
    },
    {
      label: "品种数",
      prop: "count",
      width: 80
    },

    {
      label: "单据金额",
      prop: "sum",
      width: 80
    },
    {
      label: "付款状态",
      showOverflowTooltip: true,
      width: 110,
      align: "center",
      prop: "payState",
      slot: "payState"
    },
    {
      label: "配送方式",
      width: 140,
      align: "center",
      formatter: row => (row.deliveryType === 1 ? "直送" : "代送")
    },
    {
      label: "单据来源",
      width: 140,
      showOverflowTooltip: true,
      align: "center",
      prop: "fromType"
    },
    {
      label: "操作",
      slot: "operation",
      width: 150,
      fixed: "right"
    }
  ];
  const pagination = reactive<PaginationProps>({
    currentPage: 1,
    pageSize: 30,
    pageSizes: [30, 50, 100, 200],
    total: 0,
    size: "small"
  });

  const loading = ref(false);
  const start_date = dayjs().add(-1, "month").format("YYYY-MM-DD");
  const end_date = dayjs().format("YYYY-MM-DD");
  const ref_dialog = ref();
  const form = reactive({
    date: [start_date, end_date] as [string, string],
    purchaseType: 1,
    payState: "" as any
  });
  onMounted(() => {
    onSearch();
  });
  onBeforeMount(() => {
    let dateRange =
      sessionStorage
        .getItem("dateRange11")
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
    sessionStorage.setItem("dateRange11", form.date.join(","));
  });
  const onSearch = async () => {
    loading.value = true;
    const { data } = await http_get_array_page("/orderPurchaseYs/list", {
      currentPage: pagination.currentPage,
      pageSize: pagination.pageSize,
      startDate: form.date[0],
      endDate: form.date[1],
      purchaseType: form.purchaseType,
      payState: form.payState
    });
    list_data.value = data.records;
    pagination.total = data.total;
    pagination.pageSize = data.size;
    loading.value = false;
  };
  const openPurchaseDialog = () => {
    addDialog({
      title: "选择采购订单",
      props: {
        itemIds: []
      },
      width: "60vw",
      draggable: true,
      fullscreenIcon: true,
      closeOnClickModal: false,
      contentRenderer: () => h(OrderPurchaseDialog, { ref: ref_dialog }),
      beforeSure: done => {
        let list_select_items = ref_dialog.value.list_data;
        if (list_select_items.length > 0) {
          let orderIds = list_select_items.map(item => item.id).join(",");
          //直接下推即可
          loading.value = true;
          //服务端进行生成
          http_get("/orderPurchaseYs/generatePurchaseYsOrder", { orderIds: orderIds })
            .then(res => {
              if (res.code == 200) {
                message("生成采购验收单成功", { type: "success" });
                onSearch();
              }
            })
            .finally(() => {
              loading.value = false;
            });
          done();
        } else {
          message("请选择采购订单", { type: "warning" });
        }
      }
    });
  };
  return {
    list_data,
    columns,
    pagination,
    openPurchaseDialog,
    loading,
    form,
    onSearch
  };
}
