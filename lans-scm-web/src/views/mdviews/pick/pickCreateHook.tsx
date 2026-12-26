import { onMounted, reactive, ref } from "vue";
import { http_get_array, http_post } from "@/api/system";
import { message } from "@/utils/message";
import { ElMessageBox } from "element-plus";
import { useRouter } from "vue-router";
import { useMultiTagsStoreHook } from "@/store/modules/multiTags";

export function usePickCreate() {
  const router = useRouter();

  const order = reactive<{ ps: string; list_items: any[] }>({
    ps: "",
    list_items: []
  });

  const list_goods_items = ref<any[]>([]);
  const loading_goods_search = ref(false);
  const submitting = ref(false);

  const newRow = () => ({
    _key: Date.now() + Math.random(),
    goodsId: null,
    goodsName: "",
    goodsSpec: "",
    unit: "",
    storeCount: null,
    orderCount: undefined
  });

  const onAdd = () => {
    order.list_items.push(newRow());
  };

  const onDel = (row: any) => {
    const index = order.list_items.findIndex(item => item._key === row._key);
    if (index !== -1) order.list_items.splice(index, 1);
  };

  onMounted(() => {
    onAdd();
  });

  const searchGoods = async (goodsName: string) => {
    if (!goodsName) {
      list_goods_items.value = [];
      return;
    }
    loading_goods_search.value = true;
    try {
      const { data } = await http_get_array("/goods/listInventoryItemsBygoodsNameDim", { goodsName });
      list_goods_items.value = data ?? [];
    } finally {
      loading_goods_search.value = false;
    }
  };

  const clearRowGoods = (row: any) => {
    row.goodsId = null;
    row.goodsName = "";
    row.goodsSpec = "";
    row.unit = "";
    row.storeCount = null;
  };

  const selectGoods = (goodsId: any, row: any) => {
    if (!goodsId) {
      clearRowGoods(row);
      return;
    }
    const goods = list_goods_items.value.find(item => item.goodsId == goodsId);
    if (!goods) return;
    //同一货品不允许重复添加
    const duplicated = order.list_items.some(item => item._key !== row._key && item.goodsId == goodsId);
    if (duplicated) {
      message("该货品已添加", { type: "warning" });
      clearRowGoods(row);
      return;
    }
    row.goodsId = goods.goodsId;
    row.goodsName = goods.goodsName;
    row.goodsSpec = goods.goodsSpec;
    row.unit = goods.goodsUnit;
    row.storeCount = goods.count;
  };

  const columns: TableColumnList = [
    {
      type: "index",
      label: "序号",
      width: 60
    },
    {
      label: "货品名称",
      prop: "goodsName",
      align: "left",
      width: 240,
      cellRenderer: ({ row }) => (
        <el-select
          v-model={row.goodsId}
          size="small"
          placeholder="请输入货品名称搜索"
          clearable
          filterable
          remote
          loading={loading_goods_search.value}
          remote-method={searchGoods}
          onChange={val => selectGoods(val, row)}>
          {list_goods_items.value.map(item => {
            return <el-option key={item.goodsId} label={item.goodsName} value={item.goodsId} />;
          })}
          {row.goodsId && !list_goods_items.value.some(item => item.goodsId == row.goodsId) ? (
            <el-option key={row.goodsId} label={row.goodsName} value={row.goodsId} />
          ) : null}
        </el-select>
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
      prop: "unit",
      width: 100
    },
    {
      label: "门店库存",
      prop: "storeCount",
      width: 100
    },
    {
      label: "申请数量",
      prop: "orderCount",
      width: 150,
      cellRenderer: ({ row }) => (
        <el-input-number
          v-model={row.orderCount}
          size="small"
          min={0}
          precision={2}
          controls={false}
          placeholder="请输入申请数量"
          style={{ width: "100%" }}
        />
      )
    },
    {
      label: "操作",
      width: 110,
      slot: "operation",
      headerSlot: "header"
    }
  ];

  const closeAndBack = () => {
    useMultiTagsStoreHook().handleTags("splice", "/mdviews/pick/create");
    router.push({ name: "PickList" });
  };

  const submitOrder = () => {
    const rows = order.list_items;
    const validRows = rows.filter(item => item.goodsId && Number(item.orderCount) > 0);
    if (validRows.length === 0) {
      return message("请添加领料货品并填写申请数量", { type: "warning" });
    }
    const hasInvalid = rows.some(item => !(item.goodsId && Number(item.orderCount) > 0));
    if (hasInvalid) {
      return message("请完善明细：选择货品并填写大于0的申请数量", { type: "warning" });
    }
    ElMessageBox.confirm(`共 ${validRows.length} 种货品，确认提交吗？`, "新建领料单", {
      confirmButtonText: "确认提交",
      cancelButtonText: "取消",
      type: "warning"
    })
      .then(() => {
        submitting.value = true;
        http_post("/mdview/pick/savePickOrder", {
          ps: order.ps,
          list_items: validRows.map(r => ({
            goodsId: r.goodsId,
            orderCount: String(r.orderCount)
          }))
        })
          .then(() => {
            message("保存成功", { type: "success" });
            closeAndBack();
          })
          .catch(() => {})
          .finally(() => {
            submitting.value = false;
          });
      })
      .catch(() => {});
  };

  return {
    order,
    columns,
    onAdd,
    onDel,
    searchGoods,
    selectGoods,
    submitOrder,
    closeAndBack,
    submitting,
    loading_goods_search,
    list_goods_items
  };
}
