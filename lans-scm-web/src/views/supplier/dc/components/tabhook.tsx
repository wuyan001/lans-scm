import { ref, onMounted, computed, type Ref } from "vue";
import { http } from "@/utils/http";
import { message } from "@/utils/message";
import { useDetail } from "@/utils/routerskip";
import { getList, delById, http_get, http_post } from "@/api/system";
import Check from "@iconify-icons/ep/check";
import EditPen from "@iconify-icons/ep/edit-pen";
// import "./deep.css";
import { saveOrUpdate } from "@/api/system";

export function useInventoryItems(tableRef: Ref) {
  const formRef = ref();
  const { initToDetail, getParameter } = useDetail();
  const inventoryId = parseInt(getParameter.inventoryId as string);
  initToDetail("query");

  const selectedNum = ref(0);

  const columns: TableColumnList = [
    {
      type: "selection"
    },
    {
      label: "序号",
      type: "index"
    },
    {
      label: "商品名称",
      prop: "goods.name",
      showOverflowTooltip: true,
      align: "left",
      width: 220
    },
    {
      label: "规格",
      prop: "goods.spec",
      showOverflowTooltip: true,
      align: "left",
      width: 100
    },

    {
      label: "单位",
      prop: "goods.unit_base",
      width: 100
    },
    {
      label: "库存量",
      prop: "count",
      width: 100
    },
    {
      label: "操作",
      width: 120,
      slot: "operation",
      align: "center",
      fixed: "right"
    }
  ];
  const loading = ref(false);
  const goodsName_internal = ref("");
  const dataList = ref([]);

  const filterTableData = computed(() =>
    dataList.value.filter(item => !goodsName_internal.value || item.goods?.name.includes(goodsName_internal.value))
  );

  async function onSearch() {
    if (Number.isNaN(inventoryId)) return;
    loading.value = true;
    // const {data} = await getList("/goodsSupplier/list", {
    const { data } = await getList("/inventory/listItems", { inventoryId });
    dataList.value = data ?? [];
    loading.value = false;
  }

  onMounted(() => {
    onSearch();
  });

  const handleSelectionChange = val => {
    selectedNum.value = val.length;
    // // 重置表格高度
    tableRef.value.setAdaptive();
  };
  const delBatch = () => {
    // 返回当前选中的行
    const curSelected = tableRef.value.getTableRef().getSelectionRows();

    if (curSelected.length == 0) {
      return message("请先选择要解绑的数据", { type: "warning" });
    }

    loading.value = true;
    http_post("/inventoryItem/unbind_batch_pszx", curSelected).then(res => {
      if (res.code == 200) {
        message("解绑成功", { type: "success" });
        onSearch();
      } else {
        message(res.msg, { type: "error" });
      }
    });
  };
  return {
    columns,
    onSearch,
    loading,
    handleSelectionChange,
    filterTableData,
    delBatch,
    goodsName_internal,
    inventoryId
  };
}
