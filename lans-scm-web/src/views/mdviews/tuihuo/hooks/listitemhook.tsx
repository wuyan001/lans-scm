import { onMounted, ref } from "vue";
import { http_get, http_get_array, http_post } from "@/api/system";
import { useDetail } from "@/utils/routerskip";
import dayjs from "dayjs";
import { OrderState, OrderType } from "@/utils/Common";
import { addDialog } from "@/components/ReDialog/index";
import { message } from "@/utils/message";
import { useUserStore } from "@/store/modules/user";

export function useAdd() {
  const { initToDetail, getParameter, router } = useDetail();
  initToDetail("params");
  const orderId = getParameter.orderId || 0;
  const userStore = useUserStore();
  const loading = ref(false);
  const order = ref<any>({ list_items: [] });

  const list_goods_items = ref([]);
  const loading_goods_search = ref(false);
  const list_md_suppliers = ref([]);
  onMounted(() => {
    onSearch();
  });
  const canEdit = ref(false);

  const onSearch = async () => {
    if (orderId != 0) {
      loading.value = true;
      const { data } = await http_get("/mdview/tuihuo/getById?orderId=" + orderId);
      order.value = data;
      canEdit.value = false;

      loading.value = false;
    } else {
      canEdit.value = true;
      order.value.createTime = dayjs().format("YYYY-MM-DD HH:mm:ss");
      let orderCode = "TH" + dayjs().format("YYYYMMDDHHmmss");
      order.value.code = orderCode;
      order.value.uid = userStore.uid;
      order.value.userName = userStore.username;
      order.value.sum = "0.0";
      onAdd();
    }
    if (canEdit.value) {
      //查询门店下的供应商
      onSearchMdSupplier();
    }
  };
  const onSearchMdSupplier = async () => {
    const { data } = await http_get_array("/supplier/listMdSuppliersWithPszx");
    list_md_suppliers.value = data;
  };
  const columns: TableColumnList = [
    {
      type: "index",
      label: "序号"
    },
    {
      label: "货品名称",
      prop: "goodsName",
      align: "left",
      width: 320,
      cellRenderer: ({ row }) => (
        <div>
          {!canEdit.value ? (
            <span>{row.goodsName}</span>
          ) : (
            <>
              <el-select
                v-model={row.goodsName}
                size="small"
                loading={loading_goods_search.value}
                placeholder="请选择货品"
                clearable
                filterable
                remote
                remote-method={searchGoods}
                onChange={val => selectGoods(val, row)}>
                {list_goods_items.value.map(item => {
                  return <el-option key={item.id} label={item.goodsName} value={item.goodsName} />;
                })}
              </el-select>
            </>
          )}
        </div>
      )
    },

    {
      label: "规格",
      width: 120,
      prop: "goodsSpec"
    },
    {
      label: "金额",
      width: 120,
      prop: "sum"
    },
    {
      label: "单位",
      width: 120,
      prop: "goodsUnit"
    },

    {
      label: "数量",
      prop: "count",
      width: 130,
      cellRenderer: ({ row }) => (
        <div>
          {!canEdit.value ? (
            <span>{row.count}</span>
          ) : (
            <el-input-number
              onBlur={() => {
                calItemSum(row);
              }}
              max={row.maxCount}
              v-model={row.count}
              controls-position="right"
              size="small"
              placeholder="请输入退货数量"
              clearable
            />
          )}
        </div>
      )
    },
    {
      label: "价格",
      prop: "price",
      width: 120,

      cellRenderer: ({ row }) => (
        <div>
          {!canEdit.value ? (
            <span>{row.price}</span>
          ) : (
            <el-input
              type="number"
              onBlur={() => {
                calItemSum(row);
              }}
              v-model={row.price}
              size="small"
              placeholder="请输入价格"
              clearable
            />
          )}
        </div>
      )
    },
    {
      label: "操作",
      width: 120,
      slot: "operation"
    }
  ];
  const onAdd = () => {
    order.value.list_items.push({});
    order.value.count = order.value.list_items.length;
  };
  const onDel = row => {
    const index = order.value.list_items.indexOf(row);
    if (index !== -1) order.value.list_items.splice(index, 1);
    order.value.count = order.value.list_items.length;
    calOrderSum();
  };
  const calItemSum = row => {
    //计算金额
    if (row.price && row.count) {
      row.sum = (parseFloat(row.price) * parseFloat(row.count)).toFixed(1);
      calOrderSum();
    }
  };
  const calOrderSum = () => {
    //计算订单总金额
    let orderSum = 0;
    order.value.list_items.forEach(item => {
      if (item.goodsId > 0 && item.price && item.count) {
        let itemSum = parseFloat(item.price) * parseFloat(item.count);
        orderSum = orderSum + itemSum;
      }
    });
    order.value.sum = orderSum.toFixed(1);
  };
  const searchGoods = async val => {
    if (val && val.length > 0) {
      loading_goods_search.value = true;
      const { data } = await http_get_array("/goods/listInventoryItemsBygoodsNameDim", { goodsName: val });
      list_goods_items.value = data;
      loading_goods_search.value = false;
    }
  };
  const selectGoods = (goodsName, orderItem) => {
    const inventoryItem = list_goods_items.value.find(item => item.goodsName == goodsName);
    //将属性替换
    orderItem.goodsId = inventoryItem.goodsId;
    orderItem.goodsName = inventoryItem.goodsName;
    orderItem.goodsSpec = inventoryItem.goodsSpec;
    orderItem.goodsUnit = inventoryItem.goodsUnit;
    orderItem.maxCount = inventoryItem.count;
    //进行复位---价格在前面复位
    orderItem.sum = "";
    orderItem.count = "";

    //重新计算订单金额
    calOrderSum();
  };

  const submitOrder = () => {
    if (order.value.supplierId == null) {
      return message("请选择退货供应商", { type: "warning" });
    }

    //1.校验数据---必须得有货品---有订货数量---这两个必须得有
    let list_items = order.value.list_items;
    //1.将符合条件的货品提取出来
    let list_result = list_items.filter(item => item.goodsId > 0 && item.count > 0);
    if (list_result.length == 0) return message("请添加退货货品", { type: "warning" });

    let error_count = list_items.length - list_result.length;
    let content = "";
    if (error_count == 0) {
      content = `一共${list_result.length}条数据,确定提交吗？`;
    } else {
      content = `一共${list_items.length}条数据,${list_result.length}条数据合法,${error_count}条数据不合法,确定提交吗？`;
    }
    // router.push({
    //   path:"/mdviews/tuihuo/list",
    // })

    addDialog({
      title: "提示",
      contentRenderer: () => <p>{content}</p>,
      closeCallBack: ({ options, index, args }) => {
        if (args?.command === "sure") {
          order.value.list_items = list_result;
          order.value.count = list_result.length;
          http_post("/mdview/tuihuo/saveOrUpdate", order.value).then(res => {
            if (res.code == 200) {
              //返回特定页面
              router.push({
                path: "/mdviews/tuihuo/list"
              });
              message("提交成功", { type: "success" });
            }
          });
        }
      }
    });
  };
  return { loading, order, columns, onSearch, onAdd, onDel, submitOrder, canEdit, list_md_suppliers };
}
