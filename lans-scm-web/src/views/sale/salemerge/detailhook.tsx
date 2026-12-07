import { onMounted, ref } from "vue";
import { useDetail } from "@/utils/routerskip";
import { http_get_array } from "@/api/system";

export function useCollectDetail() {
  const { initToDetail, getParameter } = useDetail();
  const plainTime = getParameter.plainTime;
  const goodsId = getParameter.goodsId;
  initToDetail("params");
  const loading = ref(false);
  const bean = ref<any>({});
  const list_data = ref([]);
  const columns: TableColumnList = [
    {
      type: "index",
      label: "序号"
    },
    {
      label: "门店名称",
      prop: "mdName",
      width: 200
    },
    {
      label: "订货量",
      prop: "orderCount",
      width: 200
    },
    {
      label: "门店联系人",
      prop: "mdLinkman",
      width: 200
    },
    {
      label: "门店联系电话",
      prop: "mdLinMobile",
      width: 200
    }
  ];

  onMounted(() => {
    onSearch();
  });
  const onSearch = async () => {
    loading.value = true;
    const { data } = await http_get_array("/psmd/sg/getCollectItem", {
      plainTime: plainTime,
      goodsId: goodsId
    });
    list_data.value = data;
    bean.value = data[0];
    loading.value = false;
  };
  return { loading, list_data, bean, onSearch, columns };
}
