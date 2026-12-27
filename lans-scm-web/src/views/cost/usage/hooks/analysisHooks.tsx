import { onMounted, reactive, ref } from "vue";
import { http_get } from "@/api/system";
import dayjs from "dayjs";

//本周范围:本周一~本周日
const getWeekRange = (): [string, string] => {
  // 周几: 1,2,3,4,5,6,0------0是周日--剩下的一一对应
  const weekday = dayjs().day(); //0为周日
  const monday = dayjs().subtract(weekday === 0 ? 6 : weekday - 1, "day");
  const sunday = monday.add(6, "day");
  return [monday.format("YYYY-MM-DD"), sunday.format("YYYY-MM-DD")];
};

export function useUsageAnalysisHook() {
  const formatNumber = (value: any) => {
    const num = Number(value ?? 0);
    return Number.isNaN(num) ? "0.00" : num.toFixed(2);
  };

  //偏差量格式化:正数带+号红色,负数带-号绿色,0为默认色
  const formatDeviation = (value: any) => {
    const num = Number(value ?? 0);
    const numValue = Number.isNaN(num) ? 0 : num;
    const text = numValue > 0 ? `+${numValue.toFixed(2)}` : numValue < 0 ? numValue.toFixed(2) : "0.00";
    const color = numValue > 0 ? "#f56c6c" : numValue < 0 ? "#67c23a" : "inherit";
    const fontWeight = numValue === 0 ? "normal" : 600;
    return { text, color, fontWeight };
  };

  const list_data = ref<any[]>([]);
  const loading = ref(false);

  //菜品详情弹窗
  const dishDialogVisible = ref(false);
  const dishDialogLoading = ref(false);
  const currentGoods = ref<any>(null);
  const dishList = ref<any[]>([]);
  //记录最近一次查询的日期区间,弹窗查询与该区间保持一致
  const lastSearchDate = ref<[string, string]>(["", ""]);

  const openDishDialog = async (row: any) => {
    currentGoods.value = row;
    dishList.value = [];
    dishDialogVisible.value = true;
    dishDialogLoading.value = true;
    try {
      const res: any = await http_get("/orderUsage/goodsDishDetail", {
        goodsId: row.goodsId,
        startDate: lastSearchDate.value?.[0] ?? "",
        endDate: lastSearchDate.value?.[1] ?? ""
      });
      dishList.value = res?.data ?? [];
    } catch {
      dishList.value = [];
    } finally {
      dishDialogLoading.value = false;
    }
  };

  const columns: TableColumnList = [
    {
      type: "index",
      label: "序号",
      width: 70,
      align: "center"
    },
    {
      label: "货品名称",
      prop: "goodsName",
      width: 180,
      align: "left",
      showOverflowTooltip: true
    },
    {
      label: "规格",
      prop: "spec",
      width: 120,
      align: "left",
      showOverflowTooltip: true
    },
    {
      label: "单位",
      prop: "unit",
      width: 90,
      align: "center"
    },
    {
      label: "理论耗用量",
      prop: "theoryCount",
      width: 120,
      sortable: true,
      align: "center",
      formatter: row => formatNumber(row.theoryCount)
    },
    {
      label: "采购量",
      prop: "purchaseCount",
      width: 120,
      align: "center",
      sortable: true,

      formatter: row => formatNumber(row.purchaseCount)
    },
    {
      label: "领用量",
      prop: "pickCount",
      width: 120,
      sortable: true,
      align: "center",
      formatter: row => formatNumber(row.pickCount)
    },
    {
      label: "退料量",
      prop: "returnCount",
      width: 120,
      sortable: true,

      align: "center",
      formatter: row => formatNumber(row.returnCount)
    },
    {
      label: "实际消耗量",
      prop: "actualCount",
      width: 120,
      sortable: true,

      align: "center",
      formatter: row => formatNumber(row.actualCount)
    },
    {
      label: "偏差量",
      prop: "deviationCount",
      width: 120,
      sortable: true,
      align: "center",
      cellRenderer: ({ row }) => {
        const { text, color, fontWeight } = formatDeviation(row.deviationCount);
        return <span style={{ color, fontWeight }}>{text}</span>;
      }
    },
    {
      label: "菜品详情",
      width: 100,
      align: "center",
      cellRenderer: ({ row }) => (
        <el-button link type="primary" size="small" onClick={() => openDishDialog(row)}>
          详情
        </el-button>
      )
    }
  ];

  const [start_date, end_date] = getWeekRange();
  const form = reactive({
    date: [start_date, end_date] as [string, string],
    goodsName: ""
  });

  const onSearch = async () => {
    lastSearchDate.value = [(form.date?.[0] ?? "") as string, (form.date?.[1] ?? "") as string];
    loading.value = true;
    try {
      const res: any = await http_get("/orderUsage/uncheckedAnalysis", {
        startDate: lastSearchDate.value[0],
        endDate: lastSearchDate.value[1],
        goodsName: form.goodsName
      });
      list_data.value = res?.data ?? [];
    } catch {
      list_data.value = [];
    } finally {
      loading.value = false;
    }
  };

  const resetForm = () => {
    form.date = [start_date, end_date] as [string, string];
    form.goodsName = "";
    onSearch();
  };

  onMounted(() => {
    onSearch();
  });

  return {
    list_data,
    loading,
    columns,
    form,
    onSearch,
    resetForm,
    formatNumber,
    formatDeviation,
    dishDialogVisible,
    dishDialogLoading,
    currentGoods,
    dishList,
    openDishDialog
  };
}

export function useCheckedAnalysisHook() {
  const formatNumber = (value: any) => {
    const num = Number(value ?? 0);
    return Number.isNaN(num) ? "0.00" : num.toFixed(2);
  };

  //偏差量格式化:正数带+号红色,负数带-号绿色,0为默认色
  const formatDeviation = (value: any) => {
    const num = Number(value ?? 0);
    const numValue = Number.isNaN(num) ? 0 : num;
    const text = numValue > 0 ? `+${numValue.toFixed(2)}` : numValue < 0 ? numValue.toFixed(2) : "0.00";
    const color = numValue > 0 ? "#f56c6c" : numValue < 0 ? "#67c23a" : "inherit";
    const fontWeight = numValue === 0 ? "normal" : 600;
    return { text, color, fontWeight };
  };

  const list_data = ref<any[]>([]);
  const loading = ref(false);

  //菜品详情弹窗
  const dishDialogVisible = ref(false);
  const dishDialogLoading = ref(false);
  const currentGoods = ref<any>(null);
  const dishList = ref<any[]>([]);
  //流水详情弹窗
  const flowDialogVisible = ref(false);
  const flowDialogLoading = ref(false);
  const currentFlowGoods = ref<any>(null);
  const flowList = ref<any[]>([]);
  //记录最近一次查询的日期区间,弹窗查询与该区间保持一致
  const lastSearchDate = ref<[string, string]>(["", ""]);

  const openDishDialog = async (row: any) => {
    currentGoods.value = row;
    dishList.value = [];
    dishDialogVisible.value = true;
    dishDialogLoading.value = true;
    try {
      const res: any = await http_get("/orderUsage/goodsDishDetail", {
        goodsId: row.goodsId,
        startDate: lastSearchDate.value?.[0] ?? "",
        endDate: lastSearchDate.value?.[1] ?? ""
      });
      dishList.value = res?.data ?? [];
    } catch {
      dishList.value = [];
    } finally {
      dishDialogLoading.value = false;
    }
  };

  const openFlowDialog = async (row: any) => {
    currentFlowGoods.value = row;
    flowList.value = [];
    flowDialogVisible.value = true;
    flowDialogLoading.value = true;
    try {
      const res: any = await http_get("/orderUsage/goodsFlowDetail", {
        goodsId: row.goodsId,
        startDate: lastSearchDate.value?.[0] ?? "",
        endDate: lastSearchDate.value?.[1] ?? ""
      });
      flowList.value = res?.data ?? [];
    } catch {
      flowList.value = [];
    } finally {
      flowDialogLoading.value = false;
    }
  };

  const columns: TableColumnList = [
    {
      type: "index",
      label: "序号",
      width: 70,
      align: "center"
    },
    {
      label: "货品名称",
      prop: "goodsName",
      width: 180,
      align: "left",
      showOverflowTooltip: true
    },
    {
      label: "规格",
      prop: "spec",
      width: 120,
      align: "left",
      showOverflowTooltip: true
    },
    {
      label: "单位",
      prop: "unit",
      width: 90,
      align: "center"
    },
    {
      label: "期初",
      prop: "openingCount",
      width: 110,
      sortable: true,
      align: "center",
      formatter: row => formatNumber(row.openingCount)
    },
    {
      label: "期末",
      prop: "closingCount",
      width: 110,
      sortable: true,
      align: "center",
      formatter: row => formatNumber(row.closingCount)
    },
    {
      label: "采购量",
      prop: "purchaseCount",
      width: 110,
      sortable: true,
      align: "center",
      formatter: row => formatNumber(row.purchaseCount)
    },
    {
      label: "理论消耗量",
      prop: "theoryCount",
      width: 120,
      sortable: true,
      align: "center",
      formatter: row => formatNumber(row.theoryCount)
    },
    {
      label: "实际消耗量",
      prop: "actualCount",
      width: 120,
      sortable: true,
      align: "center",
      formatter: row => formatNumber(row.actualCount)
    },
    {
      label: "偏差量",
      prop: "deviationCount",
      width: 120,
      sortable: true,
      align: "center",
      cellRenderer: ({ row }) => {
        const { text, color, fontWeight } = formatDeviation(row.deviationCount);
        return <span style={{ color, fontWeight }}>{text}</span>;
      }
    },
    {
      label: "期初日期",
      prop: "openingDate",
      width: 110,
      align: "center",
      formatter: row => row.openingDate || "-"
    },
    {
      label: "期末日期",
      prop: "closingDate",
      width: 110,
      align: "center",
      formatter: row => row.closingDate || "-"
    },
    {
      label: "操作",
      width: 170,
      align: "center",
      cellRenderer: ({ row }) => (
        <div>
          <el-button link type="primary" size="small" onClick={() => openDishDialog(row)}>
            菜品详情
          </el-button>
          <el-button link type="primary" size="small" onClick={() => openFlowDialog(row)}>
            流水详情
          </el-button>
        </div>
      )
    }
  ];

  const [start_date, end_date] = getWeekRange();
  const form = reactive({
    date: [start_date, end_date] as [string, string],
    goodsName: ""
  });

  const onSearch = async () => {
    lastSearchDate.value = [(form.date?.[0] ?? "") as string, (form.date?.[1] ?? "") as string];
    loading.value = true;
    try {
      const res: any = await http_get("/orderUsage/checkedAnalysis", {
        startDate: lastSearchDate.value[0],
        endDate: lastSearchDate.value[1],
        goodsName: form.goodsName
      });
      list_data.value = res?.data ?? [];
    } catch {
      list_data.value = [];
    } finally {
      loading.value = false;
    }
  };

  const resetForm = () => {
    form.date = [start_date, end_date] as [string, string];
    form.goodsName = "";
    onSearch();
  };

  onMounted(() => {
    onSearch();
  });

  return {
    list_data,
    loading,
    columns,
    form,
    onSearch,
    resetForm,
    formatNumber,
    formatDeviation,
    dishDialogVisible,
    dishDialogLoading,
    currentGoods,
    dishList,
    openDishDialog,
    flowDialogVisible,
    flowDialogLoading,
    currentFlowGoods,
    flowList,
    openFlowDialog
  };
}
