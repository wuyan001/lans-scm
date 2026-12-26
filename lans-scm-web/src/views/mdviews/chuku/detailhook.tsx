import { computed, onMounted, ref } from "vue";
import { useDetail } from "@/utils/routerskip";
import { http_get_array } from "@/api/system";
import { InventoryFlowType } from "@/utils/Common";
export function useHook() {
  const loading = ref(false);
  const order = ref<any>({});

  const { initToDetail, getParameter } = useDetail();
  initToDetail("params");
  const orderId = getParameter.orderId;
  const allColumns: TableColumnList = [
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
      prop: "orderItem.goodsPrice"
    },
    {
      label: "订货数量",
      prop: "orderItem.orderCount"
    },
    {
      label: "出库量",
      width: 120,
      prop: "count"
    },

    {
      label: "结余量",
      align: "left",
      prop: "tempStoreCount"
    }
  ];
  //领料单不管理价格且无称重单位---隐藏订货价格与称重单位列
  const columns = computed<TableColumnList>(() =>
    allColumns.filter(col => {
      if (order.value?.type != InventoryFlowType.PICK) return true;
      const prop = (col as any).prop;
      return prop != "orderItem.goodsPrice" && prop != "orderItem.unitWeight";
    })
  );

  onMounted(() => {
    onSearch();
  });
  const onSearch = async () => {
    loading.value = true;
    const { data } = await http_get_array("/mdview/chuku/getById", { orderChukuId: orderId });
    order.value = data;
    if (data && data.type == InventoryFlowType.PICK) {
      //领料出库---详单取 pickItem
      (data.list_items || []).forEach(item => {
        if (!item.orderItem && item.pickItem) {
          item.orderItem = item.pickItem;
        }
      });
    }
    loading.value = false;
  };

  return { loading, order, columns, onSearch };
}
