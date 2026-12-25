import { onMounted, ref, reactive, onUnmounted } from "vue";
import { http_get_array_page } from "@/api/system";
import dayjs from "dayjs";
import type { PaginationProps } from "@pureadmin/table";

export function useHook() {
  const list_data = ref([]);

  const columns: TableColumnList = [
    {
      type: "selection",
      width: 80,
      align: "center",
      fixed: "left"
    },
    {
      label: "序号",
      type: "index",
      width: 80,
      align: "center",
      fixed: "left"
    },
    {
      label: "单据编号",
      prop: "code",
      showOverflowTooltip: true,
      width: 240
    },
    // {
    //   label: "订单时间",
    //   prop: "plainTime",
    //   showOverflowTooltip: true,
    //   width: 160,
    //   sortable: true,
    //   formatter: row => dayjs(row.plainTime).format("YYYY年MM月DD日")
    // },
    {
      label: "门店名称",
      align: "left",
      width: 220,
      sortable: true,
      prop: "deptName",
      showOverflowTooltip: true
    },
    {
      label: "数量",
      prop: "count",
      width: 120,
      sortable: true,
      align: "center"
    },
    {
      label: "金额",
      prop: "sum",
      sortable: true,
      width: 120,
      align: "center"
    },

    {
      label: "MRP编号",
      slot: "mrpCode",
      width: 160,
      showOverflowTooltip: true
      // cellRenderer: ({ row }) => <span class="cursor-pointer select-none">{row.saleMrpCode}</span>
    },

    {
      label: "门店联系人",
      prop: "linkman",
      width: 120,
      align: "left"
    },
    {
      label: "门店电话",
      prop: "linkmanmobile",
      width: 120,
      align: "left"
    },
    {
      label: "操作",
      slot: "operation",
      width: 120,
      fixed: "right"
    }
  ];

  const pagination = reactive<PaginationProps>({
    currentPage: 1,
    pageSize: 100,
    pageSizes: [100, 150, 200, 300],
    total: 0,
    size: "small"
  });

  const loading = ref(false);
  const today = dayjs().format("YYYY-MM-DD");
  const form = reactive({
    date: today as string,
    mdName: ""
  });

  onMounted(() => {
    const date = sessionStorage.getItem("date");
    if (date) {
      form.date = date;
    }
    onSearch();
  });
  onUnmounted(() => {
    sessionStorage.setItem("date", form.date);
  });
  const onSearch = async () => {
    loading.value = true;
    const { data } = await http_get_array_page("/psmd/getListByDate", {
      currentPage: pagination.currentPage,
      pageSize: pagination.pageSize,
      date: form.date,
      mdName: form.mdName
    });
    list_data.value = data.records;
    pagination.total = data.total;
    pagination.pageSize = data.size;
    loading.value = false;
  };

  return {
    list_data,
    columns,
    pagination,
    loading,
    form,
    onSearch
  };
}
