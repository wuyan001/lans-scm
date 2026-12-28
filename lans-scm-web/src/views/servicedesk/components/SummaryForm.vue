<script setup lang="ts">
import { computed, reactive, ref, watch } from "vue";
import ServiceIcon from "./ServiceIcon.vue";
import FormError from "./FormError.vue";
import TagSelect from "./TagSelect.vue";
import ReopenModal from "./ReopenModal.vue";
import type { ServiceOrder, SummaryForm, Warranty } from "@/api/servicedesk";
import { useOrder } from "../utils/orderContext";
import { useAction } from "../utils/useAction";
import { ask, askDiscard, anyDirty, useDirtySource } from "../utils/feedback";
import { STATS, WARRANTY_NAME } from "../utils/domain";

const { order, act } = useOrder();
const reopenOpen = ref(false);

const from = (o: ServiceOrder) => ({
  faultCause: o.faultCause || "",
  summary: o.summary || "",
  tagId: (o.tagId || "") as number | "",
  statQuality: o.statQuality,
  statTraining: o.statTraining,
  statCalibration: o.statCalibration,
  statRepair: o.statRepair,
  warranty: (o.warranty || "") as Warranty | "",
  feeAmount: o.feeAmount === null || o.feeAmount === undefined ? "" : String(o.feeAmount),
  feeRemark: o.feeRemark || ""
});
const draft = reactive(from(order.value));
const baseline = ref(JSON.stringify(draft));
const dirty = computed(() => JSON.stringify(draft) !== baseline.value);
useDirtySource(() => dirty.value);

/* 本页别的动作会换版本；没改过就跟着刷新，改过的保留 */
watch(
  () => order.value.version,
  () => {
    if (dirty.value) return;
    Object.assign(draft, from(order.value));
    baseline.value = JSON.stringify(draft);
  }
);

const errors = reactive<{ tag?: string; summary?: string; fee?: string }>({});
watch(
  () => draft.tagId,
  () => delete errors.tag
);
watch(
  () => draft.summary,
  () => delete errors.summary
);
watch(
  () => draft.feeAmount,
  () => delete errors.fee
);
const root = ref<HTMLElement>();
const { busy, error, run } = useAction();

function body(): SummaryForm {
  return {
    ...draft,
    faultCause: draft.faultCause.trim(),
    summary: draft.summary.trim(),
    tagId: draft.tagId || null,
    warranty: draft.warranty || null,
    feeAmount: draft.feeAmount.trim() === "" ? null : Number(draft.feeAmount.trim()),
    feeRemark: draft.feeRemark.trim()
  };
}
function validate(closing: boolean) {
  errors.summary = closing && !draft.summary.trim() ? "写下处理总结。" : undefined;
  errors.tag = closing && !draft.tagId ? "选择问题标签。" : undefined;
  errors.fee = /^(\d+(\.\d{1,2})?)?$/.test(draft.feeAmount.trim()) ? undefined : "费用不能是负数，最多两位小数。";
  return !errors.summary && !errors.tag && !errors.fee;
}
function closeText() {
  const missing: string[] = [];
  if (!draft.faultCause.trim()) missing.push("故障原因");
  if (!draft.warranty) missing.push("保修");
  if (draft.feeAmount.trim() === "") missing.push("费用");
  const base =
    "关闭后不能退回处理，也不能直接修改。填错了只能用“追加更正”，其中总结、故障原因、费用和保修由管理员更正。";
  return missing.length ? `${base}还没填：${missing.join("、")}。` : base;
}
async function submit(closing: boolean) {
  if (!validate(closing)) {
    requestAnimationFrame(() => root.value?.querySelector<HTMLElement>('[aria-invalid="true"]')?.focus());
    return;
  }
  if (closing) {
    const ok = await ask({
      title: `关闭 ${order.value.code}？`,
      text: closeText(),
      okText: "关闭服务",
      cancelText: "再检查一下"
    });
    if (!ok) return;
  }
  const sent = JSON.stringify(draft);
  await run(async () => {
    const previous = baseline.value;
    baseline.value = sent;
    try {
      await act(closing ? "close" : "saveSummary", { ...body() }, closing ? "服务已关闭" : "总结已暂存");
    } catch (e) {
      baseline.value = previous;
      throw e;
    }
  });
}
async function reopen() {
  if (anyDirty() && !(await askDiscard())) return;
  reopenOpen.value = true;
}
</script>

<template>
  <section ref="root" class="sec sec-summary" aria-labelledby="sum-h">
    <div class="sec-head">
      <h2 id="sum-h">服务总结</h2>
      <button type="button" class="btn link" data-testid="act-reopen" :disabled="busy" @click="reopen">
        <ServiceIcon name="rotate-ccw" />
        <span>退回处理</span>
      </button>
    </div>
    <div class="form">
      <div class="grid2">
        <div class="field">
          <label for="sum-cause">故障原因</label>
          <input id="sum-cause" v-model="draft.faultCause" type="text" data-testid="sum-cause" maxlength="200" />
        </div>
        <div class="field">
          <label for="sum-tag" class="req">问题标签</label>
          <TagSelect id="sum-tag" v-model="draft.tagId" :error="errors.tag" required />
          <FormError id="sum-tag-err" :message="errors.tag" />
        </div>
      </div>
      <div class="field">
        <label for="sum-text" class="req">总结</label>
        <textarea
          id="sum-text"
          v-model="draft.summary"
          data-testid="sum-text"
          maxlength="2000"
          aria-required="true"
          :aria-invalid="!!errors.summary || undefined"
          :aria-describedby="errors.summary ? 'sum-text-err' : undefined" />
        <FormError id="sum-text-err" :message="errors.summary" />
      </div>
      <fieldset class="field">
        <legend>统计项</legend>
        <div class="checks">
          <label v-for="[key, label] in STATS" :key="key" class="check">
            <input v-model="draft[key]" type="checkbox" :data-testid="`sum-${key.slice(4).toLowerCase()}`" />
            <span>{{ label }}</span>
          </label>
        </div>
      </fieldset>
      <div class="grid3">
        <div class="field">
          <label for="sum-warranty">保修</label>
          <select id="sum-warranty" v-model="draft.warranty">
            <option value="">请选择</option>
            <option v-for="(name, key) in WARRANTY_NAME" :key="key" :value="key">{{ name }}</option>
          </select>
        </div>
        <div class="field">
          <label for="sum-fee">费用（元）</label>
          <input
            id="sum-fee"
            v-model="draft.feeAmount"
            type="text"
            inputmode="decimal"
            class="num"
            :aria-invalid="!!errors.fee || undefined"
            :aria-describedby="errors.fee ? 'sum-fee-err' : undefined" />
          <FormError id="sum-fee-err" :message="errors.fee" />
        </div>
        <div class="field">
          <label for="sum-remark">费用说明</label>
          <input id="sum-remark" v-model="draft.feeRemark" type="text" maxlength="200" />
        </div>
      </div>
      <FormError :message="error" />
      <div class="form-foot">
        <button type="button" class="btn" data-testid="sum-save" :disabled="busy" @click="submit(false)">
          暂存总结
        </button>
        <button type="button" class="btn primary" data-testid="sum-close" :disabled="busy" @click="submit(true)">
          <ServiceIcon name="lock" />
          <span>关闭服务</span>
        </button>
      </div>
    </div>
  </section>
  <ReopenModal v-if="reopenOpen" @close="reopenOpen = false" />
</template>
