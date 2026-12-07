import { ref, onMounted } from "vue";
import { useDetail } from "@/utils/routerskip";
import { http_get } from "@/api/system";
export function useHook() {
  const { initToDetail, getParameter } = useDetail();
  const orderId = getParameter.orderId;
  initToDetail("params");

  const columns: TableColumnList = [
    {
      label: "序号",
      type: "index",
      fixed: "left",
      width: 80
    },
    {
      label: "商品名称",
      prop: "goodsName",
      width: 200,
      fixed: "left",
      align: "left",
      showOverflowTooltip: true
    },
    {
      label: "中标供应商",
      prop: "supplierName",
      width: 200,
      align: "left",
      showOverflowTooltip: true
    },
    {
      label: "中标价",
      prop: "goodsPrice",
      width: 80,
      align: "center"
    },
    {
      label: "规格",
      prop: "goodsSpec",
      width: 100,

      showOverflowTooltip: true
    },
    {
      label: "单位",
      prop: "goodsUnit",
      align: "center",
      width: 90
    },
    {
      label: "订单量",
      width: 90,
      align: "center",
      prop: "orderCount",
      formatter: row => {
        if (row.orderCount > 0) {
          return row.orderCount;
        } else {
          return "-";
        }
      }
    },
    {
      label: "评标记录",
      align: "center",
      width: 100,
      slot: "record"
    },
    {
      label: "类别",
      prop: "goodsTypeName",
      width: 100
    },
    {
      label: "标段",
      prop: "templateName",
      width: 200
    },
    {
      label: "操作",
      slot: "operation",
      fixed: "right",
      align: "center",
      width: 90
    }
  ];
  const columns_right: TableColumnList = [
    {
      label: "序号",
      type: "index",
      fixed: "left",
      width: 80
    },
    {
      label: "供应商名称",
      prop: "supplierName",
      width: 200,
      align: "left",
      showOverflowTooltip: true
    },
    {
      label: "报价(含税)",
      prop: "goodsPrice",
      sortable: true,
      width: 100
    },
    {
      label: "备注",
      prop: "ps",
      showOverflowTooltip: true,
      width: 100
    },
    {
      label: "操作",
      width: 90,
      slot: "operation",
      fixed: "right",
      align: "center"
    }
  ];
  const loading = ref(false);
  const list_data = ref([]);
  onMounted(() => {
    onSearch();
  });
  const order = ref<any>({});
  const list_data_right = ref([]);

  const onSearch = async () => {
    loading.value = true;
    const { data } = await http_get("/xyzb/getSyncOrder", { orderId });
    order.value = data;
    list_data.value = data.list_items;
    loading.value = false;
  };
  return {
    columns,
    order,
    list_data,
    loading,
    onSearch,
    columns_right,
    list_data_right
  };
}
