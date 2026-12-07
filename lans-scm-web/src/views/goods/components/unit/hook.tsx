import { type Ref, onMounted, ref, h } from "vue";
import { getList, saveOrUpdate, delById } from "@/api/system";
import { addDialog } from "@/components/ReDialog";
import type { FormItemProps } from "./types";
import editForm from "./add.vue";
import { message } from "@/utils/message";
export function useUnit() {
  const loading = ref(false);
  //渲染函数中创建对组件或元素的引用
  const formRef = ref();
  const mapData: Ref<Map<string, Unit[]>> = ref(new Map<string, Unit[]>());
  interface Unit {
    id: number;
    name: string;
    parentId: number;
    wd: string;
    createby: string;
  }

  const columns: TableColumnList = [
    {
      label: "ID",
      prop: "id",
      width: 60
    },
    {
      label: "单位名称",
      prop: "name",
      minWidth: 130,
      className: "text-blue-500 font-bold"
    },
    {
      label: "维度",
      prop: "wd",
      minWidth: 130,
      cellRenderer: ({ row, props }) => (
        <el-tag type={row.editable ? "success" : "info"} size={props.size} effect="dark">
          {row.wd}
        </el-tag>
      )
    },
    {
      label: "创建者",
      prop: "createBy",
      minWidth: 130
    },
    {
      label: "创建时间",
      prop: "createTime",
      minWidth: 130
    },
    {
      label: "操作",
      fixed: "right",
      width: 160,
      slot: "operation"
    }
  ];

  async function onSearch() {
    loading.value = true;
    const { data }: { data?: Unit[] } = await getList("/unit/list");
    const map = new Map();
    map.set("全部", []);
    data.forEach(item => {
      if (!map.has(item.wd)) {
        map.set(item.wd, []);
      }
      if (item.parentId != 0) {
        map.get(item.wd).push(item);
        map.get("全部").push(item);
      }
    });
    map.delete("");
    mapData.value = map;
    loading.value = false;
  }
  function openDialog(title = "新增", row?: FormItemProps) {
    addDialog({
      title: `${title}主数据`,
      props: {
        formInline: {
          id: row?.id ?? null,
          name: row?.name ?? "",
          wd: row?.wd ?? ""
        }
      },
      width: "40%",
      draggable: true,
      closeOnClickModal: false,
      contentRenderer: () => h(editForm, { ref: formRef }),
      beforeSure: (done, { options }) => {
        const FormRef = formRef.value.getRef();
        const curData = options.props.formInline as FormItemProps;
        FormRef.validate(valid => {
          if (valid) {
            chores();
          }
        });
        function chores() {
          saveOrUpdate("/unit/saveOrUpdate", curData).then(result => {
            if (result.code == 200) {
              message(`您${title}了名称为${curData.name}的这条数据`, {
                type: "success"
              });
              done();
              onSearch();
            } else {
              message(`发生错误:${result.msg}`, {
                type: "error"
              });
            }
          });
        }
      }
    });
  }
  function handleDelete(row) {
    delById("unit/delById", { id: row.id }).then(res => {
      if (res.code == 200) {
        message(`您删除了ID为${row.id}的这条数据`, { type: "success" });
        onSearch();
      } else {
        message(res.msg + "", { type: "error" });
      }
    });
  }
  onMounted(() => {
    onSearch();
  });
  return { loading, columns, mapData, onSearch, openDialog, handleDelete };
}
