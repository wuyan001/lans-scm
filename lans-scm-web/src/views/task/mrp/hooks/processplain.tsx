import { onMounted, ref } from "vue";
import { http_post_array } from "@/api/system";
import { message } from "@/utils/message";
import { MaterilialTypes } from "@/utils/Common";
import { handleTree } from "@/utils/tree";
export function useHooks(taskinfo: any, list_ly_count: any) {
  const list_data = ref([]);
  const loading = ref(false);
  const columns: TableColumnList = [
    // {
    //   type: "selection",
    //   width: 60,
    //   fixed: "left",
    //   selectable: row => {
    //     return row.requireCount != 0;
    //   }
    // },
    {
      label: "序号",
      type: "index",
      width: 80,
      fixed: "left",
      align: "center"
    },
    {
      label: "物料名称",
      width: 260,
      align: "left",
      showOverflowTooltip: true,
      prop: "goodsName"
      // cellRenderer: ({ row }) => (
      //   <span>
      //     {row.requireCount == 0 ? <span class="text-gray-400">{row.goodsName}</span> : <span>{row.goodsName}</span>}
      //   </span>
      // )
    },
    {
      label: "规格",
      showOverflowTooltip: true,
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
      prop: "taskCount",
      width: 120
    },
    {
      label: "任务量",
      prop: "requireCount",
      width: 120
    },
    {
      label: "任务下推量",
      prop: "taskPushedCount",
      width: 120
    },
    {
      label: "领用量",
      prop: "taskLyCount",
      width: 120
    },
    {
      label: "上级减免量",
      prop: "upperSockedCount",
      width: 120
    }
    // // 当需求量大于库存量时----库存领用就等于库存量
    // //当需求量小于库存量时-----库存领用就不等于库存量----库存量大,库存领用是等于需求量的
    // {
    //   label: "库存领用",
    //   prop: "lyCount",
    //   width: 120
    // },
    // {
    //   label: "受上级储备量",
    //   prop: "upperSockedCount",
    //   width: 120
    // }
  ];
  onMounted(() => {
    onSearch();
  });
  // const showlevel = ref(false);
  const showlevel = ref(sessionStorage.getItem("showlevel2") === "true");

  const list_data_origin = ref([]);
  const list_data_all = ref([]);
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
          // list_data.value = res.data;
          list_data_all.value = [...res.data];
          let temp_data = res.data.filter(
            item => item.hasNodes && item.materialTypes.includes(MaterilialTypes.PROCESSSELF)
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
    sessionStorage.setItem("showlevel2", val);
  };
  return {
    loading,
    list_data,
    columns,
    onSearch,
    list_data_all,
    showlevel,
    changelevel
  };
}
