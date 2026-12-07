import { useDetail } from "@/utils/routerskip";
import { onMounted, ref, h } from "vue";
import { http_get, http_get_array } from "@/api/system";

export function useHook() {
  const { getParameter, initToDetail } = useDetail();
  const orderId = parseInt(getParameter.orderId as string);

  initToDetail("params");
  const loading = ref(false);
  const tabRef = ref();
  const order = ref<XyOrder>({});
  // const list_cgys = ref([]);
  // const list_suppliers = ref([]);
  onMounted(() => {
    onSearch();
  });
  const onSearch = async () => {
    loading.value = true;
    const { data } = await http_get("/xyOrder/getById", { orderId });
    order.value = data as XyOrder;
    order.value.rangTime = [order.value.quoteStartTime, order.value.quoteEndTime];

    loading.value = false;
  };
  const columns: TableColumnList = [
    {
      type: "selection"
    },
    {
      label: "序号",
      type: "index"
    },
    {
      label: "商品名称",
      prop: "goodsName",
      width: 260,
      showOverflowTooltip: true
    },
    {
      label: "规格",
      prop: "goodsSpec",
      width: 160,
      showOverflowTooltip: true
    },
    {
      label: "单位",
      prop: "goodsUnit",
      align: "center",
      width: 100
    },
    {
      label: "订单量",
      width: 120,
      align: "center",
      prop: "orderCount"
    },
    {
      label: "报价(含税)",
      width: 120,
      align: "center",
      prop: "goodsPrice"
    },
    {
      label: "备注",
      prop: "ps",
      showOverflowTooltip: true,
      width: 220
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
    }
    // {
    //   label: "操作",
    //   slot: "operation",
    //   fixed: "right",
    //   align: "center",
    //   width: 80
    // }
  ];

  return {
    columns,
    order,
    loading,
    onSearch,
    orderId,
    tabRef
  };
}
