import { computed, onMounted, reactive, ref } from "vue";
import dayjs from "dayjs";
import { http_get_array, http_get_array_page, http_post } from "@/api/system";
import { OrderItemState, OrderState, OrderType, goodsSource, SupplierType } from "@/utils/Common";
import { PaginationProps } from "@pureadmin/table";
import { message } from "@/utils/message";
import Check from "@iconify-icons/ep/check";
import EditPen from "@iconify-icons/ep/edit-pen";
import { useDetail } from "@/utils/routerskip";

export function useCollectList() {
  const { getParameter, initToDetail } = useDetail();
  const saleorderIds = getParameter.saleorderIds;
  initToDetail("params");

  const tomorrow = dayjs().add(1, "day").format("YYYY-MM-DD");
  const today = dayjs().format("YYYY-MM-DD");
  const loading = ref(false);
  const plainTime = ref(tomorrow);

  const list_zb_suppliers = ref([]);
  const list_data = ref([]);
  const goodsName_internal = ref();
  const filterTableData = computed(() =>
    list_data.value.filter(item => !goodsName_internal.value || item.goodsName.includes(goodsName_internal.value))
  );
  const editMap = ref({});
  const activeIndex = ref(-1);
  //计算属性,返回一个函数
  const editing = computed(() => {
    return index => {
      return editMap.value[index]?.editing;
    };
  });
  const iconClass = computed(() => {
    return (index, other = false) => {
      return [
        "cursor-pointer",
        "ml-2",
        "transition",
        "delay-100",
        other ? ["hover:scale-110", "hover:text-red-500"] : editing.value(index) && ["scale-150", "text-red-500"]
      ];
    };
  });
  function onMouseleave(index, row) {
    if (row.state == OrderState.INIT) {
      editing.value[index] ? (activeIndex.value = index) : (activeIndex.value = -1);
    }
  }
  function onMouseenter(index, row) {
    if (row.state == OrderState.INIT) {
      activeIndex.value = index;
    }
  }
  function onEdit(row, index) {
    editMap.value[index] = Object.assign({ ...row, editing: true });
  }

  const enterPrice = (e, row, index) => {
    if (e.keyCode == 13) {
      updatePrice(row, index);
    }
  };
  const updatePrice = (row, index) => {
    http_post("/psmd/sg/updatePrice", row)
      .then(res => {
        if (res.code == 200) {
          editMap.value[index].editing = false;
          message("价格更新成功", { type: "success" });
          //手动计算一下金额
          // row.sum = (row.goodsPrice * row.orderCount).toFixed(1)
          // calOrderSum()
        } else {
          message(res.msg, { type: "error" });
        }
      })
      .catch(error => {
        message(error);
      });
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
      label: "订货数量",
      prop: "orderCount",
      width: 120
    },
    {
      label: "订货门店",
      prop: "mdCount",
      width: 120
    },
    // {
    //   label: "订货单价",
    //   prop: "goodsPrice",
    //   cellRenderer: ({row}) => (
    //     <div>
    //       {!canEdit.value ? (
    //         <span>{row.goodsPrice}</span>
    //       ) : (
    //         <el-input type="number" onBlur={() => {
    //           calItemSum(row)
    //         }} v-model={row.goodsPrice} size="small" placeholder="请输入价格" clearable/>
    //       )}
    //
    //     </div>
    //   ),
    // },
    {
      label: "采购单价",
      prop: "goodsPrice",
      cellRenderer: ({ row, index }) => (
        <div
          class="flex-bc w-full h-[32px]"
          // onMouseenter={() => (activeIndex.value = index)}
          onMouseenter={() => onMouseenter(index, row)}
          onMouseleave={() => onMouseleave(index, row)}>
          {!editing.value(index) ? (
            <p>{row.goodsPrice2}</p>
          ) : (
            <>
              <el-input v-model={row.goodsPrice2} type="number" min="0.1" onKeypress={e => enterPrice(e, row, index)} />
              <iconify-icon-offline
                icon={Check}
                class={iconClass.value(index)}
                onClick={() => updatePrice(row, index)}
              />
            </>
          )}
          <iconify-icon-offline
            v-show={activeIndex.value === index && !editing.value(index)}
            icon={EditPen}
            class={iconClass.value(index, true)}
            onClick={() => onEdit(row, index)}
          />
        </div>
      )
    },
    // {
    //   label: "订货金额",
    //   width: 120,
    //   prop: "sum",
    // },

    {
      label: "供应商",
      align: "left",
      cellRenderer: ({ row }) => (
        <div>
          {row.goodsSource == goodsSource.DIRECT ||
          row.state == OrderItemState.WEIGHTDJ ||
          row.state == OrderItemState.WEIGHTBACKDJ ? (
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
                {list_zb_suppliers.value.map(item => {
                  return <el-option key={item.id} size="small" label={item.supplierName} value={item.supplierName} />;
                })}
              </el-select>
            </>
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

  onMounted(async () => {
    // onSearch()
    loading.value = true;
    const [result_list_data, result_suppliers] = await Promise.all([
      http_get_array("/psmd/sg/listCollectGoods", { plainTime: plainTime.value }),
      http_get_array("/supplier/listSuppliersByType", { type: SupplierType.ZB })
    ]);
    list_data.value = result_list_data.data;
    list_zb_suppliers.value = result_suppliers.data;
    loading.value = false;
  });
  const calItemSum = row => {};
  const selectSupplier = (supplierName, row) => {
    const select_supplier = list_zb_suppliers.value.find(item => item.supplierName == supplierName);
    row.supplierId2 = select_supplier.id;
    http_post("/psmd/sg/changeSupplier", row).then(res => {
      if (res.code == 200) {
        row.supplierName = select_supplier.supplierName;
        row.goodsPrice2 = res.data;
        console.log(row);
        message("修改成功", { type: "success" });
      }
    });
  };
  const onSearch = async () => {
    loading.value = true;
    const { data } = await http_get_array("/psmd/sg/listCollectGoods", {
      plainTime: plainTime.value
    });
    list_data.value = data;
    loading.value = false;
  };
  const queryToday = () => {
    plainTime.value = today;
    onSearch();
  };

  return { columns, plainTime, loading, filterTableData, onSearch, queryToday, goodsName_internal };
}
