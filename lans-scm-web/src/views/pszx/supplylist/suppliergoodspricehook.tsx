import { useDetail } from "@/utils/routerskip";
import { onMounted, ref, h } from "vue";
import { http_get, http_post } from "@/api/system";
import { addDialog } from "@/components/ReDialog/index";
import GoodsPriceDialog from "../../goodssource/components/relatgoods/goodspricedialog.vue";
import { message } from "@/utils/message";
export function useHook() {
  const { initToDetail, getParameter, router } = useDetail();
  const supplierGoodsId = getParameter.supplierGoodsId;
  initToDetail("params");
  const loading = ref(false);
  const tableRef = ref();
  const pojo = ref<any>();
  const list_data = ref([]);
  onMounted(() => {
    onSearch();
  });
  const onSearch = async () => {
    loading.value = true;
    const { data } = await http_get("/supplierGoodsMd/listGoodsPrice", {
      supplierGoodsId
    });
    pojo.value = data;
    list_data.value = data.list_mds || [];
    loading.value = false;
  };
  const columns: TableColumnList = [
    {
      type: "selection",
      align: "left"
    },
    {
      type: "index",
      label: "序号"
    },
    {
      label: "门店名称",
      align: "left",
      width: 200,
      cellRenderer: ({ row }) => (
        <div>{row.exclude ? <span class="line-through">{row.deptName}</span> : <span>{row.deptName}</span>}</div>
      )
    },

    {
      label: "采购价格",
      width: 120,
      cellRenderer: ({ row }) => (
        <div>
          {row.exclude ? (
            <span class="line-through">{row.supplierGoodsMd.goodsPrice}</span>
          ) : (
            <span>{row.supplierGoodsMd.goodsPrice}</span>
          )}
        </div>
      )
    },

    {
      label: "折扣价格",
      width: 120
    },
    {
      label: "合同价格",
      width: 120
    },
    {
      label: "配送费"
    },
    {
      label: "有效/无效"
    },
    {
      label: "信用额度",
      width: 120
    },
    {
      label: "操作",
      width: 120,
      slot: "operation"
    }
  ];

  const ref_goodsprice = ref();
  const updateGoodsPrice = () => {
    // const rows =   tableRef.value.getTableRef().getSelectionRows()

    if (list_select_orders.value.length == 0) {
      return message("请选择数据", { type: "warning" });
    }
    addDialog({
      title: "修改价格",
      props: {
        formInline: {}
      },
      width: "40%",
      draggable: true,
      fullscreenIcon: true,
      closeOnClickModal: false,
      contentRenderer: () => h(GoodsPriceDialog, { ref: ref_goodsprice }),
      beforeSure: (done, { options }) => {
        const result_form_ref = ref_goodsprice.value.getRef();
        const bean = ref_goodsprice.value.getBean();
        result_form_ref.validate(valid => {
          if (valid) {
            const goodsPrice = bean.goodsPrice;
            let list = [];
            // rows.forEach((item)=>{
            list_select_orders.value.forEach(item => {
              let supplierGoodsMd = item.supplierGoodsMd;
              supplierGoodsMd.goodsPrice = goodsPrice;
              list.push(supplierGoodsMd);
            });
            //开始提交
            http_post("/supplierGoodsMd/updateGoodsPrice", list).then(res => {
              if (res.code == 200) {
                message("修改成功", { type: "success" });
                done();
                onSearch();
              }
            });
          }
        });
      }
    });
  };
  const goBack = () => {
    router.back();
  };
  const currentChange = val => {
    tableRef.value.getTableRef().toggleRowSelection(val, undefined);
  };
  const list_select_orders = ref([]);
  const handleSelectionChange = val => {
    list_select_orders.value = val;
    console.log(list_select_orders.value);
  };
  return {
    loading,
    pojo,
    onSearch,
    handleSelectionChange,
    columns,
    updateGoodsPrice,
    tableRef,
    list_data,
    currentChange,
    goBack
  };
}
