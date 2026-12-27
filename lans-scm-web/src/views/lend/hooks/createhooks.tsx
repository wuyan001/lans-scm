import { computed, ref } from "vue";
import dayjs from "dayjs";
import { http_get_array } from "@/api/system";
import { message } from "@/utils/message";

/** 创建借出单---数据与表格列 */
export function useHook() {
  const order = ref<any>({
    code: "JC" + dayjs().format("YYYYMMDDHHmmss"),
    createTime: dayjs().format("YYYY-MM-DD HH:mm:ss"),
    customerId: null,
    customerName: "",
    linkman: "",
    linkphone: "",
    expectedReturnTime: "",
    ps: ""
  });
  const list_data = ref<any[]>([]);
  const list_inventories = ref<any[]>([]);
  const list_customer = ref<any[]>([]);
  const loading_goods_search = ref(false);
  //每一行独立的货品搜索结果,key为行的tempId
  const map_goods_options = ref(new Map<number, any[]>());
  let temp_id_seed = 0;

  /** 借出数量合计 */
  const total_count = computed(() =>
    list_data.value.reduce((total, row) => total + (row.goodsId ? Number(row.count || 0) : 0), 0)
  );
  /** 借出金额合计 */
  const total_sum = computed(() =>
    list_data.value.reduce((total, row) => total + (row.goodsId ? Number(row.sum || 0) : 0), 0)
  );

  /** 可选仓库 */
  const loadInventories = async () => {
    try {
      const { data } = await http_get_array("/lend/listInventories");
      list_inventories.value = data || [];
    } catch (error: any) {
      message(error?.msg || "获取仓库失败", { type: "warning" });
    }
  };

  /** 客户远程搜索 */
  const queryCustomerDim = async (val: string) => {
    if (!val) {
      // list_customer.value = [];
      return;
    }
    try {
      const { data } = await http_get_array("/customer/getByNameDimWithSettle", { name: val });
      list_customer.value = data || [];
    } catch (error: any) {
      message(error?.msg || "获取客户失败", { type: "warning" });
    }
  };

  /** 选择客户---回填联系人电话 */
  const selectCustomer = (customerId: number) => {
    const select = list_customer.value.find(item => item.id == customerId);
    if (!select) {
      return;
    }
    order.value.customerId = select.id;
    order.value.customerName = select.name;
    order.value.linkman = select.linkman;
    order.value.linkphone = select.mobile;
  };

  /** 行上选择仓库---清空该行已选货品,避免跨仓库数据错误 */
  const selectInventory = (row: any, inventoryId: number) => {
    const select = list_inventories.value.find(item => item.id == inventoryId);
    row.inventoryId = inventoryId;
    row.inventoryName = select ? select.inventoryName : "";
    map_goods_options.value.delete(row.tempId);
    row.goodsId = null;
    row.goodsName = "";
    row.goodsSpec = "";
    row.goodsUnit = "";
    row.sn = 0;
    row.storeCount = "0";
    row.count = undefined;
    row.price = undefined;
    row.sum = "0.00";
    row.list_serial_product_ids = [];
    row.list_serial_codes = [];
  };

  /** 增加一行 */
  const onAdd = () => {
    temp_id_seed++;
    list_data.value.push({
      tempId: temp_id_seed,
      inventoryId: null,
      inventoryName: "",
      goodsId: null,
      goodsName: "",
      goodsSpec: "",
      goodsUnit: "",
      sn: 0,
      storeCount: "0",
      count: undefined,
      price: undefined,
      sum: "0.00",
      list_serial_product_ids: [],
      list_serial_codes: []
    });
  };

  /** 移除一行 */
  const onRemove = (index: number) => {
    list_data.value.splice(index, 1);
  };

  /** 货品搜索---只从该行仓库有数量的货品中搜索 */
  const searchGoods = async (row: any, val: string) => {
    if (!row.inventoryId) {
      return message("请先选择该行仓库", { type: "warning" });
    }
    loading_goods_search.value = true;
    try {
      const { data } = await http_get_array("/lend/listInventoryGoods", {
        inventoryId: row.inventoryId,
        goodsName: val
      });
      map_goods_options.value.set(row.tempId, data || []);
    } catch (error: any) {
      message(error?.msg || "获取货品失败", { type: "warning" });
    } finally {
      loading_goods_search.value = false;
    }
  };

  /** 选择货品---回填规格/单位/库存量/是否序列号 */
  const selectGoods = (row: any, goodsId: number) => {
    if (!goodsId) {
      return;
    }
    if (!row.inventoryId) {
      row.goodsId = null;
      return message("请先选择该行仓库", { type: "warning" });
    }
    const list = map_goods_options.value.get(row.tempId) || [];
    const select = list.find(item => item.goodsId == goodsId);
    if (!select) {
      return;
    }
    const exist = list_data.value.find(item => item !== row && item.goodsId == goodsId);
    if (exist) {
      row.goodsId = null;
      return message("[" + select.goodsName + "]已存在,请合并数量", { type: "warning" });
    }
    row.goodsId = select.goodsId;
    row.goodsName = select.goodsName;
    row.goodsSpec = select.goodsSpec;
    row.goodsUnit = select.goodsUnit;
    row.sn = select.goods && select.goods.sn ? 1 : 0;
    row.storeCount = select.count;
    row.count = undefined;
    row.price = undefined;
    row.sum = "0.00";
    row.list_serial_product_ids = [];
    row.list_serial_codes = [];
  };

  /** 计算行金额 */
  const calItemSum = (row: any) => {
    const price = Number(row.price || 0);
    const count = Number(row.count || 0);
    row.sum = (price * count).toFixed(2);
  };

  const columns: TableColumnList = [
    {
      label: "序号",
      type: "index",
      width: 60,
      align: "center"
    },
    {
      label: "仓库",
      width: 220,
      showOverflowTooltip: true,
      cellRenderer: ({ row }) => (
        <div>
          <el-select
            v-model={row.inventoryId}
            size="small"
            filterable
            placeholder="先选择仓库"
            onChange={(val: number) => selectInventory(row, val)}>
            {list_inventories.value.map((item: any) => (
              <el-option key={item.id} label={item.inventoryName} value={item.id} />
            ))}
          </el-select>
        </div>
      )
    },
    {
      label: "货品名称",
      width: 260,
      showOverflowTooltip: true,
      cellRenderer: ({ row }) => (
        <div>
          <el-select
            v-model={row.goodsId}
            size="small"
            filterable
            remote
            clearable
            reserve-keyword
            loading={loading_goods_search.value}
            placeholder={row.inventoryId ? "输入货品名称搜索" : "请先选择仓库"}
            remote-method={(val: string) => searchGoods(row, val)}
            onChange={(val: number) => selectGoods(row, val)}>
            {(map_goods_options.value.get(row.tempId) || []).map((item: any) => (
              <el-option key={item.id} label={item.goodsName} value={item.goodsId} />
            ))}
          </el-select>
        </div>
      )
    },
    {
      label: "规格",
      prop: "goodsSpec",
      width: 140,
      showOverflowTooltip: true
    },
    {
      label: "单位",
      prop: "goodsUnit",
      width: 80
    },
    {
      label: "是否序列号",
      width: 100,
      formatter: row => (row.sn ? "是" : "否")
    },
    {
      label: "库存量",
      prop: "storeCount",
      width: 90,
      align: "center"
    },
    {
      label: "借出数量",
      width: 130,
      cellRenderer: ({ row }) => (
        <div>
          <el-input-number
            v-model={row.count}
            size="small"
            min={0}
            max={Number(row.storeCount || 0)}
            precision={2}
            controls={false}
            style={{ width: "110px" }}
            onChange={() => calItemSum(row)}
          />
        </div>
      )
    },
    {
      label: "单价",
      width: 130,
      cellRenderer: ({ row }) => (
        <div>
          <el-input-number
            v-model={row.price}
            size="small"
            min={0}
            precision={2}
            controls={false}
            style="width: 110px"
            onChange={() => calItemSum(row)}
          />
        </div>
      )
    },
    {
      label: "金额",
      prop: "sum",
      width: 110,
      align: "center"
    },
    {
      label: "序列号",
      slot: "serialcode",
      width: 110,
      align: "center"
    },
    {
      label: "操作",
      slot: "operation",
      width: 90,
      align: "center",
      fixed: "right"
    }
  ];

  /** 重置---提交成功后 */
  const reset = () => {
    list_data.value = [];
    map_goods_options.value = new Map();
    order.value = {
      code: "JC" + dayjs().format("YYYYMMDDHHmmss"),
      createTime: dayjs().format("YYYY-MM-DD HH:mm:ss"),
      customerId: null,
      customerName: "",
      linkman: "",
      linkphone: "",
      expectedReturnTime: "",
      ps: ""
    };
    list_customer.value = [];
  };

  return {
    order,
    list_data,
    list_inventories,
    list_customer,
    columns,
    loading_goods_search,
    total_count,
    total_sum,
    loadInventories,
    queryCustomerDim,
    selectCustomer,
    selectInventory,
    onAdd,
    onRemove,
    searchGoods,
    selectGoods,
    calItemSum,
    reset
  };
}
