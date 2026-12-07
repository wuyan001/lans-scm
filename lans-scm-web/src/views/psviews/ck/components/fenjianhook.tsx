import { onMounted, ref } from "vue";
import dayjs from "dayjs";
import { http_get_array, http_post } from "@/api/system";
import { useDetail } from "@/utils/routerskip";
import { message } from "@/utils/message";

export function useFenjian() {
  const tomorrow = dayjs().add(1, "day").format("YYYY-MM-DD");
  const plainTime = ref(tomorrow);
  const { toDetail } = useDetail();
  const tab_index = ref(0);
  const ref_table_md = ref();
  const ref_table_user = ref();
  const ref_table_goods = ref();
  const ref_table_fjuser = ref();
  const loading = ref(false);
  const list_md_data = ref([]);
  const list_goods_data = ref([]);
  const list_user_data = ref([]);

  const onSearch = async () => {
    loading.value = true;
    if (tab_index.value == 0 && list_md_data.value.length == 0) {
      //门店分拣
      const { data } = await http_get_array("/psview/fenjian/list_md_cp", { plainTime: plainTime.value });
      list_md_data.value = data;
    } else if (tab_index.value == 1 && list_goods_data.value.length == 0) {
      //货品分拣
      const { data } = await http_get_array("/psview/fenjian/list_goods_cp", { plainTime: plainTime.value });
      list_goods_data.value = data;
    } else if (tab_index.value == 2 && list_user_data.value.length == 0) {
      //货品分拣
      const { data } = await http_get_array("/psview/fenjian/list_fjuser_cp", { plainTime: plainTime.value });
      list_user_data.value = data;
    }

    loading.value = false;
  };

  onMounted(() => {
    onSearch();
  });

  const gotoMdDetail = row => {
    toDetail({ orderId: row.id }, "params", "FenJianMdDetail", "/psviews/ck/cust/fengjianmddetail/:orderId", "单据");
  };
  const gotoGoodsDetail = row => {
    toDetail(
      { goodsId: row.goodsId, plainTime: plainTime.value },
      "params",
      "FenJianGoodsDetail",
      "/psviews/ck/cust/fengjiangoodsdetail/:goodsId/:plainTime",
      "单据"
    );
  };
  const columns_md: TableColumnList = [
    // {
    //   type:"selection",
    //   align:"left"
    // },
    {
      type: "index",
      label: "序号"
    },
    {
      label: "单据编号",
      prop: "code",
      align: "left",
      showOverflowTooltip: true,
      cellRenderer: ({ row }) => (
        <span class="hover:underline hover:cursor-pointer text-sky-500" onClick={() => gotoMdDetail(row)}>
          {row.code}
        </span>
      )
    },

    {
      label: "门店",
      prop: "mdName",
      align: "left",
      width: 120
    },

    {
      label: "单据条目",
      prop: "count",
      width: 80
    },
    {
      label: "订货金额",
      prop: "sum",
      width: 90
    },
    {
      label: "到货日期",
      prop: "plainTime"
    },
    {
      label: "分配进度",
      width: 120,
      prop: "matchProgressFj"
    },
    {
      label: "操作",
      width: 120,
      slot: "operation",
      cellRenderer: ({ row }) => (
        <span class="hover:underline font-bold  text-red-500">
          <el-button link size="small" onClick={() => gotoMdDetail(row)}>
            查看
          </el-button>
        </span>
      )
    }
  ];
  const columns_goods: TableColumnList = [
    // {
    //   type:"selection",
    //   align:"left"
    // },
    {
      type: "index",
      label: "序号"
    },
    {
      label: "货品名称",
      align: "left",
      showOverflowTooltip: true,
      cellRenderer: ({ row }) => (
        <span class="hover:underline hover:cursor-pointer text-sky-500" onClick={() => gotoGoodsDetail(row)}>
          {row.goodsName}
        </span>
      )
    },

    {
      label: "货品规格",
      prop: "goodsSpec",
      align: "left",
      width: 120
    },

    {
      label: "订货单位",
      prop: "unit",
      width: 80
    },
    {
      label: "称重单位",
      prop: "unitWeight",
      width: 80
    },
    {
      label: "订货量",
      prop: "orderCount",
      width: 80
    },
    {
      label: "到货日期",
      prop: "plainTime"
    },
    {
      label: "分配进度",
      width: 120,
      prop: "matchProgressFj"
    },
    {
      label: "操作",
      slot: "operation",
      width: 120,
      cellRenderer: ({ row }) => (
        <span class="hover:underline font-bold  text-red-500">
          <el-button link size="small" onClick={() => gotoGoodsDetail(row)}>
            查看
          </el-button>
        </span>
      )
    }
  ];
  const columns_user: TableColumnList = [
    {
      type: "expand",
      slot: "expand"
    },
    {
      type: "selection",
      selectable: row => {
        return row.uid;
      }
    },
    {
      label: "分拣员",
      prop: "uname",
      align: "left",
      width: 220
    },
    {
      label: "品种数",
      prop: "count",
      align: "center",
      width: 120
    },
    {
      label: "门店数",
      prop: "mdCount",
      align: "center",
      width: 120
    },
    {
      label: "到货日期",
      prop: "plainTime",
      width: 220
    },
    {
      label: "绑定",
      width: 120,
      align: "center",
      formatter: row => {
        return row.bindCount + "/" + row.count;
      }
    },
    {
      align: "right",
      width: 220,
      headerRenderer: () => (
        <el-button size="small" type="primary" onClick={() => submitFjOrders()}>
          提交
        </el-button>
      )
    }
  ];
  const columns_user_goods: TableColumnList = [
    {
      type: "index",
      label: "序号"
    },
    {
      label: "货品名称",
      align: "left",
      prop: "goodsName"
    },

    {
      label: "货品规格",
      prop: "goodsSpec",
      align: "left",
      width: 120
    },

    {
      label: "订货单位",
      prop: "unit",
      width: 80
    },
    {
      label: "称重单位",
      prop: "unitWeight",
      width: 80
    },
    {
      label: "订货量",
      prop: "orderCount",
      width: 80
    }
  ];
  const submitFjOrders = () => {
    //获取选定的数据
    const selectRows = ref_table_user.value.getTableRef().getSelectionRows();
    if (selectRows.length == 0) {
      return message("请选择数据", { type: "warning" });
    }
    //有未知分拣员的也不行---未知的在前面已剔除

    //提交
    http_post("/psview/fenjian/saveOrUpdateOrder?plainTime=" + plainTime.value, selectRows).then(res => {
      if (res.code == 200) {
        message("提交成功", { type: "success" });
        list_goods_data.value = [];
        list_md_data.value = [];
        list_user_data.value = [];
        onSearch();
      }
    });
  };

  return {
    onSearch,
    loading,
    list_md_data,
    list_goods_data,
    columns_md,
    ref_table_md,
    ref_table_goods,
    ref_table_user,
    columns_goods,
    plainTime,
    gotoMdDetail,
    gotoGoodsDetail,
    tab_index,
    list_user_data,
    columns_user,
    columns_user_goods
  };
}
