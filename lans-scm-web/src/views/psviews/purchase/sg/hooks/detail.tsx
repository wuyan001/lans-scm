import { onMounted, ref } from "vue";
import { http_get } from "@/api/system";
import { useDetail } from "@/utils/routerskip";

export function useHook() {
  const { getParameter, initToDetail } = useDetail();
  const orderId = getParameter.orderId;
  initToDetail("params");
  const columns: TableColumnList = [
    {
      label: "序号",
      type: "index",
      width: 80,
      align: "center"
    },
    {
      label: "货品名称",
      prop: "goodsName",
      width: 180,
      showOverflowTooltip: true
    },

    {
      label: "规格",
      width: 120,
      prop: "spec"
    },
    {
      label: "采购单位",
      width: 120,
      prop: "unit"
    },
    // {
    //   label: "单价",
    //   width: 120,
    //   prop: "price"
    // },
    {
      label: "采购量",
      width: 120,
      prop: "purchaseCount"
    }
    // {
    //   label: "金额",
    //   width: 120,
    //   prop: "sum"
    // }
  ];
  const loading = ref(false);
  const order = ref<any>({});
  onMounted(() => {
    onSearch();
  });
  const onSearch = () => {
    loading.value = true;
    http_get("/sg/getWidthItemsById", { orderId })
      .then(res => {
        if (res.code == 200) {
          order.value = res.data;
        }
      })
      .finally(() => {
        loading.value = false;
      });
  };

  return {
    columns,
    loading,
    order,
    onSearch
  };
}
