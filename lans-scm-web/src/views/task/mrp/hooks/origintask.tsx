import { onMounted, ref } from "vue";
import { http_get_array } from "@/api/system";
import { MaterilialTypes } from "@/utils/Common";
import { message } from "@/utils/message";

export function useHooks(taskinfo: any, list_ly_count: any) {
  const columns: TableColumnList = [
    {
      label: "序号",
      type: "index",
      width: 80,
      fixed: "left",
      align: "center"
    },
    {
      label: "编码",
      prop: "code",
      width: 160
    },
    {
      label: "来源",
      align: "left",
      width: 120
    },
    {
      label: "加工品",
      prop: "goodsName",
      align: "left",
      showOverflowTooltip: true,
      width: 260
    },

    // {
    //   label: "SKU规格",
    //   prop: "spuSpecs",
    //   align: "left",
    //   minWidth: 220,
    //   showOverflowTooltip: true
    // },
    {
      label: "数量",
      prop: "count",
      width: 120
    },
    {
      label: "单位",
      prop: "unit",
      width: 120
    },
    {
      label: "制单人",
      prop: "createBy",
      showOverflowTooltip: true,
      width: 130
    },
    {
      label: "创建时间",
      prop: "createTime",
      width: 160
    },
    {
      label: "最迟完工时间",
      prop: "finalCompletionTime",
      width: 160
    }
  ];
  const list_data = ref([]);
  const loading = ref(false);
  onMounted(() => {
    onSearch();
  });
  const onSearch = () => {
    //查询数据
    loading.value = true;
    let url = "";
    if (taskinfo.ptId != -1) {
      url = "/pretask/listByPtId?ptId=" + taskinfo.ptId;
    } else if (taskinfo.ptmId != -1) {
      url = "/pretask/listByPtmId?ptmId=" + taskinfo.ptmId;
    }
    http_get_array(url)
      .then(res => {
        if (res.code == 200) {
          list_data.value = res.data;
        } else {
          message(res.msg, { type: "error" });
        }
      })
      .finally(() => {
        loading.value = false;
      });
  };
  return { columns, list_data, loading };
}
