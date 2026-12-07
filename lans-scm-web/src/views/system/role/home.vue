<script setup lang="ts">
import { ref, shallowRef } from "vue";
import RoleList from "./rolelist.vue";
import RoleCate from "./rolecate.vue";
defineOptions({
  name: "Role"
});

const currComponent = shallowRef(RoleList);
const handleClick = val => {
  if (val.index == 0) {
    currComponent.value = RoleList;
  } else if (val.index == 1) {
    currComponent.value = RoleCate;
  }
};
const aa = ref();
</script>

<template>
  <div class="main">
    <el-tabs v-model="aa" @tab-click="handleClick">
      <el-tab-pane label="岗位列表" />
      <el-tab-pane label="岗位类别" />
    </el-tabs>
    <component :is="currComponent" />
  </div>
</template>

<style scoped lang="scss"></style>
