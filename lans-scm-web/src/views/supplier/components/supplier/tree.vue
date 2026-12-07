<script setup lang="ts">
import { handleTree } from "@/utils/tree";
import { getList } from "@/api/system";
import { useRenderIcon } from "@/components/ReIcon/src/hooks";
import { ref, computed, watch, onMounted, getCurrentInstance } from "vue";

import Dept from "@iconify-icons/ri/git-branch-line";
import MuLu from "@/assets/mulu.svg?component";
import OfficeBuilding from "@iconify-icons/ep/office-building";
import LocationCompany from "@iconify-icons/ep/add-location";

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
  label: "name"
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
  if (hascurr) {
    emit("page", null);
  } else {
    emit("page", value.id);
  }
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

onMounted(async () => {
  const { data } = await getList("/supplierType/list");
  treeData.value = handleTree(data);
});

defineExpose({ onReset });
</script>

<template>
  <!-- :style="{ minHeight: `calc(100vh - 133px)` }" -->
  <div class="h-full bg-bg_color overflow-auto" :style="{ height: `calc(100vh - 170px)` }">
    <!--    <div class="flex items-center h-[34px]">-->
    <!--      <el-input-->
    <!--        v-model="searchValue"-->
    <!--        size="small"-->
    <!--        class="ml-2"-->
    <!--        placeholder="请输入分类名称"-->
    <!--        clearable-->
    <!--      >-->
    <!--        <template #suffix>-->
    <!--          <el-icon class="el-input__icon">-->
    <!--            <IconifyIconOffline-->
    <!--              v-show="searchValue.length === 0"-->
    <!--              :icon="Search"-->
    <!--            />-->
    <!--          </el-icon>-->
    <!--        </template>-->
    <!--      </el-input>-->
    <!--      <el-dropdown :hide-on-click="false">-->
    <!--        <IconifyIconOffline-->
    <!--          class="w-[28px] cursor-pointer"-->
    <!--          width="18px"-->
    <!--          :icon="More2Fill"-->
    <!--        />-->
    <!--        <template #dropdown>-->
    <!--          <el-dropdown-menu>-->
    <!--            <el-dropdown-item>-->
    <!--              <el-button-->
    <!--                :class="buttonClass"-->
    <!--                link-->
    <!--                type="primary"-->
    <!--                :icon="useRenderIcon(isExpand ? ExpandIcon : UnExpandIcon)"-->
    <!--                @click="toggleRowExpansionAll(isExpand ? false : true)"-->
    <!--              >-->
    <!--                {{ isExpand ? "折叠全部" : "展开全部" }}-->
    <!--              </el-button>-->
    <!--            </el-dropdown-item>-->
    <!--          </el-dropdown-menu>-->
    <!--        </template>-->
    <!--      </el-dropdown>-->
    <!--    </div>-->
    <el-divider />
    <el-tree
      ref="treeRef"
      :data="treeData"
      node-key="id"
      style="font-size: 13px"
      size="small"
      :props="defaultProps"
      default-expand-all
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
          {{ node.label }}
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
