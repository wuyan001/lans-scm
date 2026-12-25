<script setup lang="ts">
import { nextTick, onMounted, ref } from "vue";
import { useDetail } from "@/utils/routerskip";
import { getOne, saveOrUpdate } from "@/api/system";
import { OrderInterface, OrderItemType } from "@/types/database";
import Print from "@/utils/print";
import dayjs from "dayjs";
import Loading from "@/assets/svg/loading.svg?component";
import { message } from "@/utils/message";

defineOptions({
  name: "PrintView"
});
const { initToDetail, getParameter } = useDetail();
// const orderId = parseInt(getParameter.receiptId as string) |;
// const orderId = getParameter.receiptId || -1;
const orderIds = getParameter.receiptIds;
const shipped = getParameter.shipped == "true";
initToDetail("query");
const loading = ref(false);
const order = ref<OrderInterface | null>();

const map_data: Map<number, OrderItemType[]> = new Map();

onMounted(() => {
  onSearch();
});

const page_size = 12; //一页12条数据
const total_page = ref();
const page_sum = ref([]);
const page_loading = ref([]);
const onSearch = async () => {
  if (!orderIds) return;
  loading.value = true;
  // const { data } = await getOne(
  //   "/receipt/getOrderByIdWithStoreCount?orderId=" + orderId
  // );
  const { data } = await getOne("/receipt/getOrderByIdsWithStoreCount?orderIds=" + orderIds);
  order.value = (data ?? null) as OrderInterface;
  //将order中的list_items,每12条,放到map集合中---list_items长度可能是8,可能是13,也可能是24,
  let items = order.value?.list_items ?? [];
  //计算金额---使用配送数量
  items.forEach(item => {
    item.sum = (item.psCount * item.goodsPrice).toFixed(2);
  });
  //依据仓库id进行排序
  items.sort((a, b) => a.inventoryId - b.inventoryId);

  // 计算需要分成的组数
  const numGroups = Math.ceil(items.length / page_size);
  total_page.value = numGroups;
  for (let i = 0; i < numGroups; i++) {
    const startIndex = i * page_size;
    // 计算当前组的结束索引（注意要防止越界）
    const endIndex = Math.min(startIndex + page_size, items.length);
    // 提取当前组的元素
    const groupArray = items.slice(startIndex, endIndex);
    //计算groupArray的合计
    const groupSum = groupArray
      .reduce((pre, item) => {
        return pre + parseFloat(item.sum);
      }, 0)
      .toString();
    page_sum.value[i] = groupSum;
    // console.log(numGroups,groupSum)
    page_loading.value[i] = false;
    map_data.set(i, groupArray);
  }
  // console.log(page_sum.value[0])
  // console.log(page_sum.value.length)
  // console.log(page_sum.value)
  // //遍历  page_sum
  // for (let i = 0; i < page_sum.value.length; i++) {
  //    console.log(page_sum.value[i])
  // }
  loading.value = false;
};
const tableRef = ref();
const print = () => {
  //可打印的条件----价格,订单量--都没有在编辑状态---才可以打印
  //可打印的条件----没有在提交中的状态,才可以打印
  let isEditing = order?.value.list_items.some(item => item.priceEditing || item.orderCountEditing);
  if (isEditing) {
    message("请稍后再试", { type: "warning" });
  } else {
    Print(".container").toPrint;
    // window.print() //可直接打印当前页面
  }
};

// const stockOutOrder = () => {
//   //应当服务端,完成状态变更----打印完了,就可以不显示了
//   if (!order.value.shipped) { //没有打印过---才会变更状态
//     loading.value = true
//     saveOrUpdate("/receipt/stockOut_pszx", order.value).then(res => {
//       if (res.code == 200) {
//         message("出库成功", {type: "success"})
//         order.value.shipped = true
//       } else {
//          message(res.msg, {type: "error"})
//       }
//     }).finally(() => {
//       loading.value = false
//     })
//   }
// }
const today = dayjs().format("YYYY/MM/DD");

const changeItem = (event, currPage, item, type) => {
  page_loading.value[currPage] = true;
  //与仓库数量进行比较
  if (type === "psCount") {
    if (parseFloat(item.psCount) > parseFloat(item.storeCount)) {
      page_loading.value[currPage] = false;
      return message("库存不足", { type: "warning" });
    }
  }
  //1.提交后台
  // saveOrUpdate("/receiptDetail/updateOrderItem", item)
  //   .then(res => {
  //     if (res.code == 200) {
  //       message("更新成功", { type: "success" });
  //     }
  //   })
  //   .catch(err => {
  //     message(err.msg, { type: "error" });
  //   })
  //   .finally(() => {
  //     page_loading.value[currPage] = false;
  //   });

  //1.计算当前条目的合计
  item.sum = (item.psCount * item.goodsPrice).toFixed(2);
  //2.计算当前页中的合计
  calPageSum(currPage);
  if (type === "price") {
    item.priceEditing = false;
  } else if (type === "psCount") {
    item.orderCountEditing = false;
  }
  event.target.blur();
};
const calPageSum = currPage => {
  let items = order.value.list_items;
  const startIndex = currPage * page_size;
  // 计算当前组的结束索引（注意要防止越界）
  const endIndex = Math.min(startIndex + page_size, items.length);
  // 提取当前组的元素
  const groupArray = items.slice(startIndex, endIndex);
  //计算合计
  let groupSum = groupArray
    .reduce((pre, item) => {
      return pre + item.psCount * item.goodsPrice;
    }, 0)
    .toString();
  //更改合计
  page_sum.value[currPage] = groupSum;
};
const setItemOrderCountEdit = (event, item) => {
  if (order.value.shipped) return;
  if (item.orderCountEditing) return;

  item.orderCountEditing = true;
  let td = event.target;
  nextTick(() => {
    let input = td.querySelector("input");
    input.focus();
    input.select();
  });
};

const setItemPriceEdit = (event, item) => {
  if (order.value.shipped) return;
  if (item.priceEditing) return;
  item.priceEditing = true;
  let td = event.target;
  nextTick(() => {
    let input = td.querySelector("input");
    input.focus();
    input.select();
  });
};
</script>

<template>
  <div id="content" class="container bg-white text-black w-[90%]">
    <div v-for="(entry, curr_page) in total_page" :key="curr_page" class="printzero">
      <div class="px-2 mb-2">
        <el-row class="title_1">
          <el-col>
            <div class="text-center font-bold text-lg">温州鑫浪餐饮管理有限公司</div>
          </el-col>
        </el-row>

        <div class="text-[13px]">
          <el-row class="title_2">
            <el-col :span="8">客户: {{ order?.mdName }}</el-col>
            <el-col :span="8">录单日期: {{ order?.createTime }}</el-col>
            <el-col :span="8">单据编号: {{ order?.code }}</el-col>
          </el-row>
          <el-row class="title_3">
            <el-col :span="8">收货人: {{ order?.linkman }} {{ order?.likmanmobile }}</el-col>
            <el-col :span="8">地址: {{ order?.address }}</el-col>
            <el-col :span="8">
              <el-button class="ml-20 mt-2 btn-print" type="primary" size="small" @click="print">打印 </el-button>
              <!--              <el-button-->
              <!--                v-if="!order?.shipped"-->
              <!--                class="ml-20 mt-2  btn-print"-->
              <!--                @click="stockOutOrder"-->
              <!--                type="primary"-->
              <!--                size="small">出库-->
              <!--              </el-button>-->

              <!--              <el-button-->
              <!--                v-else-->
              <!--                class="ml-20 mt-2  btn-print"-->
              <!--                type="info"-->
              <!--                size="small">出库-->
              <!--              </el-button>-->
            </el-col>
          </el-row>
        </div>
      </div>

      <div>
        <div class="table-container relative">
          <table class="table-cus">
            <!--                 <caption>-->
            <!--                   <div class="text-center  font-bold  text-lg text-red-400">温州市餐饮有限公司</div>-->
            <!--                 </caption>-->
            <thead style="font-size: 13px">
              <tr>
                <th style="width: 50px">序号</th>
                <th style="width: 200px" nowrap="nowrap">品名</th>
                <th style="width: 100px" nowrap="nowrap">规格</th>
                <th style="width: 80px">单位</th>
                <!--                <th v-if="!shipped" style="width: 80px" class="btn-print">-->
                <!--                  库存-->
                <!--                </th>-->
                <th style="width: 80px">数量</th>
                <th style="width: 80px">单价</th>
                <th style="width: 80px">金额</th>
              </tr>
            </thead>
            <tbody class="content">
              <tr v-for="(item, index) in map_data.get(curr_page)" :key="index">
                <td>{{ page_size * curr_page + index + 1 }}</td>
                <td>{{ item.goodsName }}</td>
                <td class="whitespace-nowrap">{{ item.goodsSpec }}</td>
                <td>{{ item.unit }}</td>
                <!--                <td v-if="!shipped" class="btn-print">{{ item.storeCount }}</td>-->

                <td @dblclick="event => setItemOrderCountEdit(event, item)">
                  <template v-if="!item.orderCountEditing">
                    {{ item.psCount }}
                  </template>

                  <template v-else>
                    <input
                      v-model="item.psCount"
                      style="width: 100%"
                      type="number"
                      @keyup.enter="event => changeItem(event, curr_page, item, 'psCount')"
                      @blur="event => changeItem(event, curr_page, item, 'psCount')" />
                  </template>
                </td>

                <td @dblclick="event => setItemPriceEdit(event, item)">
                  <template v-if="!item.priceEditing">
                    {{ item.goodsPrice == 0 ? "" : item.goodsPrice }}
                  </template>
                  <template v-else>
                    <input
                      v-model="item.goodsPrice"
                      style="width: 100%"
                      type="number"
                      @keyup.enter="event => changeItem(event, curr_page, item, 'price')"
                      @blur="event => changeItem(event, curr_page, item, 'price')" />
                  </template>
                </td>
                <td>{{ item.sum === "0.00" ? "" : item.sum }}</td>
              </tr>
            </tbody>
            <!--             <tfoot>-->
            <!--             <tr>-->
            <!--               <td colspan="5" style="text-align: right; padding-right: 8px">合计</td>-->
            <!--               <td colspan="2" style="text-align: center">{{order?.sum}}</td>-->
            <!--             </tr>-->
            <!--             </tfoot>-->
            <tr>
              <td colspan="5" style="text-align: right; padding-right: 8px">合计</td>
              <td colspan="3" style="text-align: center">
                {{ page_sum[curr_page] === "0.00" ? "" : page_sum[curr_page] }}
              </td>
            </tr>
          </table>
          <Loading
            v-if="page_loading[curr_page]"
            class="absolute top-[50%] left-[50%] transform -translate-x-1/2 -translate-y-1/2 text-red-500" />
        </div>
      </div>
      <div style="font-size: 10px; padding: 8px">
        <div>注:此价格不包含运输，货品当场清点数量、完成质量验收，如后期有责任问题概不负责</div>
        <div class="flex justify-between pr-4">
          <span>公司地址:温州市鹿城区南汇街道车站大道龙华大厦B栋204室鑫浪餐饮管理有限公司(巧湘子)</span>
          <span>第 {{ curr_page + 1 }} / {{ total_page }} 页</span>
        </div>
        <div>招商行账号:6214834362367378 &ensp;&ensp;户名:谭洋洋&ensp;&ensp; 开户行:温州分行营业部</div>
        <div>联系方式:谭洋洋:17815562188</div>
        <div>
          <span>制单人:谭洋洋</span>
          <span class="ml-20 mt-2"> 结算方式:先款后货</span>
          <span class="ml-20 mt-2">打印时间: {{ today }}</span>
          <span class="ml-20 mt-2">客户签字:</span>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped lang="scss">
//:deep(.el-table__cell){
//  color: black;
//}

.table-container {
  padding-right: 20px;

  .table-cus {
    width: 100%;
    font-size: 13px;
    border: 1px solid #ccc;

    th,
    td {
      border: 1px solid #ccc;
    }

    .content {
      text-align: center;

      td:nth-child(2) {
        text-align: left;
      }
    }
  }
}

@media print {
  //@page {
  //  size: auto !important;
  //  margin: 3mm;
  //}

  body,
  html {
    height: auto !important;
  }

  .btn-print {
    display: none;
  }
}
</style>
