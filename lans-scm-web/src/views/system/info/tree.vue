<script setup lang="ts">
import { handleTree } from "@/utils/tree";
import { getList } from "@/api/system";
import { useRenderIcon } from "@/components/ReIcon/src/hooks";
import { ref, computed, watch, onMounted, getCurrentInstance } from "vue";

import Dept from "@iconify-icons/ri/git-branch-line";
import MuLu from "@/assets/mulu.svg?component";
import OfficeBuilding from "@iconify-icons/ep/office-building";
import LocationCompany from "@iconify-icons/ep/add-location";
import { DeptType } from "../../../utils/Common";

interface Tree {
  id: number;
  name: string;
  highlight?: boolean;
  children?: Tree[];
}

const treeRef = ref();
const treeData = ref([]);
const isExpand = ref(true);
const searchValue = ref("");
const highlightMap = ref({});
const { proxy } = getCurrentInstance();
const defaultProps = {
  children: "children",
  label: "deptName"
};
const buttonClass = computed(() => {
  return ["!h-[20px]", "reset-margin", "!text-gray-500", "dark:!text-white", "dark:hover:!text-primary"];
});

const filterNode = (value: string, data: Tree) => {
  if (!value) return true;
  return data.name.includes(value);
};

// const emit = defineEmits(["page", "onReset"]);
const emit = defineEmits(["page"]);

function nodeClick(value) {
  const nodeId = value.$treeNodeId;
  //是否是重复点击
  const hascurr = highlightMap.value[nodeId]?.highlight;
  if (hascurr) return; //不允许去掉--选中后只能重选，不允许去掉选中
  highlightMap.value[nodeId] = highlightMap.value[nodeId]?.highlight
    ? Object.assign({ id: nodeId }, highlightMap.value[nodeId], {
        highlight: false
      })
    : Object.assign({ id: nodeId }, highlightMap.value[nodeId], {
        highlight: true
      });
  Object.values(highlightMap.value).forEach((v: Tree) => {
    if (v.id !== nodeId) {
      v.highlight = false;
    }
  });
  emit("page", value);
  // if (hascurr) {
  //   emit("page", null);
  // } else {
  //   emit("page", value);
  // }
}

function toggleRowExpansionAll(status) {
  isExpand.value = status;
  const nodes = (proxy.$refs["treeRef"] as any).store._getAllNodes();
  for (let i = 0; i < nodes.length; i++) {
    nodes[i].expanded = status;
  }
}

/** 重置状态（选中状态、搜索框值、树初始化） */
function onReset() {
  highlightMap.value = {};
  searchValue.value = "";
  toggleRowExpansionAll(true);
  // emit("onReset");
}

watch(searchValue, val => {
  treeRef.value!.filter(val);
});

const defaultExpandedKeys = ref([]);
onMounted(async () => {
  const { data } = await getList("/dept/listDeptTree");
  treeData.value = handleTree(data);
  console.log(treeData.value);
  if (treeData.value.length > 0) {
    defaultExpandedKeys.value = [treeData.value[0].id];
  }
  // console.log(defaultExpandedKeys.value)
  // setTimeout(() => {
  //   if (treeData.value.length>0){
  //      let node = treeData.value[0]
  //     console.log('xxxxxxxx',node)
  //     // Object.assign({ id: nodeId }, highlightMap.value[nodeId], {
  //     //   highlight: true
  //     // });
  //   }
  // },500)
});
const getType = type => {
  if (type == DeptType.QY) {
    return "【企业】";
  } else if (type == DeptType.PSZX) {
    return "【配送中心】";
  } else if (type == DeptType.CGZX) {
    return "【采购中心】";
  } else if (type == DeptType.MD) {
    return "【门店】";
  } else if (type == DeptType.DK) {
    return "【档口】";
  } else if (type == DeptType.CK) {
    return "【仓库】";
  } else if (type == DeptType.ProcessingCenter) {
    return "【加工中心】";
  } else if (type == DeptType.ProcessingWorkshop) {
    return "【加工车间】";
  }
};

defineExpose({ onReset });
</script>

<template>
  <div class="h-full bg-bg_color overflow-auto" :style="{ height: `calc(100vh - 80px)` }">
    <el-divider />
    <el-tree
      ref="treeRef"
      :data="treeData"
      node-key="id"
      style="font-size: 13px"
      :default-expanded-keys="defaultExpandedKeys"
      size="small"
      :props="defaultProps"
      :expand-on-click-node="false"
      :filter-node-method="filterNode"
      @node-click="nodeClick">
      <template #default="{ node, data }">
        <span
          :class="[
            'pl-1',
            'pr-1',
            'rounded',
            'flex',
            'items-center',
            'select-none',
            searchValue.trim().length > 0 && node.label.includes(searchValue) && 'text-red-500',
            highlightMap[node.id]?.highlight ? 'dark:text-primary' : ''
          ]"
          :style="{
            background: highlightMap[node.id]?.highlight ? 'var(--el-color-primary-light-7)' : 'transparent'
          }">
          <MuLu />

          <!--          <IconifyIconOffline-->
          <!--            :icon="-->
          <!--              data.type === 1-->
          <!--                ? MuLu-->
          <!--                : data.type === 2-->
          <!--                  ? MuLu-->
          <!--                  : MuLu-->
          <!--            "-->
          <!--          />-->

          {{ getType(data.type) }} {{ node.label }}
        </span>
      </template>
    </el-tree>
  </div>
</template>

<style lang="scss" scoped>
:deep(.el-divider) {
  margin: 0;
}
</style>
