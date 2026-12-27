import { reactive } from "vue";
import type { PaginationProps } from "@pureadmin/table";
import { useDetail } from "@/utils/routerskip";
import dayjs from "dayjs";
import { XyOrder } from "@/types/database";

export function useList() {
  const { toDetail } = useDetail();
  const skip = row => {
    toDetail({ orderId: row.id }, "query", "XyAddTab", "/business/xunyuan/addTab", row.title);
  };
  // const skip2 = row => {
  //   toDetail({ orderId: row.id }, "params", "BidOrder", "/business/xunyuan/pingbiao/bidorder/:orderId", row.title);
  // };
  const columns: TableColumnList = [
    {
      type: "selection",
      align: "center",
      width: 60
    },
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
      label: "状态",
      width: 140,
      align: "center",
      formatter: row => {
        if (row.zbOrderId) {
          return "已评标";
        } else if (row.pushdownTime) {
          return "已下推";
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
      prop: "createTime",
      align: "center",
      width: 120
    },
    {
      label: "报价单据金额",
      width: 120,
      align: "center",
      prop: "orderMoney"
    },
    {
      label: "单价单价金额",
      prop: "priceMoney",
      align: "center",
      width: 120
    },
    {
      label: "操作",
      slot: "operation",
      fixed: "right",
      align: "center",
      width: 100
    }
  ];

  const pagination = reactive<PaginationProps>({
    total: 0,
    pageSize: 100,
    pageSizes: [100, 150, 200, 300],
    currentPage: 1,
    background: true,
    align: "right",
    size: "small"
  });
  return { columns, columns_children, pagination, skip };
}
