import { onMounted, ref, reactive, h, onBeforeMount, onBeforeUnmount } from "vue";
import { http_get_array_page } from "@/api/system";
import dayjs from "dayjs";
import type { PaginationProps } from "@pureadmin/table";
import { addDialog } from "@/components/ReDialog";
import { message } from "@/utils/message";
import OrderPurchaseDialog from "@/views/psviews/purchase/rk/purchaserequestdialog.vue";
import { useDetail } from "@/utils/routerskip";

export function useHook() {
  const list_data = ref([]);
  const { toDetail, router } = useDetail();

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
      label: "入库时间",
      prop: "createTime",
      width: 130,
      showOverflowTooltip: true,
      formatter: row => dayjs(row.createTime).format("YYYY年MM月DD日")
    },
    {
      label: "入库单编号",
      prop: "code",
      showOverflowTooltip: true,

      width: 100
    },

    // {
    //   label: "来源订单号",
    //   width: 180,
    //   align: "left",
    //   fixed: "left",
    //   prop: "fromCodes",
    //   showOverflowTooltip: true
    // },
    {
      label: "供应商名称",
      prop: "supplierName",
      showOverflowTooltip: true,
      width: 240
    },

    {
      label: "品种数",
      prop: "count",
      width: 80
    },
    // {
    //   label: "供应商名称",
    //   prop: "supplierName",
    //   showOverflowTooltip: true,
    //   minWidth: 120
    // },
    {
      label: "单据金额",
      prop: "sum",
      width: 80
    },
    // {
    //   label: "来源",
    //   width: 100,
    //   align: "center",
    //   prop: "fromType"
    // },
    {
      label: "单据来源",
      width: 140,
      align: "center",
      prop: "fromType"
    },
    {
      label: "操作",
      slot: "operation",
      width: 120,
      fixed: "right"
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
  onMounted(() => {
    onSearch();
  });
  onBeforeMount(() => {
    let dateRange =
      sessionStorage
        .getItem("dateRange3")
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
    sessionStorage.setItem("dateRange3", form.date.join(","));
  });
  const onSearch = async () => {
    const { data } = await http_get_array_page("/orderPurchaseRk/list", {
      currentPage: pagination.currentPage,
      pageSize: pagination.pageSize,
      startDate: form.date[0],
      endDate: form.date[1]
    });
    list_data.value = data.records;
    pagination.total = data.total;
    pagination.pageSize = data.size;
    loading.value = false;
  };
  const ref_dialog = ref();
  const openRequestOrderDialog = () => {
    addDialog({
      title: "选择采购订单",
      props: {
        // itemIds: list_data.value.map(item => item.id), //这个是错误的,不需要配置--入库单id
        itemIds: []
        // showDetails: true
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
          toDetail(
            { orderIds: orderIds },
            "params",
            "NewPurchaseRk",
            "/psviews/purchase/rk/newpurchaserk/:orderIds",
            "入库详单"
          );
          done();
        } else {
          message("请选择采购订单", {
            type: "warning"
          });
        }

        // let list_select_items = ref_dialog.value.list_data;
        //
        // //已经入库的应当剔除掉
        // list_select_items = list_select_items.filter(item => !item.childrenRukuItemId);
        // if (list_select_items.length > 0) {
        //   sessionStorage.setItem("list_select_items_3", JSON.stringify(list_select_items));
        //   toDetail(
        //     { orderId: -1 },
        //     "params",
        //     "NewPurchaseRk",
        //     "/psviews/purchase/rk/newpurchaserk/:orderId",
        //     "入库详单"
        //   );
        //   done();
        // } else {
        //   message("请选择采购申请单", {
        //     type: "warning"
        //   });
        // }
      }
    });
  };
  return {
    list_data,
    columns,
    pagination,
    openRequestOrderDialog,
    loading,
    form,
    onSearch
  };
}
