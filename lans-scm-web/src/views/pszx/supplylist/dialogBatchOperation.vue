<script setup lang="ts">
import { ref } from "vue";

const optionsBean = ref({
  dailyXj: 0, //0:否 1:是
  goodsSource: 0 //1:仓库、2:外采
});
defineExpose({ optionsBean });
</script>

<template>
  <div>
    <el-row>
      <el-col :span="4">日询价:</el-col>
      <el-col :span="26">
        <el-radio-group v-model="optionsBean.dailyXj">
          <el-radio :value="0">否&ensp;&ensp;</el-radio>
          <el-radio :value="1">是</el-radio>
        </el-radio-group>
      </el-col>
    </el-row>
    <el-row>
      <el-col :span="4">货源:</el-col>
      <el-col :span="26">
        <el-radio-group v-model="optionsBean.goodsSource">
          <el-radio :value="1">仓库</el-radio>
          <el-radio :value="2">外采</el-radio>
        </el-radio-group>
      </el-col>
    </el-row>
  </div>
</template>

<style scoped lang="scss"></style>
