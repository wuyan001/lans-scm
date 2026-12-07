<script setup lang="ts">
import { ref } from "vue";

defineOptions({
  name: "PlainEdit"
});
const formdata = ref<any>({});
</script>

<template>
  <div>
    <div class="header bg-white p-2">
      <el-form ref="formRef" inline :model="formdata">
        <div class="tag mb-2">基础信息</div>
        <el-form-item label="加工单号:">
          <el-input v-model="formdata.code" size="small" clearable placeholder="请输入" />
        </el-form-item>
        <el-form-item label="创建时间:">
          <el-input v-model="formdata.code" size="small" clearable placeholder="请输入" />
        </el-form-item>
        <el-form-item label="预计完工时间:">
          <el-input v-model="formdata.code" size="small" clearable placeholder="请输入" />
        </el-form-item>
        <el-form-item label="创建者:">
          <el-input v-model="formdata.code" size="small" clearable placeholder="请输入" />
        </el-form-item>
        <el-form-item label="加工品:">
          <el-input v-model="formdata.code" size="small" clearable placeholder="请输入" />
        </el-form-item>
        <el-form-item label="任务量:">
          <el-input v-model="formdata.code" size="small" clearable placeholder="请输入" />
        </el-form-item>
        <el-form-item label="备注:">
          <el-input v-model="formdata.code" style="width: 600px" size="small" clearable placeholder="请输入" />
        </el-form-item>
      </el-form>
    </div>
  </div>
</template>

<style scoped lang="scss">
:deep(.el-form-item__label) {
  font-weight: 400;
}
.tag {
  //border-left: 4px solid #409eff;
  &::before {
    content: ""; // 必须设置 content，否则伪元素不会生效
    background: #409eff;
    display: inline-block; // 建议设置，否则可能看不到效果
    width: 4px; // 建议设置宽度
    height: 12px; // 建议设置高度
    margin-right: 8px; // 可选：与文字的间距
    //border-radius: 50%; // 可选：圆形效果（如标签点）
  }
}
</style>
