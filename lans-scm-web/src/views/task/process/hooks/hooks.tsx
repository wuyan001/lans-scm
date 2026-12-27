import { h, onBeforeMount, onBeforeUnmount, onMounted, reactive, ref } from "vue";
import type { PaginationProps } from "@pureadmin/table";
import dayjs from "dayjs";
import { http_get_array_page, http_post } from "@/api/system";
import { TaskStatus, UrgentLevel } from "@/utils/Common";
import { addDialog } from "@/components/ReDialog";
import Operatorselectdialog from "../operatorselectdialog.vue";
import { message } from "@/utils/message";

export function useHooks() {
  const list_data = ref([]);
  const loading = ref(false);
  const columns: TableColumnList = [
    // {
    //   type: "selection",
    //   width: 60,
    //   fixed: "left",
    //   align: "center"
    // },
    {
      type: "expand",
      slot: "expand",
      width: 60,
      fixed: "left"
    },

    {
      label: "序号",
      type: "index",
      width: 80,
      fixed: "left",
      align: "center",
      cellRenderer: ({ index }) => <span class="text-blue-500 font-bold text-[16px]">{index + 1}</span>
    },
    {
      label: "创建时间",
      prop: "createTime",
      width: 220
    },
    {
      label: "项目名称",
      prop: "projectName",
      align: "left",
      showOverflowTooltip: true,
      width: 280
    },
    {
      label: "编码",
      prop: "code",
      align: "left",
      width: 200
    },

    {
      label: "制单人",
      prop: "createBy",
      showOverflowTooltip: true,
      minWidth: 160
    }
  ];
  const columns_level: TableColumnList = [
    {
      type: "selection",
      width: 60,
      fixed: "left",
      align: "center"
    },
    {
      label: "序号",
      type: "index",
      width: 80,
      fixed: "left",
      align: "center"
    },

    // {
    //   label: "SPU",
    //   prop: "spuName",
    //   align: "left",
    //   width: 120
    // },
    {
      label: "加工品",
      prop: "goodsName",
      align: "left",
      showOverflowTooltip: true,
      fixed: "left",
      width: 240
    },

    {
      label: "任务量",
      prop: "taskCount",
      align: "center",
      fixed: "left",

      showOverflowTooltip: true,
      width: 100
    },
    {
      label: "已报工",
      prop: "producedCount",
      align: "center",
      width: 100,
      showOverflowTooltip: true
    },
    {
      label: "已入库",
      prop: "inboundCount",
      align: "center",
      showOverflowTooltip: true,
      width: 100,
      slot: "inboundCount"
      // formatter: row => {
      //   if (row.totalNeedInboundCount && row.totalNeedInboundCount > 0) {
      //     return row.inboundCount;
      //   } else {
      //     return "-";
      //   }
      // }
    },
    {
      label: "可入库数量",
      prop: "canInboundCount",
      align: "center",
      width: 120,
      formatter: row => {
        if (row.totalNeedInboundCount && row.totalNeedInboundCount > 0) {
          return row.canInboundCount;
        } else {
          return "-";
        }
      }
    },

    {
      label: "待领料量",
      prop: "notPickCount",
      align: "center",
      width: 120
    },

    {
      label: "紧急程度",
      prop: "urgentLevel",
      width: 100,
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
      label: "标准工时(分钟)",
      prop: "workHour",
      showOverflowTooltip: true,
      width: 120
    },
    {
      label: "加工车间",
      prop: "workDeptName",
      showOverflowTooltip: true,
      width: 120
    },
    {
      label: "加工员",
      prop: "workerName",
      showOverflowTooltip: true,
      width: 100
    },
    // {
    //   label: "下推时间",
    //   prop: "pushDownTime",
    //   width: 160
    // },
    {
      label: "创建时间",
      prop: "createTime",
      width: 160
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
      label: "编码",
      prop: "code",
      showOverflowTooltip: true,
      width: 160
    },
    {
      label: "领料状态",
      align: "left",
      fixed: "right",
      width: 100,
      formatter: row => {
        if (row.pickedCount == 0) {
          return "未领料";
        } else if (row.pickedCount == row.taskCount) {
          return "已领料";
        } else {
          return "部分领料";
        }
      }
    },
    {
      label: "下推状态",
      fixed: "right",

      align: "center",
      width: 100,
      formatter: row => {
        if (row.pushDownTime) {
          return "已下推";
        } else {
          return "";
        }
      }
    },
    {
      label: "生产状态",
      prop: "count",
      fixed: "right",
      width: 80,
      cellRenderer: ({ row }) => (
        <div>
          {row.status == TaskStatus.notstart ? (
            <span>未开始</span>
          ) : row.status == TaskStatus.processing ? (
            <span class="text-green-300">生产中</span>
          ) : row.status == TaskStatus.pause ? (
            <span class="text-red-500">已挂起</span>
          ) : row.status == TaskStatus.finish ? (
            <span class="text-green-500">已完成</span>
          ) : (
            <span>未知</span>
          )}
        </div>
      )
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
    pageSize: 50,
    pageSizes: [50, 100, 150, 200],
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
        .getItem("dateRange7")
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
    sessionStorage.setItem("dateRange7", formdata.createTime.join(","));
  });
  const onSearch = async () => {
    loading.value = true;
    const { data } = await http_get_array_page("/task/getPretaskOrMainWithTasks", {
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
  const ref_opeartor_dialog = ref();
  const list_all_select = ref([]);

  const openDispatchOperatorDialog = () => {
    addDialog({
      title: "派工",
      width: "60vw",
      draggable: true,
      fullscreenIcon: true,
      closeOnClickModal: false,
      contentRenderer: () => h(Operatorselectdialog, { ref: ref_opeartor_dialog }),
      beforeSure: done => {
        let select_user = ref_opeartor_dialog.value.selectUser;
        list_all_select.value.forEach(task => {
          task.workDeptName = select_user.deptName;
          task.workDeptId = select_user.deptId;
          task.workerName = select_user.nickname;
          task.workerUid = select_user.id;
        });
        //给task绑定userId与加工车间
        http_post("/task/bindWorkDeptAndUser", list_all_select.value)
          .then(res => {
            if (res.code == 200) {
              done();
              message("操作指派成功", { type: "success" });
              onSearch();
            }
          })
          .catch(error => {
            message(error.message, { type: "error" });
          });
      }
    });
  };
  return {
    list_data,
    onSearch,
    loading,
    openDispatchOperatorDialog,
    formdata,
    list_all_select,
    columns_level,
    pagination,
    columns
  };
}
