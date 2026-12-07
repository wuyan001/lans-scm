export function useGoods() {
  const columns: TableColumnList = [
    {
      type: "selection",
      align: "left"
    },
    {
      label: "商品名称",
      prop: "name",
      showOverflowTooltip: true
    },
    {
      label: "单价",
      prop: "price"
    },
    {
      label: "标准单位",
      prop: "unit_base",
      minWidth: 100
    },
    {
      label: "订货单位",
      prop: "unit_order",
      minWidth: 100
    }
  ];
  const columns_bottom: TableColumnList = [
    {
      label: "商品名称",
      prop: "name",
      showOverflowTooltip: true
    },
    {
      label: "单价",
      prop: "price",
      cellRenderer: ({ row }) => <el-input v-model={row.price} placeholder="请输入价格" />
    },
    {
      label: "标准单位",
      prop: "unit_base",
      minWidth: 100
    },

    {
      label: "订货单位",
      prop: "unit_order",
      minWidth: 100
    }
  ];

  return { columns, columns_bottom };
}
