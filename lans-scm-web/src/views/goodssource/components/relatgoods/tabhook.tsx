import { addDialog } from "@/components/ReDialog";
import { ref, h, onMounted, computed } from "vue";
import { http } from "@/utils/http";
import editTab from "./addGoods.vue";
import { message } from "@/utils/message";
import { useDetail } from "@/utils/routerskip";
import { getList, delById, http_post } from "@/api/system";
// import "./deep.css";
import { saveOrUpdate } from "@/api/system";
import { SupplierType } from "@/utils/Common";
import Check from "@iconify-icons/ep/check";
import EditPen from "@iconify-icons/ep/edit-pen";
import ExcelJS from "exceljs";
import { saveAs } from "file-saver";

export function useSupplierList() {
  const formRef = ref();
  const mdRef = ref();
  const goodsName = ref("");
  const { initToDetail, getParameter, toDetail } = useDetail();
  const supplierId = parseInt(getParameter.supplierId as string);
  const supplierType = parseInt(getParameter.supplierType as string);
  const supplierName = getParameter.supplierName as string;
  initToDetail("query");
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

  const columns: TableColumnList = [
    {
      label: "商品名称",
      prop: "goods.name",
      showOverflowTooltip: true,
      align: "left",
      minWidth: 140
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
      label: "采购价格",
      width: 180,
      align: "left",
      cellRenderer: ({ row, index }) => (
        <div
          class="flex-bc w-full h-[32px]"
          onMouseenter={() => (activeIndex.value = index)}
          onMouseleave={() => onMouseleave(index)}>
          {!editing.value(index) ? (
            <p>{row.goodsPrice}</p>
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

    {
      label: "操作",
      minWidth: 80,
      slot: "operation",
      fixed: "right"
    }
  ];
  const loading = ref(false);
  const dataList = ref([]);

  async function onSearch() {
    if (Number.isNaN(supplierId)) return;
    loading.value = true;
    const { data } = await getList("/goodsSupplier/list", {
      supplierId,
      goodsName: goodsName.value
    });
    dataList.value = data;
    loading.value = false;
  }

  function bindOrUnBind(row) {
    console.log(row);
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

  function openDialog(title = "编辑") {
    addDialog({
      title: `${title}`,
      props: {
        result: [],
        supplierId: supplierId
      },
      // props: {
      //   obj: {
      //     result: [],
      //     supplierId: supplierId
      //   }
      // },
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

          http
            .post<{ code: number; msg: string }>(`/goodsSupplier/bind?supplierId=${supplierId}`, { data: curData })
            .then(result => {
              if (result.code == 200) {
                message(`您成功绑定了${curData.length}条数据`, {
                  type: "success"
                });
                //刷新数据
                done();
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

    const sheet = work.addWorksheet(supplierName);
    sheet.columns = [
      { header: "序号", width: 10 },
      { header: "名称", key: "goodsName", width: 32 },
      { header: "规格", key: "goodsSpec", width: 32 },
      { header: "单位", key: "goodsBaseUnit", width: 18 },
      { header: "采购单价", key: "goodsPrice", width: 18 }
      // { header: "仓库", key: "inventoryName", width: 18 }
    ];
    let title = supplierName + "供货清单明细";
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
      // if (rowNumber == 2){
      //   row.getCell(1).alignment = {horizontal: 'center', vertical: 'middle'}
      //   row.getCell(2).alignment = {horizontal: 'center', vertical: 'middle'}
      //   row.getCell(3).alignment = {horizontal: 'center', vertical: 'middle'}
      //   row.getCell(4).alignment = {horizontal: 'center', vertical: 'middle'}
      //   row.getCell(5).alignment = {horizontal: 'center', vertical: 'middle'}
      // }

      //序号
      if (rowNumber >= 3) {
        row.getCell(1).value = rowNumber - 2;
        row.getCell(1).alignment = { horizontal: "center", vertical: "middle" };
      }

      // row.eachCell({includeEmpty: true}, (cell, colNumber) => {
      //   cell.border = {
      //     top: {style: 'thin'},
      //     left: {style: 'thin'},
      //     bottom: {style: 'thin'},
      //     right: {style: 'thin'}
      //   }
      //   if (rowNumber >= 3 && colNumber == 2) {//名称
      //     cell.alignment = {horizontal: 'left', vertical: 'middle'}
      //
      //   }
      // })
    });

    const file_name = supplierName + "供货明细.xlsx";
    work.xlsx.writeBuffer().then(buffer => {
      let blob = new Blob([buffer], { type: "text/plain;charset=utf-8" });
      saveAs(blob, file_name);
    });
  };

  return {
    columns,
    openDialog,
    onSearch,
    bindOrUnBind,
    goodsName,
    supplierId,
    loading,
    exportItems,
    reset,
    dataList
  };
}
