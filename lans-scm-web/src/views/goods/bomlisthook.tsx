import { h, onMounted, reactive, ref } from "vue";
import type { AdaptiveConfig, PaginationProps } from "@pureadmin/table";
import { getPageList, http_get_array } from "@/api/system";
import { addDialog } from "@/components/ReDialog";
import BomReplaceDialog from "./bomreplacedialog.vue";
import { useUserStoreHook } from "@/store/modules/user";
import { EnterpriseType, getBomItemType } from "@/utils/Common";
export function useHooks() {
  const formRef = ref();
  const loading = ref(true);
  const list_left_data = ref([]);

  const enterpriseType = useUserStoreHook().enterpriseType;

  //属性选择弹窗状态---单选
  const attrDialog = reactive<{ visible: boolean; goodsName: string; type: any }>({
    visible: false,
    goodsName: "",
    type: null
  });
  let attrRow: any = null;
  const openAttrDialog = (row: any) => {
    attrRow = row;
    attrDialog.goodsName = row.goods?.name ?? "";
    attrDialog.type = row.type ?? null;
    attrDialog.visible = true;
  };
  const confirmAttr = () => {
    if (attrRow) {
      attrRow.type = attrDialog.type;
    }
    attrDialog.visible = false;
  };

  const columns: TableColumnList = [
    // {
    //   label: "物料编码",
    //   prop: "code",
    //   fixed: true,
    //   minWidth: 100
    // },
    {
      label: "名称",
      prop: "name",
      fixed: true,
      showOverflowTooltip: true,
      align: "left",
      minWidth: 160
    },
    {
      label: "规格",
      prop: "spec",
      showOverflowTooltip: true,

      fixed: true,
      minWidth: 120
    },
    {
      label: "类别",
      prop: "goodsType",
      showOverflowTooltip: true,
      fixed: true,
      minWidth: 100
    },
    // {
    // label: "物料属性",
    // fixed: true,
    // minWidth: 100,
    // formatter: row => convertMaterialType(row.materialType)
    // formatter: row => {
    //   if (row.materialType === MaterilialType.MATERIAL) {
    //     return "物料";
    //   } else if (row.materialType === MaterilialType.FINALPRODUCT) {
    //     return "成品";
    //   } else if (row.materialType === MaterilialType.MIDDLEWARE) {
    //     return "半成品";
    //   } else if (row.materialType === MaterilialType.SUBSTANCE) {
    //     return "辅料";
    //   } else {
    //     return "未知";
    //   }
    // }
    // },

    {
      label: "单位",
      prop: "unit_base",
      minWidth: 100
    },
    {
      label: "bom",
      minWidth: 60,
      formatter: row => {
        if (row.hasBom) {
          return "有";
        } else {
          return "";
        }
      }
    }
    // {
    //   label: "操作",
    //   fixed: "right",
    //   align: "center",
    //   width: 180,
    //   slot: "operation"
    // }
  ];
  const columns_right: TableColumnList = [
    {
      label: "名称",
      prop: "goods.name",
      fixed: true,
      align: "left",
      showOverflowTooltip: true,
      minWidth: 140
      // cellRenderer: ({ row }) => (
      //   <div>
      //     <span>{row.name}</span>
      //   </div>
      // )
    },

    {
      label: "规格",
      prop: "goods.spec",
      fixed: true,
      width: 90
    },
    // {
    //   label: "物料属性",
    //   fixed: true,
    //   minWidth: 90,
    //   formatter: row => {
    //     if (row.goods.materialType === MaterilialType.MATERIAL) {
    //       return "物料";
    //     } else if (row.goods.materialType === MaterilialType.FINALPRODUCT) {
    //       return "成品";
    //     } else if (row.goods.materialType === MaterilialType.MIDDLEWARE) {
    //       return "半成品";
    //     } else if (row.goods.materialType === MaterilialType.SUBSTANCE) {
    //       return "辅料";
    //     } else {
    //       return "未知";
    //     }
    //   }
    // },

    {
      label: "单位",
      prop: "goods.unit_base",
      width: 90
    },
    {
      label: "净料量",
      prop: "count",
      width: 90,
      cellRenderer: ({ row }) => <el-input type="number" min={1} step={2} max={100} v-model={row.count} size="small" />
    },
    {
      label: "替换物",
      width: 90,
      hide: enterpriseType == EnterpriseType.CANYIN, //餐厅就隐藏
      formatter: row => (row.list_replaces?.length > 0 ? row.list_replaces.length : "")
    },
    {
      label: "属性",
      width: 90,
      hide: enterpriseType == EnterpriseType.ZHIZAO, //制造业隐藏
      cellRenderer: ({ row }) => (
        <div
          style={{
            cursor: "pointer",
            minHeight: "24px",
            lineHeight: "22px",
            border: "1px solid var(--el-border-color)",
            borderRadius: "4px",
            fontSize: "12px",
            padding: "0 4px"
          }}
          onClick={() => openAttrDialog(row)}>
          {row.type ? getBomItemType(row.type) : ""}
        </div>
      )
    },
    {
      label: "净料率(%)",
      width: 90,
      hide: enterpriseType == EnterpriseType.ZHIZAO, //制造业隐藏

      cellRenderer: ({ row }) => (
        <el-input type="number" min={1} step={1} max={100} v-model={row.netRate} size="small" />
      )
    },
    {
      label: "操作",
      fixed: "right",
      align: "center",
      width: 90,
      slot: "operation"
    }
  ];
  const pagination = reactive<PaginationProps>({
    total: 0,
    pageSize: 100,
    pageSizes: [100, 150, 200, 300],
    currentPage: 1,
    background: true,
    align: "center",
    size: "small"
  });
  const adaptiveConfig: AdaptiveConfig = {
    /** 表格距离页面底部的偏移量，默认值为 `96` */
    offsetBottom: 56,
    /** 是否固定表头，默认值为 `true`（如果不想固定表头，fixHeader设置为false并且表格要设置table-layout="auto"） */
    fixHeader: true
    /** 页面 `resize` 时的防抖时间，默认值为 `60` ms */
    // timeout: 60
    /** 表头的 `z-index`，默认值为 `100` */
    // zIndex: 100
  };
  function onSizeChange(val) {
    pagination.pageSize = val;
    onSearch();
  }

  function onCurrentChange(val) {
    pagination.currentPage = val;
    onSearch();
  }
  const form = reactive({
    goodsName: null,
    goodsTypeId: null
    // spuId: 0 //全部
  });
  // const list_spu = ref([]);

  onMounted(() => {
    onSearch(); //分页了---那么spu查找也是分页了
    // http_get_array("/goodsSpu/list").then(res => {
    //   if (res.code == 200) {
    //     res.data.unshift({ id: 0, name: "全部" });
    //     list_spu.value = res.data;
    //   }
    // });
  });
  const resetForm = formRef => {
    if (!formRef) return;
    formRef.resetFields();
    pagination.currentPage = 1;
    onSearch();
  };

  const onSearch = async () => {
    loading.value = true;
    // console.log(pagination.pageSize);
    const { data } = await getPageList("/goods/page_middle", {
      currentPage: pagination.currentPage,
      pageSize: pagination.pageSize,
      goodsName: form.goodsName,
      // spuId: form.spuId,
      goodsTypeId: form.goodsTypeId
    });
    pagination.total = data.total;
    pagination.pageSize = data.size;
    pagination.currentPage = data.current;

    data.records?.forEach(item => {
      item.unit_base = item.list_units.find(unit => unit.type == 1)?.currUnitName ?? "";
      // item.unit_order = item.list_units.find(unit => unit.type == 3)?.currUnitName ?? "";
      // item.unit_weight = item.list_units.find(unit => unit.type == 4)?.currUnitName ?? "";
    });

    list_left_data.value = data.records;
    loading.value = false;
  };
  const fromRef = ref();
  function openReplaceDialog(select_sku_left, itemBom) {
    addDialog({
      title: "可替换<" + itemBom.goods.name + ">",
      props: {
        goodsBomId: select_sku_left.id,
        goods1Id: itemBom.goods.id
      },
      width: "40%",
      draggable: true,
      fullscreenIcon: true,
      closeOnClickModal: true,
      contentRenderer: () => h(BomReplaceDialog, { ref: fromRef }),
      beforeSure: (done, { options }) => {
        const list_replaces = fromRef.value.list_replace;
        // console.log(list_replaces);
        // console.log(list_replaces.value);
        const list_result = [];
        list_replaces.forEach(item => {
          list_result.push({
            goodsBomId: select_sku_left.id,
            goods1Id: itemBom.goods.id,
            goods2Id: item.id
          });
        });
        // let url = "/bom/saveOrUpdateBomReplace?goodsBomId=" + select_sku_left.id + "&goods1Id=" + itemBom.goods.id;
        // http_post(url, list_result).then(res => {
        //   if (res.code == 200) {
        //     itemBom.replaceCount = list_result.length;
        //     message("保存成功", { type: "success" });
        //     done();
        //   }
        // });
        itemBom.list_replaces = list_result;
        done();
      }
    });
  }
  return {
    formRef,
    adaptiveConfig,
    loading,
    form,
    resetForm,
    onSizeChange,
    onCurrentChange,
    enterpriseType,
    onSearch,
    openReplaceDialog,
    attrDialog,
    openAttrDialog,
    confirmAttr,
    columns_right,
    list_left_data,
    columns,
    // list_spu,
    pagination
  };
}
