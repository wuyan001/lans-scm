import { useDetail } from "@/utils/routerskip";

export function useTemplate() {
  const { toDetail } = useDetail();
  const skip = template => {
    toDetail({ templateId: template.id }, "query", "CgTemplateDetail", "/xj/cust/templateDetail", template.name);
  };
  const columns: TableColumnList = [
    {
      label: "序号",
      type: "index",
      align: "center"
    },
    {
      prop: "name",
      label: "模板名称",
      cellRenderer: ({ row }) => (
        <el-link type="primary" onClick={() => skip(row)}>
          {row.name}
        </el-link>
      )
    },
    {
      prop: "cgName",
      label: "采购员"
    },
    {
      prop: "count",
      label: "数量"
    },
    {
      prop: "updateTime",
      label: "更新时间"
    },
    {
      prop: "ps",
      label: "模板描述"
    },
    {
      label: "操作",
      slot: "operation",
      fixed: "right",
      width: 90
    }
  ];
  return { columns };
}
