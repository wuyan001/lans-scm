import { ref, onMounted } from "vue";
import { useDetail } from "@/utils/routerskip";
import { http_get } from "@/api/system";

export function useHook() {
  const { initToDetail, getParameter } = useDetail();
  const orderId = getParameter.orderId;
  initToDetail("params");
  const isEdit = sessionStorage.getItem("isEdit") == "true";
  const order = ref<any>({});
  const columns: TableColumnList = [
    {
      label: "序号",
      type: "index",
      fixed: "left",
      width: 80
    },
    {
      label: "商品名称",
      prop: "goodsName",
      width: 160,
      fixed: "left",
      align: "left",
      showOverflowTooltip: true
    },
    {
      label: "中标供应商",
      prop: "supplierName",
      width: 160,
      align: "left",
      showOverflowTooltip: true
    },
    {
      label: "中标价",
      prop: "goodsPrice",
      width: 80,
      align: "center"
    },
    {
      label: "规格",
      prop: "goodsSpec",
      width: 80,

      showOverflowTooltip: true
    },
    {
      label: "单位",
      prop: "goodsUnit",
      align: "center",
      width: 80
    },
    {
      label: "订单量",
      width: 80,
      align: "center",
      prop: "orderCount",
      formatter: row => {
        if (row.orderCount > 0) {
          return row.orderCount;
        } else {
          return "-";
        }
      }
    },
    {
      label: "评标记录",
      align: "center",
      width: 100,
      slot: "record"
    },
    {
      label: "类别",
      prop: "goodsTypeName",
      width: 80
    },
    {
      label: "标段",
      prop: "templateName",
      showOverflowTooltip: true,
      width: 160
    },
    {
      label: "操作",
      slot: "operation",
      fixed: "right",
      align: "center",
      width: 90,
      hide: !isEdit
    }
  ];

  const columns_right: TableColumnList = [
    {
      label: "序号",
      type: "index",
      fixed: "left",
      width: 80
    },
    {
      label: "供应商名称",
      prop: "supplierName",
      width: 200,
      align: "left",
      showOverflowTooltip: true
    },
    {
      label: "报价(含税)",
      prop: "goodsPrice",
      sortable: true,
      width: 100
    },
    {
      label: "备注",
      prop: "ps",
      showOverflowTooltip: true,
      width: 100
    },
    {
      label: "操作",
      width: 90,
      slot: "operation",
      fixed: "right",
      align: "center"
    }
  ];
  const loading = ref(false);
  const list_data = ref([]);
  const list_data_right = ref([]);
  onMounted(() => {
    onSearch();
  });
  const onSearch = async () => {
    loading.value = true;
    const { data } = await http_get("/xypb/getSyncOrder", { orderId });
    order.value = data;
    list_data.value = data.list_items;
    // let list_items = data.list_items;
    //
    // //1. 提取所有供应商名称--lable
    // const set_suppliers_names = new Set();
    // list_items.forEach(item => {
    //   item.list_item_children?.forEach(children => {
    //     set_suppliers_names.add(children.supplierName);
    //   });
    // });
    //
    // // 2. 生成动态列配置
    // let dynamicColumns = Array.from(set_suppliers_names)
    //   .filter(supplierName => !columns.value.some(column => column.label === supplierName))
    //   .map(supplierName => {
    //     return {
    //       prop: supplierName, // 动态字段名（如 "供应商1"）---这里必须得一致才可以
    //       label: supplierName, // 列标题
    //       width: 260,
    //       showOverflowTooltip: true
    //     };
    //   });
    // //3.转换数据结构---使每行包含供应商的报价字段
    // list_data.value = list_items.map(item => {
    //   const newItem = { ...item }; // 浅拷贝原始数据
    //   item.list_item_children?.forEach(children => {
    //     newItem[children.supplierName] = children.goodsPrice; // 动态添加字段
    //   });
    //   return newItem;
    // });
    // console.log(list_data.value);
    //
    // //4.动态添加列
    // columns.value.push(...dynamicColumns);
    loading.value = false;
  };
  return {
    columns,
    columns_right,
    list_data_right,
    order,
    isEdit,
    list_data,
    loading,
    onSearch
  };
}
