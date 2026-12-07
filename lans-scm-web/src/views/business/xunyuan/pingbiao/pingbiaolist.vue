<script setup lang="ts">
import { PureTableBar } from "@/components/RePureTableBar";
import { useList } from "./hooks/pbhook";
import { h, onBeforeMount, onBeforeUnmount, onMounted, onUnmounted, reactive, ref } from "vue";
import { http_get, http_get_array, http_get_array_page, http_post } from "@/api/system";
import dayjs from "dayjs";
import { message } from "@/utils/message";
import { addDialog } from "@/components/ReDialog";
import SupplierSelectDialog from "../suppliersxydialog.vue";
import PureTable from "@pureadmin/table";
import ExcelJS from "exceljs";
import { ElMessageBox } from "element-plus";

defineOptions({
  name: "PbList"
});
const loading = ref(false);
const dataList = ref([]);
const { columns, columns_children, pagination, skip, skip2 } = useList();
const start_date = dayjs().add(-14, "day").format("YYYY-MM-DD");
const end_date = dayjs().format("YYYY-MM-DD");
const form = reactive({
  date: [start_date, end_date] as [string, string]
});
onMounted(() => {
  onSearch();
});
const onSearch = async () => {
  loading.value = true;
  const { data } = await http_get_array_page("/xypb/list", {
    currentPage: pagination.currentPage,
    pageSize: pagination.pageSize,
    startDate: form.date[0],
    endDate: form.date[1]
  });
  dataList.value = data.records;
  pagination.total = data.total;
  pagination.pageSize = data.size;
  pagination.currentPage = data.current;
  loading.value = false;
};
const onSizeChange = (val: number) => {
  pagination.pageSize = val;
  onSearch();
};
const onCurrentChange = val => {
  pagination.currentPage = val;
  onSearch();
};

const deleteOrder = async order => {
  const { data } = await http_get("/xyOrder/delById", { orderId: order.id });
  onSearch();
};
const list_select_order = ref([]);
const handleSelectionChange = val => {
  list_select_order.value = val;
};

const list_expand_ids = ref([]);
const handlerExpandHange = (row, expandedRows) => {
  list_expand_ids.value = expandedRows.map(item => item.id);
};
// onBeforeMount(() => {
//   let dateRange =
//     sessionStorage
//       .getItem("dateRange10")
//       ?.split(",")
//       .filter(item => item && item.length > 0) || [];
//   if (dateRange.length == 0) {
//     form.date = [start_date, end_date] as [string, string];
//   } else {
//     form.date = dateRange as [string, string];
//   }
// });
// onBeforeUnmount(() => {
//   //存储时间
//   sessionStorage.setItem("dateRange10", form.date.join(","));
// });

onBeforeMount(() => {
  let dateRange =
    sessionStorage
      .getItem("dateRange10")
      ?.split(",")
      .filter(item => item && item.length > 0) || [];
  if (dateRange.length == 0) {
    form.date = [start_date, end_date] as [string, string];
  } else {
    form.date = dateRange as [string, string];
  }

  let ids = sessionStorage.getItem("list_expand_ids");
  if (ids && ids.length > 0) {
    list_expand_ids.value = ids.split(",");
  }
});
onUnmounted(() => {
  //存起来
  if (list_expand_ids.value.length > 0) {
    let ids = list_expand_ids.value.join(",");
    sessionStorage.setItem("list_expand_ids", ids);
  } else {
    sessionStorage.setItem("list_expand_ids", "");
  }

  //存储时间
  sessionStorage.setItem("dateRange10", form.date.join(","));
});
const ref_from = ref();
const ref_input_file = ref();
const curr_order = ref();
const importFile = row => {
  curr_order.value = row;
  message("文件选择器启动中", { type: "info", duration: 5 * 1000 });
  ref_input_file.value.click();
};
const handlerFile = async e => {
  const list_items = [];
  const file = e.target.files[0];
  loading.value = true;
  if (file) {
    const arrayBuffer = await file.arrayBuffer();
    const workbook = new ExcelJS.Workbook();
    try {
      await workbook.xlsx.load(arrayBuffer);
      // 获取第一个工作表
      const worksheet = workbook.getWorksheet(1);
      let count_items = worksheet.rowCount - 6 - 1;
      console.log("行数:" + count_items);
      if (count_items != curr_order.value.count) {
        loading.value = false;

        return message("文件数据行数与订单不符,请检查", { type: "error" });
      }

      message("资料解析中，请稍后...", { type: "info" });
      worksheet?.eachRow((row, rowNumber) => {
        if (rowNumber > 6 && rowNumber <= worksheet.rowCount - 1) {
          const goodsCode = row.values[3];
          const goodsName = row.values[4];
          const goodsPrice = row.values[8];
          const ps = row.values[9];
          list_items.push({
            goodsCode,
            goodsName,
            goodsPrice,
            ps
          });
          // if (isNaN(goodsPrice)) {
          //   //不是数字,那么就是备注
          // } else {
          //   list_items.push({
          //     goodsCode,
          //     goodsPrice,
          //     ps
          //   });
          // }
        }
      });
      //判断是否是整单报价
      if (curr_order.value.allQuote) {
        //进行校验--是否都报价了
        let list_error = list_items.filter(item => !item.goodsPrice);
        if (list_error.length > 0) {
          loading.value = false;
          return message("此单为全部报价," + list_error[0].goodsName + "未报价", { type: "error" });
        }
      }

      const order = {
        id: curr_order.value.id,
        list_items: list_items
      };
      http_post("/xypb/importFile", order)
        .then(res => {
          if (res.code == 200) {
            ref_input_file.value.value = "";
            message("导入成功", { type: "success" });
            onSearch();
          }
        })
        .finally(() => {
          loading.value = false;
        });
    } catch (e) {
      loading.value = false;
      message("文件解析失败:" + e.toString(), { type: "error" });
    }
  }
};
const zdZb = row => {
  ElMessageBox.confirm("此操作将把此单全部报价中标，是否继续?", "提示", {
    confirmButtonText: "确定",
    cancelButtonText: "取消"
  }).then(() => {
    loading.value = true;
    http_get("/xypb/createBidOrderByBjd", { bjd_id: row.id })
      .then(res => {
        if (res.code == 200) {
          message("评标成功", { type: "success" });
          onSearch();
        } else {
          message(res.msg, { type: "error" });
        }
      })
      .finally(() => {
        loading.value = false;
      });
  });
};
</script>

<template>
  <div>
    <PureTableBar title="询价单" :columns="columns" @refresh="onSearch">
      <template #buttons>
        <div class="flex items-center">
          <el-form ref="ref_from" :model="form" inline style="margin-right: 8px">
            <el-form-item prop="date">
              <span style="font-size: 13px; width: 60px">订单日期:</span>
              <el-date-picker
                v-model="form.date"
                style="width: 220px"
                value-format="YYYY-MM-DD"
                format="YYYY-MM-DD"
                :clearable="false"
                type="daterange"
                range-separator="至"
                size="small" />
            </el-form-item>
          </el-form>
          <el-button type="primary" plain size="small" @click="onSearch">查询</el-button>
        </div>
      </template>
      <template v-slot="{ size, dynamicColumns }">
        <pure-table
          :columns="dynamicColumns"
          size="small"
          :data="dataList"
          :loading="loading"
          border
          row-key="id"
          :pagination="pagination"
          adaptive
          :expand-row-keys="list_expand_ids"
          @expand-change="handlerExpandHange"
          @selection-change="handleSelectionChange"
          @page-size-change="onSizeChange"
          @page-current-change="onCurrentChange">
          <template #supplier="{ row }">
            <div class="cursor-pointer">
              <span class="select-none">共{{ row.supplierIds?.split(",").length || 0 }}个</span>
            </div>
          </template>

          <template #operation="{ row }">
            <!--              整单中标的/已经评标的---不让再进去-->
            <el-button type="primary" size="small" link :disabled="row.orderBid || row.zbOrderId" @click="skip2(row)"
              >商品评标
            </el-button>
          </template>
          <!-- 子部件-->
          <template #expand="{ row }">
            <pure-table :data="row.list_children" :border="true" size="small" row-key="id" :columns="columns_children">
              <template #operation="{ row: row2 }">
                <el-button type="primary" size="small" link @click="skip(row2)">查看</el-button>
                <el-popconfirm title="确定删除吗？" @confirm="deleteOrder(row2)">
                  <template #reference>
                    <el-button type="primary" size="small" link :disabled="row.zbOrderId">删除</el-button>
                  </template>
                </el-popconfirm>
                <el-button type="primary" size="small" link :disabled="row.zbOrderId" @click="importFile(row2)"
                  >导入
                </el-button>
                <input ref="ref_input_file" type="file" hidden accept=".xlsx" @change="handlerFile" />
                <el-button type="primary" size="small" link :disabled="row.zbOrderId" @click="zdZb(row2)"
                  >中标
                </el-button>
              </template>
            </pure-table>
          </template>
        </pure-table>
      </template>
    </PureTableBar>
  </div>
</template>

<style scoped lang="scss">
:deep(.el-form-item) {
  margin-bottom: 0;
}
</style>
