import editForm from "../add.vue";
import authForm from "../auth.vue";
import { message } from "@/utils/message";
import { addDialog } from "@/components/ReDialog";
import type { FormItemProps, RolePerm } from "../utils/types";
import type { PaginationProps } from "@pureadmin/table";
import { reactive, ref, onMounted, h, computed } from "vue";
import { ElMessageBox } from "element-plus";
import { getPageList, delById, saveOrUpdate, removeBatchByIds, http_get_array } from "@/api/system";
export function useRole() {
  const formRef = ref();
  const dataList = ref([]);
  const loading = ref(true);
  const multipleSelection = ref([]);
  const single = ref(true);
  const multiple = ref(true);
  const list_data = ref(dataList.value);

  const pagination = reactive<PaginationProps>({
    total: 0,
    pageSize: 10,
    currentPage: 1,
    background: true
  });
  const columns: TableColumnList = [
    {
      type: "selection",
      align: "left"
    },
    {
      label: "主键ID",
      prop: "id",
      width: 100
    },
    {
      label: "角色名称",
      prop: "name",
      width: 150
    },
    {
      label: "标识",
      prop: "tag",
      width: 150
    },
    {
      label: "级别",
      prop: "deptTypeTag",
      width: 150
    },
    {
      label: "类别",
      prop: "cateName",
      width: 150
    },
    {
      label: "创建时间",
      prop: "createTime",
      width: 200
    },
    {
      label: "更新时间",
      prop: "updateTime",
      width: 200
    },

    {
      label: "创建者",
      prop: "createBy",
      width: 100
    },
    {
      label: "更新者",
      prop: "updateBy",
      width: 100
    },
    {
      label: "备注",
      prop: "remark",
      width: 150
    },
    {
      label: "操作",
      fixed: "right",
      width: 180,
      slot: "operation"
    }
  ];
  const buttonClass = computed(() => {
    return ["!h-[20px]", "reset-margin", "!text-gray-500", "dark:!text-white", "dark:hover:!text-primary"];
  });
  function handleDelete(row) {
    delById("/role/delById", { id: row.id }).then(() => {
      message(`您删除了ID为${row.id}的这条数据`, { type: "success" });
      onSearch();
    });
  }

  function delByIds() {
    const ids: any[] = multipleSelection.value.map(item => item.id);
    ElMessageBox.confirm("确定要执行批量删除吗？", "系统提示", {
      confirmButtonText: "确定",
      cancelButtonText: "取消",
      type: "warning",
      dangerouslyUseHTMLString: true,
      draggable: true
    }).then(() => {
      removeBatchByIds("/role/removeBatchByIds", ids).then(res => {
        if (res.code != 200) {
          message(res.msg + "", { type: "error" });
        } else {
          message(`批量删除成功`, { type: "success" });
          onSearch();
        }
      });
    });
  }

  function handleSizeChange(val: number) {
    pagination.currentPage = 1;
    pagination.pageSize = val;
    onSearch();
  }

  function handleCurrentChange(val: number) {
    pagination.currentPage = val;
    onSearch();
  }

  function handleSelectionChange(selection) {
    multipleSelection.value = selection;
    single.value = selection.length != 1;
    multiple.value = !selection.length;
  }

  const updateRow = () => {
    openDialog("编辑", multipleSelection.value[0]);
  };

  async function onSearch() {
    loading.value = true;
    const { data } = await getPageList("/role/page", {
      currentPage: pagination.currentPage,
      pageSize: pagination.pageSize
    });

    dataList.value = data.records;
    list_data.value = data.records;
    pagination.total = data.total;
    pagination.pageSize = data.pageSize;
    // pagination.currentPage = data.currentPage;
    pagination.currentPage = data.current;

    setTimeout(() => {
      loading.value = false;
    }, 500);
  }

  function openDialog(title = "新增角色", row?: FormItemProps) {
    addDialog({
      title: `${title}角色`,
      props: {
        formInline: {
          id: row?.id ?? "",
          name: row?.name ?? "",
          tag: row?.tag ?? "",
          remark: row?.remark ?? "",
          cateId: row?.cateId ?? 0,
          deptTypes_int: row?.deptTypes_int ?? []
        }
      },
      width: "40%",
      draggable: true,
      fullscreenIcon: true,
      closeOnClickModal: false,
      contentRenderer: () => h(editForm, { ref: formRef }),
      beforeSure: (done, { options }) => {
        const FormRef = formRef.value.getRef();
        const curData = options.props.formInline as FormItemProps;
        console.log(curData);

        let deptTypes = curData.deptTypes_int.join(",");
        curData.deptTypes = deptTypes;
        function chores() {
          saveOrUpdate("/role/saveOrUpdate", curData).then(() => {
            message(`您${title}了ID为${curData.id}的这条数据`, {
              type: "success"
            });
            done(); // 关闭弹框
            onSearch(); // 刷新表格数据
          });
        }
        FormRef.validate(valid => {
          if (valid) {
            // 表单规则校验通过
            if (title === "新增") {
              // 实际开发先调用新增接口，再进行下面操作
              chores();
            } else {
              // 实际开发先调用编辑接口，再进行下面操作
              chores();
            }
          }
        });
      }
    });
  }
  function openAuthFormDialog(title = "授权", row?: FormItemProps) {
    addDialog({
      title: `${title}`,
      props: {
        formInline: {
          id: row?.id ?? "",
          role: row?.name ?? "",
          editable: row?.editable ?? false
        }
      },
      width: "45%",
      draggable: true,
      fullscreenIcon: true,
      closeOnClickModal: false,
      contentRenderer: () => h(authForm, { ref: formRef }),
      beforeSure: (done, { options }) => {
        if (row.editable) {
          const curData = options.props.formInline as RolePerm;
          saveOrUpdate("/role/bindPerms", curData).then(() => {
            message(`授权成功`, {
              type: "success"
            });
            done(); // 关闭弹框
          });
        } else {
          message(`属于内置角色,不可编辑`, {
            type: "warning"
          });
        }
      }
    });
  }
  const list_roleCate = ref([]);
  onMounted(() => {
    onSearch();
    //获取角色类别
    http_get_array("/roleCate/list").then(res => {
      if (res.code == 200) {
        list_roleCate.value = res.data;
        list_roleCate.value.unshift({
          id: 0,
          name: "全部"
        });
      }
    });
  });

  return {
    loading,
    columns,
    dataList,
    pagination,
    onSearch,
    updateRow,
    buttonClass,
    single,
    multiple,
    delByIds,
    list_roleCate,
    openDialog,
    openAuthFormDialog,
    handleDelete,
    list_data,
    handleSizeChange,
    handleCurrentChange,
    handleSelectionChange
  };
}
