<script setup lang="ts">
/** 整张工单作废(建错的单)。作废后不能恢复 */
import { computed, ref, watch } from "vue";
import SdModal from "./SdModal.vue";
import ServiceIcon from "./ServiceIcon.vue";
import FormError from "./FormError.vue";
import { useOrder } from "../utils/orderContext";
import { useAction } from "../utils/useAction";
import { useDirtySource } from "../utils/feedback";
import { openLogisticsReason } from "../utils/domain";

const emit = defineEmits<{ close: [] }>();
const { order, detail, act } = useOrder();
const reason = ref("");
const missing = ref("");
watch(reason, () => (missing.value = ""));
const { busy, error, run } = useAction();
let done = false;
const isDirty = () => !done && !!reason.value.trim();
useDirtySource(isDirty);

/* 有没办完的物流或没撤销的单据时先说清楚,后端同样会拒绝 */
const blocked = computed(() => {
  const logistics = openLogisticsReason(order.value, "作废工单");
  if (logistics) return logistics;
  return detail.value.docs.some(d => !d.revoked) ? "先撤销关联单据，才能作废工单。" : "";
});

async function submit() {
  missing.value = reason.value.trim() ? "" : "写下作废原因。";
  if (missing.value) return;
  const ok = await run(() => act("voidOrder", { content: reason.value.trim() }, "工单已作废"));
  if (ok) {
    done = true;
    emit("close");
  }
}
</script>

<template>
  <SdModal :title="`作废工单 ${order.code}`" :dirty="isDirty" @close="emit('close')">
    <div class="form">
      <p class="confirm-text">用于建错的单。作废后只能查看，不计入月报和待办，不能恢复。</p>
      <p v-if="blocked" class="confirm-text" data-testid="void-order-blocked">{{ blocked }}</p>
      <div v-else class="field">
        <label for="void-order-reason" class="req">原因</label>
        <textarea
          id="void-order-reason"
          v-model="reason"
          data-testid="void-order-reason"
          maxlength="500"
          aria-required="true"
          :aria-invalid="!!missing || undefined"
          :aria-describedby="missing ? 'void-order-reason-err' : undefined" />
        <FormError id="void-order-reason-err" :message="missing" />
      </div>
      <FormError :message="error" />
    </div>
    <template #foot="{ close }">
      <button type="button" class="btn" @click="close">取消</button>
      <button
        type="button"
        class="btn danger"
        data-testid="void-order-submit"
        :disabled="busy || !!blocked"
        @click="submit">
        <ServiceIcon name="ban" />
        <span>作废工单</span>
      </button>
    </template>
  </SdModal>
</template>
