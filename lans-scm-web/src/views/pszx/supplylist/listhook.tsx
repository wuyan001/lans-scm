import { addDialog } from "@/components/ReDialog";
import { ref, h, onMounted, computed, reactive } from "vue";
import { http } from "@/utils/http";
import editTab from "@/views/goodssource/components/relatgoods/addGoods.vue";
import excludeMds from "./dialogExcludMds.vue";
import BatchOperaionDialog from "./dialogBatchOperation.vue";
import DialoggoodsSource from "./dialogShipping.vue";
import { message } from "@/utils/message";
import { getList, delById, http_post, http_get, http_get_array, getPageList } from "@/api/system";
import { saveOrUpdate } from "@/api/system";
import Check from "@iconify-icons/ep/check";
import EditPen from "@iconify-icons/ep/edit-pen";
import ExcelJS from "exceljs";
import { saveAs } from "file-saver";
import { useDetail } from "@/utils/routerskip";
import { goodsSource } from "@/utils/Common";
import type { PaginationProps } from "@pureadmin/table";

export function useHook() {
  const formRef = ref();
  const mdRef = ref();
  const goodsName = ref("");
  const { toDetail } = useDetail();
  const editMap = ref({});
  const activeIndex = ref(-1);
  //计算属性,返回一个函数
  const editing = computed(() => {
    return index => {
      return editMap.value[index]?.editing;
    };
  });

  function onMouseleave(index) {
    editing.value[index] ? (activeIndex.value = index) : (activeIndex.value = -1);
  }

  const iconClass = computed(() => {
    return (index, other = false) => {
      return [
        "cursor-pointer",
        "ml-2",
        "transition",
        "delay-100",
        other ? ["hover:scale-110", "hover:text-red-500"] : editing.value(index) && ["scale-150", "text-red-500"]
      ];
    };
  });

  function onEdit(row, index) {
    editMap.value[index] = Object.assign({ ...row, editing: true });
  }

  const enterPrice = (e, row, index) => {
    if (e.keyCode == 13) {
      updatePrice(row, index);
    }
  };
  const updatePrice = async (row, index) => {
    const res = await saveOrUpdate("/goodsSupplier/updateSupplierGoodsPirce", row);
    if (res.code == 200) {
      editMap.value[index].editing = false;
      message("价格更新成功", { type: "success" });
    }
  };

  const selectCk = (supplierGoods, inventoryId) => {
    let inventory = list_inventorys.value.find(item => item.id == inventoryId);
    supplierGoods.inventoryItems = {
      inventoryId: inventory.id,
      inventoryName: inventory.inventoryName,
      goodsId: supplierGoods.goodsid,
      deptId: inventory.deptId,
      enterpriseId: inventory.enterpriseId
    };
    //在这里进行一次提交
    http_post("/inventoryItem/bind_pszx", supplierGoods.inventoryItems).then(res => {
      if (res.code == 200) {
        // supplierGoods.bind = true
        supplierGoods.inventoryItems.id = res.data; //赋值id
        message("绑定成功", { type: "success" });
      } else {
        message(res.msg + "", { type: "error" });
      }
    });
  };
  const onChangeDailyXy = val => {
    loading.value = true;
    const row = val.row;
    http_post("/goodsSupplier/changeDaliyXjFlag", row)
      .then(res => {
        if (res.code == 200) {
          message("操作成功", { type: "success" });
        } else {
          message(res.msg, { type: "error" });
          row.dailXj = !row.dailXj;
        }
      })
      .catch(error => {
        message(error);
        row.dailXj = !row.dailXj;
      })
      .finally(() => {
        loading.value = false;
      });
  };
  const gotoGoodsPrice = row => {
    toDetail(
      {
        supplierGoodsId: row.id
      },
      "params",
      "SupplierGoodsPrice",
      "/pszx/supplylist/suppliergoodsprice/:supplierGoodsId",
      "商品价格"
    );
  };
  const columns: TableColumnList = [
    {
      type: "selection",
      width: 40,
      align: "center"
    },
    {
      label: "序号",
      type: "index",
      width: 80,
      align: "center"
    },
    {
      label: "商品名称",
      prop: "goods.name",
      showOverflowTooltip: true,
      align: "left",
      width: 360
    },
    {
      label: "规格",
      prop: "goods.spec",
      showOverflowTooltip: true,
      align: "left",
      minWidth: 60
    },

    {
      label: "单位",
      prop: "goods.unit_base",
      minWidth: 40,
      align: "left"
    },
    {
      label: "门店方案",
      cellRenderer: ({ row }) => (
        <el-button link type="primary" size="small" onClick={() => gotoGoodsPrice(row)}>
          编辑
        </el-button>
      ),
      width: 120
    },
    {
      label: "统一售价",
      width: 180,
      align: "center",
      cellRenderer: ({ row, index }) => (
        <div
          class="flex-bc w-full h-[32px]"
          onMouseenter={() => (activeIndex.value = index)}
          onMouseleave={() => onMouseleave(index)}>
          {!editing.value(index) ? (
            <p style={{ color: row.standardPrice ? "inherit" : "red" }}>
              {row.standardPrice ? row.goodsPrice : "有多个价格"}
            </p>
          ) : (
            <>
              <el-input v-model={row.goodsPrice} type="number" min="0.1" onKeypress={e => enterPrice(e, row, index)} />
              <iconify-icon-offline
                icon={Check}
                class={iconClass.value(index)}
                onClick={() => updatePrice(row, index)}
              />
            </>
          )}
          <iconify-icon-offline
            v-show={activeIndex.value === index && !editing.value(index)}
            icon={EditPen}
            class={iconClass.value(index, true)}
            onClick={() => onEdit(row, index)}
          />
        </div>
      )
    },
    // {
    //   label: "排除门店",
    //   width: 120,
    //   cellRenderer: ({row}) => (
    //     <el-link onclick={() => openDialogMd(row)} className="cursor-pointer" style={{fontSize: '13px'}}>
    //       共{row.excludeMdIds ? row.excludeMdIds?.split(',').length : 0}家
    //     </el-link>
    //   )
    // },
    // {
    //   label: "仓库",
    //   prop: "inventoryItems.inventoryName",
    //   cellRenderer: ({ row }) => (
    //     <>
    //       {row.inventoryItems.id ? (
    //         <span>{row.inventoryItems.inventoryName}</span>
    //       ) : (
    //         <el-select
    //           placeholder="选择仓库"
    //           v-model={row.inventoryItems.inventoryId}
    //           onChange={inventoryId => selectCk(row, inventoryId)}
    //         >
    //           {list_inventorys.value.map(item => (
    //             <el-option
    //               label={item.inventoryName}
    //               value={item.id}
    //               key={item.id}
    //             ></el-option>
    //           ))}
    //         </el-select>
    //       )}
    //     </>
    //   )
    // },
    {
      label: "货源",
      width: 80,
      cellRenderer: ({ row }) => (
        <div class="text-blue-500 cursor-pointer" onclick={() => changegoodsSource(row)}>
          {row.goodsSource === 1 ? "仓库" : "外采"}
        </div>
      )
    },
    {
      label: "日询价",
      width: 80,
      cellRenderer: scope => (
        <el-switch
          size="small"
          v-model={scope.row.dailyXj}
          active-value={true}
          inactive-value={false}
          active-text="是"
          inactive-text="否"
          disabled={scope.row.goodsSource === 1}
          inline-prompt
          onChange={() => onChangeDailyXy(scope as any)}
        />
      )
    },

    {
      label: "操作",
      width: 80,
      slot: "operation",
      fixed: "right"
    }
  ];
  const loading = ref(false);
  const dataList = ref([]);
  const list_inventorys = ref([]);
  const supplier_pszx = ref({ id: 0 });

  const pagination = reactive<PaginationProps>({
    total: 0,
    currentPage: 1,
    pageSize: 100,
    pageSizes: [100, 150, 200, 300],
    background: true,
    align: "center",
    size: "small"
  });

  async function onSearch() {
    loading.value = true;
    getPageList("/pszx/supplyList/list2", {
      goodsName: goodsName.value,
      currentPage: pagination.currentPage,
      pageSize: pagination.pageSize
    })
      .then(res => {
        if (res.code == 200) {
          dataList.value = res.data.records;
          pagination.total = res.data.total;
          pagination.pageSize = res.data.size;
          pagination.currentPage = res.data.current;
        }
      })
      .finally(() => {
        loading.value = false;
      });
    //获取下仓库
    // getList("/inventory/list_pszx").then(res => {
    //   if (res.code == 200) {
    //     list_inventorys.value = res.data;
    //   }
    // });
    //
    //获取一下配送中心---不可去掉
    if (supplier_pszx.value.id == 0) {
      http_get("/pszx/supplyList/getPszx").then(res => {
        if (res.code == 200) {
          supplier_pszx.value = res.data;
        }
      });
    }
  }
  const ref_diaog_shipping = ref();
  const changegoodsSource = row => {
    //弹出dialog
    addDialog({
      title: "配送方式(" + row.goodsName + ")",
      width: "40%",
      center: true,
      props: { type: row.goodsSource },
      closeOnClickModal: false,
      contentRenderer: () => h(DialoggoodsSource, { ref: ref_diaog_shipping }),
      beforeSure: (done, { options }) => {
        loading.value = true;
        const type = ref_diaog_shipping.value.goodsSource;
        row.goodsSource = type;

        http_post("/goodsSupplier/changegoodsSource", row)
          .then(res => {
            if (res.code == 200) {
              message("操作成功", { type: "success" });
              if (row.goodsSource == 1) {
                //改为仓库了，那么他的日询价需要关闭
                row.dailyXj = false;
              }
            } else {
              message(res.msg, { type: "error" });
              row.goodsSource = type === 1 ? 2 : 1;
            }
          })
          .catch(error => {
            message(error);
            row.goodsSource = type === 1 ? 2 : 1;
          })
          .finally(() => {
            done();
            loading.value = false;
          });
      }
    });
  };

  function bindOrUnBind(row) {
    console.log(row);
    //判断是绑定还是解绑

    //总部供应商才需要仓库--其他都不需要仓库判断
    if (!row.bind) {
      //绑定
      //要绑定,必须是选择了仓库的才可以--配送中心才校验仓库
      if (!row.inventoryItems?.inventoryId) {
        return message("请选择仓库", { type: "warning" });
      }
    } else {
      //解绑
      //要解绑,必须是库存为0的才可以
      let count = row.inventoryItems?.count;
      if (count && parseFloat(count) > 0) {
        return message("库存大于0,不能解绑", { type: "warning" });
        // return openConfirmDialog(row);
      }
    }
    http_post("/goodsSupplier/bindOrUnBind", row).then(res => {
      if (res.code != 200) {
        message(res.msg + "", { type: "error" });
      } else {
        message(`重新绑定了名称为${row.goods.name}的数据`, {
          type: "success"
        });
        //从数据集中移除或者增加即可
        onSearch();
      }
    });
  }

  onMounted(() => {
    onSearch();
  });

  function openConfirmDialog(row) {
    addDialog({
      title: "注意",
      contentRenderer: () => <p>{row.goods.name}拥有库存量，是否继续?</p>,
      beforeSure: (done, { options }) => {
        done();
        //到了这里就是要强制删除了
        http_post("/goodsSupplier/forceUnbind", row).then(res => {
          if (res.code != 200) {
            message(res.msg + "", { type: "error" });
          } else {
            //将这条数据从dataList中移除
            let index = dataList.value.findIndex(item => item.id === row.id);
            dataList.value.splice(index, 1);
            // onSearch();
            message(`强制解绑了名称为${row.goods.name}的数据`, {
              type: "success",
              duration: 3000
            });
          }
        });
      }
    });
  }

  function openDialogMd(row: any) {
    //1.先判断是否是绑定的
    if (!row.bind) {
      return message("请先绑定商品", { type: "warning" });
    }
    addDialog({
      title: "门店自定义/" + row.goods.name,
      props: {
        excludeMdIds: row.excludeMdIds
      },
      width: "40%",
      draggable: true,
      fullscreenIcon: true,
      center: true,
      closeOnClickModal: false,
      contentRenderer: () => h(excludeMds, { ref: mdRef }),
      beforeSure: (done, { options }) => {
        const list_excludeMdIds = mdRef.value.list_excludeMdIds;
        const excludeMdIds = list_excludeMdIds.join(",");
        row.excludeMdIds = excludeMdIds;
        http_post("/goodsSupplier/bindExcludeMds", row).then(res => {
          if (res.code == 200) {
            message("操作成功", { type: "success" });
            done();
            //重新搜索还是只更新这一条就可以了??????
          } else {
            message(res.msg, { type: "error" });
          }
        });
      }
    });
  }

  function openDialog(title = "编辑") {
    addDialog({
      title: `${title}`,
      props: {
        result: [],
        supplierId: supplier_pszx.value.id
      },
      width: "80%",
      draggable: true,
      fullscreenIcon: true,
      top: "1vh",
      center: true,
      closeOnClickModal: false,
      contentRenderer: () => h(editTab, { ref: formRef }),
      beforeSure: (done, { options }) => {
        // const FormRef = formRef.value.getRef();
        const curData = options.props.result;
        if (curData.length == 0) {
          message("请选择数据", {
            type: "error"
          });
        } else {
          // const goodsIds = curData.map(item => item.id);
          done();
          loading.value = true;
          http
            .post<{ code: number; msg: string }>(`/goodsSupplier/bind?supplierId=${supplier_pszx.value.id}`, {
              data: curData
            })
            .then(result => {
              if (result.code == 200) {
                message(`您成功绑定了${curData.length}条数据`, {
                  type: "success"
                });
                onSearch();
              } else {
                result && message(result.toString(), { type: "error" });
              }
            })
            .catch(error => {
              message("发生错误:" + error.toString(), { type: "error" });
            });
        }
      }
    });
  }

  const reset = () => {
    goodsName.value = "";
    onSearch();
  };
  const exportItems = () => {
    const work = new ExcelJS.Workbook();
    const sheet = work.addWorksheet("配送中心");
    sheet.columns = [
      { header: "序号", width: 10 },
      { header: "名称", key: "goodsName", width: 32 },
      { header: "规格", key: "goodsSpec", width: 32 },
      { header: "单位", key: "goodsBaseUnit", width: 18 },
      { header: "采购单价", key: "goodsPrice", width: 18 },
      { header: "仓库", key: "inventoryName", width: 18 }
    ];
    let title = "配送中心-供货清单明细";
    let titleRow = sheet.getRow(1);
    sheet.spliceRows(1, 0, [title]);
    titleRow.height = 30;
    titleRow.font = { size: 20, bold: true };

    let titleRow2 = sheet.getRow(2);
    titleRow2.font = { bold: true };

    sheet.getCell("A1").alignment = {
      horizontal: "center",
      vertical: "middle"
    };
    sheet.mergeCells(1, 1, 1, 6);
    sheet.addRows(dataList.value);

    sheet.eachRow((row, rowNumber) => {
      //序号
      if (rowNumber >= 3) {
        row.getCell(1).value = rowNumber - 2;
        row.getCell(1).alignment = { horizontal: "center", vertical: "middle" };
      }
    });

    const file_name = "配送中心供货明细.xlsx";
    work.xlsx.writeBuffer().then(buffer => {
      let blob = new Blob([buffer], { type: "text/plain;charset=utf-8" });
      saveAs(blob, file_name);
    });
  };
  const list_select_ids = ref([]);
  const handlerSelectionChange = val => {
    list_select_ids.value = val.map(item => item.id);
  };
  const ref_batch_dialog = ref();
  function openBatchOperationDialog() {
    if (list_select_ids.value.length == 0) {
      return message("请选择数据", {
        type: "error"
      });
    }
    addDialog({
      title: "批量操作",
      width: "40%",
      draggable: true,
      fullscreenIcon: true,
      center: true,
      closeOnClickModal: false,
      contentRenderer: () => h(BatchOperaionDialog, { ref: ref_batch_dialog }),
      beforeSure: (done, { options }) => {
        const optionsBean = ref_batch_dialog.value.optionsBean;
        optionsBean.list_suppliergoodsIds = list_select_ids.value;
        http_post("/goodsSupplier/changeBatchOption", optionsBean)
          .then(res => {
            if (res.code == 200) {
              message("操作成功", { type: "success" });
              onSearch();
            }
          })
          .finally(() => {
            done();
          });
      }
    });
  }
  return {
    columns,
    openDialog,
    onSearch,
    bindOrUnBind,
    pagination,
    handlerSelectionChange,
    openBatchOperationDialog,
    goodsName,
    loading,
    exportItems,
    reset,
    dataList
  };
}
