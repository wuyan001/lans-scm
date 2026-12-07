import { useDetail } from "@/utils/routerskip";
import { onMounted, ref } from "vue";
import { message } from "@/utils/message";
import { getReconcileState, ReconcileItemState } from "@/utils/Common";
import { http_get, http_post } from "@/api/system";

export function useItemHooks() {
  const { getParameter, initToDetail } = useDetail();
  const orderId = getParameter.orderId;
  initToDetail("params");
  const loading = ref(false);
  const order = ref<any>({});
  const list_data = ref([]);
  const reasonform = ref<any>({ disabled: true });
  onMounted(() => {
    onSearch();
  });
  const onSearch = async () => {
    loading.value = true;
    const { data } = await http_get("/reconcile/getByIdWithItems", { orderId: orderId });

    order.value = data;
    list_data.value = data.list_items;
    loading.value = false;
  };
  const columns: TableColumnList = [
    {
      type: "selection",
      width: 50,
      selectable: row => row.originData
    },
    {
      label: "序号",
      type: "index",
      width: 50,
      align: "center"
    },
    {
      label: "货品名称",
      prop: "goodsName",
      showOverflowTooltip: true
    },
    {
      label: "规格",
      prop: "goodsSpec",
      width: 80
    },
    {
      label: "单位",
      prop: "goodsUnit",
      width: 80
    },
    {
      label: "订货量",
      prop: "purchaseCount",
      width: 80
    },
    {
      label: "验收量",
      prop: "ysCount",
      width: 80
    },
    {
      label: "验收价格",
      prop: "ysPrice",
      width: 80
    },
    {
      label: "验收金额",
      prop: "ysMoney",
      width: 80
    },
    {
      label: "对账量",
      prop: "count",
      width: 80
      // formatter: row => {
      //   if (row.supplierAgree && row.purchaserAgree) {
      //     return row.count;
      //   }
      // }
    },
    {
      label: "对账单价",
      prop: "price",
      width: 80
      // formatter: row => {
      //   if (row.supplierAgree && row.purchaserAgree) {
      //     return row.price;
      //   }
      // }
    },
    {
      label: "对账金额",
      prop: "money",
      width: 80
      // formatter: row => {
      //   if (row.supplierAgree && row.purchaserAgree) {
      //     return row.money;
      //   }
      // }
    },
    {
      label: "状态",
      width: 120,
      formatter: row => getReconcileState(row.reconcileState)
    }
  ];
  const columns_right: TableColumnList = [
    {
      label: "货品名称",
      prop: "goodsName",
      showOverflowTooltip: true
    },
    {
      label: "货品规格",
      prop: "goodsSpec",
      width: 80
    },

    {
      label: "当前量",
      prop: "count",
      width: 80,
      cellRenderer: ({ row }) => (
        <div>
          <el-input
            v-model={row.count}
            size="small"
            type="number"
            disabled={row.finishTime}
            onBlur={() => onMouseleave()}
            onMouseleave={() => onMouseleave()}></el-input>
        </div>
      )
    },
    {
      label: "当前价",
      prop: "price",
      width: 80,
      cellRenderer: ({ row }) => (
        <div>
          <el-input
            v-model={row.price}
            size="small"
            type="number"
            onBlur={() => onMouseleave()}
            disabled={row.finishTime}
            onMouseleave={() => onMouseleave()}></el-input>
        </div>
      )
    }
  ];
  const btn_agree_disabled = ref(true);
  const btn_reject_disabled = ref(true);
  const onMouseleave = () => {
    //如果当前角色是供应商---判断供应商是同意还是拒绝
    if (reconcile_curr.value.finishTime) {
      btn_agree_disabled.value = true;
      btn_reject_disabled.value = true;
    } else {
      btn_reject_disabled.value =
        parseFloat(reconcile_curr.value.price) == parseFloat(reconcile_origin.value.price) &&
        parseFloat(reconcile_curr.value.count) == parseFloat(reconcile_origin.value.count);
      //同意按钮---可用
      btn_agree_disabled.value = !btn_reject_disabled.value;
    }
  };
  const reconcile_curr = ref<any>({});
  const reconcile_origin = ref<any>({});

  const list_reconcile = ref([]);
  const list_details = ref([]);
  const handleCurrentChange = row => {
    // 服务器返回新数据时（如agreeSingle后），row是与主表无引用关系的全新对象
    // 将最新数据合并回主表对应行，Object.assign原地变更响应式对象以触发主表刷新
    const target = list_data.value.find(item => item.id === row.id);
    if (target && target !== row) {
      //这里有时候无法触发响应式--表格刷新问题
      Object.assign(target, row);
    }

    // const targetIndex = list_data.value.findIndex(item => item.id === row.id);
    // if (targetIndex !== -1) {
    //   // 直接替换数组元素，触发响应式更新
    //   list_data.value.splice(targetIndex, 1, { ...row });
    // }

    // reconcile_curr 为可编辑副本（右表v-model绑定），reconcile_origin 保留原始基线用于比对是否改动
    reconcile_curr.value = { ...row };
    reconcile_origin.value = row;

    //状态为-----待对方同意---那么确认应按钮一直不可用
    if (row.finishTime) {
      btn_agree_disabled.value = true;
      btn_reject_disabled.value = true;
    } else {
      btn_reject_disabled.value =
        (parseFloat(reconcile_curr.value.price) || "") == (parseFloat(reconcile_origin.value.price) || "") &&
        parseFloat(reconcile_curr.value.count) == parseFloat(reconcile_origin.value.count);
      //同意按钮---可用
      if (
        reconcile_curr.value.reconcileState == ReconcileItemState.UNSTART ||
        reconcile_curr.value.reconcileState == ReconcileItemState.AWAITSELFSURE
      ) {
        btn_agree_disabled.value = false;
      }
    }

    // list_reconcile.value = [row];
    // list_details.value = row.list_details;
    list_reconcile.value = [reconcile_curr.value];
    list_details.value = reconcile_curr.value.list_details;
    reasonform.value = {
      reconcileItemId: row.id,
      ps: "",
      goodsName: row.goodsName,
      loading: false,
      disabled: row.finishTime != null
    };
  };
  const agreeSingle = () => {
    //必须得有单价和数量
    if (!reconcile_curr.value.price || !reconcile_curr.value.count) {
      return message("单价和数量不能为0", { type: "warning" });
    }
    loading_right.value = true;
    reconcile_curr.value.money = (reconcile_curr.value.count * reconcile_curr.value.price).toFixed(1);
    http_post("/reconcile/agreenSignle", reconcile_curr.value)
      .then(res => {
        if (res.code == 200) {
          message("提交成功", { type: "success" });
          handleCurrentChange(res.data);
        }
      })
      .finally(() => {
        loading_right.value = false;
      });
  };
  const rejectSignle = () => {
    //必须得有单价和数量
    if (!reconcile_curr.value.price || !reconcile_curr.value.count) {
      return message("单价和数量不能为0", { type: "warning" });
    }
    loading_right.value = true;
    reconcile_curr.value.money = (reconcile_curr.value.count * reconcile_curr.value.price).toFixed(1);
    http_post("/reconcile/rejectSignle", reconcile_curr.value)
      .then(res => {
        if (res.code == 200) {
          message("提交成功", { type: "success" });
          handleCurrentChange(res.data);
        }
      })
      .finally(() => {
        loading_right.value = false;
      });
  };
  //批量提交
  const list_selection_data = ref([]);
  const handleSelectionChange = val => {
    list_selection_data.value = val;
  };
  const submitBatch = () => {
    if (list_selection_data.value.length == 0) {
      return message("请选择要操作的数据", { type: "warning" });
    }
    loading.value = true;
    //前提必须是---未开始或者是待己方确认才可以
    const list_error = list_selection_data.value.filter(
      item =>
        item.reconcileState == ReconcileItemState.AWAITOTHERSURE || item.reconcileState == ReconcileItemState.FINISHED
    );
    if (list_error.length > 0) {
      return message(list_error[0].goodsName + ":只能提交未开始或者待对方确认状态的数据", { type: "warning" });
    }
    //能批量提交的---只能是初始值
    http_post("/reconcile/batchSubmit", list_selection_data.value)
      .then(res => {
        if (res.code == 200) {
          message("提交成功", { type: "success" });
          onSearch();
        }
      })
      .finally(() => {
        loading.value = false;
      });
  };
  const dialogVisible = ref(false);

  const loading_right = ref(false);
  const pushText = () => {
    if (reasonform.value.ps.length < 2) {
      message("请输入内容", { type: "warning" });
    } else {
      reasonform.value.loading = true;

      http_post("/reconcile/pushText", reasonform.value).then(res => {
        if (res.code == 200) {
          message("提交成功", { type: "success" });
          list_details.value.unshift(res.data);
          dialogVisible.value = false;
          reasonform.value.ps = "";
          reasonform.value.loading = false;
        }
      });
    }
  };
  const finishReconcile = () => {
    //必须得有单价和数量
    if (!reconcile_curr.value.price || !reconcile_curr.value.count) {
      return message("单价和数量不能为0", { type: "warning" });
    }
    loading_right.value = true;
    reconcile_curr.value.money = (reconcile_curr.value.count * reconcile_curr.value.price).toFixed(1);
    http_post("/reconcile/finishReconcileItem", reconcile_curr.value)
      .then(res => {
        if (res.code == 200) {
          message("提交成功", { type: "success" });
          handleCurrentChange(res.data);
        }
      })
      .finally(() => {
        loading_right.value = false;
      });
  };
  return {
    order,
    list_data,
    columns,
    loading,
    loading_right,
    onSearch,
    agreeSingle,
    pushText,
    rejectSignle,
    btn_reject_disabled: btn_reject_disabled,
    handleCurrentChange,
    dialogVisible,
    reconcile_curr,
    finishReconcile,
    list_details,
    handleSelectionChange,
    btn_agree_disabled,
    list_reconcile,
    reasonform,
    columns_right,
    submitBatch
  };
}
