import { onMounted, ref, reactive, onBeforeMount, onBeforeUnmount } from "vue";
import { getList, http_get_array_page } from "@/api/system";
import dayjs from "dayjs";
import type { PaginationProps } from "@pureadmin/table";
import { CustomerAttr } from "@/utils/Common";

export function useCustomerReportHook() {
  const list_data = ref([]);
  const currentDetailRow = ref(null);
  const detailDialogVisible = ref(false);

  // 列配置 - 序号,客户,客户类别,数量,均价,货品数量,金额
  const columns: TableColumnList = [
    {
      type: "expand",
      width: 80,
      slot: "expand",
      align: "center",
      fixed: "left"
    },
    {
      type: "index",
      label: "序号",
      width: 80,
      align: "center",
      fixed: "left"
    },
    {
      label: "客户",
      align: "left",
      width: 240,
      prop: "customerName",
      showOverflowTooltip: true,
      fixed: "left"
    },
    {
      label: "客户类别",
      align: "left",
      width: 220,
      prop: "custTypeName",
      showOverflowTooltip: true
    },
    {
      label: "品类数",
      prop: "goodsCount",
      width: 160,
      sortable: true,
      align: "center"
    },
    {
      label: "数量",
      prop: "orderCount",
      width: 160,
      sortable: true,
      align: "center"
    },
    {
      label: "金额",
      prop: "itemSum",
      width: 160,
      sortable: true,
      align: "center"
    }
  ];
  const ref_table = ref();
  const tableRef = ref();

  const pagination = reactive<PaginationProps>({
    currentPage: 1,
    pageSize: 100,
    pageSizes: [100, 150, 200, 300],
    total: 0,
    size: "small"
  });

  const loading = ref(false);
  const start_date = dayjs().add(-1, "month").format("YYYY-MM-DD");
  const end_date = dayjs().add(1, "day").format("YYYY-MM-DD");
  const form = reactive({
    date: [start_date, end_date] as [string, string],
    custName: "",
    settleCustName: "",
    custTypeName: "",
    goodsName: "",
    custAreId: null as number | null,
    custAttr: null as number | null,
    saleType: null as number | null
  });

  onMounted(() => {
    onSearch();
    loadAreaProperty();
  });
  // 客户区域数据
  const list_area_property = ref([]);
  const loadAreaProperty = async () => {
    const { data } = await getList("/customerAre/list");
    list_area_property.value = data || [];
  };
  onBeforeMount(() => {
    let dateRange =
      sessionStorage
        .getItem("dateRange4")
        ?.split(",")
        .filter(item => item && item.length > 0) || [];
    if (dateRange.length == 0) {
      form.date = [start_date, end_date] as [string, string];
    } else {
      form.date = dateRange as [string, string];
    }
  });
  onBeforeUnmount(() => {
    //存储时间
    sessionStorage.setItem("dateRange4", form.date.join(","));
  });
  const onSearch = async () => {
    loading.value = true;
    try {
      // 使用合并报表接口，数据已按客户合并
      const { data } = await http_get_array_page("/sale/report/listCustomerReport", {
        currentPage: pagination.currentPage,
        pageSize: pagination.pageSize,
        startDate: form.date[0],
        endDate: form.date[1],
        customerName: form.custName,
        settleCustomerName: form.settleCustName,
        custTypeName: form.custTypeName,
        goodsName: form.goodsName,
        custAreId: form.custAreId,
        custAttr: form.custAttr,
        saleType: form.saleType
      });
      list_data.value = data.records;
      pagination.total = data.total;
      pagination.pageSize = data.size;
    } finally {
      loading.value = false;
    }
  };

  // 显示详情
  const showDetail = (row: any) => {
    currentDetailRow.value = row;
    detailDialogVisible.value = true;
  };

  // 关闭详情
  const closeDetail = () => {
    detailDialogVisible.value = false;
    currentDetailRow.value = null;
  };
  // 客户属性选项
  const customerAttrOptions = [
    { label: "终端客户", value: CustomerAttr.ZHOGNDUAN },
    { label: "渠道客户", value: CustomerAttr.QUDAO },
    { label: "合作伙伴", value: CustomerAttr.HEZUO }
  ];
  return {
    list_data,
    columns,
    pagination,
    loading,
    form,
    onSearch,
    tableRef,
    ref_table,
    currentDetailRow,
    list_area_property,
    customerAttrOptions,
    detailDialogVisible,
    showDetail,
    closeDetail
  };
}
