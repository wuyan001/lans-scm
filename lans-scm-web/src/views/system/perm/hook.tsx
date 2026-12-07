import { handleTree } from "@/utils/tree";
import { onMounted, ref } from "vue";
import { getList } from "@/api/system";
export function usePermissons() {
  const dataList = ref([]);

  const loading = ref(false);
  const columns: TableColumnList = [
    {
      label: "权限名称",
      prop: "name",
      minWidth: 180,
      showOverflowTooltip: true,
      align: "left"
    },
    {
      label: "标识",
      prop: "tag",
      minWidth: 100
    },
    {
      label: "备注",
      minWidth: 200,
      prop: "remark"
    }
  ];

  onMounted(() => {
    onSearch();
  });

  async function onSearch() {
    loading.value = true;
    const { data } = await getList("/perm/list");
    const newData = data;
    dataList.value = handleTree(newData);
    loading.value = false;
  }

  return { columns, loading, dataList, onSearch };
}
