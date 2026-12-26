import type { AdaptiveConfig } from "@pureadmin/table";
import { useDetail } from "@/utils/routerskip";
import { computed, h, onMounted, ref } from "vue";
import type { OrdersPick, OrderItemPick, OrderItemPickReturn } from "@/types/database";
import { getOne, http_get_array, http_post } from "@/api/system";
import { message } from "@/utils/message";
import { ElMessageBox } from "element-plus";
import { markPickReturnUpdated } from "./pickReturnSync";

type OrderItemPickRow = OrderItemPick & {
  inputCount?: number;
  psInput?: string;
  inputError?: string;
};

/** 数量展示：空值按 0，去掉多余的0 */
const formatCount = (value?: string | number | null) => {
  const num = Number(value ?? 0);
  if (!Number.isFinite(num)) return String(value ?? "0");
  return String(num);
};

export function usePickReturn() {
  const { initToDetail, getParameter, toDetail } = useDetail();
  const orderId = parseInt(getParameter.orderId as string);
  initToDetail("query");
  const loading = ref(false);
  const order = ref<OrdersPick | null>();
  const list_items = ref<OrderItemPickRow[]>([]);
  const submittingId = ref<number | null>(null);
  const errorMsg = ref("");

  onMounted(() => {
    onSearch();
  });

  /** keepDraft=true: 提交单行后保留其他行已填写的数量与备注 */
  const onSearch = (keepDraft = false) => {
    if (Number.isNaN(orderId)) {
      errorMsg.value = "参数错误：无法加载领料单";
      return;
    }
    const draft = new Map<number, { inputCount?: number; psInput?: string }>();
    if (keepDraft) {
      list_items.value.forEach(item => {
        if (item.inputCount !== undefined || item.psInput) {
          draft.set(item.id, { inputCount: item.inputCount, psInput: item.psInput });
        }
      });
    }
    loading.value = true;
    getOne("/mdview/pick/getPickReturnInfo", { orderId })
      .then(result => {
        errorMsg.value = "";
        order.value = (result.data ?? {}) as OrdersPick;
        list_items.value = (order.value.list_items ?? []).map(item => {
          const old = draft.get(item.id);
          return {
            ...item,
            inputCount: old?.inputCount,
            psInput: old?.psInput ?? "",
            inputError: undefined
          };
        });
      })
      .catch(err => {
        //失败提示由http统一处理,这里只记录原因用于展示错误态
        errorMsg.value = err?.msg || "领料单加载失败";
      })
      .finally(() => {
        loading.value = false;
      });
  };

  //返回领料单详单页
  const onBackToDetail = () => {
    if (Number.isNaN(orderId)) return;
    toDetail({ orderId }, "query", "TabPickDetail", "/mdviews/pick/tabPickDetail", "单据");
  };

  //本次退料量变化时行内校验
  const onInputChange = (row: OrderItemPickRow, value?: number) => {
    const amount = Number(value ?? 0);
    const canReturn = Number(row.canReturnCount ?? 0);
    if (amount > canReturn) {
      row.inputError = `本次退料量不能超过可退数量 ${formatCount(row.canReturnCount)}`;
    } else {
      row.inputError = undefined;
    }
  };

  //行内提交按钮是否可用
  const canSubmit = (row: OrderItemPickRow) =>
    Number(row.canReturnCount ?? 0) > 0 && (submittingId.value === null || submittingId.value === row.id);

  const submitReturn = (row: OrderItemPickRow) => {
    //提交中直接忽略
    if (submittingId.value !== null) return;
    const canReturn = Number(row.canReturnCount ?? 0);
    if (canReturn <= 0) {
      return message("该货品已全部退完", { type: "warning" });
    }
    const amount = Number(row.inputCount ?? 0);
    if (!Number.isFinite(amount) || amount <= 0) {
      row.inputError = "请输入本次退料量";
      return message("请输入本次退料量", { type: "warning" });
    }
    if (amount > canReturn) {
      row.inputError = `本次退料量不能超过可退数量 ${formatCount(row.canReturnCount)}`;
      return message(row.inputError, { type: "warning" });
    }
    row.inputError = undefined;
    const ps = row.psInput ?? "";
    const remain = canReturn - amount;

    //提交前二次确认:展示影响面(剩余可退量/库存与流水变化/不可撤销)
    ElMessageBox.confirm(
      h("div", { class: "leading-6" }, [
        h("div", `货品：${row.goodsName ?? ""}`),
        h("div", `本次退料数量：${amount}${row.unit ?? ""}`),
        h("div", `退料后剩余可退数量：${formatCount(remain)}`),
        h("div", { class: "mt-2 text-xs text-gray-500" }, "退料后将回加门店库存并写入库存流水，提交后不可撤销。")
      ]),
      "退料确认",
      {
        confirmButtonText: `确认退料 ${amount}`,
        cancelButtonText: "取消",
        type: "warning"
      }
    )
      .then(() => {
        submittingId.value = row.id;
        http_post("/mdview/pick/savePickReturn", {
          orderItemId: row.id,
          count: String(amount),
          ps
        })
          .then(() => {
            message("退料成功", { type: "success" });
            markPickReturnUpdated(Number(order.value?.id ?? orderId));
            //清空该行草稿后刷新,其他行草稿保留
            row.inputCount = undefined;
            row.psInput = "";
            row.inputError = undefined;
            onSearch(true);
          })
          .catch(() => {
            //失败提示由http统一处理
          })
          .finally(() => {
            submittingId.value = null;
          });
      })
      .catch(() => {});
  };

  const detail_visible = ref(false);
  const detail_loading = ref(false);
  const detail_error = ref(false);
  const curr_goods_name = ref("");
  const list_return = ref<OrderItemPickReturn[]>([]);
  const curr_row = ref<OrderItemPickRow | null>(null);

  const loadDetail = (row: OrderItemPickRow) => {
    detail_error.value = false;
    detail_loading.value = true;
    http_get_array("/mdview/pick/listPickReturn", { orderItemId: row.id })
      .then(res => {
        list_return.value = (res.data ?? []) as OrderItemPickReturn[];
      })
      .catch(() => {
        //失败提示由http统一处理,这里展示错误态(区别于空数据)
        list_return.value = [];
        detail_error.value = true;
      })
      .finally(() => {
        detail_loading.value = false;
      });
  };

  const openDetail = (row: OrderItemPickRow) => {
    curr_row.value = row;
    curr_goods_name.value = row.goodsName ?? "";
    list_return.value = [];
    detail_visible.value = true;
    loadDetail(row);
  };

  const retryDetail = () => {
    if (curr_row.value) loadDetail(curr_row.value);
  };

  //汇总:货品数/已退合计/可退合计/本次已填行数
  const summary = computed(() => {
    const list = list_items.value ?? [];
    let canReturnTotal = 0;
    let returnedTotal = 0;
    let filledRows = 0;
    list.forEach(item => {
      canReturnTotal += Number(item.canReturnCount ?? 0);
      returnedTotal += Number(item.returnCount ?? 0);
      if (Number(item.inputCount ?? 0) > 0) filledRows++;
    });
    return {
      total: list.length,
      canReturnTotal: formatCount(Number(canReturnTotal.toFixed(4))),
      returnedTotal: formatCount(Number(returnedTotal.toFixed(4))),
      filledRows
    };
  });

  /** 表头口径说明 */
  const headerTip = (label: string, content: string) => () => (
    <el-tooltip content={content} placement="top">
      <span class="cursor-help">{label}</span>
    </el-tooltip>
  );

  const columns_orderitem: TableColumnList = [
    {
      type: "index",
      label: "序号",
      width: 60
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
      label: "订货单位",
      prop: "unit",
      width: 80
    },
    {
      label: "申请量",
      prop: "orderCount",
      width: 80
    },
    {
      label: "实收量",
      prop: "actualCount",
      width: 80
    },
    {
      label: "退料量",
      prop: "returnCount",
      width: 90,
      headerRenderer: headerTip("退料量", "累计退料数量（历次退料之和）"),
      cellRenderer: ({ row }) => {
        const returned = Number(row.returnCount ?? 0);
        return (
          <span class={returned > 0 ? "font-semibold text-orange-500" : "text-gray-400"}>
            {formatCount(row.returnCount)}
          </span>
        );
      }
    },
    {
      label: "当前可退料量",
      prop: "canReturnCount",
      width: 110,
      headerRenderer: headerTip("当前可退料量", "可退料量 = 实收量 − 累计退料量"),
      cellRenderer: ({ row }) => {
        const canReturn = Number(row.canReturnCount ?? 0);
        return <span class={canReturn > 0 ? "" : "text-gray-500"}>{formatCount(row.canReturnCount)}</span>;
      }
    },
    {
      label: "本次退料量",
      width: 150,
      cellRenderer: ({ row }) => {
        const canReturn = Number(row.canReturnCount ?? 0);
        if (canReturn <= 0) {
          return <span class="text-gray-400">已退完</span>;
        }
        return (
          <div>
            <el-input-number
              min={0}
              precision={2}
              controls={false}
              v-model={row.inputCount}
              placeholder={`最多可退 ${formatCount(row.canReturnCount)}`}
              aria-label={`${row.goodsName ?? ""} 本次退料量`}
              disabled={submittingId.value === row.id}
              size="small"
              style="width: 100%"
              onChange={(val: number | undefined) => onInputChange(row, val)}
            />
            {row.inputError ? <div class="text-xs text-red-500 leading-4">{row.inputError}</div> : null}
          </div>
        );
      }
    },
    {
      label: "备注",
      width: 200,
      cellRenderer: ({ row }) => (
        <el-input
          v-model={row.psInput}
          maxlength={255}
          show-word-limit
          placeholder="选填，最多 255 字"
          disabled={submittingId.value === row.id}
          size="small"
        />
      )
    },
    {
      label: "操作",
      slot: "operation",
      fixed: "right",
      width: 150
    }
  ];

  /** 撑满内容区自适应高度相关配置 */
  const adaptiveConfig: AdaptiveConfig = {
    /** 表格距离页面底部的偏移量，默认值为 `96` */
    offsetBottom: 56,
    /** 是否固定表头，默认值为 `true`（如果不想固定表头，fixHeader设置为false并且表格要设置table-layout="auto"） */
    fixHeader: true
  };

  return {
    adaptiveConfig,
    columns_orderitem,
    loading,
    order,
    list_items,
    errorMsg,
    summary,
    onSearch,
    onBackToDetail,
    submittingId,
    canSubmit,
    submitReturn,
    detail_visible,
    detail_loading,
    detail_error,
    curr_goods_name,
    list_return,
    openDetail,
    retryDetail
  };
}
