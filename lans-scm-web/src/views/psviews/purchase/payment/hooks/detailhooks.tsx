import { h, onMounted, ref } from "vue";
import { http_get_array } from "@/api/system";
import { useDetail } from "@/utils/routerskip";

export function useHook() {
  const { getParameter } = useDetail();
  const orderYsIds = getParameter.orderYsIds ? getParameter.orderYsIds.toString() : "";
  const collId = getParameter.collId ? getParameter.collId.toString() : "";

  const loading = ref(false);
  const order = ref<any>({});
  const list_payments = ref<any[]>([]);
  const list_items = ref<any[]>([]);
  const current_payment_id = ref<string>("");

  /** 上方付款单表格(每个验收单对应一张付款单) */
  const columns: TableColumnList = [
    {
      label: "序号",
      type: "index",
      width: 70,
      align: "center",
      fixed: "left"
    },
    {
      label: "验收单号",
      prop: "ysCode",
      width: 190,
      showOverflowTooltip: true
    },
    {
      label: "付款单号",
      prop: "code",
      width: 190,
      showOverflowTooltip: true
    },
    {
      label: "单据金额",
      prop: "ysSum",
      width: 110,
      align: "right"
    },
    {
      label: "本次付款金额",
      prop: "paySum",
      width: 120,
      align: "right"
    },
    {
      label: "是否完成付款",
      prop: "isFinish",
      width: 110,
      align: "center",
      formatter: row => (row.isFinish === 1 ? "是" : "否")
    },
    {
      label: "备注",
      prop: "ps",
      width: 180,
      showOverflowTooltip: true
    },
    {
      label: "付款时间",
      prop: "payTime",
      width: 150,
      showOverflowTooltip: true
    }
  ];

  /** 下方付款明细表格 */
  const columns_item: TableColumnList = [
    {
      label: "序号",
      type: "index",
      width: 70,
      align: "center"
    },
    {
      label: "来源验收单号",
      prop: "ysCode",
      width: 190,
      showOverflowTooltip: true
    },
    {
      label: "货品名称",
      prop: "goodsName",
      minWidth: 200,
      showOverflowTooltip: true
    },
    {
      label: "规格",
      prop: "spec",
      width: 120,
      showOverflowTooltip: true
    },
    {
      label: "单位",
      prop: "unit",
      width: 100
    },
    {
      label: "验收数量",
      prop: "ysCount",
      width: 110,
      align: "right"
    },
    {
      label: "验收价格",
      prop: "ysPrice",
      width: 110,
      align: "right"
    },
    {
      label: "验收金额",
      prop: "ysSum",
      width: 120,
      align: "right"
    }
  ];

  const onSearch = async () => {
    if (!orderYsIds && !collId) return;
    loading.value = true;
    try {
      const { data } = await http_get_array("/orderPayment/getDetail", { orderYsIds, collId });
      order.value = data ?? {};
      list_payments.value = order.value.list_payments ?? [];
      list_items.value = order.value.list_items ?? [];
      current_payment_id.value = list_payments.value.length > 0 ? list_payments.value[0].id + "" : "";
    } finally {
      loading.value = false;
    }
  };
  onMounted(() => {
    onSearch();
  });

  /** 点击上方付款单行----高亮其对应明细行 */
  const handleCurrentChange = row => {
    current_payment_id.value = row ? row.id + "" : "";
  };

  /** 明细行的背景色----与当前选中付款单一致的行高亮 */
  const tableRowClassName = ({ row }) => {
    return row.orderId + "" === current_payment_id.value ? "active-detail-row" : "";
  };

  /** 上方表格合计行 */
  const getSummaries = param => {
    const { columns: cols, data } = param;
    const sums = [];
    cols.forEach((column, index) => {
      if (index === 0) {
        sums[index] = h("span", { style: { color: "red" } }, "合计");
        return;
      }
      if (column.property === "ysSum" || column.property === "paySum") {
        const total = data.reduce((prev, curr) => prev + Number(curr[column.property] || 0), 0);
        sums[index] = total.toFixed(2);
      }
    });
    return sums;
  };
  /** 下方表格合计行 */
  const getItemSummaries = param => {
    const { columns: cols, data } = param;
    const sums = [];
    cols.forEach((column, index) => {
      if (index === 0) {
        sums[index] = h("span", { style: { color: "red" } }, "合计");
        return;
      }
      if (column.property === "ysSum") {
        const total = data.reduce((prev, curr) => prev + Number(curr.ysSum || 0), 0);
        sums[index] = total.toFixed(2);
      }
    });
    return sums;
  };

  return {
    loading,
    order,
    list_payments,
    list_items,
    columns,
    columns_item,
    onSearch,
    handleCurrentChange,
    tableRowClassName,
    getSummaries,
    getItemSummaries
  };
}
