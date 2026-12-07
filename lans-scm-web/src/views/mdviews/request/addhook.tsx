import { onMounted, ref } from "vue";
import { http_get, http_get_array, http_post } from "@/api/system";
import { useDetail } from "@/utils/routerskip";
import dayjs from "dayjs";
import { useUserStore } from "@/store/modules/user";
import { OrderState, OrderType } from "@/utils/Common";
import { addDialog } from "@/components/ReDialog/index";
import { message } from "@/utils/message";

export function useAdd() {
  const { initToDetail, getParameter, router } = useDetail();
  initToDetail("params");
  const orderId = getParameter.orderId || 0;
  const loading = ref(false);
  const order = ref<any>({ list_items: [] });
  const list_goods_items = ref([]);
  const loading_goods_search = ref(false);
  const list_md_suppliers = ref([]);
  const userStore = useUserStore();
  const plainTime = ref(dayjs().add(1, "day").format("YYYY-MM-DD"));
  onMounted(() => {
    onSearch();
  });
  const canEdit = ref(false);

  const onSearch = async () => {
    if (orderId != 0) {
      loading.value = true;
      const { data } = await http_get("/requestOrder/getOrderById?orderId=" + orderId);
      order.value = data;
      canEdit.value = order.value.state == OrderState.INIT; //初始状态可编辑---没有生成验收单时,可编辑
      plainTime.value = order.value.plainTime.split(" ")[0];

      loading.value = false;
    } else {
      canEdit.value = true;
      order.value.linkman = userStore.username;

      // order.value.state = OrderState.INIT
      // order.value.type = OrderType.DK

      order.value.createTime = dayjs().format("YYYY-MM-DD HH:mm:ss");

      let orderCode = "DHP" + dayjs().format("YYYYMMDDHHmmss");
      order.value.code = orderCode;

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
      width: 200,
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
                  return <el-option key={item.goodsId} label={item.goodsName} value={item.goodsName} />;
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
      label: "订货金额",
      width: 120,
      prop: "sum",
      sortable: true
    },
    {
      label: "订货单位",
      width: 120,
      prop: "unit",
      align: "left",
      cellRenderer: ({ row }) => (
        <div>
          {!canEdit.value ? (
            <span>{row.unit}</span>
          ) : (
            <div>
              {row.multiUnit ? (
                <>
                  <el-select v-model={row.unit} size="small" onChange={val => selectUnit(val, row)}>
                    {row.list_units.map(item => {
                      return <el-option key={item.unitId} label={item.currUnitName} value={item.currUnitName} />;
                    })}
                  </el-select>
                </>
              ) : (
                <span>{row.unit}</span>
              )}
            </div>
          )}
        </div>
      )
    },
    // {
    //   label: "称重单位",
    //   width: 120,
    //   formatter: (row: any) => {
    //     return row.unitWeight || row.unit;
    //   }
    // },
    {
      label: "订货数量",
      sortable: true,
      width: 120,
      prop: "orderCount",
      cellRenderer: ({ row }) => (
        <div>
          {!canEdit.value ? (
            <span>{row.orderCount}</span>
          ) : (
            <el-input
              onBlur={() => {
                calItemSum(row);
              }}
              type="number"
              v-model={row.orderCount}
              size="small"
              placeholder="请输入订货数量"
              clearable
            />
          )}
        </div>
      )
    },
    {
      label: "价格",
      prop: "goodsPrice",
      width: 120,

      cellRenderer: ({ row }) => (
        <div>
          {!canEdit.value ? (
            <span>{row.goodsPrice}</span>
          ) : (
            <el-input
              type="number"
              onBlur={() => {
                calItemSum(row);
              }}
              v-model={row.goodsPrice}
              size="small"
              placeholder="请输入价格"
              clearable
            />
          )}
        </div>
      )
    },
    {
      label: "供应商",
      align: "left",
      width: 180,
      showOverflowTooltip: true,
      cellRenderer: ({ row }) => (
        <div>
          {!canEdit.value ? (
            <span>{row.supplierName}</span>
          ) : (
            <>
              <el-select
                v-model={row.supplierName}
                size="small"
                placeholder="请选择供应商"
                clearable
                filterable
                remote
                onChange={val => selectSupplier(val, row)}>
                {list_md_suppliers.value.map(item => {
                  return <el-option key={item.id} label={item.supplierName} value={item.supplierName} />;
                })}
              </el-select>
            </>
          )}
        </div>
      )
    },
    {
      // label: "操作",
      width: 120,
      slot: "operation",
      headerSlot: "header"
    }
  ];
  const onAdd = () => {
    order.value.list_items.push({ supplierId: "" });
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
    if (row.goodsPrice && row.orderCount) {
      row.sum = (parseFloat(row.goodsPrice) * parseFloat(row.orderCount)).toFixed(1);
      calOrderSum();
    }
  };
  const calOrderSum = () => {
    //计算订单总金额
    let orderSum = 0;
    order.value.list_items.forEach(item => {
      if (item.goodsId > 0 && item.goodsPrice && item.orderCount) {
        let itemSum = parseFloat(item.goodsPrice) * parseFloat(item.orderCount);
        orderSum = orderSum + itemSum;
      }
    });
    order.value.sum = orderSum.toFixed(1);
  };
  const searchGoods = async val => {
    if (val && val.length > 0) {
      loading_goods_search.value = true;
      const { data } = await http_get_array("/goods/listOrderItemBygoodsNameDimWithSupplier", { goodsName: val });
      list_goods_items.value = data;
      loading_goods_search.value = false;
    }
  };
  const selectUnit = (currUnitName, orderItem) => {
    const select_unit = orderItem.list_units.find(item => item.currUnitName == currUnitName);
    //计算单价
    var curr_ratio = select_unit.ratio / orderItem.ratio;
    var price = (orderItem.goodsPrice * curr_ratio).toFixed(1);
    orderItem.goodsPrice = price;
    orderItem.ratio = select_unit.ratio;
    //需要计算金额
    calItemSum(orderItem);
  };
  const selectGoods = (goodsName, orderItem) => {
    const item = list_goods_items.value.find(item => item.goodsName == goodsName);

    if (item.supplierId == 0) item.supplierId = "";
    //将属性替换
    Object.assign(orderItem, item);

    //进行复位---价格在前面复位
    orderItem.sum = "";
    orderItem.orderCount = "";

    //重新计算订单金额
    calOrderSum();
  };

  const selectSupplier = (supplierName, orderItem) => {
    const supplier = list_md_suppliers.value.find(item => item.supplierName == supplierName);
    orderItem.supplierId = supplier.id;
  };
  const submitOrder = () => {
    //1.校验数据---必须得有货品---有订货数量---这两个必须得有
    let list_items = order.value.list_items;
    //1.将符合条件的货品提取出来
    let list_result = list_items.filter(item => item.goodsId > 0 && item.orderCount > 0);

    let error_count = list_items.length - list_result.length;

    if (list_result.length == 0) return message("请设置数据(货品与订货量是必填项)", { type: "warning" });

    let content = "";
    if (error_count == 0) {
      content = `一共${list_result.length}条数据,确定提交吗？`;
    } else {
      content = `一共${list_items.length}条数据,${list_result.length}条数据合法,${error_count}条数据不合法,确定提交吗？`;
    }

    addDialog({
      title: "提示",
      contentRenderer: () => <p>{content}</p>,
      closeCallBack: ({ options, index, args }) => {
        if (args?.command === "sure") {
          order.value.list_items = list_result;
          order.value.count = list_result.length;
          order.value.plainTime = plainTime.value + " 09:00:00";

          http_post("/requestOrder/saveOrUpdateOrder", order.value).then(res => {
            if (res.code == 200) {
              //返回特定页面
              router.push({
                path: "/views/mdviews/request/list"
              });
              message("提交成功", { type: "success" });
            }
          });
        }
      }
    });
  };
  return { loading, order, columns, onSearch, onAdd, onDel, submitOrder, canEdit, plainTime };
}
