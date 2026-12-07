import { h, onMounted, ref } from "vue";
import { http_get_array } from "@/api/system";
import { useDetail } from "@/utils/routerskip";
import dayjs from "dayjs";

export function useHook() {
  const list_data = ref([]);
  const { getParameter, initToDetail } = useDetail();
  const orderIds = getParameter.orderIds;
  initToDetail("params");

  const columns: TableColumnList = [
    // {
    //   type: "selection",
    //   width: 30,
    //   align: "left",
    //   fixed: "left"
    // },
    {
      label: "序号",
      type: "index",
      width: 80,
      align: "center",
      fixed: "left"
    },
    {
      label: "仓库名称",
      prop: "inventoryName",
      slot: "inventory",
      width: 200
    },
    {
      label: "货品名称",
      prop: "goodsName",
      width: 200
    },
    {
      label: "货品规格",
      prop: "spec",
      width: 100
    },
    {
      label: "货品单位",
      align: "left",
      width: 100,

      prop: "unit"
    },
    {
      label: "采购数量",
      prop: "purchaseCount",
      width: 90
    },
    {
      label: "采购价格",
      prop: "price",
      width: 90
    },
    // {
    //   label: "采购金额",
    //   prop: "sum",
    //   width: 90
    // },
    {
      label: "验收数量",
      prop: "ysCount",
      width: 90
    },
    {
      label: "验收金额",
      prop: "ysSum",
      width: 90
    },
    {
      label: "供应商名称",
      prop: "supplierName",
      width: 240
    }
  ];

  const loading = ref(false);
  const order = ref<any>({ id: -1, list_items: [] });
  onMounted(() => {
    order.value.dbilldate = dayjs().format("YYYY-MM-DD");
    order.value.code = "IO-" + dayjs().format("YYYYMMDDHHmmss");
  });

  onMounted(() => {
    onSearch();
  });
  const onSearch = async () => {
    loading.value = true;
    const { data } = await http_get_array("/orderPurchase/getItemsByOrderIds", { orderIds: orderIds });
    list_data.value = data;
    loading.value = false;
  };

  return {
    list_data,
    columns,
    loading,
    order,
    onSearch
  };
}
