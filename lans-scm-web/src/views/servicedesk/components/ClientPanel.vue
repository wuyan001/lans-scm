<script setup lang="ts">
import { computed, ref } from "vue";
import ServiceIcon from "./ServiceIcon.vue";
import CopyButton from "./CopyButton.vue";
import { useOrder } from "../utils/orderContext";
import { WARRANTY_NAME, isOpen } from "../utils/domain";

const emit = defineEmits<{ edit: [] }>();
const { order, assignee } = useOrder();
const open = ref(false);
const editable = computed(() => assignee.value && isOpen(order.value));
/* 待总结且自己有总结表单时，保修在表单里填 */
const showWarranty = computed(() => isOpen(order.value) && !(order.value.status === "SUMMARIZING" && assignee.value));
</script>

<template>
  <section class="sec sec-client" :class="{ open }" aria-labelledby="cli-h">
    <button type="button" class="m-toggle" :aria-expanded="open" @click="open = !open">
      <span>
        <b>{{ order.customerName }}</b>
        <span class="num">{{ order.serialCode }}</span>
      </span>
      <ServiceIcon :name="open ? 'chevron-down' : 'chevron-right'" />
    </button>
    <div class="m-body">
      <div class="sec-head">
        <h2 id="cli-h">客户与机器</h2>
        <button v-if="editable" type="button" class="btn link" @click="emit('edit')">
          <ServiceIcon name="pencil" />
          <span>修改基本信息</span>
        </button>
      </div>
      <dl class="kv">
        <div class="dup">
          <dt>客户</dt>
          <dd>{{ order.customerName }}</dd>
        </div>
        <div>
          <dt>联系人</dt>
          <dd>
            <span v-if="order.linkman">{{ order.linkman }}</span>
            <span v-else class="hint">未填写</span>
          </dd>
        </div>
        <div>
          <dt>电话</dt>
          <dd>
            <template v-if="order.linkphone">
              <span class="num">{{ order.linkphone }}</span>
              <CopyButton :value="order.linkphone" label="电话" />
            </template>
            <span v-else class="hint">未填写</span>
          </dd>
        </div>
        <div v-if="order.serialCode">
          <dt>机器号</dt>
          <dd>
            <span class="num">{{ order.serialCode }}</span>
            <CopyButton :value="order.serialCode" label="机器号" />
          </dd>
        </div>
        <div v-if="order.goodsName">
          <dt>货品</dt>
          <dd>{{ order.goodsName }}</dd>
        </div>
        <div v-if="showWarranty && order.warranty">
          <dt>保修</dt>
          <dd>{{ WARRANTY_NAME[order.warranty] }}</dd>
        </div>
      </dl>
    </div>
  </section>
</template>
