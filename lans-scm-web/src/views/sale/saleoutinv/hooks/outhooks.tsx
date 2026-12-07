import { h, onMounted, ref } from "vue";
import { http_get_array } from "@/api/system";
import { useDetail } from "@/utils/routerskip";
import { getSaleMaterialTypes, getSaleType } from "@/utils/Common";
import { addDialog } from "@/components/ReDialog";
import SaleSerialCodeDialog from "@/views/sale/saleoutinv/saleserialcodedialog.vue";
import { message } from "@/utils/message";

export function useHook() {
  const list_data = ref([]);
  const list_data_all = ref([]);
  const { getParameter, initToDetail } = useDetail();
  const orderIds = getParameter.orderIds;
  initToDetail("params");

  const columns: TableColumnList = [
    {
      type: "selection",
      width: 30,
      align: "left",
      fixed: "left"
    },
    {
      label: "序号",
      type: "index",
      width: 50,
      align: "center",
      fixed: "left"
    },
    {
      label: "货品名称",
      prop: "goodsName",
      minWidth: 160,
      align: "left",
      fixed: "left",
      showOverflowTooltip: true
    },
    {
      label: "货品规格",
      prop: "goodsSpec",
      showOverflowTooltip: true,
      align: "left",
      fixed: "left"
    },
    {
      label: "销售属性",
      width: 100,
      align: "left",
      prop: "saleType",
      fixed: "left",
      formatter: row => getSaleType(row.saleType)
    },
    {
      label: "物料属性",
      width: 80,
      align: "left",
      fixed: "left",
      formatter: row => {
        return getSaleMaterialTypes(row.materialTypes);
      }
    },

    {
      label: "销售单位",
      align: "center",
      fixed: "left",
      width: 80,
      prop: "goodsUnit"
    },
    {
      label: "订单数",
      slot: "billCount",
      fixed: "left"
    },
    {
      label: "库存可用量",
      fixed: "left",
      prop: "inventoryAvailableCount"
    },
    {
      label: "待出库量",
      prop: "noOutCount"
    },
    {
      label: "出库量",
      slot: "suggestInvOutCount"
    },
    {
      label: "仓库",
      prop: "inventoryName"
    }
  ];

  const loading = ref(false);
  const order = ref<any>({ list_items: [] });
  onMounted(() => {
    onSearch();
  });

  const onSearch = async () => {
    loading.value = true; // 开始加载
    const { data } = await http_get_array("/sale/mrp/getSaleOUtItemsByOrderIds", { orderSaleIds: orderIds });
    list_data.value = data;
    list_data_all.value = data;
    loading.value = false;
  };
  const ref_serial_dialog = ref();
  const openSerailDialog2 = (parent_row, row) => {
    //1.获取已经占用的序列号
    let list_children = parent_row.list_children;
    //2.除了自己之外的详单
    let list_children_other = list_children.filter(item => item.id != row.id);
    //3.获取他们中已经绑定的序列号
    let list_other_serial_product_ids = list_children_other
      .filter(item => item.list_serial_product_ids)
      .flatMap(item => item.list_serial_product_ids || [])
      .flat();

    addDialog({
      title: row.goodsName,
      width: "30vw",
      props: {
        goodsId: row.goodsId,
        list_serial_product_ids: row.list_serial_product_ids && row.list_serial_product_ids,
        list_disabled_serial_product_ids: list_other_serial_product_ids,
        count: row.temp_outCount
      },
      draggable: true,
      fullscreenIcon: true,
      closeOnClickModal: false,
      contentRenderer: () => h(SaleSerialCodeDialog, { ref: ref_serial_dialog }),
      beforeSure: done => {
        const list_serial_product = ref_serial_dialog.value.list_serial_product;
        //校验数量是否一致
        if (list_serial_product.length != row.temp_outCount) {
          return message("所选序列产品数量与要求数量不一致,请检查", { type: "error" });
        }
        row.list_serial_product_ids = list_serial_product.map(item => item.id);
        done();
      }
    });
  };
  return {
    list_data,
    list_data_all,
    openSerailDialog2,
    columns,
    loading,
    order,
    onSearch
  };
}
