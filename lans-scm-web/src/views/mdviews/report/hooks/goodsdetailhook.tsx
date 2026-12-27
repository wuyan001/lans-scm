import { onMounted, ref } from "vue";
import { http_get_array } from "@/api/system";

export function useGoodsDetailHook() {
  const list_data = ref([]);
  const loading = ref(false);
  var item = ref(JSON.parse(history.state.item || "{}") || {});
  const columns: TableColumnList = [
    {
      type: "index",
      label: "序号",
      width: 60
    },
    {
      label: "到货日期",
      prop: "plainTime",
      sortable: true,
      width: 160,
      formatter: row => {
        return row.plainTime.substring(0, 10);
      }
    },
    {
      label: "订货数量",
      prop: "orderCount",
      align: "center",
      width: 100,
      sortable: true,
      sortMethod: (a, b) => {
        return parseFloat(a.orderCount) - parseFloat(b.orderCount);
      }
    },
    {
      label: "订货单价",
      prop: "goodsPrice",
      align: "center",
      width: 100,
      sortable: true
    },
    {
      label: "订货金额",
      prop: "sum",
      align: "center",
      width: 100,
      sortable: true,
      sortMethod: (a, b) => {
        return parseFloat(a.actualSum) - parseFloat(b.actualSum);
      }
    },
    {
      label: "验收数量",
      prop: "actualCount",
      align: "center",
      width: 100,
      sortable: true,
      sortMethod: (a, b) => {
        return parseFloat(a.actualCount) - parseFloat(b.actualCount);
      }
    },
    {
      label: "验收单价",
      prop: "actualPrice",
      align: "center",
      width: 100,
      sortable: true,
      sortMethod: (a, b) => {
        return parseFloat(a.actualPrice) - parseFloat(b.actualPrice);
      }
    },
    {
      label: "验收金额",
      prop: "actualSum",
      align: "center",
      width: 100,
      sortable: true,
      sortMethod: (a, b) => {
        return parseFloat(a.actualSum) - parseFloat(b.actualSum);
      }
    },
    {
      label: "供应商",
      prop: "supplierName",
      align: "left",
      width: 240,
      showOverflowTooltip: true
    },
    {
      label: "金额占比",
      prop: "percentActualSum",
      align: "center",
      width: 100,
      sortable: true,
      sortMethod: (a, b) => {
        return parseFloat(a.percentActualSum) - parseFloat(b.percentActualSum);
      }
    }
  ];
  onMounted(() => {
    if (item.value.subids) {
      //存起来
      sessionStorage.setItem("item_json", JSON.stringify(item.value));
    } else {
      item.value = JSON.parse(sessionStorage.getItem("item_json") || "{}") || {};
    }
    onSearch();
  });
  const onSearch = async () => {
    if (!item.value?.subids) return;
    loading.value = true;
    const { data } = await http_get_array("/md/report/getGoodsDetail", { itemIds: item.value.subids });
    list_data.value = data;
    loading.value = false;
  };

  return {
    list_data,
    loading,
    columns,
    onSearch,
    item
  };
}
