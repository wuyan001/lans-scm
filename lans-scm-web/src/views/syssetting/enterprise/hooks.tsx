import { ref, onMounted, reactive, h } from "vue";
import { getList, saveOrUpdate } from "@/api/system";
import { message } from "@/utils/message";
import { handleTree } from "@/utils/tree";
import { addDialog } from "@/components/ReDialog/index";
import EditFrom from "./add.vue";
import { EnterpriseType, getEnterpriseType } from "@/utils/Common";
export function useEnterprise() {
  const loading = ref(false);
  const addFormRef = ref();
  const columns: TableColumnList = [
    {
      label: "企业名称",
      prop: "enterpriseName",
      align: "left"
    },
    {
      label: "所属行业",
      prop: "enterpriseType",
      align: "center",
      formatter: row => getEnterpriseType(row.enterpriseType)
    },
    {
      label: "联系人",
      prop: "linkman",
      align: "center"
    },
    {
      label: "电话",
      prop: "mobile",
      align: "center"
    },
    {
      label: "创建时间",
      prop: "createTime",
      align: "center"
    },
    {
      label: "到期时间",
      prop: "expireTime",
      align: "center"
    },
    {
      label: "操作",
      fixed: "right",
      width: 180,
      slot: "operation"
    }
  ];
  interface FormItemProps {
    id: number;
    uid: number;
    enterpriseName: string;
    linkman: string;
    mobile: string;
    createTime: string;
    expireTime: string;
    account: string;
    password: string;
    ps: string;
    enterpriseType: number;
  }
  onMounted(() => {
    onSearch();
  });
  const onSearch = async () => {
    loading.value = true;
    const { data } = await getList("/enterprise/list");
    dataList.value = data;
    setTimeout(() => {
      loading.value = false;
    }, 500);
  };

  const openEditDialog = (title = "新增", row?: FormItemProps) => {
    addDialog({
      title: `${title}企业`,
      props: {
        formInline: {
          id: row?.id ?? 0,
          uid: row?.uid ?? 0,
          enterpriseName: row?.enterpriseName ?? "",
          linkman: row?.linkman ?? "",
          mobile: row?.mobile ?? "",
          createTime: row?.createTime ?? "",
          expireTime: row?.expireTime ?? "",
          account: row?.account ?? "",
          password: row?.password ?? "",
          ps: row?.ps ?? "",
          enterpriseType: row?.enterpriseType ?? EnterpriseType.CANYIN
        }
      },
      width: "40%",
      draggable: true,
      fullscreenIcon: true,
      closeOnClickModal: false,
      contentRenderer: () => h(EditFrom, { ref: addFormRef }),
      beforeSure: (done, { options }) => {
        const FormRef = addFormRef.value.getRef();
        const curData = options.props.formInline as FormItemProps;
        FormRef.validate(valid => {
          if (valid) {
            chores();
          }
        });
        function chores() {
          saveOrUpdate("/enterprise/saveOrUpdate", curData).then(res => {
            if (res.code == 200) {
              message(`您${title}了企业名称为${curData.enterpriseName}的这条数据`, {
                type: "success"
              });
              done(); // 关闭弹框
              onSearch(); // 刷新表格数据
            } else {
              message(res.msg, {
                type: "error"
              });
            }
          });
        }
      }
    });
  };
  const dataList = ref([]);
  return {
    columns,
    dataList,
    loading,
    onSearch,
    openEditDialog
  };
}
