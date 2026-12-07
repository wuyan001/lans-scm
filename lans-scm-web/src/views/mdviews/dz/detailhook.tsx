import type { AdaptiveConfig } from "@pureadmin/table";
import { useDetail } from "@/utils/routerskip";
import { onMounted, ref, nextTick, h } from "vue";
import type { OrderInterface, OrderItemType } from "@/types/database";
import { getOne, http_get, http_post, saveOrUpdate } from "@/api/system";
import { message } from "@/utils/message";
import { OrderState } from "@/utils/Common";
import { addDialog } from "@/components/ReDialog/index";
import diloagView from "./detaildialog.vue";

export function useItemDetail() {
  const { initToDetail, getParameter } = useDetail();
  const orderId = parseInt(getParameter.orderId as string);
  initToDetail("params");
  const loading = ref(false);
  const order = ref<OrderInterface | null>();
  const list_items = ref<OrderItemType[]>();
  onMounted(() => {
    onSearch();
  });

  const onSearch = () => {
    loading.value = true;
    getOne("/mddz/getById", { orderId })
      .then(result => {
        order.value = result.data as OrderInterface;
        list_items.value = order.value.list_items;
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
      minWidth: 140
    },

    {
      label: "规格",
      prop: "goodsSpec",
      align: "left",
      showOverflowTooltip: true,
      width: 120
    },
    {
      label: "订货单位",
      prop: "unit",
      minWidth: 80
    },
    {
      label: "称重单位",
      prop: "unitWeight",
      minWidth: 80
    },
    {
      label: "订货数量",
      prop: "orderCount",
      width: 80
    },
    {
      label: "入库数量",
      prop: "actualCount",
      width: 80
    },
    {
      label: "订货价格",
      prop: "goodsPrice",
      minWidth: 80
    },
    {
      label: "验收价格",
      prop: "actualPrice",
      minWidth: 80
    },
    {
      label: "对账价格",
      prop: "dzPrice",
      minWidth: 80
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

  function openDialog(row) {
    addDialog({
      title: row.goodsName,
      props: {
        orderItemId: row.id
      },
      width: "40%",
      draggable: true,
      hideFooter: true,
      fullscreenIcon: false,
      closeOnClickModal: true,
      contentRenderer: () => h(diloagView)
    });
  }

  return { adaptiveConfig, columns_orderitem, loading, order, list_items, openDialog };
}
