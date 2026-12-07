import { onMounted, reactive, ref } from "vue";
import dayjs from "dayjs";
import { http_get } from "@/api/system";

export function useInventoryHook() {
  const list_data = ref([]);
  const loading = ref(false);

  //今天的日期
  const endDay = dayjs().add(7, "day").format("YYYY-MM-DD");
  //推前一周
  const startDay = dayjs().add(-1, "month").format("YYYY-MM-DD");
  const formdata = reactive({
    time: [startDay, endDay],
    goodsName: ""
  });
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
      showOverflowTooltip: true
    },
    {
      label: "规格",
      prop: "goodsSpec",
      align: "left"
    },
    {
      label: "单位",
      prop: "goodsUnit",
      align: "left"
    },
    {
      label: "库存结余",
      prop: "count_store",
      align: "left"
    },
    {
      label: "验收入库",
      prop: "count_ysrk",
      align: "left"
    },
    {
      label: "领料出库",
      prop: "count_pick",
      align: "left"
    },
    {
      label: "退货",
      prop: "count_tuihuo",
      align: "left"
    },
    {
      label: "盘盈",
      prop: "count_pd_add",
      align: "left"
    },
    {
      label: "盘亏",
      prop: "count_pd_sub",
      width: 100,
      align: "left"
    },
    {
      label: "周转率",
      prop: "rate_turnover",
      width: 100,
      align: "left"
    },
    {
      label: "操作",
      width: 100,
      align: "center",
      slot: "operation"
    }
  ];
  onMounted(() => {
    onSearch();
  });
  const onSearch = async () => {
    loading.value = true;
    const { data } = await http_get("/md/report/getInventoryCollReport", {
      startTime: formdata.time && formdata.time[0],
      endTime: formdata.time && formdata.time[1],
      goodsName: formdata.goodsName
    });
    list_data.value = data;
    loading.value = false;
  };
  return {
    list_data,
    loading,
    columns,
    formdata,
    onSearch
  };
}
