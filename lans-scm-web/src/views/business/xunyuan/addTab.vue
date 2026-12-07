<script setup lang="ts">
import { useAdd } from "./addtab";
import { computed, ref } from "vue";
import { http_get_array, http_post } from "@/api/system";
import { message } from "@/utils/message";
import { useRenderIcon } from "@/components/ReIcon/src/hooks";
import Delete from "@iconify-icons/ep/delete";
import { useMultiTagsStoreHook } from "@/store/modules/multiTags";
import { useRoute, useRouter } from "vue-router";
import dayjs from "dayjs";
import { ElMessageBox } from "element-plus";
defineOptions({
  name: "XyAddTab"
});

// const spanStyle = ["border-gray-400", "ml-1  ", "border-b-2 ", "flex-1 ", "pl-4 ", "truncate ", "h-[100%]"];
const spanStyle = ["border-gray-400", "ml-1  ", "border-b-2 ", "flex-1 ", "pl-4 ", "truncate "];
const router = useRouter();
const route = useRoute();
const { columns, loading, order, onSearch, orderId, editable, openDialog_template, openDialog_orders, tabRef } =
  useAdd();
const value_quicktype = ref(1);
const multiTags = computed(() => {
  return useMultiTagsStoreHook()?.multiTags;
});
const quickBuild = () => {
  if (value_quicktype.value == 1) {
  } else if (value_quicktype.value == 2) {
    //模板构建
    openDialog_template();
  } else if (value_quicktype.value == 3) {
    //汇总单构建
    openDialog_orders();
  }
};
const value_select_goodsId = ref();
const value_select_cgyId = ref();
const value_select_supplierIds = ref();
const select_goods = ref();
const select_cgy = ref();
const searchLoading = ref(false);
const list_search_goods = ref([]);

const seletGoods = (goodsId: number) => {
  let item_search = list_search_goods.value.find(item => item.id == goodsId);
  select_goods.value = item_search;
};
// const seletCg = (uid: number) => {
//   let item_search = list_cgys.value.find(item => item.id == uid);
//   select_cgy.value = item_search;
// };

const addGoods = () => {
  if (select_goods.value == null) return message("请选择商品", { type: "warning" });
  //先判断列表中是否已经存在
  if (order.value.list_items.some(item => item.goodsId == select_goods.value.id))
    return message("商品已经存在", { type: "warning" });

  //添加到列表中
  let item = {
    goodsId: select_goods.value.id,
    goodsName: select_goods.value.name,
    goodsSpec: select_goods.value.spec,
    goodsUnit: select_goods.value.unit_curr,
    orderCount: "",
    goodsPrice: "",
    orderId: orderId
  };
  order.value.list_items.unshift(item);
  select_goods.value = null;
  value_select_goodsId.value = "";
  list_search_goods.value = [];
  tabRef.value.setAdaptive();
};
const searchGoods = goodsName => {
  if (goodsName.trim().length == 0) return;
  searchLoading.value = true;
  http_get_array("/goods/listBygoodsNameDim", { goodsName }).then(({ data }) => {
    list_search_goods.value = data;
    searchLoading.value = false;
  });
};
const list_select_items = ref([]);
const handleSelectionChange = val => {
  list_select_items.value = val;
  tabRef.value.setAdaptive();
};

// const bindCg = () => {
//   const curSelected = tabRef.value.getTableRef().getSelectionRows();
//   if (curSelected.length == 0) return message("请选择商品", { type: "warning" });
//   curSelected.forEach(item => {
//     item.cgUserName = select_cgy.value == null ? "" : select_cgy.value.nickname;
//     item.cgId = select_cgy.value == null ? null : select_cgy.value.id;
//   });
//   //恢复原位
//   select_cgy.value = null;
//   value_select_cgyId.value = "";
//   tabRef.value.getTableRef().clearSelection();
// };
// const bindSuppliers = () => {
//   const curSelected = tabRef.value.getTableRef().getSelectionRows();
//   if (curSelected.length == 0) return message("请选择商品", { type: "warning" });
//   const list_supplierNames = list_suppliers.value
//     .filter(item => value_select_supplierIds.value.includes(item.id))
//     .map(item => item.supplierName)
//     .join(",");
//   curSelected.forEach(item => {
//     item.supplierIds = value_select_supplierIds.value.join(",") ?? "";
//     item.supplierNames = list_supplierNames;
//   });
//   value_select_supplierIds.value = "";
//   tabRef.value.getTableRef().clearSelection();
// };

const handleDelete = (row, index) => {
  order.value.list_items.splice(index, 1);
  tabRef.value.setAdaptive();
};
const remove = () => {
  if (list_select_items.value.length == 0) return message("请选择要移除的项", { type: "warning" });
  ElMessageBox.confirm("确认批量移除选中项吗?", "提示", {
    confirmButtonText: "确定",
    cancelButtonText: "取消",
    type: "warning"
  }).then(() => {
    //进行移除
    order.value.list_items = order.value.list_items.filter(item => !list_select_items.value.includes(item));
  });
};
const submit = () => {
  if (!order.value.title || order.value.title.trim().length == 0) return message("请输入标题", { type: "warning" });

  //1.日期的校验
  //1.询价日期,公布日期必须得有
  if (!order.value.rangTime) return message("请选择询价日期", { type: "warning" });
  if (!order.value.publicTime) return message("请选择公布日期", { type: "warning" });
  let quoteStartTime = order.value.rangTime[0];
  let quoteEndTime = order.value.rangTime[1];
  //2.现在的时间必须小于询价起始时间
  // let currTime = dayjs().format("YYYY-MM-DD HH:mm")
  // if (currTime > quoteStartTime) return message("现在时间大于询价开始时间", {type: "warning"})
  // 2.公布日期必须得大于询价的结束日期
  if (order.value.publicTime < quoteEndTime) return message("公布日期必须大于询价的结束日期", { type: "warning" });
  //3.报价有效期要是有的话,必须得大于公布日期
  if (order.value.loseTime) {
    if (order.value.loseTime < order.value.publicTime)
      return message("报价有效期必须大于公布日期", { type: "warning" });
  }
  //4.必须得有商品
  if (order.value.list_items.length == 0) return message("请添加商品", { type: "warning" });

  //5.必须每个商品都绑定了采购员
  // if (order.value.list_items.some(item => item.cgId == null)) return message("有商品未绑定采购员", { type: "warning" });

  //进行确认一下
  ElMessageBox.confirm("确定要提交此询价单吗?", "提示", {
    confirmButtonText: "确定",
    cancelButtonText: "取消",
    type: "warning"
  })
    .then(() => {
      order.value.quoteStartTime = quoteStartTime;

      order.value.quoteEndTime = quoteEndTime;
      order.value.count = order.value.list_items.length.toString();

      //6.进行提交
      loading.value = true;
      http_post("/xyOrder/saveOrUpdate_pszx", order.value)
        .then(res => {
          if (res.code == 200) {
            message("提交成功", { type: "success" });
            //7.返回上一个页面,并关闭tab项
            closeTab();
          }
        })
        .finally(() => (loading.value = false));
    })
    .catch(() => {});
};
const closeTab = () => {
  //关闭当前标签页
  // let currentPath = route.path;
  // useMultiTagsStoreHook().handleTags("splice", currentPath);
  // router.push({
  //   path: multiTags.value[(multiTags as any).value.length - 1].path
  // });
  //返回上个页面
  router.back();
};
const disabledBeforeToday = time => {
  const today = new Date();
  today.setHours(0, 0, 0, 0); // 清除时间部分，只比较日期
  return time.getTime() < today.getTime();
};
</script>

<template>
  <div class="bg-white p-2">
    <div class="header text-sm pt-1">
      <el-row class="mb-4">
        <el-col :span="6">
          <span>标题:</span>
          <input
            v-model="order.title"
            :disabled="!editable"
            :class="spanStyle"
            style="background-color: white; outline: none; width: 60%" />
        </el-col>
        <el-col :span="6">
          <span>创建人:</span>
          <span :class="spanStyle" class="w-[260px]">{{ order.updateBy }}&ensp;&ensp;&ensp;&ensp;</span>
        </el-col>
        <el-col :span="6">
          <span>单据编号:</span>
          <span :class="spanStyle">{{ order.code }}&ensp;&ensp;&ensp;&ensp;</span>
        </el-col>
        <el-col :span="6">
          <span>创建日期:</span>
          <span :class="spanStyle">{{ order.createTime }}&ensp;&ensp;&ensp;&ensp;</span>
        </el-col>
      </el-row>
      <el-row class="mb-4">
        <el-col :span="6">
          <span>备注:</span>
          <input
            v-model="order.ps"
            :disabled="!editable"
            :class="spanStyle"
            style="background-color: white; outline: none; width: 60%" />
        </el-col>
        <el-col :span="6">
          <span>询价日期:&ensp;</span>
          <el-date-picker
            v-model="order.rangTime"
            :disabled="!editable"
            type="daterange"
            size="small"
            style="width: 260px"
            format="YYYY-MM-DD"
            value-format="YYYY-MM-DD "
            date-format="YYYY-MM-DD"
            :disabled-date="disabledBeforeToday"
            range-separator="-"
            start-placeholder="开始时间"
            end-placeholder="结束时间" />
        </el-col>
        <el-col :span="6">
          <span>公布日期:&ensp;</span>
          <el-date-picker
            v-model="order.publicTime"
            :disabled="!editable"
            format="YYYY-MM-DD"
            type="date"
            :disabled-date="disabledBeforeToday"
            size="small"
            value-format="YYYY-MM-DD "
            date-format="YYYY-MM-DD"
            placeholder="请选择" />
        </el-col>
        <el-col :span="6">
          <span>报价有效期至:&ensp;</span>
          <el-date-picker
            v-model="order.loseTime"
            :disabled="!editable"
            type="date"
            :disabled-date="disabledBeforeToday"
            size="small"
            value-format="YYYY-MM-DD"
            format="YYYY-MM-DD"
            date-format="YYYY-MM-DD"
            placeholder="请选择" />
        </el-col>
      </el-row>
      <el-row class="mb-4">
        <el-col :span="2">
          <el-checkbox v-model="order.allQuote" :disabled="!editable" label="全部报价" />
        </el-col>
        <el-col :span="2">
          <el-checkbox v-model="order.sealQuote" :disabled="!editable" label="密封报价" />
        </el-col>
        <el-col :span="2">
          <el-checkbox v-model="order.orderBid" :disabled="!editable" label="整单评标" />
        </el-col>
        <el-col v-if="editable" :span="6">
          <span>添加商品:&ensp;</span>
          <el-select
            v-model="value_select_goodsId"
            filterable
            clearable
            remote
            style="width: 200px"
            size="small"
            placeholder="请输入商品名称"
            :loading="searchLoading"
            :remote-method="searchGoods"
            @change="seletGoods">
            <el-option
              v-for="item_search in list_search_goods"
              :key="item_search.id"
              :label="item_search.name"
              :value="item_search.id" />
          </el-select>
          <el-button class="ml-2" size="small" :disabled="!editable" @click="addGoods">添加</el-button>
        </el-col>
        <el-col v-if="editable" :span="6">
          <span>快速构建:</span>
          <el-select v-model="value_quicktype" style="width: 200px" :disabled="!editable" size="small">
            <el-option :key="1" label="自定义" :value="1" />
            <el-option :key="2" label="模板" :value="2" />
            <el-option :key="3" label="汇总单" :value="3" />
          </el-select>
          <el-button class="ml-2" size="small" :disabled="!editable" @click="quickBuild">构建</el-button>
        </el-col>
      </el-row>

      <div class="flex items-center">
        <div class="flex-1">
          <span v-if="list_select_items.length > 0" class="text-gray-400"
            >已选择:{{ list_select_items.length }}条数据</span
          >
        </div>
        <div>
          <el-button v-if="editable" type="danger" @click="remove">批量删除 </el-button>
          <el-button v-if="editable" type="primary" @click="submit">提交 </el-button>
        </div>
      </div>
      <el-row>
        <!--        <el-col :span="8">-->
        <!--          <span>绑定采购:&ensp;</span>-->
        <!--          <el-select-->
        <!--            v-model="value_select_cgyId"-->
        <!--            clearable-->
        <!--            :disabled="!editable"-->
        <!--            style="width: 200px"-->
        <!--            size="small"-->
        <!--            placeholder="请选择采购员"-->
        <!--            @change="seletCg">-->
        <!--            <el-option-->
        <!--              v-for="item_search in list_cgys"-->
        <!--              :key="item_search.id"-->
        <!--              :label="item_search.nickname"-->
        <!--              :value="item_search.id" />-->
        <!--          </el-select>-->
        <!--          <el-button class="ml-2" size="small" :disabled="!editable" @click="bindCg">绑定</el-button>-->
        <!--        </el-col>-->
        <!--        <el-col :span="8">-->
        <!--          <span>绑定供应:&ensp;</span>-->
        <!--          <el-select-->
        <!--            v-model="value_select_supplierIds"-->
        <!--            clearable-->
        <!--            size="small"-->
        <!--            style="width: 50%"-->
        <!--            filterable-->
        <!--            :disabled="!editable"-->
        <!--            multiple-->
        <!--            placeholder="请选择供应商">-->
        <!--            <el-option-->
        <!--              v-for="item_search in list_suppliers"-->
        <!--              :key="item_search.id"-->
        <!--              :label="item_search.supplierName"-->
        <!--              :value="item_search.id" />-->
        <!--          </el-select>-->
        <!--          <el-button class="ml-2" size="small" :disabled="!editable" @click="bindSuppliers">绑定</el-button>-->
        <!--        </el-col>-->
      </el-row>
    </div>

    <pure-table
      ref="tabRef"
      :loading="loading"
      :columns="columns"
      table-layout="auto"
      class="table"
      :data="order.list_items"
      :border="true"
      adaptive
      :adaptiveConfig="{ offsetBottom: 46 }"
      row-key="goodsId"
      size="small"
      showOverflowTooltip
      @search="onSearch"
      @selection-change="handleSelectionChange">
      <template #operation="{ row, index }">
        <el-popconfirm title="是否确认移除?" :disabled="!editable" @confirm="handleDelete(row, index)">
          <template #reference>
            <el-button type="primary" link size="small" :disabled="!editable"> 移除 </el-button>
          </template>
        </el-popconfirm>
      </template>
    </pure-table>
  </div>
</template>

<style scoped lang="scss">
.table :deep(.el-input__wrapper) {
  box-shadow: none;
}
</style>
