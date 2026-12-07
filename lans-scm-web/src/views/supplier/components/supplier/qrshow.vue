<script setup lang="ts">
import { ref, onMounted, watch } from "vue";
import QRCode from "qrcode";
import dayjs from "dayjs";

const props = defineProps(["code", "name"]);

const qrCanvas = ref<HTMLCanvasElement | null>(null);
const timestamp = ref("");

const generateQR = async () => {
  if (!qrCanvas.value || !props.code) return;
  const base64 = btoa(props.code);
  console.log("xx:" + base64);
  await QRCode.toCanvas(qrCanvas.value, base64, {
    width: 200,
    margin: 2
  });
};

const handleDownload = () => {
  if (!qrCanvas.value) return;
  // 创建一个新的canvas，包含二维码和文字
  const canvas = document.createElement("canvas");
  const ctx = canvas.getContext("2d");
  if (!ctx) return;

  const qrSize = qrCanvas.value.width;
  const lineHeight = 24;
  const padding = 20;
  const textAreaHeight = lineHeight * 2 + 10;

  canvas.width = qrSize + padding * 2;
  canvas.height = qrSize + textAreaHeight + padding * 2;

  // 白色背景
  ctx.fillStyle = "#ffffff";
  ctx.fillRect(0, 0, canvas.width, canvas.height);

  // 绘制二维码
  ctx.drawImage(qrCanvas.value, padding, padding);

  // 绘制名称
  ctx.fillStyle = "#333333";
  ctx.font = "14px Microsoft YaHei, sans-serif";
  ctx.textAlign = "center";
  ctx.fillText(props.name || "", canvas.width / 2, qrSize + padding + lineHeight);

  // 绘制时间戳
  ctx.fillStyle = "#999999";
  ctx.font = "12px Microsoft YaHei, sans-serif";
  ctx.fillText(timestamp.value, canvas.width / 2, qrSize + padding + lineHeight * 2 + 4);

  // 下载
  const link = document.createElement("a");
  link.download = `${props.name || "qrcode"}.png`;
  link.href = canvas.toDataURL("image/png");
  link.click();
};

onMounted(() => {
  timestamp.value = dayjs().format("YYYY-MM-DD HH:mm:ss");
  generateQR();
});

watch(() => props.code, generateQR);
</script>

<template>
  <div class="qr-container">
    <canvas ref="qrCanvas" />
    <div class="qr-text">{{ props.name }}</div>
    <div class="qr-time">{{ timestamp }}</div>
    <el-button type="primary" size="small" @click="handleDownload"> 下载二维码</el-button>
  </div>
</template>

<style scoped lang="scss">
.qr-container {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 16px;

  .qr-text {
    margin: 8px 0 4px;
    font-size: 14px;
    color: #333;
  }

  .qr-time {
    margin: 0 0 12px;
    font-size: 12px;
    color: #999;
  }
}
</style>
