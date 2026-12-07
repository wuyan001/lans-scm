import { onMounted, ref } from "vue";
import { useUserStore } from "@/store/modules/user";
import { useDetail } from "@/utils/routerskip";
import { http_get_array, http_post } from "@/api/system";
import { message } from "@/utils/message";
import { addDialog } from "@/components/ReDialog/index";

export function useChuKuDetailHook() {
  const loading = ref(false);
  const list_data = ref([]);
  const order = ref<any>({});
  const { initToDetail, getParameter } = useDetail();
  initToDetail("params");
  const orderId = getParameter.orderId || 0;
  const shipped = getParameter.shipped == "true";
  const columns: TableColumnList = [
    {
      type: "index",
      label: "序号"
    },
    {
      label: "货品名称",
      prop: "goodsName",
      align: "left",
      width: 200
    },

    {
      label: "规格",
      width: 120,
      prop: "goodsSpec"
    },

    {
      label: "订货单位",
      width: 120,
      prop: "unit"
    },
    {
      label: "称重单位",
      width: 120,
      formatter: (row: any) => {
        return row.weightUnit || row.unit;
      }
    },
    {
      label: "订货价格",
      prop: "goodsPrice"
    },
    {
      label: "订货数量",
      prop: "orderCount"
    },
    {
      label: "分拣量",
      width: 120,
      prop: "itemFj.fjCount"
    },

    {
      label: "库存量",
      align: "left",
      prop: "inventoryItems.count",
      hide: shipped
    },
    {
      label: "结余量",
      align: "left",
      prop: "itemChuku.tempStoreCount",
      hide: !shipped
    }
  ];

  onMounted(() => {
    onSearch();
  });
  const onSearch = async () => {
    loading.value = true;
    const { data } = await http_get_array("/psview/chuku/getByYsOrderId", { ysOrderId: orderId });
    order.value = data;
    loading.value = false;
  };
  const submitOrder = () => {
    //查看是否有未分拣的

    const list_unFj = order.value.list_items.filter(item => !item.itemFj || !item.itemFj.fjCount);
    if (list_unFj.length > 0) {
      //弹窗确认
      addDialog({
        title: "提示",
        contentRenderer: () => <span>有货品未完成分拣，是否以订货量完成出库?</span>,
        closeCallBack: ({ options, index, args }) => {
          if (args?.command === "sure") {
            list_unFj.forEach(item => {
              item.itemFj = {
                fjCount: item.orderCount * item.ratio
              };
            });
            stockout();
          }
        }
      });
    } else {
      stockout();
    }
    //提交出库单---进行库存扣减----必须有分拣量-----库存量需要大于分拣量
    //  let canchuku = true
    //  order.value.list_items.forEach(item => {
    //    if (!item.itemFj ||  !item.itemFj.fjCount){
    //      canchuku = false
    //      message(item.goodsName+"未完成分拣，不能出库", {type: "error"})
    //    }else if (item.inventoryItems == null){
    //      canchuku = false
    //      message(item.goodsName+"库存中不存在此货品", {type: "error"})
    //    }else if (parseFloat(item.itemFj.fjCount) > parseFloat(item.inventoryItems.count)){
    //      message(item.goodsName+"分拣量不能大于库存量", {type: "error"})
    //      canchuku = false
    //    }
    // })
    //
    // if (canchuku){
    //   http_post("/psview/chuku/saveMdYsChuKuOrder", order.value).then(res =>{
    //     if (res.code == 200){
    //       message("出库成功", {type: "success"})
    //       onSearch()
    //     }else{
    //       message(res.msg, {type: "error"})
    //     }
    //   })
    // }
  };
  const stockout = () => {
    http_post("/psview/chuku/saveMdYsChuKuOrder", order.value).then(res => {
      if (res.code == 200) {
        message("出库成功", { type: "success" });
        onSearch();
      } else {
        message(res.msg, { type: "error" });
      }
    });
  };

  return { loading, order, columns, onSearch, submitOrder };
}
