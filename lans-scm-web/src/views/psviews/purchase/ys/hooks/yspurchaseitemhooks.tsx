import { h, onMounted, ref } from "vue";
import { http_get_array } from "@/api/system";
import { useDetail } from "@/utils/routerskip";
import dayjs from "dayjs";

export function useHook() {
  const list_data = ref([]);
  const { getParameter, initToDetail } = useDetail();
  const orderId = getParameter.orderId;
  initToDetail("params");
  const calItemSum = row => {
    //计算金额
    if (row.ysPrice && row.ysCount) {
      row.ysSum = (parseFloat(row.ysPrice) * parseFloat(row.ysCount)).toFixed(1);
      calOrderSum();
    }
  };
  const calOrderSum = () => {
    //计算订单总金额
    let ysSum = 0;
    list_data.value.forEach(item => {
      if (item.ysPrice && item.ysCount) {
        let itemSum = parseFloat(item.ysPrice) * parseFloat(item.ysCount);
        ysSum = ysSum + itemSum;
      }
    });
    order.value.ysSum = ysSum.toFixed(1);
  };
  const columns: TableColumnList = [
    {
      label: "序号",
      type: "index",
      width: 80,
      align: "center",
      fixed: "left"
    },
    {
      label: "货品名称",
      prop: "goodsName",
      width: 200
    },
    {
      label: "货品规格",
      prop: "spec",
      width: 100
    },
    {
      label: "货品单位",
      align: "left",
      width: 100,

      prop: "unit"
    },
    {
      label: "采购数量",
      prop: "purchaseCount",
      width: 90
    },
    {
      label: "采购价格",
      prop: "price",
      width: 90
    },
    {
      label: "验收数量",
      prop: "ysCount",
      width: 120,
      cellRenderer: ({ row }) => (
        <div>
          {row.ysTime || order.value.deliveryType == 2 ? (
            <span>{row.ysCount}</span>
          ) : (
            <el-input
              type="number"
              onBlur={() => {
                calItemSum(row);
              }}
              v-model={row.ysCount}
              size="small"
              placeholder=""
              clearable
            />
          )}
        </div>
      )
    },
    {
      label: "验收价格",
      prop: "ysPrice",
      width: 120,
      cellRenderer: ({ row }) => (
        <div>
          {row.ysTime || order.value.deliveryType == 2 ? (
            <span>{row.ysPrice}</span>
          ) : (
            <el-input
              type="number"
              onBlur={() => {
                calItemSum(row);
              }}
              v-model={row.ysPrice}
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
      prop: "ysSum",
      width: 90
    }
  ];
  const loading = ref(false);
  const order = ref<any>({ id: -1, list_items: [] });
  onMounted(() => {
    order.value.dbilldate = dayjs().format("YYYY-MM-DD");
    order.value.code = "IO-" + dayjs().format("YYYYMMDDHHmmss");
  });
  onMounted(() => {
    onSearch();
  });
  const onSearch = async () => {
    loading.value = true;
    const { data } = await http_get_array("/orderPurchase/getWithItemsById2", { id: orderId });
    order.value = data;
    list_data.value = order.value.list_items;
    loading.value = false;
  };
  return {
    list_data,
    columns,
    loading,
    order,
    onSearch
  };
}
