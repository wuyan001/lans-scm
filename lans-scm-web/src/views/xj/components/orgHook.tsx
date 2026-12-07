import { ref } from "vue";

import { onMounted } from "vue";
import { getList, saveOrUpdate } from "@/api/system";
import { message } from "@/utils/message";

export function useSetting() {
  const dataList = ref([]);
  const loading = ref(false);

  const columns: TableColumnList = [
    {
      label: "门店",
      prop: "mdName",
      align: "left"
    },
    {
      label: "审批者",
      width: 260,

      cellRenderer: ({ row }) => (
        <el-select size="small" v-model={row.list_uid_sp} multiple clearable placeholder="请选择">
          {row.list_md_users.map(item => {
            return <el-option key={item.id} label={item.nickname} value={item.id} />;
          })}
        </el-select>
      )
    },
    {
      label: "管理者",
      width: 260,
      cellRenderer: ({ row }) => (
        <el-select size="small" v-model={row.list_uid_add} multiple clearable placeholder="请选择">
          {row.list_md_users.map(item => {
            return <el-option key={item.id} label={item.nickname} value={item.id} />;
          })}
        </el-select>
      )
    },
    {
      label: "查看者",
      cellRenderer: ({ row }) => (
        <el-select size="small" v-model={row.list_uid_ck} multiple clearable placeholder="请选择">
          {row.list_md_users.map(item => {
            return <el-option key={item.id} label={item.nickname} value={item.id} />;
          })}
        </el-select>
      )
    },
    {
      label: "密封报价",
      prop: "mfbj",
      cellRenderer: ({ row }) => (
        <el-switch v-model={row.mfbj} inline-prompt size="small" active-text="是" inactive-text="否" />
      )
    },
    {
      label: "操作",
      fixed: "right",
      width: 90,
      slot: "operation"
    }
  ];

  onMounted(() => {
    onSearch();
  });
  const onSearch = async () => {
    loading.value = true;
    const { data } = await getList("/xj/list");
    dataList.value = data;
    loading.value = false;
  };

  const saveMdInfo = async row => {
    loading.value = true;
    const { data } = await saveOrUpdate("/xj/saveOrUpdate", row);
    message("提交成功", { type: "success" });
    loading.value = false;
  };

  return { dataList, loading, columns, saveMdInfo };
}
