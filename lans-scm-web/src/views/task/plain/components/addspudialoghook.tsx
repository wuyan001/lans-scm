import { ref } from "vue";
import { http_post_array, http_post_array_page } from "@/api/system";
import { message } from "@/utils/message";
export function useHooks() {
  const loading = ref(false);
  const list_skus = ref([]);
  const disabledBeforeToday = time => {
    const today = new Date();
    today.setHours(0, 0, 0, 0); // 清除时间部分，只比较日期
    return time.getTime() < today.getTime();
  };
  const columns: TableColumnList = [
    {
      label: "sku名称",
      prop: "name",
      fixed: "left",
      align: "left",
      minWidth: 180,
      showOverflowTooltip: true
    },
    {
      label: "spu规格",
      prop: "spuSpecs",
      minWidth: 220,
      align: "left",
      fixed: "left",
      showOverflowTooltip: true
    },
    {
      label: "规格",
      prop: "spec",
      width: 120
    },
    {
      label: "类别",
      prop: "goodsType",
      width: 130,
      showOverflowTooltip: true
    },
    {
      label: "单位",
      prop: "unit_base",
      width: 100
    },
    {
      label: "最迟完工时间",
      prop: "finalCompletionTime",
      width: 200,
      cellRenderer: ({ row }) => (
        <el-date-picker
          v-model={row.finalCompletionTime}
          type="date"
          disabledDate={disabledBeforeToday}
          format="YYYY-MM-DD"
          value-format="YYYY-MM-DD"
          placeholder="最迟完工时间"
          size="small"
          clearable
        />
      )
    },

    {
      label: "数量",
      prop: "count",
      minWidth: 100,
      fixed: "right",
      align: "left",
      cellRenderer: ({ row }) => (
        <el-input v-model={row.count} placeholder="请输入数量" clearable type="number" size="small" />
      )
    }
  ];
  const serachSku = options_spu => {
    loading.value = true;
    let url = "/goodsSku/searchSku?currentPage=1&pageSize=100";
    http_post_array_page(url, options_spu)
      .then(res => {
        if (res.code == 200) {
          res.data.records.forEach(item => {
            item.unit_base = item.list_units.find(unit => unit.type == 1)?.currUnitName ?? "";
          });
          list_skus.value = res.data.records;
        } else {
          message(res.msg, { type: "error" });
        }
      })
      .finally(() => {
        loading.value = false;
      });
  };
  return {
    columns,
    list_skus,
    loading,
    serachSku
  };
}
