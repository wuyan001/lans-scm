import { reactive, h, ref, onMounted } from "vue";
import type { PaginationProps, AdaptiveConfig } from "@pureadmin/table";
import { addDialog } from "@/components/ReDialog";
import AddForm from "./add.vue";
import { getPageList, saveOrUpdate, delById, http_post, http_get } from "@/api/system";
import { message } from "@/utils/message";
import { CustomerAttr } from "@/utils/Common";

export function useColumns() {
  const formRef = ref();
  const loading = ref(true);
  const columns: TableColumnList = [
    {
      type: "index",
      width: 80,
      align: "center",
      fixed: "left"
    },
    {
      label: "客户名称",
      prop: "name",
      fixed: true,
      align: "left",
      minWidth: 220
    },
    {
      label: "客户类别",
      prop: "custTypeName",
      align: "left",
      showOverflowTooltip: true,
      minWidth: 130
    },
    {
      label: "所属机构",
      prop: "deptName",
      align: "left",
      minWidth: 180,
      showOverflowTooltip: true
    },
    // {
    //   label: "区域名称",
    //   prop: "areName",
    //   align: "left",
    //   minWidth: 180,
    //   showOverflowTooltip: true
    // },
    {
      label: "客户属性",
      align: "left",
      width: 180,
      formatter: row => {
        if (row.custAttr == CustomerAttr.ZHOGNDUAN) {
          return "终端客户";
        } else if (row.custAttr == CustomerAttr.QUDAO) {
          return "渠道客户";
        } else if (row.custAttr == CustomerAttr.HEZUO) {
          return "合作伙伴";
        } else {
          return "其他";
        }
      }
    },
    {
      label: "区域名称",
      prop: "areName",
      align: "left",
      width: 180
    },
    {
      label: "地址",
      prop: "custType",
      showOverflowTooltip: true,
      align: "left",
      minWidth: 260,
      formatter: row => {
        if (row.detailAddress != null) {
          return row.address.replaceAll(",", "") + row.detailAddress;
        } else {
          return row.address.replaceAll(",", "");
        }
      }
    },
    {
      label: "电话",
      prop: "mobile",
      minWidth: 160
    },

    // {
    //   label: "创建时间",
    //   prop: "createTime",
    //   minWidth: 120,
    //   showOverflowTooltip: true
    // },
    //
    // {
    //   label: "创建人",
    //   prop: "createBy",
    //   minWidth: 140,
    //   showOverflowTooltip: true
    // },
    {
      label: "操作",
      fixed: "right",
      align: "center",
      width: 180,
      slot: "operation"
    }
  ];

  /** 撑满内容区自适应高度相关配置 */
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
  const pagination = reactive<PaginationProps>({
    total: 0,
    pageSize: 100,
    pageSizes: [100, 150, 200, 300],
    currentPage: 1,
    background: true,
    align: "center",
    size: "small"
  });
  const form = reactive({
    custName: null,
    custCode: null,
    custTypeId: null,
    deptId: null
  });
  const list_data = ref([]);

  async function onSearch() {
    loading.value = true;
    // console.log(pagination.pageSize);
    const { data } = await getPageList("/customer/page", {
      currentPage: pagination.currentPage,
      pageSize: pagination.pageSize,
      custName: form.custName,
      custCode: form.custCode,
      custTypeId: form.custTypeId,
      deptId: form.deptId
    });
    pagination.total = data.total;
    pagination.pageSize = data.size;
    pagination.currentPage = data.current;

    list_data.value = data.records;
    loading.value = false;
  }

  onMounted(() => {
    onSearch();
  });

  //上次商品的类别--默认类别是上次的
  const last_cusTypeId = ref(null);

  function openDialog(title = "创建", row?: any) {
    addDialog({
      title: `${title}客户`,
      props: {
        formInline: row ?? { address: "", custTypeId: last_cusTypeId.value, custAttr: 1 }
      },
      width: "40%",
      draggable: true,
      fullscreenIcon: true,
      // fullscreen: true,
      center: true,
      closeOnClickModal: false,
      contentRenderer: () => h(AddForm, { ref: formRef }),
      beforeSure: (done, { options }) => {
        const curData = options.props.formInline;
        last_cusTypeId.value = curData.custTypeId;

        const list_customer_settle = formRef.value.list_customer_settle;
        curData.list_settle_customer = list_customer_settle;
        formRef.value.getRef().validate(valid => {
          if (valid) {
            http_post("/customer/saveOrUpdate", curData).then(res => {
              if (res.code == 200) {
                done();
                onSearch();
              }
            });
          }
        });
      }
    });
  }

  function handleDelete(row) {
    http_get("/customer/delById", { id: row.id }).then(res => {
      if (res.code != 200) {
        message(res.msg + "", { type: "error" });
      } else {
        message(`您删除了ID为${row.id}的这条数据`, { type: "success" });
        onSearch();
      }
    });
  }

  function onSizeChange(val) {
    pagination.pageSize = val;
    onSearch();
  }

  function onCurrentChange(val) {
    pagination.currentPage = val;
    onSearch();
  }

  const resetForm = formRef => {
    if (!formRef) return;
    formRef.resetFields();
    pagination.currentPage = 1;
    onSearch();
  };
  const exportItems = async () => {};
  return {
    columns,
    pagination,
    adaptiveConfig,
    loading,
    list_data,
    form,
    exportItems,
    resetForm,
    onSizeChange,
    onCurrentChange,
    onSearch,
    openDialog,
    handleDelete
  };
}
