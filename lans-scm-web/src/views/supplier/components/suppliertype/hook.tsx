import { onMounted, ref, h } from "vue";
import { handleTree } from "@/utils/tree";
import dayjs from "dayjs";
import { getList, saveOrUpdate, delById } from "@/api/system";
import { addDialog } from "@/components/ReDialog";
import { message } from "@/utils/message";
import { usePublicHooks } from "../../../system/hooks";
import type { FormItemProps } from "./types";
import editForm from "./add.vue";

export function useGoodsType() {
  const { tagStyle } = usePublicHooks();
  const formRef = ref();
  const columns: TableColumnList = [
    {
      label: "分类名称",
      prop: "name",
      width: 180,
      align: "left"
    },
    {
      label: "状态",
      prop: "status",
      width: 180,
      cellRenderer: ({ row, props }) => (
        <el-tag size={props.size} style={tagStyle.value(row.status)}>
          {row.status == true ? "启用" : "停用"}
        </el-tag>
      )
    },

    {
      label: "创建时间",
      prop: "createTime",
      width: 180,
      formatter: ({ createTime }) => dayjs(createTime).format("YYYY-MM-DD HH:mm:ss")
    },
    {
      label: "更新时间",
      prop: "updateTime",
      width: 180,
      formatter: ({ updateTime }) => dayjs(updateTime).format("YYYY-MM-DD HH:mm:ss")
    },
    {
      label: "创建人",
      prop: "createBy",
      width: 180
    },
    {
      label: "更改人",
      prop: "updateBy",
      width: 180
    },
    {
      label: "操作",
      prop: "name",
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
    const { data } = await getList("/supplierType/list");
    const newData = data;
    dataList.value = handleTree(newData); // 处理成树结构
    setTimeout(() => {
      loading.value = false;
    }, 500);
  }
  function handleDelete(row) {
    delById("/supplierType/delById", { id: row.id }).then(res => {
      if (res.code != 200) {
        message(res.msg + "", { type: "error" });
      } else {
        message(`您删除了分类为${row.name}的这条数据`, { type: "success" });
        onSearch();
      }
    });
  }
  function openDialog(title = "新增", row?: FormItemProps) {
    addDialog({
      title: `${title}采购类别`,
      props: {
        formInline: {
          id: row?.id ?? "",
          name: row?.name ?? "",
          status: row?.status ?? 1,
          parentId: row?.parentId ?? null
          // path:row?.path??""
        }
      },
      width: "30%",
      draggable: true,
      fullscreenIcon: true,
      closeOnClickModal: false,
      contentRenderer: () => h(editForm, { ref: formRef }),
      beforeSure(done, { options }) {
        const FormRef = formRef.value.getRef();
        const curData = options.props.formInline as FormItemProps;
        FormRef.validate(valid => {
          if (valid) {
            chores();
          }
        });
        function chores() {
          saveOrUpdate("/supplierType/saveOrUpdate", curData).then(() => {
            message(`您${title}了类别名称为${curData.name}的这条数据`, {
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
