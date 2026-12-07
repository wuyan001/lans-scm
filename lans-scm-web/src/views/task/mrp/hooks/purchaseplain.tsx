import { onMounted, ref } from "vue";
import { http_get_array, http_post_array } from "@/api/system";
import { message } from "@/utils/message";
export function useHooks(taskinfo: any, list_ly_count: any) {
  const list_data = ref([]);
  const loading = ref(false);
  const columns: TableColumnList = [
    // {
    //   type: "selection",
    //   width: 60,
    //   fixed: "left"
    // },
    {
      label: "序号",
      type: "index",
      width: 80,
      fixed: "left",
      align: "center"
    },
    {
      label: "物料名称",
      width: 220,
      align: "left",
      prop: "goodsName"
    },
    {
      label: "规格",
      width: 160,
      prop: "spec"
    },
    {
      label: "单位",
      prop: "unit",
      width: 120
    },
    {
      label: "需求量",
      prop: "requireCount",
      width: 120
    },
    {
      label: "采购量",
      prop: "purchaseCount",
      align: "center",
      width: 120,
      cellRenderer: ({ row }) => <el-input v-model={row.purchaseCount} size="small" placeholder="请输入采购量" />
    }
    // {
    //   label: "仓库",
    //   prop: "inventoryName",
    //   cellRenderer: ({ row }) => (
    //     <el-select v-model={row.inventoryId} size="small" placeholder="请选择仓库">
    //       {list_inentories.value.map(item => {
    //         return <el-option key={item.id} label={item.inventoryName} value={item.id} />;
    //       })}
    //     </el-select>
    //   )
    // },
    // {
    //   label: "到货日期",
    //   prop: "plainTime",
    //   cellRenderer: ({ row }) => (
    //     <el-date-picker
    //       v-model={row.plainTime}
    //       size="small"
    //       type="date"
    //       key={row.goodsId}
    //       placeholder="预期到货日期"
    //       format="YYYY-MM-DD"
    //       value-format="YYYY-MM-DD"
    //     />
    //   )
    // }
  ];
  onMounted(() => {
    onSearch();
    // onSearchInventory();
  });
  // const list_inentories = ref([]);
  // const onSearchInventory = async () => {
  //   loading.value = true;
  //   const { data } = await http_get_array("/inventory/listJgzxInventories");
  //   list_inentories.value = data;
  //   loading.value = false;
  // };

  const onSearch = () => {
    //查询数据
    loading.value = true;
    let url = "";
    if (taskinfo.ptId != -1) {
      url = "/mrp/getMrpDynamicBomItemByPtId?ptId=" + taskinfo.ptId;
    } else if (taskinfo.ptmId != -1) {
      url = "/mrp/getMrpDynamicBomItemByPtmId?ptmId=" + taskinfo.ptmId;
    }
    // http_get_array(url)
    http_post_array(url, list_ly_count.value)
      .then(res => {
        if (res.code == 200) {
          // list_data.value = res.data;
          //只要物料
          let list_bomitems = res.data.filter(item => !item.hasNodes && item.purchaseCount > 0);
          if (list_bomitems.length > 0) {
            onSearchPurchaseItems(list_bomitems);
          } else {
            list_data.value = [];
            message("没有采购需求", { type: "info" });
          }
        } else {
          message(res.msg, { type: "error" });
        }
      })
      .finally(() => {
        loading.value = false;
      });
  };
  const onSearchPurchaseItems = (list_bomitems: any) => {
    loading.value = true;
    http_post_array("/mrp/buildPurchaseItems", list_bomitems)
      .then(res => {
        if (res.code == 200) {
          list_data.value = res.data;
        } else {
          message(res.msg, { type: "error" });
        }
      })
      .finally(() => {
        loading.value = false;
      });
  };
  return {
    loading,
    list_data,
    columns,
    onSearch
  };
}
