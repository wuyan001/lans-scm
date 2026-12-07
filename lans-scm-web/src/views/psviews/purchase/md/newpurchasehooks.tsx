import { h, onBeforeMount, onBeforeUnmount, onMounted, ref } from "vue";
import { http_get, http_get_array, http_get_array_page, http_post_array } from "@/api/system";
import { useDetail } from "@/utils/routerskip";
import dayjs from "dayjs";
import { addDialog } from "@/components/ReDialog";
import { message } from "@/utils/message";
import OrderPurchaseDialog from "./purchaserequestdialog.vue";
import { SupplierType } from "@/utils/Common";

export function useHook() {
  const list_data = ref([]);
  const { getParameter, initToDetail } = useDetail();
  const orderIds = getParameter.orderIds;
  initToDetail("params");
  const calItemSum = row => {
    //计算金额
    if (row.price && row.purchaseCount) {
      row.sum = (parseFloat(row.price) * parseFloat(row.purchaseCount)).toFixed(2);
      // calOrderSum();
    }
  };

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
      width: 80,
      align: "center",
      fixed: "left"
    },

    {
      label: "货品名称",
      width: 140,
      prop: "goodsName"
    },
    {
      label: "货品规格",
      width: 100,
      prop: "spec"
    },
    {
      label: "货品单位",
      align: "left",
      width: 90,

      prop: "unit"
    },
    {
      label: "采购数量",
      width: 90,

      prop: "purchaseCount"
    },
    {
      label: "采购价格",
      prop: "price",
      width: 160,
      cellRenderer: ({ row }) => (
        <div>
          <el-input
            type="number"
            // style={"width:120px"}
            onBlur={() => {
              calItemSum(row);
            }}
            v-model={row.price}
            size="small"
            placeholder=""
          />
        </div>
      )
    },
    {
      label: "采购金额",
      width: 120,
      prop: "sum"
    },
    {
      label: "供应商名称",
      prop: "supplierName",
      width: 260,
      cellRenderer: ({ row }) => (
        <div>
          <el-select
            v-model={row.supplierId}
            size="small"
            placeholder="请选择供应商"
            clearable
            filterable
            onChange={val => changeSupplier(val, row)}>
            {list_zb_suppliers.value.map(item => {
              return <el-option key={item.id} label={item.supplierName} value={item.id} />;
            })}
          </el-select>
        </div>
      )
    }
  ];

  const loading = ref(false);

  onMounted(() => {
    onSearch();
    //获取所有的总部供应商---用于动态匹配
    onSearchZbSupplier();
  });
  const onSearch = async () => {
    loading.value = true;
    const { data } = await http_get_array("/sg/getItemsByOrderIds", { orderIds: orderIds });
    list_data.value = data;
    loading.value = false;
  };
  const list_zb_suppliers = ref([]);
  const onSearchZbSupplier = async () => {
    const { data } = await http_get_array("/supplier/listSuppliersByType", {
      type: SupplierType.ZB
    });
    list_zb_suppliers.value = data;
  };
  const changeSupplier = (val, row) => {
    const select_supplier = list_zb_suppliers.value.find(item => item.id == val);
    row.supplierName = select_supplier.supplierName;
    row.mobile = select_supplier.mobile;
  };

  return {
    list_data,
    columns,
    loading,
    onSearch
  };
}
