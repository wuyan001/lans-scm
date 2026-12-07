import { computed, onMounted, ref, h } from "vue";
import { getList, getOne, http_get_array, http_post } from "@/api/system";
import { message } from "@/utils/message";

export function useList() {
  const columns: TableColumnList = [
    {
      label: "序号",
      type: "index"
    },
    {
      label: "商品名称",
      prop: "name",
      align: "left",
      minWidth: 140
    },
    {
      label: "规格",
      prop: "spec",
      align: "left",
      minWidth: 100
    },

    {
      label: "单位",
      prop: "unit_base",
      minWidth: 40
    },
    {
      label: "属性",
      formatter: row => {
        return row.daycareCus ? "新增" : "系统";
      }
    },
    {
      label: "日配",
      width: 140,
      cellRenderer: ({ row }) => (
        <el-switch
          v-model={row.daycare}
          active-color="#13ce66"
          inactive-color="#ff4949"
          size="small"
          active-value={true}
          inactive-value={false}
          onChange={val => {
            changeDayCare(val, row);
          }}
        />
      )
    }
  ];
  const loading = ref(false);
  const goodsName_internal = ref("");
  const dataList = ref([]);
  const filterTableData = computed(() =>
    dataList.value.filter(item => !goodsName_internal.value || item.name.includes(goodsName_internal.value))
  );

  async function onSearch() {
    loading.value = true;
    const { data } = await getList("/mdview/goodsdaycare/listByMd");
    dataList.value = data;
    loading.value = false;
  }

  onMounted(() => {
    onSearch();
  });
  const changeDayCare = (val, goods) => {
    http_post("/mdview/goodsdaycare/changeDayCare?isDaycare=" + val, goods).then(res => {
      if (res.code == 200) {
        // const index =  dataList.value.findIndex(item=>item.id==goods.id)
        //  dataList.value.splice(index,1)
        message("更新成功" + goods.name, { type: "success" });
      }
    });
  };

  const list_search_goods = ref([]);
  const searchLoading = ref(false);
  const searchGoods = async (goodsName: string) => {
    list_search_goods.value = [];
    if (goodsName.trim() === "") return;
    searchLoading.value = true;
    const { data } = await http_get_array("/goods/listBygoodsNameDim", {
      goodsName
    });
    list_search_goods.value = data;
    searchLoading.value = false;
  };

  return {
    columns,
    onSearch,
    loading,
    list_search_goods,
    searchLoading,
    searchGoods,
    filterTableData,
    goodsName_internal
  };
}
