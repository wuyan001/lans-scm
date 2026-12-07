import { onMounted, ref } from "vue";
import { getOne, http_get, http_post } from "@/api/system";
import { useDetail } from "@/utils/routerskip";
import { message } from "@/utils/message";

export function useDetailHooks() {
  const { initToDetail, getParameter } = useDetail();
  const orderId = parseInt(getParameter.orderId as string);
  const outboundTime = ref("");
  initToDetail("query");
  const loading = ref(false);
  const order = ref({});
  const list_data = ref([]);
  const columns: TableColumnList = [
    {
      label: "序号",
      type: "index",
      width: 80,
      align: "center"
    },
    {
      label: "货品名称",
      prop: "goodsName",
      align: "left",
      minWidth: 120
    },

    {
      label: "货品规格",
      prop: "goodsSpec",
      minWidth: 120
    },
    {
      label: "货品单位",
      // prop: "goodsUnit",
      prop: "unit",
      minWidth: 80,
      align: "center"
    },
    {
      label: "出库数量",
      // prop: "count",
      prop: "orderCount",
      width: 120,
      align: "left"
    }
    // {
    //   label: "仓库",
    //   minWidth: 160,
    //   cellRenderer: ({ row, index }) => (
    //     <div>
    //       {outboundTime.value == "" ? (
    //         <el-select
    //           size="small"
    //           onChange={val => {
    //             changeInvenntory(val, row);
    //           }}
    //           v-model={row.inventoryId}
    //           placeholder="请选择">
    //           {list_inventorys.value.map(item => {
    //             return <el-option key={item.id} label={item.inventoryName} value={item.id} />;
    //           })}
    //         </el-select>
    //       ) : (
    //         <span>{row.inventoryName}</span>
    //       )}
    //     </div>
    //   )
    // }
  ];
  const list_inventorys = ref([]);
  onMounted(() => {
    onSearch();

    //获取仓库信息
    // http_get("/inventory/list_pszx").then(res => {
    //   if (res.code == 200) {
    //     list_inventorys.value = res.data as any[];
    //   }
    // });
  });
  const changeInvenntory = (val, row) => {
    const inventory = list_inventorys.value.find(inventory => inventory.id == val);
    row.inventoryName = inventory.inventoryName;
  };
  const onSearch = async () => {
    const { data } = await getOne("/pszx/chuku/getById2", { orderId: orderId });
    order.value = data;
    // outboundTime.value = data.outboundTime || "";
    list_data.value = data.list_items;
  };

  const submit = () => {
    //1.校验是否都有仓库了
    const item_err = list_data.value.find(item => !item.inventoryId);
    if (item_err) {
      return message("请选择仓库", { type: "warning" });
    }
    loading.value = true;
    http_post("/pszx/chuku/outboundOrder", order.value)
      .then(res => {
        if (res.code == 200) {
          message("保存成功", { type: "success" });
          onSearch();
        } else {
          message(res.msg, { type: "error" });
        }
      })
      .finally(() => {
        loading.value = false;
      });
  };
  return {
    order,
    list_data,
    columns,
    onSearch,
    loading,
    submit
  };
}
