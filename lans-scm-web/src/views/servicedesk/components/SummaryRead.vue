<script setup lang="ts">
/** 只读总结只列有内容的行 */
import { computed } from "vue";
import ServiceIcon from "./ServiceIcon.vue";
import { useOrder } from "../utils/orderContext";
import { describeRecord } from "../utils/records";
import { STATS, WARRANTY_NAME } from "../utils/domain";

const { order, records } = useOrder();

const corrected = computed(
  () =>
    new Set(
      records.value
        .filter(r => r.action === "CORRECT")
        .flatMap(r => describeRecord(r, order.value, records.value).changes?.list.map(c => c.field) || [])
    )
);
/* 记录里的统计项名称和表单上的不完全一样 */
const STAT_FIELD = {
  statQuality: "质量问题",
  statTraining: "培训问题",
  statCalibration: "需要校准",
  statRepair: "需要维修"
};
/* 更正成空的字段整行不显示,处理记录里看得到改前的值 */
const stats = computed(() => STATS.filter(([key]) => order.value[key]).map(([, label]) => label));
const statsCorrected = computed(() => STATS.some(([key]) => corrected.value.has(STAT_FIELD[key])));
const hasFee = computed(() => order.value.feeAmount !== null && order.value.feeAmount !== undefined);
const empty = computed(() => {
  const o = order.value;
  return !(
    o.faultCause ||
    o.summary ||
    o.tagName ||
    stats.value.length ||
    statsCorrected.value ||
    o.warranty ||
    hasFee.value ||
    o.feeRemark
  );
});
</script>

<template>
  <section v-if="!empty" class="sec sec-summary" aria-labelledby="sum-h">
    <div class="sec-head">
      <h2 id="sum-h">服务总结</h2>
    </div>
    <dl class="kv wide">
      <div v-if="order.faultCause">
        <dt>故障原因</dt>
        <dd>
          {{ order.faultCause }}
          <span v-if="corrected.has('故障原因')" class="hint">已更正</span>
        </dd>
      </div>
      <div v-if="order.summary">
        <dt>总结</dt>
        <dd>
          <span style="white-space: pre-wrap">{{ order.summary }}</span>
          <span v-if="corrected.has('总结')" class="hint">已更正</span>
        </dd>
      </div>
      <div v-if="order.tagName">
        <dt>问题标签</dt>
        <dd>
          <template v-for="(name, i) in order.tagName.split(' / ')" :key="i">
            <ServiceIcon v-if="i" name="chevron-right" />
            <span>{{ name }}</span>
          </template>
          <span v-if="corrected.has('问题标签')" class="hint">已更正</span>
        </dd>
      </div>
      <div v-if="stats.length || statsCorrected">
        <dt>统计项</dt>
        <dd>
          <span v-for="label in stats" :key="label">{{ label }}</span>
          <span v-if="!stats.length">无</span>
          <span v-if="statsCorrected" class="hint">已更正</span>
        </dd>
      </div>
      <div v-if="order.warranty">
        <dt>保修</dt>
        <dd>
          {{ WARRANTY_NAME[order.warranty] }}
          <span v-if="corrected.has('保修')" class="hint">已更正</span>
        </dd>
      </div>
      <div v-if="hasFee">
        <dt>费用</dt>
        <dd>
          <span class="num">{{ Number(order.feeAmount).toFixed(2) }}</span>
          元
          <span v-if="corrected.has('费用')" class="hint">已更正</span>
        </dd>
      </div>
      <div v-if="order.feeRemark">
        <dt>费用说明</dt>
        <dd>
          {{ order.feeRemark }}
          <span v-if="corrected.has('费用说明')" class="hint">已更正</span>
        </dd>
      </div>
    </dl>
  </section>
</template>
