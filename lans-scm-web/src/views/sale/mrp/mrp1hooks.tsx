import { onBeforeUnmount, onMounted, ref } from "vue";
import { http_get, http_get_array } from "@/api/system";
import { useDetail } from "@/utils/routerskip";
import dayjs from "dayjs";
import { message } from "@/utils/message";
import { getSaleMaterialTypes, getSaleType } from "@/utils/Common";

export function useHook() {
  const list_data = ref([]);
  const list_data_all = ref([]);
  const { getParameter, initToDetail } = useDetail();
  const orderoutId = parseInt(getParameter.orderId as string);
  initToDetail("params");

  const columns: TableColumnList = [
    // {
    //   type: "selection",
    //   width: 30,
    //   align: "left",
    //   fixed: "left"
    // },
    {
      label: "序号",
      type: "index",
      width: 50,
      align: "center",
      fixed: "left"
    },
    {
      label: "货品名称",
      prop: "goodsName",
      width: 160,
      align: "left",
      fixed: "left",
      showOverflowTooltip: true
    },
    {
      label: "货品规格",
      prop: "goodsSpec",
      width: 120,

      showOverflowTooltip: true,
      align: "left",
      fixed: "left"
    },
    {
      label: "销售属性",
      width: 100,
      align: "left",
      prop: "saleType",
      fixed: "left",
      formatter: row => getSaleType(row.saleType)
    },
    {
      label: "物料属性",
      width: 80,
      align: "left",
      fixed: "left",
      formatter: row => {
        return getSaleMaterialTypes(row.materialTypes);
      }
    },

    {
      label: "销售单位",
      align: "center",
      fixed: "left",
      width: 80,
      prop: "goodsUnit"
    },
    // {
    //   label: "库存量",
    //   fixed: "left",
    //   prop: "inventoryCount"
    // },
    // {
    //   label: "销售数量",
    //   prop: "orderCount",
    //   fixed: "left"
    // },

    {
      label: "需求量",
      width: 90,

      prop: "noOutCount"
    },
    {
      label: "库存可用量",
      fixed: "left",
      width: 90,

      prop: "inventoryAvailableCount"
    },
    // {
    //   label: "计划领用量",
    //   // prop: "lyCount",
    //   slot: "lyCount"
    // },
    {
      label: "计划生产量",
      width: 90,

      // prop: "suggestProcessCount",
      slot: "suggestProcessCount"
    },
    {
      label: "计划采购量",
      width: 90,

      // prop: "suggestPurchaseCountCustom",
      slot: "suggestPurchaseCount"
    },
    {
      label: "订单数",
      slot: "billCount",
      width: 90
      // formatter: row => row.list_children.length
    }
  ];

  const loading = ref(false);
  const order = ref<any>({ list_items: [] });
  onMounted(() => {
    onSearch();
  });
  onBeforeUnmount(() => {
    sessionStorage.removeItem("list_select_sale_ids");
  });
  const list_select_sale_ids = ref("");
  const onSearch = async () => {
    if (orderoutId == -1) {
      order.value.dbilldate = dayjs().format("YYYY-MM-DD");
      order.value.code = "IO-" + dayjs().format("YYYYMMDDHHmmss");
      let list_select_sale_ids_pre = sessionStorage.getItem("list_select_sale_ids");
      if (list_select_sale_ids_pre) {
        list_select_sale_ids.value = list_select_sale_ids_pre;
        // let list_select_items = JSON.parse(list_select_items_pre);
        getMrpBySaleOutItems(list_select_sale_ids_pre)
          .then(_ => {
            //然后移除掉
            sessionStorage.removeItem("list_select_sale_ids");
          })
          .catch(err => {
            console.error("请求失败:", err);
            message(err, { type: "error" });
          });
      }
    } else {
      loading.value = true;
      const { data } = await http_get("/saleOut/getWithItemsById", { id: orderoutId });
      order.value = data;
      list_data.value = order.value.list_items;
      loading.value = false;
    }
  };

  const getMrpBySaleOutItems = (list_select_sale_ids_pre: string): Promise<any[]> => {
    loading.value = true; // 开始加载
    // return http_post_array("/sale/mrp/getMrpBySaleOutItems", list)
    return http_get_array("/sale/mrp/getMrpBySaleOutItems", { orderSaleIds: list_select_sale_ids_pre })
      .then(res => {
        if (res.code === 200) {
          list_data.value = res.data;
          list_data_all.value = res.data;
          return res.data; // 返回数据
        } else {
          throw new Error(`API Error: ${res.code}`); // 转换为 rejected Promise
        }
      })
      .finally(() => {
        loading.value = false; // 无论成功失败都关闭加载
      });
  };

  return {
    list_data,
    list_data_all,
    columns,
    loading,
    order,
    onSearch,
    list_select_sale_ids,
    getMrpBySaleOutItems
  };
}
