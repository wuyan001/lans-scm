import { onMounted, ref } from "vue";
import { http_get_array } from "@/api/system";
import { handleTree } from "@/utils/tree";

export function useList() {
  const loading = ref(false);
  const list_data = ref([]);
  const list_orgs = ref([]);
  const currOrgId = ref();

  const pageOrg = val => {
    onSearchDept();
  };

  onMounted(() => {
    onSearchEnterprise();
  });
  const onSearchEnterprise = async () => {
    loading.value = true;
    const { data } = await http_get_array("/enterprise/list");
    list_orgs.value = data;
    if (list_orgs.value.length > 0) {
      currOrgId.value = list_orgs.value[0].id;
      onSearchDept();
    }
  };

  const onSearchDept = async () => {
    loading.value = true;
    const { data } = await http_get_array("/dept/listGlobalDeptByDeptId", { enterpriseId: currOrgId.value });
    list_data.value = handleTree(data);
    loading.value = false;
  };

  const columns: TableColumnList = [
    {
      label: "名称",
      prop: "deptName",
      minWidth: 180,
      showOverflowTooltip: true,
      align: "left"
    },
    {
      label: "ID",
      prop: "id",
      minWidth: 100
    }
  ];
  return {
    loading,
    list_data,
    list_orgs,
    currOrgId,
    columns,
    pageOrg
  };
}
