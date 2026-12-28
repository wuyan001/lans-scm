<script setup lang="ts">
import { computed, onBeforeUnmount, reactive, ref, watch } from "vue";
import type { ServiceOrder, Warranty } from "@/api/servicedesk";
import ServiceIcon from "./ServiceIcon.vue";
import FormError from "./FormError.vue";
import TagSelect from "./TagSelect.vue";
import Thumbs from "./Thumbs.vue";
import AddImageButton from "./AddImageButton.vue";
import ChangeList from "./ChangeList.vue";
import { useOrder } from "../utils/orderContext";
import { useAction } from "../utils/useAction";
import { useDirtySource } from "../utils/feedback";
import { STATS, WARRANTY_NAME } from "../utils/domain";

const { order, detail, act, closeForm, setFormDirty, paste } = useOrder();
const o = order.value;
const draft = reactive({
  content: "",
  images: [] as string[],
  tagId: (o.tagId || "") as number | "",
  statQuality: o.statQuality,
  statTraining: o.statTraining,
  statCalibration: o.statCalibration,
  statRepair: o.statRepair
});
/* 故障原因、总结、保修和费用只有管理员能更正 */
const admin = computed(() => detail.value.isAdmin);
const amendOf = (x: ServiceOrder) => ({
  faultCause: x.faultCause || "",
  summary: x.summary || "",
  warranty: (x.warranty || "") as Warranty | "",
  feeAmount: x.feeAmount === null || x.feeAmount === undefined ? "" : Number(x.feeAmount).toFixed(2),
  feeRemark: x.feeRemark || ""
});
type AmendKey = keyof ReturnType<typeof amendOf>;
const AMEND: [AmendKey, string][] = [
  ["faultCause", "故障原因"],
  ["summary", "总结"],
  ["warranty", "保修"],
  ["feeAmount", "费用"],
  ["feeRemark", "费用说明"]
];
const amend = reactive(amendOf(o));
const amendTouched = reactive<Partial<Record<AmendKey, boolean>>>({});
/* 费用按两位小数比较,"85" 和 "85.00" 算没改 */
const normalize = (key: AmendKey, value: string) =>
  key === "feeAmount" && /^\d+(\.\d{1,2})?$/.test(value.trim()) ? Number(value.trim()).toFixed(2) : value.trim();
const amendChanges = computed(() => {
  const current = amendOf(order.value);
  const show = (key: AmendKey, value: string) =>
    (key === "warranty" ? WARRANTY_NAME[value as Warranty] : value) || "（空）";
  return AMEND.filter(([key]) => amendTouched[key] && normalize(key, amend[key]) !== normalize(key, current[key])).map(
    ([key, field]) => ({
      field,
      before: show(key, current[key]),
      after: show(key, normalize(key, amend[key]))
    })
  );
});
/* 只提交用户动过的字段，冲突刷新后没动过的跟着服务端最新值走 */
const touched = reactive({
  tagId: false,
  statQuality: false,
  statTraining: false,
  statCalibration: false,
  statRepair: false
});
const syncUntouched = (next: ServiceOrder) => {
  if (!touched.tagId) draft.tagId = (next.tagId || "") as number | "";
  for (const [key] of STATS) if (!touched[key]) draft[key] = next[key];
  const latest = amendOf(next);
  for (const [key] of AMEND) if (!amendTouched[key]) (amend[key] as string) = latest[key];
};
watch(order, syncUntouched);
function setTag(value: number | "") {
  touched.tagId = true;
  draft.tagId = value;
}
const tagPaths = ref(new Map<number, string>());
const changes = computed(() => {
  const list: { field: string; before: string; after: string }[] = [];
  const current = order.value;
  /* 空标签等于保持原标签，不能预览成"无" */
  if (draft.tagId && draft.tagId !== (current.tagId || null))
    list.push({
      field: "问题标签",
      before: current.tagName || "无",
      after: tagPaths.value.get(draft.tagId as number) || "无"
    });
  for (const [key, label] of STATS)
    if (touched[key] && draft[key] !== current[key])
      list.push({ field: label, before: current[key] ? "是" : "否", after: draft[key] ? "是" : "否" });
  return [...list, ...amendChanges.value];
});
let done = false;
const isDirty = () => !done && (!!draft.content.trim() || draft.images.length > 0 || changes.value.length > 0);
useDirtySource(isDirty);
setFormDirty(isDirty);
paste.form = draft.images;
onBeforeUnmount(() => (paste.form = null));

const missing = ref("");
watch(
  () => draft.content,
  () => (missing.value = "")
);
const errors = reactive<{ summary?: string; fee?: string }>({});
watch(
  () => amend.summary,
  () => delete errors.summary
);
watch(
  () => amend.feeAmount,
  () => delete errors.fee
);
const area = ref<HTMLTextAreaElement>();
const root = ref<HTMLElement>();
function validateAmend() {
  if (!amendChanges.value.length) return true;
  errors.summary = amend.summary.trim() ? undefined : "写下处理总结。";
  errors.fee = /^(\d+(\.\d{1,2})?)?$/.test(amend.feeAmount.trim()) ? undefined : "费用不能是负数，最多两位小数。";
  return !errors.summary && !errors.fee;
}
const { busy, error, run } = useAction();
async function submit() {
  missing.value = draft.content.trim() ? "" : "写下更正原因。";
  if (missing.value) return area.value.focus();
  if (!validateAmend()) {
    requestAnimationFrame(() => root.value?.querySelector<HTMLElement>('[aria-invalid="true"]')?.focus());
    return;
  }
  const payload: Record<string, unknown> = { content: draft.content.trim(), images: draft.images };
  if (touched.tagId && draft.tagId) payload.tagId = draft.tagId;
  for (const [key] of STATS) if (touched[key]) payload[key] = draft[key];
  /* 有改动才带;整块提交,没动过的字段就是当前版本的值,版本过期后端会拒绝 */
  if (amendChanges.value.length)
    payload.amend = {
      faultCause: amend.faultCause.trim(),
      summary: amend.summary.trim(),
      warranty: amend.warranty || null,
      feeAmount: amend.feeAmount.trim() === "" ? null : Number(amend.feeAmount.trim()),
      feeRemark: amend.feeRemark.trim()
    };
  const ok = await run(() => act("correct", payload, "已追加更正"));
  if (ok) {
    done = true;
    closeForm();
  }
}
</script>

<template>
  <section ref="root" class="sec sec-correct inline-anchor" aria-labelledby="cor-h">
    <div class="sec-head">
      <h2 id="cor-h">追加更正</h2>
    </div>
    <p class="hint sec-note">
      {{
        admin
          ? "只改填错的部分，改前和改后的值会记在处理记录里。"
          : "可更正问题标签和统计项。故障原因、总结、保修和费用由管理员更正。"
      }}
    </p>
    <div class="form">
      <div class="field">
        <label for="correct-text" class="req">更正原因</label>
        <textarea
          id="correct-text"
          ref="area"
          v-model="draft.content"
          data-testid="correct-text"
          data-autofocus
          maxlength="1000"
          aria-required="true"
          :aria-invalid="!!missing || undefined"
          :aria-describedby="missing ? 'correct-err' : undefined" />
        <FormError id="correct-err" :message="missing" />
      </div>
      <Thumbs :images="draft.images" removable @remove="draft.images.splice($event, 1)" />
      <div><AddImageButton :images="draft.images" kind="sm" /></div>
      <div class="field">
        <label for="cor-tag">问题标签</label>
        <TagSelect
          id="cor-tag"
          :model-value="draft.tagId"
          empty-label="保持原标签"
          @update:model-value="setTag"
          @loaded="tagPaths = $event" />
      </div>
      <fieldset class="field">
        <legend>统计项</legend>
        <div class="checks">
          <label v-for="[key, label] in STATS" :key="key" class="check">
            <input
              v-model="draft[key]"
              type="checkbox"
              :data-testid="`sum-${key.slice(4).toLowerCase()}`"
              @change="touched[key] = true" />
            <span>{{ label }}</span>
          </label>
        </div>
      </fieldset>
      <template v-if="admin">
        <div class="field">
          <label for="cor-cause">故障原因</label>
          <input
            id="cor-cause"
            v-model="amend.faultCause"
            type="text"
            data-testid="cor-cause"
            maxlength="200"
            @input="amendTouched.faultCause = true" />
        </div>
        <div class="field">
          <label for="cor-summary">总结</label>
          <textarea
            id="cor-summary"
            v-model="amend.summary"
            data-testid="cor-summary"
            maxlength="2000"
            :aria-invalid="!!errors.summary || undefined"
            :aria-describedby="errors.summary ? 'cor-summary-err' : undefined"
            @input="amendTouched.summary = true" />
          <FormError id="cor-summary-err" :message="errors.summary" />
        </div>
        <div class="grid3">
          <div class="field">
            <label for="cor-warranty">保修</label>
            <select
              id="cor-warranty"
              v-model="amend.warranty"
              data-testid="cor-warranty"
              @change="amendTouched.warranty = true">
              <option value="">未填写</option>
              <option v-for="(name, key) in WARRANTY_NAME" :key="key" :value="key">{{ name }}</option>
            </select>
          </div>
          <div class="field">
            <label for="cor-fee">费用（元）</label>
            <input
              id="cor-fee"
              v-model="amend.feeAmount"
              type="text"
              inputmode="decimal"
              class="num"
              data-testid="cor-fee"
              :aria-invalid="!!errors.fee || undefined"
              :aria-describedby="errors.fee ? 'cor-fee-err' : undefined"
              @input="amendTouched.feeAmount = true" />
            <FormError id="cor-fee-err" :message="errors.fee" />
          </div>
          <div class="field">
            <label for="cor-remark">费用说明</label>
            <input
              id="cor-remark"
              v-model="amend.feeRemark"
              type="text"
              data-testid="cor-remark"
              maxlength="200"
              @input="amendTouched.feeRemark = true" />
          </div>
        </div>
      </template>
      <div class="correct-preview" aria-live="polite">
        <template v-if="changes.length">
          <h3 class="preview-title">将要记录</h3>
          <ChangeList :changes="changes" verb="更正" />
        </template>
      </div>
      <FormError :message="error" />
      <div class="form-foot">
        <button type="button" class="btn" @click="closeForm">取消</button>
        <button type="button" class="btn primary" data-testid="correct-submit" :disabled="busy" @click="submit">
          <ServiceIcon name="pencil" />
          <span>追加更正</span>
        </button>
      </div>
    </div>
  </section>
</template>
