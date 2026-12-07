import { ref, onMounted, reactive, h } from "vue";
import { getList, saveOrUpdate } from "@/api/system";
import { message } from "@/utils/message";
import { handleTree } from "@/utils/tree";
import { addDialog } from "@/components/ReDialog";
import EditFrom from "./add.vue";
import { useDetail } from "@/utils/routerskip";
export function useInventory() {
  const loading = ref(false);
  const formRef = ref();
  const { toDetail } = useDetail();
  const onChangeTab_goods = (inventory: any) => {
    toDetail(
      // { inventoryId: inventory.id, supplierId: inventory.dcId },
      { inventoryId: inventory.id },
      "query",
      "DcGoods",
      "/supplier/dc/components/dcgoodstab",
      inventory.inventoryName + "/商品"
    );
  };
  const columns: TableColumnList = [
    {
      label: "仓库名称",
      prop: "inventoryName",
      align: "left"
    },

    {
      label: "保管员",
      prop: "linkman",
      align: "left",
      width: 180
    },
    {
      label: "电话",
      prop: "mobile",
      align: "left",
      width: 180
    },
    {
      label: "供货品类",
      prop: "count_items",
      width: 120,
      cellRenderer: ({ row }) => (
        <span class="hover:underline hover:cursor-pointer text-sky-500" onClick={() => onChangeTab_goods(row)}>
          {row.count_items}
        </span>
      )
    },
    {
      label: "操作",
      fixed: "right",
      width: 180,
      slot: "operation"
    }
  ];

  onMounted(() => {
    onSearch();
  });
  const onSearch = async () => {
    loading.value = true;
    // const { data } = await getList("/inventory/list", {type:InventoryType.PSZX});
    const { data } = await getList("/inventory/list_jgzx");
    const newData = data;
    dataList.value = handleTree(newData);
    setTimeout(() => {
      loading.value = false;
    }, 500);
  };

  const dataList = ref([]);
  return {
    columns,
    dataList,
    loading,
    onSearch,
    onChangeTab_goods
  };
}
