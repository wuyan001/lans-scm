import { onMounted, ref, reactive, onBeforeMount, onBeforeUnmount } from "vue";
import { http_get_array_page } from "@/api/system";
import dayjs from "dayjs";
import type { PaginationProps } from "@pureadmin/table";
import { getOrderSourceMeta, OrderExecuteState } from "@/utils/Common";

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
      label: "订单时间",
      prop: "createTime",
      showOverflowTooltip: true,
      width: 160,
      sortable: true,
      fixed: "left",
      formatter: row => dayjs(row.createTime).format("YYYY年MM月DD日")
    },
    {
      label: "客户名称",
      align: "left",
      width: 220,
      sortable: true,
      prop: "customerName",
      showOverflowTooltip: true,
      fixed: "left"
    },
    {
      label: "联系人",
      prop: "linkman",
      width: 120,
      fixed: "left"
    },
    {
      label: "销售量",
      prop: "count",
      width: 100,
      sortable: true,
      fixed: "left",
      align: "center"
    },
    {
      label: "退货数量",
      slot: "returnCount",
      width: 110,
      align: "center"
    },
    {
      label: "订单金额",
      prop: "sum",
      sortable: true,

      width: 100,
      align: "center"
    },
    {
      label: "执行进度",
      width: 140,
      showOverflowTooltip: true,
      align: "center",
      cellRenderer: ({ row }) => (
        <div>
          {row.executeState == OrderExecuteState.NOT ? (
            <span class="text-red-500">未执行</span>
          ) : row.executeState == OrderExecuteState.executing ? (
            <span>执行中</span>
          ) : row.executeState == OrderExecuteState.executed ? (
            <span>已完成</span>
          ) : (
            <span>未知进度</span>
          )}
        </div>
      )
    },
    {
      label: "客户类别",
      align: "left",
      width: 160,
      prop: "custTypeName",
      showOverflowTooltip: true,
      sortable: true
    },
    // {
    //   label: "单据属性",
    //   prop: "materialTypesStr",
    //   showOverflowTooltip: true,
    //   width: 160,
    //   cellRenderer: ({ row }) => <span class="text-red-500">{row.materialTypesStr}</span>
    // },
    {
      label: "订单编号",
      prop: "code",
      width: 160,
      showOverflowTooltip: true
    },
    {
      label: "订单来源",
      prop: "orderSource",
      width: 110,
      align: "center",
      cellRenderer: ({ row }) => {
        const meta = getOrderSourceMeta(row.orderSource);
        return (
          <el-tag size="small" effect="plain" type={meta.tagType}>
            {meta.label}
          </el-tag>
        );
      }
    },
    {
      label: "MRP编号",
      slot: "saleMrpCode",
      width: 160,
      showOverflowTooltip: true
      // cellRenderer: ({ row }) => <span class="cursor-pointer select-none">{row.saleMrpCode}</span>
    },

    // {
    //   label: "接单方",
    //   prop: "saleToDeptName",
    //   showOverflowTooltip: true
    // },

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
    small: true
  });

  const loading = ref(false);
  const start_date = dayjs().startOf("month").format("YYYY-MM-DD");
  const end_date = dayjs().endOf("month").format("YYYY-MM-DD");
  const form = reactive({
    date: [start_date, end_date] as [string, string],
    custName: "",
    settleCustName: "",
    custTypeName: "",
    linkman: "",
    custAreId: null as number | null,
    custAttr: null as number | null,
    orderSource: ""
  });
  onBeforeMount(() => {
    let dateRange =
      sessionStorage
        .getItem("dateRange")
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
    sessionStorage.setItem("dateRange", form.date.join(","));
  });
  onMounted(() => {
    onSearch();
  });
  const onSearch = async () => {
    loading.value = true;
    const { data } = await http_get_array_page("/sale/list", {
      currentPage: pagination.currentPage,
      pageSize: pagination.pageSize,
      startDate: form.date[0],
      endDate: form.date[1],
      custName: form.custName,
      settleCustName: form.settleCustName,
      linkman: form.linkman,
      custTypeName: form.custTypeName,
      custAreId: form.custAreId,
      custAttr: form.custAttr,
      orderSource: form.orderSource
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
