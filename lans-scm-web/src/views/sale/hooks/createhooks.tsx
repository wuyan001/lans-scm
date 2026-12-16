import { h, ref } from "vue";
import dayjs from "dayjs";
import { addDialog } from "@/components/ReDialog";
import CustomerSelectDialog from "../customerselectdialog.vue";
import { message } from "@/utils/message";
import { http_get_array } from "@/api/system";
import { getSaleType, SaleTypes } from "@/utils/Common";
import { debounce } from "@pureadmin/utils";
import { handleTree } from "@/utils/tree";
export function useHook() {
  const loading_goods_search = ref(false);
  const list_goods_items = ref([]);
  const list_goods_items2 = ref([]);

  // const searchGoods = async val => {
  //   if (val && val.length > 0) {
  //     loading_goods_search.value = true;
  //     const { data } = await http_get_array("/goods/listSaleGoodsByNameDim", { goodsName: val });
  //     list_goods_items.value = data;
  //     loading_goods_search.value = false;
  //   }
  // };
  // const searchGoods2 = async val => {
  //   if (val && val.length > 0) {
  //     loading_goods_search.value = true;
  //     const { data } = await http_get_array("/goods/listSaleGoodsByNameDim2", { goodsName: val });
  //     list_goods_items2.value = data;
  //     loading_goods_search.value = false;
  //   }
  // };
  const selectGoods = (goodsIds, index) => {
    // console.log("============");
    // console.log(goodsIds, index);

    //选好后---直接将旧的配件移除---然后重新写入----即使是删除旧的销售品也可以
    list_data2.value = list_data2.value.filter(item => item.tempPid != index);
    if (!goodsIds) {
      return; //直接删除了旧的销售品---将配件去掉就可以了
    }

    let selectGoods = {};
    // let curr_list_goods_skus = list_goods_items.value;
    let curr_list_goods_skus = map_search_goods.value.get(index);
    goodsIds.forEach(id => {
      if (curr_list_goods_skus && curr_list_goods_skus.length > 0) {
        selectGoods = curr_list_goods_skus.find(item => item.id == id);
        curr_list_goods_skus = selectGoods.list_skus;
      }
    });

    // const selectGoods = list_goods_items.value.find(item => item.id == goodsId);
    const item = list_data.value[index];
    let saleType = item.saleType; //有赠品的情况
    if (item.saleType != SaleTypes.GIFT) {
      saleType = selectGoods.saleType; //可能是产成品或者半成品---赠品的话就不用改动了
    }

    //将属性替换
    Object.assign(item, selectGoods);
    item.saleType = saleType;

    //获取时间戳
    // const timestamp = new Date().getTime();
    // item.tempId = timestamp;
    item.tempId = index;
    // let attach_items = [...selectGoods.listSaleAttachGoods2];
    let attach_items = JSON.parse(JSON.stringify(selectGoods.listSaleAttachGoods2 || []));
    //需要添加是否有配件
    if (attach_items && attach_items.length > 0) {
      attach_items.forEach(item2 => {
        // item2.tempPid = timestamp;
        item2.tempPid = index;
      });
      list_data2.value.push(...attach_items);
    }
    //进行复位---价格在前面复位
    item.sum = "";
    item.order_count = "";
    //重新计算订单金额
    calOrderSum();
  };
  const selectGoods2 = (goodsId, index) => {
    const selectGoods = list_goods_items2.value.find(item => item.id == goodsId);
    const item = list_data2.value[index];
    //将属性替换
    Object.assign(item, selectGoods);
  };
  const calOrderSum = () => {
    //计算订单总金额
    let orderSum = 0;
    list_data.value.forEach(item => {
      if (item.id > 0 && item.price && item.order_count) {
        let itemSum = parseFloat(item.price) * parseFloat(item.order_count);
        orderSum = orderSum + itemSum;
      }
    });
    order.value.sum = orderSum.toFixed(1);
  };
  const calItemSum = row => {
    //计算金额
    if (row.price && row.order_count) {
      //要是有配件的话---重新设置配件的数量
      let list_peijian = list_data2.value.filter(item => item.tempPid == row.tempId);
      //重新设置配件数量
      list_peijian.forEach(item2 => {
        item2.order_count = (row.order_count * item2.countRatio).toFixed(2);
      });
      row.sum = (parseFloat(row.price) * parseFloat(row.order_count)).toFixed(1);
      calOrderSum();
    }
  };
  const data2 = [
    {
      name: "测试",
      list_skus: [
        {
          name: "测试-1",
          list_skus: []
        },
        {
          name: "测试-2",
          list_skus: []
        }
      ]
    }
  ];
  const map_search_goods = ref(new Map());
  const debouncedSearch = async (row, val, index) => {
    loading_goods_search.value = true;
    const { data } = await http_get_array("/goods/listSaleGoodsByNameDim", { goodsName: val });
    map_search_goods.value.set(index, data);
    if (data.length == 0) {
      //没有搜到任何数据---将配件进行清空
      row.id = -1; //防止重复选择同一个货品-----不触发onChange
      list_data2.value = list_data2.value.filter(item => item.tempPid != index);
    }
    // list_goods_items.value = data;
    loading_goods_search.value = false;
  };

  const props = {
    expandTrigger: "hover" as const,
    label: "name",
    value: "id",
    children: "list_skus"
  };
  const columns: TableColumnList = [
    {
      label: "序号",
      type: "index",
      width: 80,
      align: "center"
    },
    {
      label: "货品名称",
      // prop: "name",
      width: 220,
      showOverflowTooltip: true,
      cellRenderer: ({ row, index }) => (
        <div>
          {/*<el-select*/}
          {/*  v-model={row.name}*/}
          {/*  size="small"*/}
          {/*  loading={loading_goods_search.value}*/}
          {/*  placeholder=""*/}
          {/*  clearable*/}
          {/*  reserve-keyword*/}
          {/*  filterable*/}
          {/*  remote*/}
          {/*  remote-method={searchGoods}*/}
          {/*  onChange={val => selectGoods(val, index)}>*/}
          {/*  {list_goods_items.value.map(item => {*/}
          {/*    return <el-option key={item.id} label={item.name} value={item.id} />;*/}
          {/*  })}*/}
          {/*</el-select>*/}
          {/*filter-method={filterMethod}*/}
          {/*options={list_goods_items.value}*/}
          <el-cascader
            v-model={row.id}
            size="small"
            props={props}
            loading={loading_goods_search.value}
            clearable
            filterable
            beforeFilter={val => debouncedSearch(row, val, index)}
            options={map_search_goods.value.get(index) || ""}
            onChange={val => selectGoods(val, index)}
          />
        </div>
      )
    },
    {
      label: "销售属性",
      width: 100,
      showOverflowTooltip: true,
      prop: "saleType",
      formatter: row => getSaleType(row.saleType)
    },
    {
      label: "规格",
      width: 100,
      showOverflowTooltip: true,
      prop: "spec"
    },
    {
      label: "单位",
      width: 60,
      prop: "unit_base"
    },
    {
      label: "销售数量",
      width: 120,
      prop: "order_count",
      cellRenderer: ({ row }) => (
        <div>
          <el-input
            type="number"
            onBlur={() => {
              calItemSum(row);
            }}
            v-model={row.order_count}
            size="small"
            placeholder=""
            clearable
          />
        </div>
      )
    },
    {
      label: "单价",
      width: 120,
      prop: "price",
      cellRenderer: ({ row }) => (
        <div>
          {row.saleType == SaleTypes.GIFT ? (
            <div class=" w-[100%] text-left pl-2">{row.price}</div>
          ) : (
            <el-input
              type="number"
              onBlur={() => {
                calItemSum(row);
              }}
              v-model={row.price}
              size="small"
              placeholder=""
              clearable
            />
          )}
        </div>
      )
    },

    {
      label: "金额",
      width: 120,
      prop: "sum"
    },
    {
      label: "库存量",
      width: 120,
      prop: "inventoryCount"
    },
    {
      label: "操作",
      width: 120,
      slot: "operation"
    }
  ];
  const columns2: TableColumnList = [
    {
      label: "序号",
      type: "index",
      width: 80,
      align: "center"
    },
    {
      label: "配件名称",
      prop: "name",
      width: 220,
      align: "left"
      // cellRenderer: ({ row, index }) => (
      //   <div>
      //     <el-select
      //       v-model={row.name}
      //       size="small"
      //       loading={loading_goods_search.value}
      //       placeholder=""
      //       clearable
      //       reserve-keyword
      //       filterable
      //       remote
      //       remote-method={searchGoods2}
      //       onChange={val => selectGoods2(val, index)}>
      //       {list_goods_items2.value.map(item => {
      //         return <el-option key={item.id} label={item.name} value={item.id} />;
      //       })}
      //     </el-select>
      //   </div>
      // )
    },

    {
      label: "规格",
      width: 100,
      showOverflowTooltip: true,
      prop: "spec"
    },
    {
      label: "单位",
      width: 60,
      prop: "unit_base"
    },
    {
      label: "数量",
      width: 180,
      prop: "order_count"
      // cellRenderer: ({ row }) => (
      //   <div>
      //     <el-input
      //       type="number"
      //       onBlur={() => {
      //         calItemSum(row);
      //       }}
      //       v-model={row.order_count}
      //       size="small"
      //       placeholder=""
      //       clearable
      //     />
      //   </div>
      // )
    },
    {
      label: "单价",
      width: 120,
      prop: "price"
      // cellRenderer: ({ row }) => (
      //   <div>
      //     <el-input
      //       type="number"
      //       onBlur={() => {
      //         calItemSum(row);
      //       }}
      //       v-model={row.price}
      //       size="small"
      //       placeholder=""
      //       clearable
      //     />
      //   </div>
      // )
    },

    {
      label: "金额",
      width: 120,
      prop: "sum"
    },
    {
      label: "库存量",
      width: 120,
      prop: "inventoryCount"
    }
    // {
    //   label: "操作",
    //   width: 120,
    //   slot: "operation"
    // }
  ];
  const loading = ref(false);
  const list_data = ref([]);
  const list_data2 = ref([]);
  const time = dayjs().format("YYYYMMDDHHmmss");
  const date = dayjs().format("YYYY-MM-DD HH:mm:ss");
  const ref_customer_dialog = ref();
  const order = ref<any>({
    code: "XSDD" + time,
    createTime: date
  });
  const openCustomerDialog = () => {
    addDialog({
      title: "客户选择",
      width: "60vw",
      draggable: true,
      fullscreenIcon: true,
      closeOnClickModal: false,
      contentRenderer: () => h(CustomerSelectDialog, { ref: ref_customer_dialog }),
      beforeSure: done => {
        let select_customer = ref_customer_dialog.value.selectCustomer;
        // console.log(select_customer);
        order.value.customerName = select_customer.name;
        order.value.customerId = select_customer.id;
        order.value.saleToDeptName = select_customer.deptName;
        let detailAddress = "";
        if (select_customer.address ** select_customer.address.length > 0) {
          detailAddress = select_customer.address;
          if (select_customer.detailAddress && select_customer.detailAddress.length > 0) {
            detailAddress = detailAddress + "," + select_customer.detailAddress;
          }
        }
        // order.value.customerAddress = select_customer.address + "," + select_customer.detailAddress;
        order.value.customerAddress = detailAddress;
        order.value.linkphone = select_customer.mobile;
        order.value.linkman = select_customer.linkman;
        order.value.saleToDeptId = select_customer.deptId;
        done();
      }
    });
  };
  return {
    columns,
    columns2,
    loading,
    list_data,
    list_data2,
    openCustomerDialog,
    order
  };
}
