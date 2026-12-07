import { useDetail } from "@/utils/routerskip";
import { onMounted, ref, h } from "vue";
import { http_get, http_get_array } from "@/api/system";
import { XyItem, type XyOrder } from "@/types/database";
import dayjs from "dayjs";
import { type DataInfo, userKey } from "@/utils/auth";
import { SupplierType } from "@/utils/Common";
import { addDialog } from "@/components/ReDialog/index";
import DialogTemplate from "./dialogtemplate.vue";
import DialogOrders from "./dialogorders.vue";
import { message } from "@/utils/message";

export function useAdd() {
  const { getParameter, initToDetail } = useDetail();
  const orderId = parseInt(getParameter.orderId as string);
  const editable = ref(true);

  initToDetail("query");
  const loading = ref(false);
  const tabRef = ref();
  const order = ref<XyOrder>({});
  // const list_cgys = ref([]);
  // const list_suppliers = ref([]);
  onMounted(() => {
    onSearch();
  });
  const onSearch = async () => {
    loading.value = true;
    if (orderId && orderId > 0) {
      const { data } = await http_get("/xyOrder/getById", { orderId });
      order.value = data as XyOrder;
      order.value.rangTime = [order.value.quoteStartTime, order.value.quoteEndTime];
      //获取现在时间---新建的话,都是可编辑的
      let currTime = dayjs().format("YYYY-MM-DD HH:mm");
      // editable.value = order.value.quoteStartTime > currTime;
      editable.value =
        (order.value.pushdownTime == null || order.value.pushdownTime.length == 0) && order.value.pid == null;
      console.log(order.value.pushdownTime);
      console.log("editable", editable.value);
    } else {
      const today = dayjs().format("YYYY-MM-DD HH:mm:ss");
      const userInfo = JSON.parse(localStorage.getItem(userKey)) as DataInfo<number>;
      order.value.createTime = today;
      order.value.list_items = [];
      order.value.updateBy = userInfo.username;
      order.value.uid = userInfo.uid;
      // order.value.publishType = 1 //1:发布给供应商, 2:发布给采购员
      order.value.enterpriseId = userInfo.enterpriseId;
      order.value.code = "XJD" + dayjs().format("YYYYMMDDHHmmss");
    }
    // const [result_cgys, result_suppliers] = await Promise.all([
    //   http_get_array("/user/getUser_cg_pszx"),
    //   http_get_array("/supplier/listSuppliersByType", { type: SupplierType.ZB })
    // ]);
    // list_cgys.value = result_cgys.data;
    // list_suppliers.value = result_suppliers.data;
    loading.value = false;
  };
  const columns: TableColumnList = [
    {
      type: "selection"
    },
    {
      label: "序号",
      type: "index"
    },
    {
      label: "商品名称",
      prop: "goodsName",
      width: 260,
      showOverflowTooltip: true
    },
    {
      label: "规格",
      prop: "goodsSpec",
      width: 160,
      showOverflowTooltip: true
    },
    {
      label: "单位",
      prop: "goodsUnit",
      align: "center",
      width: 100
    },
    {
      label: "订单量",
      width: 120,
      align: "center",
      prop: "orderCount",
      cellRenderer: ({ row }) => (
        <div>
          {editable.value ? (
            <el-input size="small" v-model={row.orderCount} input-style={{ textAlign: "center" }}></el-input>
          ) : (
            <span>{row.orderCount}</span>
          )}
        </div>
      )
    },
    // {
    //   label: "采购员",
    //   prop: "cgUserName"
    // },
    // {
    //   label: "报价供应商",
    //   prop: "supplierNames",
    //   showOverflowTooltip: true,
    //   minWidth: 200
    // },

    {
      label: "类别",
      prop: "goodsTypeName",
      width: 100
    },
    {
      label: "标段",
      prop: "templateName",
      width: 200
    },
    {
      label: "操作",
      slot: "operation",
      fixed: "right",
      align: "center",
      width: 80
    }
  ];

  const ref_template = ref();
  const ref_orders = ref();

  function openDialog_template() {
    addDialog({
      title: "模板选择",
      width: "40%",
      contentRenderer: () => h(DialogTemplate, { ref: ref_template }),
      beforeSure: (done, { options }) => {
        done();
        loading.value = true;
        // const templateId = ref_template.value.template_id;
        const templateIds = ref_template.value.template_ids;
        //依据template_id获取详单s
        // http_get_array("/cgTemplateDetail/getByTemplateId", { templateId })
        http_get_array("/cgTemplateDetail/getByTemplateIds", { templateIds })
          .then(res => {
            if (res.code == 200) {
              let list_add = [];
              res.data.forEach(item => {
                if (!order.value.list_items.some(item_1 => item_1.goodsId == item.goodsId)) {
                  let bean = {
                    goodsId: item.goodsId,
                    goodsTypeId: item.goodsTypeId,
                    goodsTypeName: item.goodsTypeName,
                    goodsName: item.goodsName,
                    goodsSpec: item.goodsSpec,
                    goodsUnit: item.goodsUnit,
                    templateId: item.templateId,
                    templateName: item.templateName,
                    cgUserName: item.cgName,
                    cgId: item.cgId,
                    orderId: order.value.id,
                    orderCount: "1"
                  };
                  list_add.push(bean);
                }
              });
              //将list_add添加到order.value.list_items中
              order.value.list_items = order.value.list_items.concat(list_add);
              //重置table的高度
              tabRef.value.setAdaptive();
            }
          })
          .finally(() => (loading.value = false));
      }
    });
  }

  //默认是明天
  const plainTime = ref(dayjs().add(1, "day").format("YYYY-MM-DD"));
  function openDialog_orders() {
    addDialog({
      title: "到货时间: 2024/08/16 09:16",
      width: "60%",
      draggable: true,
      props: {
        data: plainTime
      },
      fullscreenIcon: true,
      headerRenderer: ({ close, titleId, titleClass }) => (
        <div>
          <span>到货日期:</span>
          <el-date-picker
            v-model={plainTime.value}
            type="date"
            format="YYYY-MM-DD"
            value-format="YYYY-MM-DD"
            placeholder="请选择"
          />
        </div>
      ),
      contentRenderer: () => h(DialogOrders, { ref: ref_orders }),
      beforeSure: (done, { options }) => {
        done();
        let datas = ref_orders.value.list_data;
        let list_add = [];
        datas.forEach(item => {
          if (!order.value.list_items.some(item_1 => item_1.goodsId == item.goodsId)) {
            let bean = {
              goodsId: item.goodsId,
              goodsName: item.goodsName,
              goodsSpec: item.goodsSpec,
              goodsUnit: item.unit,
              orderId: order.value.id,
              orderCount: item.orderCount
            };
            list_add.push(bean);
          }
        });
        //将list_add添加到order.value.list_items中
        order.value.list_items = order.value.list_items.concat(list_add);
        //重置table的高度
        tabRef.value.setAdaptive();
      }
    });
  }

  return {
    columns,
    order,
    loading,
    onSearch,
    orderId,
    // list_cgys,
    // list_suppliers,
    editable,
    openDialog_template,
    openDialog_orders,
    tabRef
  };
}
