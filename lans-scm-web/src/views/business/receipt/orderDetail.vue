<script setup lang="ts">
import { ref, computed } from "vue";
import { useMultiTagsStoreHook } from "@/store/modules/multiTags";
import { useRoute, useRouter } from "vue-router";
import { PureTableBar } from "@/components/RePureTableBar";
import { useDetailHooks } from "./orderDetails";
import { ElMessage, ElMessageBox } from "element-plus";
import { message } from "@/utils/message";

defineOptions({
  name: "OrderDetail"
});
const router = useRouter();
const route = useRoute();

const { columns, loading, list_data, order, onSearch } = useDetailHooks();

const multiTags = computed(() => {
  return useMultiTagsStoreHook()?.multiTags;
});

const spanStyle = ["border-gray-400", "ml-1  ", "border-b-2 ", "flex-1 ", "pl-4 ", "truncate "];

const cancel = () => {
  closepage();
};
const closepage = () => {
  //关闭当前标签页
  let currentPath = route.path;
  useMultiTagsStoreHook().handleTags("splice", currentPath);
  router.push({
    path: multiTags.value[(multiTags as any).value.length - 1].path
  });
};

const tableRef = ref();
</script>

<template>
  <div class="container">
    <el-card>
      <el-row>
        <el-col :span="5" class="flex items-center">
          <span>订单编号:</span>
          <span :class="spanStyle">{{ order.code }}</span>
        </el-col>
        <el-col :offset="1" :span="5" class="flex items-center">
          <span>创建日期:</span>
          <span :class="spanStyle">{{ order.createTime }}</span>
        </el-col>

        <el-col :offset="1" :span="5" class="flex items-center">
          <span>订单数量:</span>
          <span :class="spanStyle">{{ order.count }}</span>
        </el-col>
      </el-row>
      <el-row class="mt-4">
        <el-col :span="5" class="flex items-center">
          <span>出库时间:</span>
          <span :class="spanStyle">{{ order.outboundTime }}</span>
        </el-col>
      </el-row>
    </el-card>
    <PureTableBar style="width: 80%" title="出库明细" :columns="columns" ::tableRef="tableRef" @refresh="onSearch">
      <template v-slot="{ size, dynamicColumns }">
        <pure-table
          :ref="tableRef"
          :border="true"
          adaptive
          :adaptive-config="{ offsetBottom: 32 }"
          align-whole="center"
          row-key="id"
          :loading="loading"
          :size="size"
          :data="list_data"
          :columns="dynamicColumns"
          :header-cell-style="{
            background: 'var(--el-table-row-hover-bg-color)',
            color: 'var(--el-text-color-primary)'
          }" />
      </template>
    </PureTableBar>
  </div>
</template>

<style scoped lang="scss">
.container {
  background-color: white;

  .table-container {
    th,
    td {
      border: 1px solid #cccccc;
    }
  }
}

:deep(.el-select__wrapper) {
  border: none;
  box-shadow: none;
  font-size: 15px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

:deep(.el-select__wrapper:hover) {
  box-shadow: none;
}

:deep(.el-select__wrapper.is-disabled) {
  background-color: transparent;
}

:deep(.el-select__placeholder) {
  color: black;
  font-size: 12px;
}

:deep(.el-select__wrapper.is-disabled .el-select__selected-item) {
  color: black;
}
</style>
