import type { AdaptiveConfig } from "@pureadmin/table";
import { useDetail } from "@/utils/routerskip";
import { onMounted, ref, nextTick } from "vue";
import type { OrderInterface, OrderItemType } from "@/types/database";
import { getOne, http_get, saveOrUpdate } from "@/api/system";
import { message } from "@/utils/message";

export function useItemDetail() {
  const { initToDetail, getParameter, toDetail } = useDetail();
  const orderId = parseInt(getParameter.orderId as string);
  const shipped = getParameter.shipped == "true";
  initToDetail("query");
  const loading = ref(false);
  const order = ref<OrderInterface | null>();
  const list_items = ref<OrderItemType[]>();
  onMounted(() => {
    onSearch();
  });

  const onSearch = () => {
    if (Number.isNaN(orderId)) return;
    loading.value = true;

    getOne("/mdview/pick/getOrderByIdWithStoreCount", { orderId })
      .then(result => {
        order.value = (result.data ?? {}) as OrderInterface;
        list_items.value = order.value.list_items ?? [];
      })
      .finally(() => {
        loading.value = false;
      });
  };

  const columns_orderitem: TableColumnList = [
    {
      type: "index"
    },
    {
      label: "商品名称",
      prop: "goodsName",
      align: "left",
      showOverflowTooltip: true,
      width: 140
    },

    {
      label: "规格",
      prop: "goodsSpec",
      align: "left",
      showOverflowTooltip: true,
      width: 120
    },
    {
      label: "订单数量",
      prop: "orderCount",
      width: 80
    },
    {
      label: "订货单位",
      prop: "unit",
      width: 80
    },
    // {
    //   label: "财务单位",
    //   prop: "unitWeight",
    //   minWidth: 80
    // },

    {
      label: "库存",
      prop: "storeCount",
      hide: shipped
    },
    {
      label: "实收量",
      prop: "actualCount",
      width: 80
    },
    {
      label: "操作",
      slot: "operation",
      width: 160
    }
  ];

  /** 撑满内容区自适应高度相关配置 */
  const adaptiveConfig: AdaptiveConfig = {
    /** 表格距离页面底部的偏移量，默认值为 `96` */
    offsetBottom: 56,
    /** 是否固定表头，默认值为 `true`（如果不想固定表头，fixHeader设置为false并且表格要设置table-layout="auto"） */
    fixHeader: true
    /** 页面 `resize` 时的防抖时间，默认值为 `60` ms */
    // timeout: 60
    /** 表头的 `z-index`，默认值为 `100` */
    // zIndex: 100
  };

  return { adaptiveConfig, columns_orderitem, loading, order, list_items };
}
