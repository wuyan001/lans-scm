<script setup lang="ts">
import { reactive, ref } from "vue";
import { FormRules } from "element-plus";

const bean = ref({ goodsPrice: "" });

const rules = reactive<FormRules>({
  goodsPrice: [{ required: true, message: "请输入商品价格", trigger: "blur" }]
});
const fromRef = ref();
const getRef = () => {
  return fromRef.value;
};
const getBean = () => {
  return bean.value;
};
defineExpose({ getRef, getBean });
</script>

<template>
  <div>
    <el-form :rules="rules" :model="bean" ref="fromRef">
      <el-form-item label="商品价格" prop="goodsPrice">
        <el-input v-model="bean.goodsPrice" placeholder="请输入商品价格" />
      </el-form-item>
    </el-form>
  </div>
</template>

<style scoped lang="scss"></style>
