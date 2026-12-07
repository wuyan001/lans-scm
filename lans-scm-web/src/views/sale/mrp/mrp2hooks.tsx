import { onBeforeUnmount, onMounted, ref } from "vue";
import { http_get, http_get_array } from "@/api/system";
import { useDetail } from "@/utils/routerskip";
import dayjs from "dayjs";
import { message } from "@/utils/message";
import { getSaleMaterialTypes, getSaleType, MaterilialTypes } from "@/utils/Common";

export function useHook() {
  const list_data = ref([]);
  const list_data_all = ref([]);
  const { getParameter, initToDetail } = useDetail();
  const mrpId = parseInt(getParameter.mrpId as string);
  initToDetail("params");

  const columns: TableColumnList = [
    {
      label: "序号",
      type: "index",
      width: 50,
      align: "center",
      fixed: "left"
    },
    {
      label: "货品名称",
      prop: "goodsName",
      minWidth: 160,
      align: "left",
      fixed: "left",
      showOverflowTooltip: true
    },
    {
      label: "货品规格",
      prop: "goodsSpec",
      showOverflowTooltip: true,
      align: "left",
      fixed: "left"
    },
    {
      label: "销售属性",
      width: 100,
      align: "left",
      prop: "saleType",
      fixed: "left",
      formatter: row => getSaleType(row.saleType)
    },
    {
      label: "物料属性",
      width: 80,
      align: "left",
      fixed: "left",
      formatter: row => {
        return getSaleMaterialTypes(row.materialTypes);
      }
    },

    {
      label: "销售单位",
      align: "center",
      fixed: "left",
      width: 80,
      prop: "goodsUnit"
    },

    {
      label: "订单数",
      slot: "billCount",
      fixed: "left"
    },

    {
      label: "需求量",
      prop: "noOutCount"
    },
    {
      label: "计划领用量",
      slot: "lyCount"
    },
    {
      label: "计划生产量",
      slot: "suggestProcessCount"
    },
    {
      label: "计划采购量",
      slot: "suggestPurchaseCount"
    }
  ];

  const loading = ref(false);
  const order = ref<any>({ list_sale_items: [] });
  onMounted(() => {
    onSearch();
  });

  const onSearch = async () => {
    const { data } = await http_get("/sale/mrp/getMrpById", { mrpId: mrpId });
    order.value = data;
    list_data.value = order.value.list_sale_items;
    list_data_all.value = order.value.list_sale_items;
  };

  return {
    list_data,
    list_data_all,
    columns,
    loading,
    order,
    onSearch
  };
}
