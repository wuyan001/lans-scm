import { h, onBeforeMount, onBeforeUnmount, onMounted, reactive, ref } from "vue";
import type { PaginationProps } from "@pureadmin/table";
import dayjs from "dayjs";
import { http_get_array_page, http_post } from "@/api/system";
import { getUrgentLevelStr, OrderExecuteState, UrgentLevel } from "@/utils/Common";
import { addDialog } from "@/components/ReDialog";
import BomDialog from "@/views/task/plain/tabs/bomSureDiaolg.vue";
import { message } from "@/utils/message";
import { ElMessageBox } from "element-plus";

export function useHooks() {
  const list_data = ref([]);
  const loading = ref(false);
  const columns: TableColumnList = [
    {
      type: "selection",
      width: 60,
      fixed: "left",
      align: "center"
    },
    {
      type: "expand",
      slot: "expand",
      fixed: "left"
    },

    {
      label: "序号",
      type: "index",
      width: 80,
      fixed: "left",
      align: "center"
    },
    {
      label: "项目名称",
      prop: "name",
      fixed: "left",
      align: "left",
      showOverflowTooltip: true,
      width: 240
    },
    {
      label: "创建时间",
      prop: "createTime",
      width: 160
    },
    {
      label: "数量",
      prop: "count",
      align: "center",
      width: 80
    },
    {
      label: "编码",
      prop: "code",
      align: "left",
      width: 120,
      showOverflowTooltip: true
    },
    {
      label: "紧急程度",
      prop: "urgentLevel",
      width: 120,
      cellRenderer: ({ row }) => (
        <div>
          {row.urgentLevel == UrgentLevel.normal ? (
            <span>普通</span>
          ) : row.urgentLevel == UrgentLevel.urgent ? (
            <span class="text-orange-500">加急</span>
          ) : row.urgentLevel == UrgentLevel.highurgent ? (
            <span class="text-red-500">特急</span>
          ) : (
            <span>未知</span>
          )}
        </div>
      )
    },

    {
      label: "制单人",
      prop: "createBy",
      showOverflowTooltip: true,
      width: 130
    },
    {
      label: "备注",
      prop: "ps",
      showOverflowTooltip: true,
      align: "left",
      minWidth: 120
    }
  ];
  const columns_level: TableColumnList = [
    {
      label: "序号",
      type: "index",
      width: 80,
      fixed: "left",
      align: "center"
    },
    {
      label: "执行进度",
      width: 90,
      showOverflowTooltip: true,
      fixed: "left",
      align: "center",
      cellRenderer: ({ row }) => (
        <div>
          {row.executeState == OrderExecuteState.NOT ? (
            <span class="text-red-500">未执行</span>
          ) : row.executeState == OrderExecuteState.executing ? (
            <span>执行中</span>
          ) : row.executeState == OrderExecuteState.executed ? (
            <span>已完成</span>
          ) : (
            <span>未知进度</span>
          )}
        </div>
      )
    },
    {
      label: "创建时间",
      prop: "createTime",
      fixed: "left",
      formatter: row => dayjs(row.createTime).format("YYYY年MM月DD日"),
      width: 120
    },
    {
      label: "项目名称",
      prop: "name",
      align: "left",
      showOverflowTooltip: true,
      width: 240
    },
    {
      label: "加工品",
      prop: "goodsName",
      align: "left",
      showOverflowTooltip: true,
      width: 240
    },
    {
      label: "单位",
      prop: "unit",
      width: 80
    },
    {
      label: "任务量",
      prop: "count",
      width: 90
    },
    {
      label: "Bom状态",
      width: 100,
      cellRenderer: ({ row }) => (
        <div>
          {row.bomSureTime ? (
            <span class="cursor-pointer" onClick={() => openBomDialog(row)}>
              确认
            </span>
          ) : (
            <span class="cursor-pointer" onClick={() => openBomDialog(row)}>
              默认
            </span>
          )}
        </div>
      )
    },
    // {
    //   label: "规格",
    //   prop: "spec",
    //   align: "left",
    //   minWidth: 220,
    //   showOverflowTooltip: true
    // },
    {
      label: "来源",
      width: 100,
      formatter: row => {
        if (row.orderSaleIds) {
          return "销售订单";
        } else {
          return "手工创建";
        }
      }
    },
    {
      label: "编码",
      prop: "code",
      width: 160
    }
  ];
  const startTime = dayjs().subtract(7, "day").format("YYYY-MM-DD");
  const endTime = dayjs().add(1, "day").format("YYYY-MM-DD");
  const formdata = reactive({
    createTime: [startTime, endTime] as [string, string],
    deptId: ""
  });
  const pagination = reactive<PaginationProps>({
    total: 0,
    pageSize: 100,
    pageSizes: [100, 150, 200, 300],
    currentPage: 1,
    background: true,
    align: "center",
    size: "small"
  });
  onMounted(() => {
    onSearch();
  });
  onBeforeMount(() => {
    let dateRange =
      sessionStorage
        .getItem("dateRange6")
        ?.split(",")
        .filter(item => item && item.length > 0) || [];
    if (dateRange.length == 0) {
      formdata.createTime = [startTime, endTime] as [string, string];
    } else {
      formdata.createTime = dateRange as [string, string];
    }
  });
  onBeforeUnmount(() => {
    //存储时间
    sessionStorage.setItem("dateRange6", formdata.createTime.join(","));
  });
  const onSearch = async () => {
    loading.value = true;
    const { data } = await http_get_array_page("/pretaskmain/listPage", {
      startTime: formdata.createTime[0],
      endTime: formdata.createTime[1],
      currentPage: pagination.currentPage,
      pageSize: pagination.pageSize
    });
    pagination.total = data.total;
    pagination.pageSize = data.size;
    pagination.currentPage = data.current;
    list_data.value = data.records;
    loading.value = false;
  };
  const ref_bom_dialog = ref();
  const openBomDialog = row => {
    addDialog({
      title: row.goodsName + "BOM",
      width: "50%",
      draggable: true,
      fullscreenIcon: true,
      props: {
        ptId: row.id,
        bomSureTime: row.bomSureTime
      },
      center: true,
      contentRenderer: () => h(BomDialog, { ref: ref_bom_dialog }),
      beforeSure(done) {
        if (row.bomSureTime) {
          done();
          return;
        }
        //先校验----可替换行的数量合计必须与原始数量一致
        const check = ref_bom_dialog.value.validateBeforeSure();
        if (!check.ok) {
          message(check.msg, { type: "warning" });
          return;
        }
        //在此处弹窗再次进行确认
        ElMessageBox.confirm("当BOM确认后，将无法修改BOM", "确认BOM吗？", {
          confirmButtonText: "确认",
          cancelButtonText: "取消",
          draggable: true,
          type: "warning"
        }).then(() => {
          let list_bom = ref_bom_dialog.value.list_bom;

          let url = "/pretask/confirmPretaskBom?ptId=" + row.id;
          http_post(url, list_bom).then(res => {
            if (res.code == 200) {
              message("确认BOM成功", { type: "success" });
              //更新pretask上bom的时间
              row.bomSureTime = dayjs().format("YYYY-MM-DD HH:mm:ss");
              done();
            } else {
              message(res.msg || "确认BOM失败", { type: "error" });
            }
          });
        });
        // let list_bom = ref_bom_dialog.value.list_bom;
        //
        // let url = "/pretask/confirmPretaskBom?ptId=" + row.id;
        // http_post(url, list_bom).then(res => {
        //   if (res.code == 200) {
        //     message("确认BOM成功", { type: "success" });
        //     //更新pretask上bom的时间
        //     row.bomSureTime = dayjs().format("YYYY-MM-DD HH:mm:ss");
        //     done();
        //   } else {
        //     message("确认BOM失败", { type: "error" });
        //   }
        // });
      }
    });
  };
  return {
    list_data,
    onSearch,
    loading,
    formdata,
    columns_level,
    pagination,
    columns
  };
}
