import { h, ref } from "vue";
import dayjs from "dayjs";
import { addDialog } from "@/components/ReDialog";
import SupplierSelectDialog from "./supplierselectdialog.vue";
import { message } from "@/utils/message";
import { http_get_array } from "@/api/system";
export function useHook() {
  const loading_goods_search = ref(false);
  const list_goods_items = ref([]);

  const searchGoods = async val => {
    if (val && val.length > 0) {
      loading_goods_search.value = true;
      const { data } = await http_get_array("/orderPurchase/listZbPurchaseGoodsByNameDim", { goodsName: val });
      list_goods_items.value = data;
      loading_goods_search.value = false;
    }
  };
  const selectGoods = (goodsId, index) => {
    const selectGoods = list_goods_items.value.find(item => item.id == goodsId);
    const item = list_data.value[index];
    //将属性替换
    Object.assign(item, selectGoods);

    //进行复位---价格在前面复位
    item.sum = "";
    item.order_count = "";

    //重新计算订单金额
    calOrderSum();
  };
  const selectUnit = (currUnitName, orderItem) => {
    const select_unit = orderItem.list_units.find(item => item.currUnitName == currUnitName);
    //计算单价
    var curr_ratio = select_unit.ratio / orderItem.ratio;
    var price = (orderItem.price * curr_ratio).toFixed(1);
    orderItem.price = price;
    orderItem.ratio = select_unit.ratio;
    //需要计算金额
    calItemSum(orderItem);
  };

  const calOrderSum = () => {
    //计算订单总金额
    let orderSum = 0;
    list_data.value.forEach(item => {
      if (item.id > 0 && item.price && item.order_count) {
        let itemSum = parseFloat(item.price) * parseFloat(item.order_count);
        orderSum = orderSum + itemSum;
      }
    });
    order.value.sum = orderSum.toFixed(1);
  };
  const calItemSum = row => {
    //计算金额
    if (row.price && row.order_count) {
      row.sum = (parseFloat(row.price) * parseFloat(row.order_count)).toFixed(1);
      calOrderSum();
    }
  };
  const columns: TableColumnList = [
    {
      label: "序号",
      type: "index",
      width: 80,
      align: "center"
    },
    {
      label: "货品名称",
      prop: "name",
      width: 320,
      cellRenderer: ({ row, index }) => (
        <div>
          <el-select
            v-model={row.name}
            size="small"
            loading={loading_goods_search.value}
            placeholder=""
            clearable
            filterable
            remote
            remote-method={searchGoods}
            onChange={val => selectGoods(val, index)}>
            {list_goods_items.value.map(item => {
              return <el-option key={item.id} label={item.name} value={item.id} />;
            })}
          </el-select>
        </div>
      )
    },

    {
      label: "规格",
      width: 120,
      prop: "spec"
    },
    {
      label: "订货单位",
      width: 120,
      prop: "unit_base",
      cellRenderer: ({ row }) => (
        <div>
          {row.multiUnit ? (
            <>
              <el-select v-model={row.unit_base} size="small" onChange={val => selectUnit(val, row)}>
                {row.list_units.map(item => {
                  return <el-option key={item.unitId} label={item.currUnitName} value={item.currUnitName} />;
                })}
              </el-select>
            </>
          ) : (
            // <span>{row.unit}</span>
            <span>{row.unit_base || row.unit}</span>
          )}
        </div>
      )
    },
    {
      label: "单价",
      width: 120,
      prop: "price",
      cellRenderer: ({ row }) => (
        <div>
          <el-input
            type="number"
            onBlur={() => {
              calItemSum(row);
            }}
            v-model={row.price}
            size="small"
            placeholder=""
            clearable
          />
        </div>
      )
    },
    {
      label: "采购数量",
      width: 120,
      prop: "order_count",
      cellRenderer: ({ row }) => (
        <div>
          <el-input
            type="number"
            onBlur={() => {
              calItemSum(row);
            }}
            v-model={row.order_count}
            size="small"
            placeholder=""
            clearable
          />
        </div>
      )
    },
    {
      label: "金额",
      width: 120,
      prop: "sum"
    },
    {
      label: "操作",
      width: 120,
      slot: "operation"
    }
  ];
  const loading = ref(false);
  const list_data = ref([]);
  const time = dayjs().format("YYYYMMDDHHmmss");
  const date = dayjs().format("YYYY-MM-DD HH:mm:ss");
  const ref_customer_dialog = ref();
  const order = ref({
    code: "CGDD" + time,
    createTime: date
  });
  const openSupplierDialog = () => {
    addDialog({
      title: "供应商选择",
      width: "60vw",
      draggable: true,
      fullscreenIcon: true,
      closeOnClickModal: false,
      contentRenderer: () => h(SupplierSelectDialog, { ref: ref_customer_dialog }),
      beforeSure: done => {
        let select_supplier = ref_customer_dialog.value.selectSupplier;
        console.log(select_supplier);
        order.value.supplierName = select_supplier.supplierName;
        order.value.supplierId = select_supplier.id;
        order.value.linkphone = select_supplier.mobile;
        order.value.linkman = select_supplier.linkman;
        done();
      }
    });
  };
  return {
    columns,
    loading,
    list_data,
    openSupplierDialog,
    order
  };
}
