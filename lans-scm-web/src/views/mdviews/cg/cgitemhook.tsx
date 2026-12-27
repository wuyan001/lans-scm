import type { AdaptiveConfig } from "@pureadmin/table";
import { useDetail } from "@/utils/routerskip";
import { onMounted, ref, nextTick } from "vue";
import type { OrderInterface, OrderItemType } from "@/types/database";
import { getOne, http_get, http_post, saveOrUpdate } from "@/api/system";
import { message } from "@/utils/message";
import { OrderState } from "@/utils/Common";
import { addDialog } from "@/components/ReDialog/index";

export function useItemDetail() {
  const { initToDetail, getParameter, toDetail } = useDetail();
  const orderId = parseInt(getParameter.orderId as string);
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
    getOne("/mdview/cg/getCgById", { orderId })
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
      type: "index",
      width: 80,
      align: "center"
    },
    {
      label: "商品名称",
      prop: "goodsName",
      align: "left",
      showOverflowTooltip: true,
      width: 240
    },

    {
      label: "规格",
      prop: "goodsSpec",
      align: "left",
      showOverflowTooltip: true,
      width: 120
    },
    {
      label: "单位",
      prop: "unit",
      width: 80
    },
    {
      label: "订货价格",
      prop: "goodsPrice",
      sortable: true,
      width: 100
    },
    {
      label: "订单数量",
      prop: "orderCount",
      sortable: true,

      width: 100
    },
    {
      label: "订货金额",
      prop: "sum",
      width: 100,
      sortable: true,
      formatter: row => {
        if (row.orderCount && row.goodsPrice) {
          row.sum = (row.orderCount * row.goodsPrice).toFixed(2);
          return row.sum;
        }
      }
    }
    // {
    //   label: "实收单价",
    //   prop: "actualPrice",
    //   sortable: true,
    //
    //   width: 100
    // },
    // {
    //   label: "实收量",
    //   prop: "actualCount",
    //   sortable: true,
    //
    //   width: 100
    // },
    // {
    //   label: "验收金额",
    //   prop: "actualSum",
    //   sortable: true,
    //   width: 100,
    //   formatter: row => {
    //     if (row.actualPrice && row.actualCount) {
    //       row.actualSum = (row.actualPrice * row.actualCount).toFixed(2);
    //       return row.actualSum;
    //     }
    //   }
    // },

    // {
    //   label: "操作",
    //   slot: "operation",
    //   width: 160
    // }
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
  // const generateRuku = () => {
  //   if (!order.value.inbound) {
  //     order.value.list_items = list_items.value;
  //     //先判断当前是否已验收了
  //     if (order.value.state == OrderState.INIT) {
  //       //没有验收
  //       addDialog({
  //         title: "提示",
  //         contentRenderer: () => <span>当前单据未验收,是否以订货量完成入库?</span>,
  //         closeCallBack: ({ options, index, args }) => {
  //           if (args?.command === "sure") {
  //             order.value.list_items.forEach(item => {
  //               item.actualCount = item.orderCount * item.ratio;
  //               item.actualPrice = item.goodsPrice;
  //             });
  //             inbound();
  //           }
  //         }
  //       });
  //     } else if (order.value.state == OrderState.WEIGHTBACKDJ) {
  //       //已验收----实收量就是财务的就是验收的
  //       inbound();
  //     }
  //   }
  // };

  // const inbound = () => {
  //   http_post("/mdview/ruku/saveMdYsRukuOrder", order.value).then(res => {
  //     if (res.code == 200) {
  //       order.value.inbound = true;
  //       message("入库成功", { type: "success" });
  //     } else {
  //       message(res.msg, { type: "error" });
  //     }
  //   });
  // };

  return { adaptiveConfig, columns_orderitem, loading, order, list_items };
}
