import type { AdaptiveConfig } from "@pureadmin/table";
import { useDetail } from "@/utils/routerskip";
import { onMounted, ref } from "vue";
import type { OrderInterface, OrderItemType } from "@/types/database";
import { getOne, http_post } from "@/api/system";
import { message } from "@/utils/message";
import { ElMessageBox } from "element-plus";

export function useItemDetail() {
  const { initToDetail, getParameter, toDetail } = useDetail();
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
    getOne("/mdview/ys/getYsById", { orderId })
      .then(result => {
        order.value = result.data as OrderInterface;
        list_items.value = order.value.list_items;
      })
      .finally(() => {
        loading.value = false;
      });
  };
  const calItemSum = row => {
    //计算金额
    if (row.actualPrice && row.actualCount) {
      row.money = (parseFloat(row.actualPrice) * parseFloat(row.actualCount)).toFixed(1);
      calOrderSum();
    }
  };
  const calOrderSum = () => {
    //计算订单总金额
    let ysSum = 0;
    list_items.value.forEach(item => {
      if (item.actualPrice && item.actualCount) {
        let itemSum = parseFloat(item.actualPrice) * parseFloat(item.actualCount);
        ysSum = ysSum + itemSum;
      }
    });
    order.value.money = ysSum.toFixed(1);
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
    },
    {
      label: "验收单位",
      prop: "baseUnitName",
      width: 100,
      sortable: true,
      formatter: row => {
        if (row.baseUnitName) {
          return row.baseUnitName;
        } else {
          return row.unit;
        }
      }
    },
    {
      label: "实收单价",
      prop: "actualPrice",
      sortable: true,

      width: 100,
      cellRenderer: ({ row }) => (
        <div>
          {row.ysTime ? (
            <span>{row.actualPrice}</span>
          ) : (
            <el-input
              type="number"
              onBlur={() => {
                calItemSum(row);
              }}
              v-model={row.actualPrice}
              size="small"
              placeholder=""
              clearable
            />
          )}
        </div>
      )
    },

    {
      label: "实收量",
      prop: "actualCount",
      sortable: true,

      width: 100,
      cellRenderer: ({ row }) => (
        <div>
          {row.ysTime ? (
            <span>{row.actualCount}</span>
          ) : (
            <el-input
              type="number"
              onBlur={() => {
                calItemSum(row);
              }}
              v-model={row.actualCount}
              size="small"
              placeholder=""
              clearable
            />
          )}
        </div>
      )
    },
    {
      label: "验收金额",
      prop: "money",
      sortable: true,
      width: 100
      // formatter: row => {
      //   if (row.actualPrice && row.actualCount) {
      //     row.actualSum = (row.actualPrice * row.actualCount).toFixed(2);
      //     return row.actualSum;
      //   }
      // }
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
  const submit = () => {
    //1.手动提交---先看是否已验收了----再校验:价格数量是否填写了
    //1.价格,数量判断
    let list_error = list_items.value.filter(item => !item.actualPrice || !item.actualCount);
    if (list_error.length > 0) {
      return message(list_error[0].goodsName + "请填写价格或者数量", { type: "warning" });
    }
    ElMessageBox.confirm("确认完成采购验收吗, 是否继续?", "提示", {
      confirmButtonText: "确定",
      cancelButtonText: "取消",
      draggable: true,
      type: "warning"
    }).then(() => {
      loading.value = true;
      //单据的验收金额
      http_post("/mdview/ys/submitYs", order.value)
        .then(res => {
          if (res.code == 200) {
            message("提交成功", { type: "success" });
            onSearch();
            //直接返回界面即可
            // toDetail({}, "params", "YsReceipt", "/mdviews/ys/ysreceipt", "采购验收单");
          }
        })
        .finally(() => {
          loading.value = false;
        });
    });

    // if (!order.value.inbound) {
    //   order.value.list_items = list_items.value;
    //   //先判断当前是否已验收了
    //   if (order.value.state == OrderState.INIT) {
    //     //没有验收
    //     addDialog({
    //       title: "提示",
    //       contentRenderer: () => <span>当前单据未验收,是否以订货量完成入库?</span>,
    //       closeCallBack: ({ options, index, args }) => {
    //         if (args?.command === "sure") {
    //           order.value.list_items.forEach(item => {
    //             item.actualCount = item.orderCount * item.ratio;
    //             item.actualPrice = item.goodsPrice;
    //           });
    //           inbound();
    //         }
    //       }
    //     });
    //   } else if (order.value.state == OrderState.WEIGHTBACKDJ) {
    //     //已验收----实收量就是财务的就是验收的
    //     inbound();
    //   }
    // }
  };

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

  return { adaptiveConfig, columns_orderitem, loading, order, list_items, submit };
}
