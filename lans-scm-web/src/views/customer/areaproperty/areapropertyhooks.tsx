import { onMounted, ref, h } from "vue";
import { getList, saveOrUpdate, delById, http_get, http_get_array } from "@/api/system";
import { addDialog } from "@/components/ReDialog/index";
import { message } from "@/utils/message";
import editForm from "./add.vue";

export function useAreaProperty() {
  const formRef = ref();
  const columns: TableColumnList = [
    {
      type: "index",
      width: 80,
      align: "center",
      fixed: "left"
    },
    {
      label: "区域名称",
      prop: "name",
      width: 180,
      align: "left"
    },

    {
      label: "备注",
      prop: "ps",
      minWidth: 200,
      align: "left",
      showOverflowTooltip: true
    },
    {
      label: "更新时间",
      prop: "updateTime",
      width: 180
    },
    {
      label: "更改人",
      prop: "updateBy",
      width: 120,
      showOverflowTooltip: true
    },
    {
      label: "操作",
      prop: "operation",
      width: 180,
      fixed: "right",
      slot: "operation"
    }
  ];
  const loading = ref(true);
  const dataList = ref([]);

  onMounted(() => {
    onSearch();
  });

  async function onSearch() {
    loading.value = true;
    const { data } = await getList("/customerAre/list");
    dataList.value = data || [];
    setTimeout(() => {
      loading.value = false;
    }, 500);
  }

  function handleDelete(row: any) {
    http_get_array("/customerAre/delById", { id: row.id }).then(res => {
      if (res.code != 200) {
        message(res.msg + "", { type: "error" });
      } else {
        message(`您删除了区域名称为${row.name}的这条数据`, { type: "success" });
        onSearch();
      }
    });
  }

  function openDialog(title = "新增", row?: any) {
    addDialog({
      title: `${title}区域属性`,
      props: {
        formInline: {
          id: row?.id ?? "",
          name: row?.name ?? "",
          ps: row?.ps ?? ""
        }
      },
      width: "30%",
      draggable: true,
      fullscreenIcon: true,
      closeOnClickModal: false,
      contentRenderer: () => h(editForm, { ref: formRef }),
      beforeSure(done, { options }) {
        const FormRef = formRef.value.getRef();
        const curData = options.props.formInline;
        FormRef.validate(valid => {
          if (valid) {
            chores();
          }
        });
        function chores() {
          saveOrUpdate("/customerAre/saveOrUpdate", curData).then(() => {
            message(`您${title}了区域名称为${curData.name}的这条数据`, {
              type: "success"
            });
            done(); // 关闭弹框
            onSearch(); // 刷新表格数据
          });
        }
      }
    });
  }

  return { columns, loading, dataList, onSearch, openDialog, handleDelete };
}
