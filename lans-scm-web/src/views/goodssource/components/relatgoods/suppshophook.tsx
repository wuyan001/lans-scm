import { onMounted, ref, nextTick, computed } from "vue";
import { getList, saveOrUpdate } from "@/api/system";
import { useDetail } from "@/utils/routerskip";
import { useMultiTagsStoreHook } from "@/store/modules/multiTags";
import { useRouter, useRoute } from "vue-router";

export function useSupplierShop() {
  const router = useRouter();
  const route = useRoute();
  const { initToDetail, getParameter } = useDetail();
  const supplierId = parseInt(getParameter.supplierId as string);
  initToDetail("query");
  const loading = ref(false);
  const list_data_bd = ref([]);
  const list_data_all = ref([]);
  const tableRef2 = ref();

  const multiTags = computed(() => {
    return useMultiTagsStoreHook()?.multiTags;
  });

  onMounted(() => {
    onSearch();
  });

  const onSearch = async () => {
    if (Number.isNaN(supplierId)) return;
    loading.value = true;
    const { data } = await getList("/supplierShops/list", { supplierId });
    list_data_bd.value = (data ?? []).filter(dept => dept.belong_supplier);
    list_data_all.value = data ?? [];
    nextTick(() => {
      const { toggleRowSelection } = tableRef2.value?.getTableRef() ?? {};
      if (!toggleRowSelection) return;
      list_data_bd.value.forEach(row => {
        toggleRowSelection(row, undefined);
      });
    });
    loading.value = false;
  };

  const closepage = () => {
    //关闭当前标签页
    let currentPath = route.path;
    useMultiTagsStoreHook().handleTags("splice", currentPath);
    router.push({
      // path: "/goodssource/home"
      path: multiTags.value[(multiTags as any).value.length - 1].path
    });
  };

  const bt_bd_shops = () => {
    loading.value = true;
    saveOrUpdate("/supplierShops/bind?supplierId=" + supplierId, list_data_bd.value)
      .then(result => {
        console.log(result);
      })
      .finally(() => {
        loading.value = false;
        closepage();
      });
  };

  return {
    loading,
    list_data_bd,
    list_data_all,
    tableRef2,
    closepage,
    bt_bd_shops
  };
}
