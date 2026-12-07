import { h, onMounted, ref } from "vue";
import { useDetail } from "@/utils/routerskip";
import { http_get, http_get_array, http_post } from "@/api/system";
import SerialCodeDialog from "../serialcodedialog.vue";
import { addDialog } from "@/components/ReDialog";
import Operatorselectdialog from "@/views/task/process/operatorselectdialog.vue";
import { message } from "@/utils/message";

export function useHooks() {
  const { getParameter, initToDetail } = useDetail();
  const tids = getParameter.tids;
  initToDetail("params");

  const columns: TableColumnList = [
    {
      label: "序号",
      type: "index",
      width: 80,
      fixed: "left",
      align: "center"
    },
    {
      label: "加工品",
      prop: "goodsName",
      align: "left",
      showOverflowTooltip: true,
      minWidth: 240
    },
    {
      label: "规格",
      prop: "spuSpecs",
      align: "left",
      minWidth: 120
    },
    {
      label: "单位",
      prop: "unit",
      align: "left",
      width: 120
    },
    {
      label: "仓库名称",
      prop: "inventoryName",
      slot: "inventory",
      width: 240
      // align: "left",
      // minWidth: 120,
      // showOverflowTooltip: true
    },
    {
      label: "可入库数量",
      prop: "canInboundCount",
      align: "left",
      width: 120
    },
    {
      label: "当前入库量",
      prop: "currInboundCount",
      align: "left",
      width: 180,
      cellRenderer: ({ row }) => (
        <div class="cursor-pointer select-none">
          {row.totalNeedInboundCount > 0 ? (
            <el-input-number
              v-model={row.currInboundCount}
              style={"width:160px;"}
              controls-position="right"
              max={row.canInboundCount}
              min="0.0"
              size="small"></el-input-number>
          ) : (
            <span>-</span>
          )}
        </div>
      )
    },
    {
      label: "序列号",
      prop: "taskPushedCount",
      align: "center",
      width: 120,
      cellRenderer: ({ row }) => (
        <div>
          {row.sn ? (
            <el-button type="primary" size="small" plain link onClick={() => openSerailDialog(row)}>
              查看
            </el-button>
          ) : (
            <span>-</span>
          )}
        </div>
      )
    },
    {
      label: "入库进度",
      prop: "taskCount",
      align: "left",
      width: 120,
      cellRenderer: ({ row }) => (
        <div class="cursor-pointer select-none">
          {row.inboundCount}/{row.totalNeedInboundCount}
        </div>
      )
    }
  ];
  const loading = ref(false);
  const list_data = ref([]);
  onMounted(() => {
    onSearch();
  });
  const onSearch = async () => {
    loading.value = true;
    const { data } = await http_get_array("/scrk/listByTaskIds", { taskIds: tids });
    list_data.value = data;
    loading.value = false;
  };
  const ref_serial_dialog = ref();
  const openSerailDialog = row => {
    addDialog({
      title: row.goodsName,
      width: "30vw",
      props: {
        goodsId: row.goodsId,
        serialcodes: row.list_serialcodes,
        count: row.currInboundCount,
        tid: row.id
        // ptId: row.ptId,
        // ptmId: row.ptmId
      },
      draggable: true,
      fullscreenIcon: true,
      closeOnClickModal: false,
      contentRenderer: () => h(SerialCodeDialog, { ref: ref_serial_dialog }),
      beforeSure: done => {
        // const list_serialcodes = ref_serial_dialog.value.list_data;
        const list_serialcodes = ref_serial_dialog.value.get_list_result();

        console.log("list::" + JSON.stringify(list_serialcodes));
        if (list_serialcodes.length != row.currInboundCount) {
          return message("所选序列产品数量与要求数量不一致,请检查[" + row.currInboundCount + "]", { type: "error" });
        }

        //校验序列号---序列号必须为非空
        if (list_serialcodes.some(item => !item.serialCode || item.serialCode == "")) {
          return message("有序列号为空,请检查", { type: "error" });
        }
        row.list_serialcodes = list_serialcodes;
        done();
      }
    });
  };
  return {
    columns,
    loading,
    onSearch,
    openSerailDialog,
    list_data
  };
}
