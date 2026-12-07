import { onMounted, ref } from "vue";
import { useUserStore } from "@/store/modules/user";
import { useDetail } from "@/utils/routerskip";
import { http_get_array, http_post } from "@/api/system";
import { message } from "@/utils/message";
export function useHook() {
  const loading = ref(false);
  const list_data = ref([]);
  const order = ref<any>({});
  const { initToDetail, getParameter } = useDetail();
  initToDetail("params");
  const orderId = getParameter.orderId;
  const columns: TableColumnList = [
    {
      type: "index",
      label: "序号"
    },
    {
      label: "货品名称",
      prop: "orderItem.goodsName",
      align: "left",
      width: 200
    },

    {
      label: "规格",
      width: 120,
      prop: "orderItem.goodsSpec"
    },

    {
      label: "订货单位",
      width: 120,
      prop: "orderItem.unit"
    },
    {
      label: "称重单位",
      width: 120,
      prop: "orderItem.unitWeight"
    },
    {
      label: "订货价格",
      prop: "orderItem.goodsPrice",
      width: 120
    },
    {
      label: "订货数量",
      prop: "orderItem.orderCount",
      width: 120
    },
    {
      label: "入库价格",
      width: 120,
      prop: "goodsPrice"
    },
    {
      label: "入库量",
      width: 120,
      prop: "count"
    }
  ];

  onMounted(() => {
    onSearch();
  });
  const onSearch = async () => {
    loading.value = true;
    const { data } = await http_get_array("/mdview/ruku/getById", {
      orderRuKuId: orderId
    });
    order.value = data;
    loading.value = false;
  };

  return { loading, order, columns, onSearch };
}
