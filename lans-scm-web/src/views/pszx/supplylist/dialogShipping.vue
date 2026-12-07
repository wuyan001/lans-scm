<script setup lang="ts">
import { ref } from "vue";
const props = defineProps(["type"]);
const goodsSource = ref(props.type);
defineExpose({ goodsSource });
</script>

<template>
  <div>
    <el-radio-group v-model="goodsSource">
      <el-radio :value="1">仓库</el-radio>
      <el-radio :value="2">外采</el-radio>
    </el-radio-group>
  </div>
</template>

<style scoped lang="scss"></style>
