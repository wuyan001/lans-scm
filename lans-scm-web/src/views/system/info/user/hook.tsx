import { reactive, ref, computed, onMounted, h, type Ref } from "vue";
import dayjs from "dayjs";
import type { PaginationProps, LoadingConfig } from "@pureadmin/table";
import { getPageList, saveOrUpdate, delById, delBatch, http_post, http_get_array } from "@/api/system";
import type { UserInfo, UserRolePerm } from "./types";
import editForm from "./add.vue";
import authForm from "./auth.vue";
import { addDialog } from "@/components/ReDialog";
import { message } from "@/utils/message";
import { DeptType } from "@/utils/Common";
export function useUser() {
  const formRef = ref();
  const dataList = ref([]);
  const loading = ref(false);
  const ref_table = ref();
  const switchLoadMap = ref({});

  const onChange2 = function (scope) {
    console.log(scope);
  };

  const columns = ref<TableColumnList>([
    {
      type: "index",
      label: "序号",
      align: "left"
    },
    // {
    //   label: "序号",
    //   type: "index",
    //   width: 70,
    //   fixed: "left"
    // },
    // {
    //   label: "用户编号",
    //   prop: "id",
    //   minWidth: 130
    // },
    {
      label: "账号",
      prop: "username",
      minWidth: 130
    },
    {
      label: "昵称",
      prop: "nickname",
      width: 130,
      showOverflowTooltip: true
    },
    {
      label: "性别",
      prop: "sex",
      minWidth: 90,
      cellRenderer: ({ row, props }) => (
        <el-tag size={props.size} type={row.sex === 0 ? "danger" : null} effect="plain">
          {row.sex === 0 ? "女" : "男"}
        </el-tag>
      )
    },
    {
      label: "岗位",
      prop: "roles_str",
      width: 120,
      showOverflowTooltip: true
    },
    // {
    //   label: "角色",
    //   prop: "roles",
    //   width: 250,
    //   cellRenderer: scope =>
    //     scope.row.roles != null && scope.row.roles.length > 0
    //       ? scope.row.roles.map(e => e.name + ":" + e.tag).join(",")
    //       : "没有角色"
    // },
    // {
    //   label: "权限",
    //   prop: "perms",
    //   width: 250,
    //   cellRenderer: scope =>
    //     scope.row.perms != null && scope.row.perms.length > 0
    //       ? scope.row.perms.map(e => e.name + ":" + e.tag).join(",")
    //       : "没有权限"
    // },
    {
      label: "手机号码",
      prop: "mobile",
      minWidth: 90
    },
    {
      label: "状态",
      prop: "enabled",
      minWidth: 90,
      cellRenderer: scope => (
        <el-switch
          size={scope.props.size === "small" ? "small" : "default"}
          loading={switchLoadMap.value[scope.index]?.loading}
          v-model={scope.row.enabled}
          active-value={true}
          inactive-value={false}
          active-text="已开启"
          inactive-text="已关闭"
          inline-prompt
          onChange={() => onChange(scope as any)}
        />
      )
    },
    {
      label: "创建时间",
      minWidth: 90,
      prop: "createTime",
      formatter: ({ createTime }) => dayjs(createTime).format("YYYY-MM-DD HH:mm:ss")
    }
  ]);
  const currDept = ref<any>({ type: DeptType.QY, id: 0, inventoryId: 0 });
  onMounted(() => {
    onSearch();
  });
  const onSearch = async () => {
    loading.value = true;
    const { data } = await http_get_array("/user/getUserByDeptId", {
      type: currDept.value.type,
      deptId: currDept.value.id,
      inventoryId: currDept.value.inventoryId
    });
    dataList.value = data;

    loading.value = false;
  };
  function openDialog(title = "新增", row?: UserInfo) {
    addDialog({
      title: `${title}用户`,
      props: {
        formInline: {
          id: row?.id ?? 0,
          username: row?.username ?? "",
          nickname: row?.nickname ?? "",
          password: row?.password ?? "",
          enabled: row?.enabled ?? true,
          type: row?.type ?? 0,
          inventoryId: row?.inventoryId ?? 0,
          sex: row?.sex ?? 0,
          mobile: row?.mobile ?? "",
          // email: row?.email ?? "",
          deptId: row?.deptId ?? null //默认选择
        }
      },
      width: "40%",
      draggable: true,
      fullscreenIcon: true,
      closeOnClickModal: true,
      contentRenderer: () => h(editForm, { ref: formRef }),
      beforeSure: (done, { options }) => {
        const FormRef = formRef.value.getRef();
        const curData = options.props.formInline as UserInfo;
        function chores() {
          http_post("/user/updateUserInfo?type=" + currDept.value.type, curData).then(() => {
            message(`您${title}了名称为${curData.nickname}的这条数据`, {
              type: "success"
            });
            done(); // 关闭弹框
            onSearch(); // 刷新表格数据
          });
        }
        FormRef.validate(valid => {
          if (valid) {
            // console.log("curData", curData);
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

  function openAuthFormDialog(row?: UserRolePerm) {
    addDialog({
      title: `分配 ${row.nickname} 用户的角色`,
      props: {
        formInline: {
          id: row?.id ?? "",
          roles: row?.roles ?? [],
          username: row?.username ?? ""
        }
      },
      width: "400px",
      draggable: true,
      fullscreenIcon: true,
      closeOnClickModal: false,
      contentRenderer: () => h(authForm, { ref: formRef }),
      beforeSure: (done, { options }) => {
        const curData = options.props.formInline as UserInfo;
        console.log(curData);
        saveOrUpdate("/user/bindRoles", curData).then(() => {
          message(`绑定成功`, {
            type: "success"
          });
          done(); // 关闭弹框
        });
      }
    });
  }

  onMounted(() => {
    // onSearch();
  });
  const buttonClass = computed(() => {
    return ["!h-[20px]", "reset-margin", "!text-gray-500", "dark:!text-white", "dark:hover:!text-primary"];
  });

  const handleDelete = row => {
    delById("/user/delById", { id: row.id }).then(() => {
      message(`您删除了名称为${row.username}的这条数据`, {
        type: "success"
      });
      onSearch();
    });
  };

  return {
    loading,
    columns,
    dataList,
    ref_table,
    openDialog,
    onSearch,
    currDept,
    handleDelete,
    openAuthFormDialog
  };
}
