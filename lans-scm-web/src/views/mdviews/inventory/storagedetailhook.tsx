import { computed, onMounted, ref, h } from "vue";
import { getList, getOne, saveOrUpdate } from "@/api/system";
import Check from "@iconify-icons/ep/check";
import EditPen from "@iconify-icons/ep/edit-pen";
import { addDialog } from "@/components/ReDialog/index";
import GoodsFlowerDialog from "./GoodsFlowerDialog.vue";
import { message } from "@/utils/message";

export function useInventoryItems() {
  const activeIndex = ref(-1);
  const editMap = ref({});
  //计算属性,返回一个函数
  const editing = computed(() => {
    return index => {
      return editMap.value[index]?.editing;
    };
  });
  const iconClass = computed(() => {
    return (index, other = false) => {
      return [
        "cursor-pointer",
        "ml-2",
        "transition",
        "delay-100",
        other ? ["hover:scale-110", "hover:text-red-500"] : editing.value(index) && ["scale-150", "text-red-500"]
      ];
    };
  });
  function onEdit(row, index) {
    editMap.value[index] = Object.assign({ ...row, editing: true });
  }
  const enterYuzhi = (e, row, index) => {
    if (e.keyCode == 13) {
      updateYuzhi(row, index);
    }
  };
  const updateYuzhi = async (row, index) => {
    const res = await saveOrUpdate("/inventoryItem/updateYuzhi", row);
    if (res.code == 200) {
      editMap.value[index].editing = false;
      message("阈值更新成功", { type: "success" });
    }
  };
  function onMouseleave(index) {
    editing.value[index] ? (activeIndex.value = index) : (activeIndex.value = -1);
  }
  const columns: TableColumnList = [
    {
      label: "序号",
      type: "index"
    },
    {
      label: "商品名称",
      prop: "goodsName",
      align: "left",
      minWidth: 140
    },
    {
      label: "规格",
      prop: "goodsSpec",
      align: "left",
      minWidth: 100
    },

    {
      label: "单位",
      prop: "goodsUnit",
      minWidth: 40
    },
    {
      label: "库存量",
      prop: "count",
      minWidth: 40,
      formatter: row => {
        return parseFloat(row.count) == 0 ? "" : row.count;
      }
    },
    {
      label: "阈值",
      width: 160,
      cellRenderer: ({ row, index }) => (
        <div
          class="flex-bc w-full h-[32px]"
          onMouseenter={() => (activeIndex.value = index)}
          onMouseleave={() => onMouseleave(index)}>
          {!editing.value(index) ? (
            <p class="w-full text-center">{row.yuzhi}</p>
          ) : (
            <>
              <el-input v-model={row.yuzhi} type="number" min="0.5" onKeypress={e => enterYuzhi(e, row, index)} />
              <iconify-icon-offline
                icon={Check}
                class={iconClass.value(index)}
                onClick={() => updateYuzhi(row, index)}
              />
            </>
          )}
          <iconify-icon-offline
            v-show={activeIndex.value === index && !editing.value(index)}
            icon={EditPen}
            class={iconClass.value(index, true)}
            onClick={() => onEdit(row, index)}
          />
        </div>
      )
    },
    {
      label: "操作",
      width: 60,
      slot: "operation",
      align: "left",
      fixed: "right"
    }
  ];
  const loading = ref(false);
  const goodsName_internal = ref("");
  const dataList = ref([]);
  const inventory = ref();
  const filterTableData = computed(() =>
    (dataList.value ?? []).filter(
      item => !goodsName_internal.value || item.goodsName?.includes(goodsName_internal.value)
    )
  );

  async function onSearch() {
    loading.value = true;
    // const {data} = await getList("/goodsSupplier/list", {
    const { data } = await getOne("/mdview/inventory/listItems");
    inventory.value = data;
    dataList.value = inventory.value?.list_items ?? [];
    loading.value = false;
  }

  onMounted(() => {
    onSearch();
  });
  const flowerRef = ref();
  const openFlowerDialog = row => {
    addDialog({
      title: row.goodsName,
      fullscreen: true,
      props: {
        inventoryItemId: row.id
      },
      width: "46%",
      hideFooter: true,
      contentRenderer: () => h(GoodsFlowerDialog, { ref: flowerRef })
    });
  };

  return {
    columns,
    onSearch,
    loading,
    filterTableData,
    goodsName_internal,
    openFlowerDialog,
    inventory
  };
}
