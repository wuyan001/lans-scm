import { reactive } from "vue";
import type { PaginationProps } from "@pureadmin/table";
import { useDetail } from "@/utils/routerskip";

export function useList() {
  const { toDetail } = useDetail();
  const skip = row => {
    toDetail({ orderId: row.id }, "params", "PbItem", "/business/xunyuan/pingbiao/pbitem/:orderId", row.title);
  };
  const skip2 = row => {
    //设置是否可编辑
    sessionStorage.setItem("isEdit", row.zbOrderId == null);
    toDetail({ orderId: row.id }, "params", "BidOrder", "/business/xunyuan/pingbiao/bidorder/:orderId", row.title);
  };
  const columns: TableColumnList = [
    {
      type: "expand",
      width: 60,
      slot: "expand",
      align: "center",
      fixed: "left"
    },
    // {
    //   type: "selection",
    //   align: "center",
    //   width: 60
    // },
    {
      label: "序号",
      type: "index",
      align: "center",
      width: 60
    },
    {
      label: "标题",
      prop: "title",
      width: 260,
      showOverflowTooltip: true
    },
    {
      label: "状态",
      width: 140,
      align: "center",
      formatter: row => {
        if (row.zbOrderId) {
          return "已评标";
        } else {
          return "未执行";
        }
      }
    },
    {
      label: "供应商",
      width: 100,
      align: "center",
      slot: "supplier"
    },
    {
      label: "货品数量",
      prop: "count",
      align: "center",
      width: 100
    },
    {
      label: "创建日期",
      prop: "createTime",
      width: 140
    },
    {
      label: "报价周期",
      formatter: (row: any) => {
        return row.quoteStartTime + " 至 " + row.quoteEndTime;
      },
      minWidth: 200,
      align: "center"
    },
    {
      label: "公布日期",
      prop: "publicTime",
      width: 120
    },
    {
      label: "全部报价",
      width: 100,
      align: "center",
      formatter: (row: any) => (row.allQuote ? "是" : "否")
    },
    {
      label: "密封报价",
      width: 100,
      align: "center",

      formatter: (row: any) => (row.sealQuote ? "是" : "否")
    },
    {
      label: "整单中标",
      width: 100,
      align: "center",

      formatter: (row: any) => (row.orderBid ? "是" : "否")
    },
    {
      label: "操作",
      slot: "operation",
      fixed: "right",
      align: "center",
      width: 140
    }
  ];

  const columns_children: TableColumnList = [
    {
      label: "序号",
      type: "index",
      align: "center",
      width: 80
    },
    {
      label: "供应商",
      prop: "supplierName",
      width: 260,
      showOverflowTooltip: true
    },
    {
      label: "编码",
      prop: "code",
      width: 200,
      showOverflowTooltip: true,
      cellRenderer: ({ row }) => (
        <span class="hover:underline hover:cursor-pointer text-sky-500" onClick={() => skip(row)}>
          {row.code}
        </span>
      )
    },
    {
      label: "报价数量",
      prop: "count",
      align: "center",
      width: 120,
      formatter: row => row.quoteCount + "/" + row.count
    },
    {
      label: "报价日期",
      prop: "quoteTime",
      align: "center",
      width: 240,
      showOverflowTooltip: true
    },
    {
      label: "报价单据金额",
      width: 120,
      align: "center",
      prop: "orderMoney"
    },
    {
      label: "报价单价金额",
      prop: "priceMoney",
      align: "center",
      width: 120
    },
    {
      label: "操作",
      slot: "operation",
      fixed: "right",
      align: "center",
      width: 200
    }
  ];

  const pagination = reactive<PaginationProps>({
    total: 0,
    pageSize: 15,
    currentPage: 1,
    background: true,
    align: "right",
    size: "small"
  });
  return { columns, columns_children, pagination, skip, skip2 };
}
