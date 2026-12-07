import { reactive, ref, onMounted } from "vue";
import { http_get } from "@/api/system";
import { useDetail } from "@/utils/routerskip";
import dayjs from "dayjs";

export function useGoodsReportHook() {
  const list_data = ref([]);
  const loading = ref(false);
  const { router } = useDetail();

  //今天的日期
  const endDay = dayjs().add(1, "day").format("YYYY-MM-DD");
  //推前一周
  const startDay = dayjs().add(-7, "day").format("YYYY-MM-DD");
  const formdata = reactive({
    time: [startDay, endDay],
    goodsName: "",
    supplierName: ""
  });
  // const columns: TableColumnList = [
  const columns: TableColumnList = [
    {
      type: "index",
      label: "序号",
      width: 60
    },
    {
      label: "货品名称",
      prop: "goodsName",
      align: "left",
      width: 240,
      showOverflowTooltip: true
    },
    {
      label: "规格",
      prop: "goodsSpec",
      width: 180,
      showOverflowTooltip: true,
      align: "left"
    },
    {
      label: "单位",
      prop: "unitWeight",
      align: "center",
      width: 100
    },
    {
      label: "下单次数",
      prop: "placeOrderCount",
      width: 100,
      sortable: true,
      align: "center"
    },
    {
      label: "验收均价",
      prop: "averagePrice",
      width: 100,
      sortable: true,
      align: "center"
    },

    {
      label: "订货量",
      prop: "orderCount",
      width: 100,
      align: "center",
      sortable: true
    },

    {
      label: "订货金额",
      prop: "sum",
      width: 100,
      align: "center",
      sortable: true,
      sortMethod: (a, b) => {
        return parseFloat(a.sum) - parseFloat(b.sum);
      }
    },
    {
      label: "验收量",
      prop: "actualCount",
      width: 100,
      align: "center",
      sortable: true
    },

    {
      label: "验收金额",
      prop: "actualSum",
      width: 100,
      align: "center",
      sortable: true,
      sortMethod: (a, b) => {
        return parseFloat(a.actualSum) - parseFloat(b.actualSum);
      }
    },
    {
      label: "采购占比",
      prop: "percentActualSum",
      width: 100,
      align: "center",
      sortable: true
    },
    {
      label: "操作",
      slot: "operation",
      fixed: "right",
      width: 100
    }
  ];
  const ref_table = ref();
  onMounted(() => {
    onSearch();
  });

  const onSearch = async () => {
    loading.value = true;
    const { data } = await http_get("/md/report/listGoodsReport", {
      startTime: formdata.time && formdata.time[0],
      endTime: formdata.time && formdata.time[1],
      goodsName: formdata.goodsName,
      supplierName: formdata.supplierName
    });
    list_data.value = data;
    loading.value = false;
  };
  const gotopage = row => {
    router.push({
      path: "/mdviews/report/goodsreportdetail",
      state: { item: JSON.stringify(row) }
    });
    // toDetail(
    //   {itemIds:row.subids},
    //   "params",
    //   "GoodsReportDetail",
    //   "/mdviews/report/goodsreportdetail/:itemIds",
    //   "单据"
    // );
  };
  return {
    list_data,
    loading,
    ref_table,
    columns,
    formdata,
    onSearch,
    gotopage
  };
}
