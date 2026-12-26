import type { AdaptiveConfig } from "@pureadmin/table";
import { useDetail } from "@/utils/routerskip";
import { computed, onActivated, onMounted, ref } from "vue";
import type { OrdersPick, OrderItemPick } from "@/types/database";
import { getOne } from "@/api/system";
import { consumePickReturnUpdated } from "./pickReturnSync";

/** 数量展示：空值按 0，去掉多余的0 */
const formatCount = (value?: string | number | null) => {
  const num = Number(value ?? 0);
  if (!Number.isFinite(num)) return String(value ?? "0");
  return String(num);
};

export function useItemDetail() {
  const { initToDetail, getParameter, toDetail } = useDetail();
  const orderId = parseInt(getParameter.orderId as string);
  initToDetail("query");
  const loading = ref(false);
  const order = ref<OrdersPick | null>();
  const list_items = ref<OrderItemPick[]>();
  const errorMsg = ref("");

  //是否已出库---库存列/退料量列/退料按钮的显隐依据
  const isShipped = computed(() => !!order.value?.orderChukuId);
  //是否有任一商品可退(可退料量>0)
  const canReturnAny = computed(() => (list_items.value ?? []).some(item => Number(item.canReturnCount ?? 0) > 0));

  onMounted(() => {
    onSearch();
  });
  //退料页提交后切回详单页时刷新退料量
  onActivated(() => {
    if (!Number.isNaN(orderId) && consumePickReturnUpdated(orderId)) {
      onSearch();
    }
  });

  const onSearch = () => {
    if (Number.isNaN(orderId)) {
      errorMsg.value = "参数错误：无法加载领料单";
      return;
    }
    loading.value = true;

    getOne("/mdview/pick/getOrderByIdWithStoreCount", { orderId })
      .then(result => {
        errorMsg.value = "";
        order.value = (result.data ?? {}) as OrdersPick;
        list_items.value = order.value.list_items ?? [];
        //出库前实收量可编辑,默认取申请量
        if (!order.value.orderChukuId) {
          list_items.value.forEach(item => {
            item.actualCount = item.orderCount;
          });
        }
      })
      .catch(err => {
        //失败提示由http统一处理,这里只记录原因用于展示错误态
        errorMsg.value = err?.msg || "领料单加载失败";
      })
      .finally(() => {
        loading.value = false;
      });
  };

  //跳转退料页(与列表页保持一致的路由签名)
  const onReturn = () => {
    if (!order.value?.id) return;
    toDetail(
      { orderId: order.value.id },
      "query",
      "TabPickReturn",
      "/mdviews/pick/return",
      `退料-${order.value.code ?? ""}`
    );
  };

  const columns_orderitem = computed<TableColumnList>(() => [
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

    {
      label: "库存",
      prop: "storeCount",
      hide: isShipped.value,
      width: 100
    },
    {
      label: "实收量",
      prop: "actualCount",
      width: 120,
      cellRenderer: ({ row }) => (
        <div>
          {isShipped.value ? (
            <span>{row.actualCount}</span>
          ) : (
            <div>
              <el-input-number
                min={0}
                controls={false}
                v-model={row.actualCount}
                placeholder="请输入实收量"
                size="small"
              />
            </div>
          )}
        </div>
      )
    },
    {
      label: "退料量",
      prop: "returnCount",
      width: 90,
      hide: !isShipped.value,
      headerRenderer: () => (
        <el-tooltip content="累计退料数量（历次退料之和）；可退料量 = 实收量 − 退料量" placement="top">
          <span class="cursor-help">退料量</span>
        </el-tooltip>
      ),
      cellRenderer: ({ row }) => {
        const returned = Number(row.returnCount ?? 0);
        const text = formatCount(row.returnCount);
        const tip = `实收量 ${formatCount(row.actualCount)} / 已退料 ${text} / 可退料 ${formatCount(row.canReturnCount)}`;
        return (
          <el-tooltip content={tip} placement="top">
            <span class={returned > 0 ? "font-semibold text-orange-500" : "text-gray-400"}>{text}</span>
          </el-tooltip>
        );
      }
    },
    {
      label: "操作",
      slot: "operation",
      width: 160
    }
  ]);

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

  return {
    adaptiveConfig,
    columns_orderitem,
    loading,
    order,
    list_items,
    onSearch,
    isShipped,
    canReturnAny,
    onReturn,
    errorMsg
  };
}
