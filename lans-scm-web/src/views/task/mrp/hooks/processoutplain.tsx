import { onMounted, ref } from "vue";
import { http_get_array, http_post_array } from "@/api/system";
import { message } from "@/utils/message";
import { MaterilialTypes } from "@/utils/Common";
import { handleTree } from "@/utils/tree";
export function useHooks(taskinfo: any, list_ly_count: any) {
  const list_data = ref([]);
  const loading = ref(false);
  const columns: TableColumnList = [
    {
      type: "selection",
      width: 60,
      fixed: "left"
    },
    {
      label: "序号",
      type: "index",
      width: 80,
      fixed: "left",
      align: "center"
    },
    {
      label: "物料名称",
      minWidth: 160,
      align: "left",
      prop: "goodsName"
    },
    {
      label: "规格",
      width: 160,
      prop: "spec"
    },
    // {
    //   label: "spu规格",
    //   minWidth: 160,
    //   prop: "spuSpecs",
    //   align: "left",
    //   showOverflowTooltip: true
    // },
    {
      label: "单位",
      prop: "unit",
      width: 120
    },
    {
      label: "总任务量",
      prop: "countTotalTask",
      width: 120,
      showOverflowTooltip: true
    },
    {
      label: "任务量",
      prop: "requireCount",
      width: 120,
      showOverflowTooltip: true
    }
  ];
  onMounted(() => {
    onSearch();
  });
  const showlevel = ref(false);
  const list_data_origin = ref([]);
  const onSearch = () => {
    //查询数据
    loading.value = true;
    let url = "";
    if (taskinfo.ptId != -1) {
      url = "/mrp/getMrpDynamicBomItemByPtId?ptId=" + taskinfo.ptId;
    } else if (taskinfo.ptmId != -1) {
      // url = "/mrp/getMrpProcessPlainByPtmId?ptmId=" + taskinfo.ptmId;
      // url = "/mrp/getMrpBomItemByPtmId?ptmId=" + taskinfo.ptmId;
      url = "/mrp/getMrpDynamicBomItemByPtmId?ptmId=" + taskinfo.ptmId;
    }
    // http_get_array(url)
    http_post_array(url, list_ly_count.value)
      .then(res => {
        if (res.code == 200) {
          //将委外的计划过滤出来
          // list_data.value = res.data;
          let temp_data = res.data.filter(
            item => item.hasNodes && item.materialTypes.includes(MaterilialTypes.PROCESSOUT)
          );
          list_data_origin.value = JSON.parse(JSON.stringify(temp_data));
          if (showlevel.value) {
            list_data.value = handleTree(temp_data, null, "pid");
          } else {
            list_data.value = temp_data;
          }
        } else {
          message(res.msg, { type: "error" });
        }
      })
      .finally(() => {
        loading.value = false;
      });
  };
  const changelevel = val => {
    // onSearch();
    const dataCopy = JSON.parse(JSON.stringify(list_data_origin.value));
    if (showlevel.value) {
      list_data.value = handleTree(dataCopy, null, "pid");
    } else {
      list_data.value = dataCopy;
    }
  };
  return {
    loading,
    list_data,
    columns,
    showlevel,
    changelevel
  };
}
