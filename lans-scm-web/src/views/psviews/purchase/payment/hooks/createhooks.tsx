import { computed, h, onMounted, ref } from "vue";
import { useRoute, useRouter } from "vue-router";
import { http_get_array, http_post } from "@/api/system";
import { useDetail } from "@/utils/routerskip";
import { useMultiTagsStoreHook } from "@/store/modules/multiTags";
import { message } from "@/utils/message";
import dayjs from "dayjs";

export function useHook() {
  const { getParameter } = useDetail();
  const route = useRoute();
  const router = useRouter();
  const multiTagsStore = useMultiTagsStoreHook();
  const get_orderIds = () => {
    const val = getParameter.orderIds;
    return val ? val.toString() : "";
  };
  //关闭当前标签页----付款成功后返回到上一个标签页
  const closepage = () => {
    //toDetail 写入标签的是路由模板path,故同时尝试真实path与模板path
    const template_path = [...(route.matched || [])].reverse().find(item => item.path.includes(":"))?.path;
    const list_tags: any[] = multiTagsStore.multiTags ?? [];
    //1.定位当前标签的下标----用于取上一个标签(未找到时退化为取剩余最后一个)
    const current_index = list_tags.findIndex(
      item => item?.path && (item.path === route.path || (template_path && item.path === template_path))
    );
    //2.删除当前标签(真实path与模板path都尝试删除)
    multiTagsStore.handleTags("splice", route.path);
    if (template_path && template_path != route.path) {
      multiTagsStore.handleTags("splice", template_path);
    }
    //3.取上一个标签----优先原位置的前一个,否则取剩余标签的最后一个
    const new_tags: any[] = multiTagsStore.multiTags ?? [];
    if (new_tags.length == 0) return;
    const prev_tag =
      current_index > 0 ? new_tags[Math.min(current_index - 1, new_tags.length - 1)] : new_tags[new_tags.length - 1];
    if (!prev_tag) return;
    if (prev_tag.query && prev_tag.name) {
      router.push({ name: prev_tag.name, query: prev_tag.query });
    } else if (prev_tag.params && prev_tag.name) {
      router.push({ name: prev_tag.name, params: prev_tag.params });
    } else {
      router.push({ path: prev_tag.path });
    }
  };

  const loading = ref(false);
  const submitting = ref(false);
  const ps = ref("");
  const list_ys = ref<any[]>([]);
  const list_items = ref<any[]>([]);
  const current_ys_id = ref<string>("");

  /** 某张验收单的剩余应付金额----验收金额(ysSum)减去累计已付 */
  const getRestSum = (row: any) => {
    const rest = Number(row.ysSum || 0) - Number(row.paidSum || 0);
    return rest > 0 ? Math.round(rest * 100) / 100 : 0;
  };

  /** 顶部付款金额----只读,依据每个验收单的本次付款金额自动计算 */
  const pay_sum = computed(() =>
    list_ys.value.reduce((prev, curr) => prev + Number(curr.payAmount || 0), 0).toFixed(2)
  );

  /** 上方验收单表格 */
  const columns: TableColumnList = [
    {
      label: "序号",
      type: "index",
      width: 70,
      align: "center",
      fixed: "left"
    },
    {
      label: "单据号",
      prop: "code",
      width: 190,
      showOverflowTooltip: true
    },
    {
      label: "创建时间",
      prop: "createTime",
      width: 150,
      showOverflowTooltip: true,
      formatter: row => (row.createTime ? dayjs(row.createTime).format("YYYY-MM-DD HH:mm") : "")
    },
    {
      label: "单据状态",
      prop: "purchaseState",
      width: 110,
      align: "center"
    },
    {
      label: "对账状态",
      prop: "orderReconcileId",
      width: 100,
      align: "center",
      formatter: row => (row.orderReconcileId ? "已对账" : "未对账")
    },
    {
      label: "品种数",
      prop: "count",
      width: 80,
      align: "center"
    },
    {
      label: "单据金额",
      prop: "ysSum",
      width: 110,
      align: "right"
    },
    {
      label: "已付金额",
      prop: "paidSum",
      width: 110,
      align: "right",
      formatter: row => Number(row.paidSum || 0).toFixed(2)
    },
    {
      label: "本次付款金额",
      prop: "payAmount",
      width: 150,
      align: "right",
      slot: "payAmount"
    },
    {
      label: "是否完成付款",
      prop: "isFinish",
      width: 120,
      align: "center",
      slot: "isFinish"
    },
    {
      label: "备注",
      prop: "ps",
      width: 180,
      showOverflowTooltip: true,
      slot: "ps"
    },
    {
      label: "单据来源",
      prop: "fromType",
      width: 140,
      align: "center",
      showOverflowTooltip: true
    }
  ];

  /** 下方验收明细表格 */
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
      width: 320,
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
    const orderIds = get_orderIds();
    if (!orderIds) {
      loading.value = false;
      return;
    }
    loading.value = true;
    try {
      const [res_ys, res_items] = await Promise.all([
        http_get_array("/orderPayment/getYsOrders", { orderIds }),
        http_get_array("/orderPayment/getYsItems", { orderIds })
      ]);
      //每行:已付金额(只读)、本次付款金额(默认剩余应付,可手动录入)、是否完成付款(默认勾选)、备注(行级)
      list_ys.value = (res_ys.data ?? []).map(order => {
        const rest = Number(order.ysSum || 0) - Number(order.paidSum || 0);
        return {
          ...order,
          payAmount: (rest > 0 ? Math.round(rest * 100) / 100 : 0).toFixed(2),
          isFinish: true,
          ps: ""
        };
      });
      const map: Record<string, string> = {};
      list_ys.value.forEach(order => {
        map[order.id] = order.code;
      });
      list_items.value = (res_items.data ?? []).map(item => ({
        ...item,
        ysCode: map[item.orderId] ?? ""
      }));
      //默认选中第一张验收单
      current_ys_id.value = list_ys.value.length > 0 ? list_ys.value[0].id + "" : "";
    } finally {
      loading.value = false;
    }
  };
  onMounted(() => {
    onSearch();
  });

  /** 点击上方验收单行----高亮其对应明细行 */
  const handleCurrentChange = row => {
    current_ys_id.value = row ? row.id + "" : "";
  };

  /** 明细行的背景色----与当前选中验收单一致的行高亮 */
  const tableRowClassName = ({ row }) => {
    return row.orderId + "" === current_ys_id.value ? "active-detail-row" : "";
  };

  /** 验收单合计 */
  const ys_total_sum = computed(() =>
    list_ys.value.reduce((prev, curr) => prev + Number(curr.ysSum || 0), 0).toFixed(2)
  );
  const ys_total_count = computed(() => list_ys.value.reduce((prev, curr) => prev + Number(curr.count || 0), 0));
  const supplier_name = computed(() => (list_ys.value.length > 0 ? list_ys.value[0].supplierName : ""));

  /** 上方表格合计行 */
  const getSummaries = param => {
    const { columns: cols, data } = param;
    const sums = [];
    cols.forEach((column, index) => {
      if (index === 0) {
        sums[index] = h("span", { style: { color: "red" } }, "合计");
        return;
      }
      if (
        column.property === "count" ||
        column.property === "ysSum" ||
        column.property === "paidSum" ||
        column.property === "payAmount"
      ) {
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

  /** 确认付款----提交每个验收单的本次付款金额、是否完成付款、备注 */
  const confirmPay = () => {
    if (list_ys.value.length == 0) {
      return message("采购验收单为空,不可付款", { type: "warning" });
    }
    const list_ys_submit: any[] = [];
    for (const row of list_ys.value) {
      const rest = getRestSum(row);
      if (
        row.payAmount === "" ||
        row.payAmount === null ||
        row.payAmount === undefined ||
        isNaN(Number(row.payAmount))
      ) {
        return message(row.code + "请正确填写付款金额", { type: "warning" });
      }
      const val = Number(row.payAmount);
      if (val <= 0) {
        return message(row.code + "付款金额必须大于0", { type: "warning" });
      }
      if (val > rest + 0.005) {
        return message(row.code + "付款金额大于剩余应付金额", { type: "warning" });
      }
      list_ys_submit.push({
        orderPurchaseYsId: row.id,
        paySum: val,
        isFinish: row.isFinish ? 1 : 0,
        ps: row.ps || ""
      });
    }
    submitting.value = true;
    http_post("/orderPayment/save", { list_ys: list_ys_submit, ps: ps.value })
      .then(() => {
        message("付款完成", { type: "success" });
        closepage();
      })
      .catch(err => {
        message(err?.msg || "付款失败", { type: "error" });
      })
      .finally(() => {
        submitting.value = false;
      });
  };

  return {
    loading,
    submitting,
    pay_sum,
    ps,
    list_ys,
    list_items,
    columns,
    columns_item,
    onSearch,
    handleCurrentChange,
    tableRowClassName,
    ys_total_sum,
    ys_total_count,
    supplier_name,
    getSummaries,
    getItemSummaries,
    confirmPay
  };
}
