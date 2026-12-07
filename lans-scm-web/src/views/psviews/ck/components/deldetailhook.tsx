import { onMounted, ref } from "vue";
import { useDetail } from "@/utils/routerskip";
import { http_get_array, http_post } from "@/api/system";
import { message } from "@/utils/message";

export function useHook() {
  const loading = ref(false);
  const list_data = ref([]);
  const order = ref<any>({});
  const { initToDetail, getParameter } = useDetail();
  initToDetail("params");
  const orderId = getParameter.orderId || 0;

  const shipped = getParameter.shipped == "true";
  const columns: TableColumnList = [
    {
      type: "index",
      label: "序号"
    },
    {
      label: "货品名称",
      prop: "goodsName",
      align: "left",
      width: 200
    },

    {
      label: "规格",
      width: 120,
      prop: "goodsSpec"
    },

    {
      label: "订货单位",
      width: 120,
      prop: "unit"
    },
    {
      label: "称重单位",
      width: 120,
      formatter: (row: any) => {
        return row.weightUnit || row.unit;
      }
    },
    {
      label: "订货价格",
      prop: "goodsPrice"
    },
    {
      label: "订货数量",
      prop: "orderCount"
    },
    {
      label: "派送价格",
      width: 120,
      prop: "itemFj.fjCount"
    }
  ];

  onMounted(() => {
    onSearch();
  });
  const onSearch = async () => {
    loading.value = true;
    const { data } = await http_get_array("/psview/del/getByYsOrderId", { ysOrderId: orderId });
    order.value = data;
    loading.value = false;
  };
  const submitOrder = () => {
    http_post("/psview/del/saveMdDelOrder", order.value).then(res => {
      if (res.code == 200) {
        order.value.deled = true;
        message("操作成功", { type: "success" });
      }
    });
  };

  return { loading, order, columns, onSearch, submitOrder };
}
