import { useDetail } from "@/utils/routerskip";
import { computed, h, onMounted, ref } from "vue";
import { http_get, http_post } from "@/api/system";
import Check from "@iconify-icons/ep/check";
import EditPen from "@iconify-icons/ep/edit-pen";
import { message } from "@/utils/message";
import SerialCodeDialog from "../serialcodedialog.vue";
import { addDialog } from "@/components/ReDialog";
import SaleOutDetail from "@/views/sale/saleoutinv/outitem.vue";
export function useHooks() {
  const { getParameter, initToDetail } = useDetail();
  const tids = getParameter.tids;
  initToDetail("params");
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
  function onMouseleave(index) {
    editing.value[index] ? (activeIndex.value = index) : (activeIndex.value = -1);
  }
  const enterPlainPickCount = (e, row, index) => {
    if (e.keyCode == 13) {
      calLLitems(row, index);
    }
  };

  const calLLitems = (row, index) => {
    if (row.plainLlCount > row.taskCount) {
      return message("领用数量不能大于任务数量", { type: "error" });
    }

    loading_right.value = true;
    // http_post("/scpick/getPickItemsByTasks", list_data_left.value)
    http_post("/scpick/getPickItemsByTasks2", list_data_left.value)
      .then(res => {
        if (res.code == 200) {
          // list_data_right.value = res.data;
          list_data_left.value = res.data.list_tasks;
          // list_data_right.value = res.data.list_taskLlItems;
          //需要让其保持引用关联-----item与list_ll_items---否则刷新后没有了关联引用---那么提交领料--关联的序列号可能成为null
          list_data_right.value = res.data.list_tasks.flatMap(item => item.list_ll_items);
          editMap.value[index].editing = false;
        } else {
          message(res.msg, { type: "error" });
        }
      })
      .finally(() => {
        loading_right.value = false;
      });
  };

  const columns_left: TableColumnList = [
    // {
    //   type: "selection",
    //   width: 60,
    //   fixed: "left",
    //   align: "center"
    // },

    {
      label: "序号",
      type: "index",
      width: 60,
      align: "center"
    },
    {
      label: "工件名称",
      prop: "goodsName",
      align: "left",
      showOverflowTooltip: true,
      minWidth: 180
    },
    {
      label: "规格",
      prop: "spec",
      minWidth: 90,
      showOverflowTooltip: true
    },
    {
      label: "单位",
      prop: "unit",
      width: 60
    },
    {
      label: "任务量",
      prop: "taskCount",
      align: "center",
      width: 60
    },
    {
      label: "已领用齐套量",
      prop: "pickedCount",
      align: "center",
      width: 90
    },
    {
      label: "计划领用齐套量",
      // prop: "plainLlCount",
      align: "center",
      minWidth: 120,
      // class="flex-bc w-full h-[32px]"
      cellRenderer: ({ row, index }) => (
        <div
          class="flex-bc w-full"
          onMouseenter={() => (activeIndex.value = index)}
          onMouseleave={() => onMouseleave(index)}>
          {!editing.value(index) ? (
            <p class="w-full text-center">{row.plainLlCount}</p>
          ) : (
            <>
              <el-input
                v-model={row.plainLlCount}
                type="number"
                size="small"
                onKeypress={e => enterPlainPickCount(e, row, index)}
              />
              <iconify-icon-offline
                icon={Check}
                class={iconClass.value(index)}
                onClick={() => calLLitems(row, index)}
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
    }
  ];
  const columns_right: TableColumnList = [
    {
      label: "序号",
      type: "index",
      width: 80,
      align: "center"
    },
    {
      label: "仓库",
      prop: "unit",
      width: 90
    },
    {
      label: "名称",
      prop: "goodsName",
      align: "left",
      showOverflowTooltip: true,
      minWidth: 120
    },
    {
      label: "规格",
      prop: "spec",
      width: 90,
      showOverflowTooltip: true
    },
    {
      label: "单位",
      prop: "unit",
      width: 60
    },
    {
      label: "所需量",
      prop: "requireCount",
      width: 60
    },
    {
      label: "库存可用量",
      // prop: "inventoryCount",
      prop: "inventoryCount_available",
      minWidth: 90
    },
    {
      //从仓库中出的数量
      label: "计划领用量",
      prop: "inventoryPickOutCount",
      minWidth: 90
    },
    // {
    //   //报工后的可用量
    //   label: "可用量",
    //   prop: "submitCanUseCount",
    //   minWidth: 90,
    //   formatter: row => {
    //     if (row.hasNodes) {
    //       return row.submitCanUseCount;
    //     } else {
    //       return " - ";
    //     }
    //   }
    // },
    {
      //从报工中出的数量
      label: "计划倒冲量",
      prop: "submitPickOutCount",
      minWidth: 90
    },

    // {
    //   label: "出库量/库存量",
    //   prop: "inventoryCount",
    //   align: "center",
    //   minWidth: 90,
    //   formatter: row => {
    //     return `${row.inventoryPickOutCount}/${row.inventoryCount}`;
    //   }
    // },
    // {
    //   label: "出库量/报工可用数量",
    //   prop: "submitCanUseCount",
    //   align: "center",
    //   minWidth: 90,
    //   formatter: row => {
    //     return `${row.submitPickOutCount}/${row.submitCanUseCount || 0}`;
    //   }
    // },
    // {
    //   label: "仓库出库量",
    //   prop: "inventoryPickOutCount",
    //   align: "left",
    //   width: 60
    // },
    // {
    //   label: "报工出库量",
    //   prop: "submitPickOutCount",
    //   align: "left",
    //   width: 60
    // },
    {
      label: "序列号",
      align: "center",
      width: 90,
      slot: "operation"
    }
  ];
  const list_data_left = ref([]);
  const list_data_right = ref([]);
  const loading_left = ref(false);
  const loading_right = ref(false);

  onMounted(() => {
    onSearch();
  });
  const onSearch = async () => {
    loading_right.value = true;
    const { data } = await http_get("/scpick/getPickItemsByTaskIds", { taskIds: tids });
    list_data_left.value = data.list_tasks;
    // list_data_right.value = data.list_taskLlItems;
    //不可用上面的--右边数据只能用这样转换后的数据---因为提交后,后端用的是task下的list_ll_items中数据---设置的序列号需要绑定到左边task下的list_ll_items中才可以
    list_data_right.value = data.list_tasks.flatMap(item => item.list_ll_items);

    // list_data_left.value = [data];
    // list_data_right.value = data.list_ll_items;

    loading_right.value = false;
  };
  const ref_serial_dialog = ref();
  const openSerailDialog = row => {
    addDialog({
      title: row.goodsName,
      width: "30vw",
      props: {
        goodsId: row.goodsId,
        list_serial_product_ids: row.list_serial_product_ids && row.list_serial_product_ids,
        count: row.inventoryPickOutCount
      },
      draggable: true,
      fullscreenIcon: true,
      closeOnClickModal: false,
      contentRenderer: () => h(SerialCodeDialog, { ref: ref_serial_dialog }),
      beforeSure: done => {
        const list_serial_product = ref_serial_dialog.value.list_serial_product;
        //校验数量是否一致
        if (list_serial_product.length != row.inventoryPickOutCount) {
          return message("所选序列产品数量与要求数量不一致,请检查", { type: "error" });
        }
        // console.log(list_serial_product);
        // console.log(list_serial_product.map(item => item.id));

        //这里进行修改--那么会同步到左边task下的对象中吗
        row.list_serial_product_ids = list_serial_product.map(item => item.id);
        //序列号也同步到

        console.log("serial::" + JSON.stringify(row));
        done();
      }
    });
  };
  return {
    columns_left,
    list_data_left,
    list_data_right,
    openSerailDialog,
    columns_right,
    loading_left,
    loading_right
  };
}
