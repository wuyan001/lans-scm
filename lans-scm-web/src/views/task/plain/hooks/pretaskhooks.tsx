import { h, onBeforeMount, onBeforeUnmount, onMounted, reactive, ref } from "vue";
import type { PaginationProps } from "@pureadmin/table";
import dayjs from "dayjs";
import { http_get_array_page, http_post } from "@/api/system";
import { addDialog } from "@/components/ReDialog";
import Addspudialog from "../components/addspudialog.vue";
import Addskudialog from "../components/addskudialog.vue";
import EditTaskDialog from "../components/editskudialog.vue";
import BomDialog from "../tabs/bomSureDiaolg.vue";
import { message } from "@/utils/message";
import { ElMessageBox } from "element-plus";
import { getUrgentLevelStr, OrderExecuteState, UrgentLevel } from "@/utils/Common";

export function useHooks() {
  const list_data = ref([]);
  const loading = ref(false);
  const list_spu = ref([]);
  const columns: TableColumnList = [
    // {
    //   type: "expand",
    //   slot: "expand",
    //   fixed: "left"
    // },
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
    {
      label: "执行进度",
      minWidth: 90,
      fixed: "left",

      showOverflowTooltip: true,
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
      width: 120,
      formatter: row => dayjs(row.createTime).format("YYYY年MM月DD日")
    },
    {
      label: "项目名称",
      prop: "name",
      align: "left",
      showOverflowTooltip: true,
      width: 240
    },
    {
      label: "加工品名称",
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
      width: 80
    },
    {
      label: "已生产量",
      prop: "producedCount",
      width: 80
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
      label: "紧急程度",
      prop: "urgentLevel",
      minWidth: 120,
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
      label: "采购下推次数",
      width: 100,
      prop: "purchasePushedCount"
    },
    {
      label: "生产下推次数",
      width: 100,
      prop: "processPushedCount"
    },

    {
      label: "编码",
      width: 160,
      prop: "code",
      showOverflowTooltip: true
    },
    {
      label: "操作",
      width: 150,
      slot: "operation",
      fixed: "right"
    }

    // {
    //   label: "项目名称",
    //   prop: "projectName",
    //   align: "left",
    //   width: 120
    // },

    // {
    //   label: "SKU规格",
    //   prop: "simpleSpuSpecs",
    //   align: "left",
    //   minWidth: 220,
    //   showOverflowTooltip: true
    // },

    // {
    //   label: "制单人",
    //   prop: "createBy",
    //   showOverflowTooltip: true,
    //   width: 130
    // },

    // {
    //   label: "操作",
    //   fixed: "right",
    //   align: "center",
    //   width: 180,
    //   slot: "operation"
    // }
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
      label: "加工品",
      prop: "goodsName",
      fixed: "left",
      align: "left",
      minWidth: 320
    },
    {
      label: "规格",
      prop: "spuSpecs",
      fixed: "left",
      align: "left",
      showOverflowTooltip: true,
      width: 100
    },

    {
      label: "SPU规格",
      prop: "spuspecs",
      fixed: "left",
      align: "left",
      minWidth: 120,
      showOverflowTooltip: true
    },
    {
      label: "单位",
      prop: "unit",
      fixed: "left",
      width: 120
    },
    {
      label: "任务量",
      prop: "taskCount",
      fixed: "left",
      width: 120
    },
    {
      label: "领用量",
      prop: "count",
      fixed: "left",
      width: 120
    },
    {
      label: "已生产量",
      prop: "count",
      fixed: "left",
      width: 120
    },
    {
      label: "生产中",
      prop: "count",
      fixed: "left",
      width: 120
    }
  ];
  const startTime = dayjs().subtract(7, "day").format("YYYY-MM-DD");
  const endTime = dayjs().add(1, "day").format("YYYY-MM-DD");
  const formdata = reactive({
    createTime: [startTime, endTime] as [string, string],
    deptId: "",
    //执行进度: ""为全部
    executeState: "" as number | string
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
        .getItem("dateRange5")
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
    sessionStorage.setItem("dateRange5", formdata.createTime.join(","));
  });
  const onSearch = async () => {
    loading.value = true;
    const { data } = await http_get_array_page("/pretask/listPreTask", {
      startTime: formdata.createTime[0],
      endTime: formdata.createTime[1],
      executeState: formdata.executeState,
      currentPage: pagination.currentPage,
      pageSize: pagination.pageSize
    });
    pagination.total = data.total;
    pagination.pageSize = data.size;
    pagination.currentPage = data.current;
    list_data.value = data.records;
    loading.value = false;
  };
  const ref_addtask = ref();
  const ref_addtask2 = ref();
  const ref_edittask = ref();
  const openAddSkuDialog = () => {
    addDialog({
      title: "添加SKU",
      props: {},
      width: "60%",
      draggable: true,
      fullscreenIcon: true,
      // fullscreen: true,
      center: true,
      contentRenderer: () => h(Addspudialog, { ref: ref_addtask }),
      beforeSure(done, { options, index }) {
        let list_skus = ref_addtask.value.list_skus?.filter(item => item.count > 0);
        if (list_skus.length == 0) {
          message("请选择要添加的SKU或数量", { type: "warning" });
        } else {
          //1.输入项目名称
          //进行弹窗
          ElMessageBox.prompt("请输入计划名称", "提示", {
            // ElMessageBox.confirm("确认生成生产计划吗？", "提示", {
            confirmButtonText: "确定",
            cancelButtonText: "取消",
            inputPattern: /\S+/, // 匹配至少一个任意字符（非空）
            inputErrorMessage: "组计划名称属于必填项", // 自定义错误提示
            draggable: true
          }).then(({ value }) => {
            if (!value || value.trim() == "") {
              return message("请输入计划名称", { type: "warning" });
            }
            //1.构建pretask
            let list_pretask = [];
            list_skus.forEach(sku => {
              list_pretask.push({
                goodsId: sku.id,
                count: sku.count,
                name: value,
                unit: sku.unit_base,
                finalCompletionTime: sku.finalCompletionTime
              });
            });
            http_post("/pretask/addPreTask", list_pretask).then(res => {
              if (res.code == 200) {
                message("创建任务成功", { type: "success" });
                done();
                onSearch();
              }
            });
          });
        }
      }
    });
  };
  const openEditSkuDialog = pretask => {
    addDialog({
      title: "编辑",
      props: {
        pretask: { ...pretask }
      },
      width: "60%",
      draggable: true,
      fullscreenIcon: true,
      center: true,
      contentRenderer: () => h(EditTaskDialog, { ref: ref_edittask }),
      beforeSure(done, { options }) {
        //在这里进行校验
        let pretask2 = options.props.pretask;
        if (!pretask2.count || pretask2.count <= 0) {
          return message("数量不能小于0", { type: "warning" });
        }
        //进行更新
        http_post("/pretask/updatePreTask", pretask2).then(res => {
          if (res.code == 200) {
            message("更新成功", { type: "success" });
            done();
            onSearch();
          }
        });
      }
    });
  };
  const openAddSkuDialog2 = () => {
    addDialog({
      title: "新增",
      width: "50%",
      draggable: true,
      fullscreenIcon: true,
      center: true,
      contentRenderer: () => h(Addskudialog, { ref: ref_addtask2 }),
      beforeSure(done) {
        let list_skus = ref_addtask2.value.list_skus?.filter(item => item.count > 0);
        if (list_skus.length == 0) {
          message("请选择要添加的SKU或数量", { type: "warning" });
        } else {
          //进行弹窗
          ElMessageBox.prompt("请输入组计划名称", "提示", {
            confirmButtonText: "确定",
            cancelButtonText: "取消",
            inputPattern: /\S+/, // 匹配至少一个任意字符（非空）
            inputErrorMessage: "组计划名称属于必填项", // 自定义错误提示
            draggable: true
          }).then(({ value }) => {
            if (!value || value.trim() == "") {
              return message("请输入计划名称", { type: "warning" });
            }

            //1.构建pretask
            let list_pretask = [];
            list_skus.forEach(sku => {
              list_pretask.push({
                goodsId: sku.id,
                name: value,
                count: sku.count,
                unit: sku.unit_base,
                finalCompletionTime: sku.finalCompletionTime
              });
            });
            http_post("/pretask/addPreTask", list_pretask).then(res => {
              if (res.code == 200) {
                message("创建任务成功", { type: "success" });
                done();
                onSearch();
              }
            });
          });
        }
      }
    });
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
      }
    });
  };
  return {
    list_data,
    onSearch,
    list_spu,
    loading,
    formdata,
    columns_level,
    pagination,
    openAddSkuDialog,
    openEditSkuDialog,
    openAddSkuDialog2,
    columns
  };
}
