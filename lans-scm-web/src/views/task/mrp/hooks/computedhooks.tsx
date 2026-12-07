import { onMounted, ref } from "vue";
import { http_get_array, http_post, http_post_array } from "@/api/system";
import { message } from "@/utils/message";
import { handleTree } from "@/utils/tree";
import { storageLocal } from "@pureadmin/utils";
import { ElMessageBox } from "element-plus";
export function useHookds(taskinfo: any, list_ly_count: any) {
  const columns: TableColumnList = [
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
    },

    // {
    //   label: "spu规格",
    //   width: 160,
    //   prop: "spuspecs",
    //   showOverflowTooltip: true
    // },

    {
      label: "库存量",
      prop: "inventoryCount",
      width: 120,
      cellRenderer: ({ row }) => (
        <div class="cursor-pointer select-none">
          {row.inventoryZyCount > 0 ? (
            <>
              <span style="font-family: monospace;">*</span>
              <span>{row.inventoryCount}</span>
            </>
          ) : (
            <span>{row.inventoryCount}</span>
          )}
        </div>
      )
    },
    {
      label: "需求量",
      prop: "requireCount",
      width: 120
    },

    {
      label: "计划领用量",
      width: 120,
      prop: "lyCount",
      cellRenderer: ({ row }) => <div class="cursor-pointer select-none">{row.lyCount}</div>
    },
    {
      label: "计划采购量",
      prop: "purchaseCount",
      width: 120,
      formatter: row => {
        return row.purchaseCount > 0 ? row.purchaseCount : "";
      }
    },

    {
      label: "采购在途量",
      prop: "purchaseInTransitCount",
      width: 120
    },

    {
      label: "在途占用量",
      prop: "purchaseInTransitZyCount",
      width: 120
    },
    {
      label: "总任务量",
      prop: "taskCount",
      width: 120,
      // cellRenderer: ({ row }) => <div class="cursor-pointer select-none">{row.taskCount}</div>
      cellRenderer: ({ row }) => (
        <div class="cursor-pointer select-none">
          {row.taskCount != row.requireCount && !row.hasNodes ? (
            <>
              <span style="font-family: monospace;">*</span>
              <span>{row.taskCount}</span>
            </>
          ) : (
            <span>{row.taskCount}</span>
          )}
        </div>
      )
    },
    {
      label: "单位",
      prop: "unit",
      width: 120
    },
    {
      label: "规格",
      width: 100,
      showOverflowTooltip: true,
      prop: "spec"
    }
    // {
    //   label: "在途数量",
    //   prop: "transitCount",
    //   width: 120
    // },
    // {
    //   label: "在途占用量",
    //   prop: "transitUsageCount",
    //   width: 120
    // },
    // {
    //   label: "可用量",
    //   prop: "availableCount",
    //   width: 120
    // }
  ];
  const list_data = ref([]);
  const loading = ref(false);
  onMounted(() => {
    onSearch();
  });
  // const list_ly_count = ref([]);
  // const showlevel = ref(false);
  const showlevel = ref(sessionStorage.getItem("showlevel1") === "true");
  const list_data_origin = ref([]);
  const onSearch = () => {
    //查询数据
    loading.value = true;
    let url = "";
    if (taskinfo.ptId != -1) {
      url = "/mrp/getMrpDynamicBomItemByPtId?ptId=" + taskinfo.ptId;
    } else if (taskinfo.ptmId != -1) {
      // url = "/mrp/getMrpBomItemByPtmId?ptmId=" + taskinfo.ptmId;
      // url = "/mrp/getMrpDynamicBomItemByPtmId?ptmId=" + taskinfo.ptmId + "&isNested=true";
      url = "/mrp/getMrpDynamicBomItemByPtmId?ptmId=" + taskinfo.ptmId;
    }
    // http_get_array(url)
    http_post_array(url, list_ly_count.value)
      .then(res => {
        list_data_origin.value = JSON.parse(JSON.stringify(res.data));
        if (showlevel.value) {
          list_data.value = handleTree(res.data, null, "pid");
        } else {
          list_data.value = res.data;
        }
      })
      .catch(err => {
        list_ly_count.value = [];
        // onSearch();

        ElMessageBox.alert(err, "提示", {
          confirmButtonText: "确定",
          draggable: true,
          type: "error"
        });
      })
      .finally(() => {
        loading.value = false;
      });
  };
  const changelevel = val => {
    // onSearch();
    const dataCopy = JSON.parse(JSON.stringify(list_data_origin.value));
    //将需求量是0的过滤掉
    if (showlevel.value) {
      list_data.value = handleTree(dataCopy, null, "pid");
    } else {
      list_data.value = dataCopy;
    }
    sessionStorage.setItem("showlevel1", val);
  };
  return { columns, list_data, loading, onSearch, showlevel, changelevel };
}
