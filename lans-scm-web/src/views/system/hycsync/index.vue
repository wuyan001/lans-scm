<script setup lang="ts">
import { computed, ref } from "vue";
import type { FormInstance } from "element-plus";
import {
  ADAPTER_MODE_OPTIONS,
  LOG_STATUS_OPTIONS,
  MAPPING_TYPE_OPTIONS,
  PROTOCOL_OPTIONS,
  SYNC_TYPE_OPTIONS,
  getDiffCount,
  getDiffItems,
  getDirectionLabel,
  getLogStatusMeta,
  getMappingTypeLabel,
  getMappingValuePlaceholder,
  getSyncTypeLabel,
  useHycSync
} from "./hook";

defineOptions({
  name: "HycSyncConfig"
});

const configFormRef = ref<FormInstance>();
const mappingFormRef = ref<FormInstance>();

const {
  activeTab,
  handleTabChange,
  configLoading,
  configSaving,
  testingConnection,
  triggeringScope,
  configForm,
  configRules,
  authStatus,
  secretFields,
  refreshAuth,
  resendTicket,
  verifyOutbound,
  appSecretPlaceholder,
  lastSyncTimestamps,
  testResult,
  triggerResult,
  loadConfig,
  saveConfig,
  testConnection,
  triggerSync,
  mappingLoading,
  mappingSaving,
  mappingTypeFilter,
  mappingList,
  mappingDialogVisible,
  mappingDialogMode,
  mappingForm,
  mappingRules,
  loadMappings,
  openCreateMapping,
  openEditMapping,
  submitMapping,
  toggleMappingEnabled,
  deleteMapping,
  logLoading,
  retryingLogId,
  logList,
  logFilter,
  logPagination,
  loadLogs,
  resetLogFilter,
  onLogSizeChange,
  onLogCurrentChange,
  retrySyncLog,
  reconcileLoading,
  reconcileReport,
  reconcileDescription,
  runReconcile
} = useHycSync();

const lansValuePlaceholder = computed(() => getMappingValuePlaceholder(mappingForm.mappingType));
</script>

<template>
  <div class="p-3">
    <el-card shadow="never">
      <template #header>
        <div class="flex items-center justify-between">
          <span class="font-medium text-base">好业财同步配置</span>
          <el-tag :type="configForm.enabled ? 'success' : 'info'" size="small" effect="plain">
            {{ configForm.enabled ? "同步已开启" : "同步未开启" }}
          </el-tag>
        </div>
      </template>

      <el-tabs v-model="activeTab" @tab-change="handleTabChange">
        <el-tab-pane label="连接与开关配置" name="config">
          <div v-loading="configLoading">
            <el-form ref="configFormRef" :model="configForm" :rules="configRules" label-width="140px" class="max-w-4xl">
              <el-divider content-position="left">基础连接参数</el-divider>
              <el-row :gutter="16">
                <el-col :span="12">
                  <el-form-item label="接口地址 (BaseURL)" prop="baseUrl">
                    <el-input v-model="configForm.baseUrl" placeholder="https://openapi.chanjet.com" clearable />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="账套编号 (BookId)" prop="bookId">
                    <el-input v-model="configForm.bookId" placeholder="请输入账套编号" clearable />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="AppKey" prop="appKey">
                    <el-input v-model="configForm.appKey" placeholder="请输入 AppKey" clearable />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="AppSecret" prop="appSecret">
                    <el-input
                      v-model="configForm.appSecret"
                      type="password"
                      show-password
                      autocomplete="new-password"
                      :placeholder="appSecretPlaceholder" />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="授权模式">
                    <el-select v-model="configForm.tokenMode" class="w-full">
                      <el-option label="自动判断（AUTO）" value="AUTO" />
                      <el-option label="高安全级别（TICKET）" value="TICKET" />
                      <el-option label="软证书（CERTIFICATE）" value="CERTIFICATE" />
                      <el-option label="静态令牌（STATIC）" value="STATIC" />
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col v-for="field in secretFields" :key="field.key" :span="12">
                  <el-form-item :label="field.label">
                    <el-input
                      v-model="configForm[field.key]"
                      type="password"
                      show-password
                      autocomplete="new-password"
                      :placeholder="field.placeholder" />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="适配器模式" prop="adapterMode">
                    <el-select v-model="configForm.adapterMode" class="w-full">
                      <el-option
                        v-for="item in ADAPTER_MODE_OPTIONS"
                        :key="item.value"
                        :label="item.label"
                        :value="item.value" />
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="通信协议" prop="protocol">
                    <el-select v-model="configForm.protocol" class="w-full">
                      <el-option
                        v-for="item in PROTOCOL_OPTIONS"
                        :key="item.value"
                        :label="item.label"
                        :value="item.value" />
                    </el-select>
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="请求超时 (ms)" prop="timeoutMs">
                    <el-input-number v-model="configForm.timeoutMs" :min="500" :max="60000" :step="500" />
                  </el-form-item>
                </el-col>
                <el-col :span="12">
                  <el-form-item label="最大重试次数" prop="maxRetries">
                    <el-input-number v-model="configForm.maxRetries" :min="0" :max="5" :step="1" />
                  </el-form-item>
                </el-col>
              </el-row>

              <el-divider content-position="left">同步开关</el-divider>
              <el-row :gutter="16">
                <el-col :span="8">
                  <el-form-item label="同步总开关">
                    <el-switch v-model="configForm.enabled" />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="货品同步">
                    <el-switch v-model="configForm.syncGoods" />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="供应商同步">
                    <el-switch v-model="configForm.syncSupplier" />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="仓库同步">
                    <el-switch v-model="configForm.syncWarehouse" />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="客户同步">
                    <el-switch v-model="configForm.syncCustomer" />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="销售订单同步">
                    <el-switch v-model="configForm.syncSaleOrder" />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="销售出库回写">
                    <el-switch v-model="configForm.syncSaleOutbound" />
                  </el-form-item>
                </el-col>
              </el-row>

              <el-alert
                v-if="configForm.syncSaleOutbound"
                type="warning"
                :closable="false"
                title="仅适用于已完成出库的普通销售、不开票、无折扣单据。请核实账套、计价和税率后启用。" />
              <el-form-item v-if="configForm.syncSaleOutbound" label="出库起算时间">
                <el-date-picker
                  v-model="configForm.outboundEnabledFrom"
                  type="datetime"
                  value-format="YYYY-MM-DD HH:mm:ss"
                  placeholder="仅回写此时及以后的单据" />
              </el-form-item>
              <el-divider content-position="left">定时调度 (Cron)</el-divider>
              <el-row :gutter="16">
                <el-col :span="8">
                  <el-form-item label="主数据 Cron" prop="masterCron">
                    <el-input v-model="configForm.masterCron" placeholder="0 */30 * * * ?" />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="销售订单 Cron" prop="orderCron">
                    <el-input v-model="configForm.orderCron" placeholder="0 */5 * * * ?" />
                  </el-form-item>
                </el-col>
                <el-col :span="8">
                  <el-form-item label="出库回写 Cron" prop="outboundCron">
                    <el-input v-model="configForm.outboundCron" placeholder="0 */2 * * * ?" />
                  </el-form-item>
                </el-col>
              </el-row>

              <el-form-item>
                <div class="flex flex-wrap gap-2">
                  <el-button type="primary" :loading="configSaving" @click="saveConfig(configFormRef)">
                    保存配置
                  </el-button>
                  <el-button :loading="testingConnection" @click="testConnection">测试连接</el-button>
                  <el-button @click="loadConfig">刷新配置</el-button>
                </div>
              </el-form-item>
            </el-form>

            <el-descriptions v-if="authStatus" title="已保存配置的授权状态" :column="2" border class="mb-4">
              <template #extra>
                <el-button size="small" @click="refreshAuth">刷新状态</el-button>
                <el-button size="small" @click="resendTicket">主动重推 appTicket</el-button>
              </template>
              <el-descriptions-item label="授权"
                >{{ authStatus.tokenMode }} · {{ authStatus.ready ? "就绪" : "未就绪" }}</el-descriptions-item
              >
              <el-descriptions-item label="appTicket"
                >{{ authStatus.ticketFresh ? "有效" : "未收到或已过期" }}
                {{ authStatus.ticketAt }}</el-descriptions-item
              >
              <el-descriptions-item label="回调路径">{{ authStatus.ticketCallbackPath }}</el-descriptions-item>
              <el-descriptions-item label="令牌"
                >访问 {{ authStatus.accessTokenValid ? "有效" : "不可用" }} · 刷新
                {{ authStatus.refreshTokenValid ? "有效" : "不可用" }}</el-descriptions-item
              >
              <el-descriptions-item v-if="authStatus.configHint || authStatus.lastErrorCode" label="诊断">{{
                authStatus.configHint || authStatus.lastErrorCode
              }}</el-descriptions-item>
            </el-descriptions>
            <el-steps
              v-if="testResult"
              simple
              class="mb-3"
              :active="
                testResult.ok
                  ? 4
                  : Math.max(0, ['CONFIG', 'TOKEN', 'BOOK', 'PROBE'].indexOf(testResult.stage || 'CONFIG'))
              "
              finish-status="success"
              process-status="error">
              <el-step title="配置" /><el-step title="鉴权" />
              <el-step title="账套诊断" :status="testResult.bookVerified === false ? 'error' : undefined" />
              <el-step title="商品探针" />
            </el-steps>
            <el-alert
              v-if="testResult"
              class="mb-4 max-w-4xl"
              :type="testResult.ok ? 'success' : 'error'"
              :closable="true"
              show-icon
              :title="
                testResult.ok
                  ? `连接测试通过（模式: ${testResult.adapterMode || '-'}，耗时: ${testResult.latencyMs}ms）`
                  : `连接测试失败（模式: ${testResult.adapterMode || '-'}，耗时: ${testResult.latencyMs}ms）`
              "
              :description="
                [testResult.tokenMode, testResult.stage, testResult.errorCode, testResult.message, testResult.hint]
                  .filter(Boolean)
                  .join(' · ')
              "
              @close="testResult = null" />

            <el-divider content-position="left">手动触发同步</el-divider>
            <div class="flex flex-wrap items-center gap-2 mb-4">
              <el-button
                type="primary"
                plain
                :loading="triggeringScope === 'MASTER'"
                :disabled="Boolean(triggeringScope)"
                @click="triggerSync('MASTER')">
                同步主数据
              </el-button>
              <el-button
                type="primary"
                plain
                :loading="triggeringScope === 'SALE_ORDER'"
                :disabled="Boolean(triggeringScope)"
                @click="triggerSync('SALE_ORDER')">
                同步销售订单
              </el-button>
              <el-button
                type="primary"
                plain
                :loading="triggeringScope === 'SALE_OUTBOUND'"
                :disabled="Boolean(triggeringScope)"
                @click="triggerSync('SALE_OUTBOUND')">
                执行出库回写
              </el-button>
              <el-button
                type="warning"
                plain
                :loading="triggeringScope === 'ALL'"
                :disabled="Boolean(triggeringScope)"
                @click="triggerSync('ALL', true)">
                全量同步
              </el-button>
            </div>

            <el-card v-if="triggerResult" shadow="never" class="mb-4 max-w-4xl">
              <template #header>
                <div class="flex items-center justify-between text-sm">
                  <span>
                    最近一次手动同步结果：{{ getSyncTypeLabel(triggerResult.scope) }}
                    <el-tag v-if="triggerResult.fullSync" size="small" type="warning" class="ml-2">全量</el-tag>
                  </span>
                  <span class="text-[var(--el-text-color-secondary)]">{{ triggerResult.executedAt }}</span>
                </div>
              </template>
              <el-table v-if="triggerResult.items.length > 0" :data="triggerResult.items" border size="small">
                <el-table-column label="同步域" min-width="180">
                  <template #default="{ row }">{{ getSyncTypeLabel(row.domain) }}</template>
                </el-table-column>
                <el-table-column prop="synced" label="成功数" width="110" align="center">
                  <template #default="{ row }">
                    <el-tag size="small" type="success" effect="plain">{{ row.synced }}</el-tag>
                  </template>
                </el-table-column>
                <el-table-column prop="skipped" label="跳过数" width="110" align="center">
                  <template #default="{ row }">
                    <el-tag size="small" type="info" effect="plain">{{ row.skipped }}</el-tag>
                  </template>
                </el-table-column>
                <el-table-column prop="verifyRequired" label="待核对" width="100" align="center" />
                <el-table-column prop="failed" label="失败数" width="110" align="center">
                  <template #default="{ row }">
                    <el-tag size="small" :type="row.failed > 0 ? 'danger' : 'info'" effect="plain">
                      {{ row.failed }}
                    </el-tag>
                  </template>
                </el-table-column>
              </el-table>
              <div v-else class="text-sm text-[var(--el-text-color-regular)] break-all">
                {{ triggerResult.rawText || "同步已执行" }}
              </div>
            </el-card>

            <el-descriptions
              v-if="
                lastSyncTimestamps.lastGoodsSyncAt ||
                lastSyncTimestamps.lastSupplierSyncAt ||
                lastSyncTimestamps.lastWarehouseSyncAt ||
                lastSyncTimestamps.lastCustomerSyncAt ||
                lastSyncTimestamps.lastOrderSyncAt ||
                lastSyncTimestamps.lastOutboundSyncAt
              "
              title="最近同步水位"
              :column="3"
              size="small"
              border
              class="max-w-4xl">
              <el-descriptions-item label="货品">{{ lastSyncTimestamps.lastGoodsSyncAt || "-" }}</el-descriptions-item>
              <el-descriptions-item label="供应商">
                {{ lastSyncTimestamps.lastSupplierSyncAt || "-" }}
              </el-descriptions-item>
              <el-descriptions-item label="仓库">
                {{ lastSyncTimestamps.lastWarehouseSyncAt || "-" }}
              </el-descriptions-item>
              <el-descriptions-item label="客户">
                {{ lastSyncTimestamps.lastCustomerSyncAt || "-" }}
              </el-descriptions-item>
              <el-descriptions-item label="销售订单">
                {{ lastSyncTimestamps.lastOrderSyncAt || "-" }}
              </el-descriptions-item>
              <el-descriptions-item label="出库回写">
                {{ lastSyncTimestamps.lastOutboundSyncAt || "-" }}
              </el-descriptions-item>
            </el-descriptions>
          </div>
        </el-tab-pane>

        <el-tab-pane label="字段映射" name="mapping">
          <div class="flex flex-wrap items-center justify-between gap-2 mb-3">
            <div class="flex items-center gap-2">
              <span class="text-sm">映射类型:</span>
              <el-select
                v-model="mappingTypeFilter"
                clearable
                placeholder="全部类型"
                size="small"
                style="width: 220px"
                @change="loadMappings">
                <el-option
                  v-for="item in MAPPING_TYPE_OPTIONS"
                  :key="item.value"
                  :label="item.label"
                  :value="item.value" />
              </el-select>
              <el-button size="small" plain type="primary" @click="loadMappings">查询</el-button>
            </div>
            <el-button size="small" type="primary" @click="openCreateMapping">新增映射</el-button>
          </div>

          <el-table v-loading="mappingLoading" :data="mappingList" border size="small" row-key="id">
            <el-table-column prop="mappingType" label="映射类型" min-width="170" show-overflow-tooltip>
              <template #default="{ row }">{{ getMappingTypeLabel(row.mappingType) }}</template>
            </el-table-column>
            <el-table-column prop="hycKey" label="好业财源值 (hycKey)" min-width="150" show-overflow-tooltip />
            <el-table-column prop="lansValue" label="LANS 目标值 (lansValue)" min-width="150" show-overflow-tooltip />
            <el-table-column prop="lansLabel" label="LANS 展示名称" min-width="140" show-overflow-tooltip>
              <template #default="{ row }">{{ row.lansLabel || "-" }}</template>
            </el-table-column>
            <el-table-column prop="isDefault" label="默认规则" width="90" align="center">
              <template #default="{ row }">
                <el-tag size="small" effect="plain" :type="row.isDefault ? 'success' : 'info'">
                  {{ row.isDefault ? "是" : "否" }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="enabled" label="启用状态" width="95" align="center">
              <template #default="{ row }">
                <el-switch :model-value="row.enabled" size="small" @change="val => toggleMappingEnabled(row, !!val)" />
              </template>
            </el-table-column>
            <el-table-column prop="remark" label="备注" min-width="160" show-overflow-tooltip>
              <template #default="{ row }">{{ row.remark || "-" }}</template>
            </el-table-column>
            <el-table-column label="操作" width="130" align="center" fixed="right">
              <template #default="{ row }">
                <el-button type="primary" link size="small" @click="openEditMapping(row)">编辑</el-button>
                <el-button type="danger" link size="small" @click="deleteMapping(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="同步日志与对账" name="logs">
          <div class="mb-4">
            <div class="flex flex-wrap items-center justify-between gap-2 mb-2">
              <span class="font-medium text-sm">跨系统对账核查</span>
              <el-button type="primary" size="small" :loading="reconcileLoading" @click="runReconcile">
                执行对账
              </el-button>
            </div>

            <div v-if="reconcileReport" class="space-y-3">
              <el-alert
                :type="reconcileReport.balanced ? 'success' : 'warning'"
                :closable="false"
                show-icon
                :title="reconcileReport.balanced ? '对账一致 (Balanced)' : '存在数据差异 (Unbalanced)'"
                :description="reconcileDescription" />

              <el-table :data="reconcileReport.entities" border size="small">
                <el-table-column prop="entityType" label="业务域" min-width="140">
                  <template #default="{ row }">{{ getSyncTypeLabel(row.entityType) }}</template>
                </el-table-column>
                <el-table-column prop="hycCount" label="好业财数量" width="105" align="center" />
                <el-table-column prop="lansCount" label="LANS 数量" width="105" align="center" />
                <el-table-column prop="matchedCount" label="已匹配数" width="100" align="center" />
                <el-table-column label="LANS 缺失" min-width="150" align="center">
                  <template #default="{ row }">
                    <el-tag
                      size="small"
                      effect="plain"
                      :type="getDiffCount(row.missingInLans) > 0 ? 'danger' : 'success'">
                      {{ getDiffCount(row.missingInLans) }}
                    </el-tag>
                    <div
                      v-if="getDiffItems(row.missingInLans).length > 0"
                      class="text-xs text-red-500 mt-1 break-all text-left">
                      {{ getDiffItems(row.missingInLans).join("、") }}
                    </div>
                  </template>
                </el-table-column>
                <el-table-column label="LANS 多出" min-width="150" align="center">
                  <template #default="{ row }">
                    <el-tag size="small" effect="plain" :type="getDiffCount(row.extraInLans) > 0 ? 'warning' : 'info'">
                      {{ getDiffCount(row.extraInLans) }}
                    </el-tag>
                    <div
                      v-if="getDiffItems(row.extraInLans).length > 0"
                      class="text-xs text-amber-600 mt-1 break-all text-left">
                      {{ getDiffItems(row.extraInLans).join("、") }}
                    </div>
                  </template>
                </el-table-column>
                <el-table-column label="字段差异" min-width="180" align="center">
                  <template #default="{ row }">
                    <el-tag
                      size="small"
                      effect="plain"
                      :type="getDiffCount(row.fieldMismatches) > 0 ? 'danger' : 'success'">
                      {{ getDiffCount(row.fieldMismatches) }}
                    </el-tag>
                    <div
                      v-if="getDiffItems(row.fieldMismatches).length > 0"
                      class="text-xs text-red-500 mt-1 break-all text-left">
                      {{ getDiffItems(row.fieldMismatches).join("；") }}
                    </div>
                  </template>
                </el-table-column>
              </el-table>

              <el-descriptions
                v-if="reconcileReport.outboundWriteback"
                title="销售出库回写对账汇总"
                :column="3"
                size="small"
                border>
                <el-descriptions-item label="同步订单出库总数">
                  {{ reconcileReport.outboundWriteback.totalSyncOutbounds }}
                </el-descriptions-item>
                <el-descriptions-item label="已回写数量">
                  {{ reconcileReport.outboundWriteback.writtenBackCount }}
                </el-descriptions-item>
                <el-descriptions-item label="待核对">
                  <el-button
                    v-for="code in reconcileReport.outboundWriteback.verifyRequiredCodes"
                    :key="code"
                    link
                    type="primary"
                    @click="verifyOutbound(code)"
                    >{{ code }} 查询核对</el-button
                  >
                </el-descriptions-item>
                <el-descriptions-item label="待回写/失败单号">
                  <template v-if="reconcileReport.outboundWriteback.pendingOrFailedCodes.length > 0">
                    <el-tag
                      v-for="code in reconcileReport.outboundWriteback.pendingOrFailedCodes"
                      :key="code"
                      size="small"
                      type="danger"
                      effect="plain"
                      class="mr-1 mb-1">
                      {{ code }}
                    </el-tag>
                  </template>
                  <span v-else>无</span>
                </el-descriptions-item>
              </el-descriptions>
            </div>
          </div>

          <el-divider content-position="left">同步执行日志</el-divider>

          <el-form :model="logFilter" inline class="mb-3" @submit.prevent="loadLogs(true)">
            <el-form-item label="同步类型">
              <el-select v-model="logFilter.syncType" clearable placeholder="全部" size="small" style="width: 170px">
                <el-option
                  v-for="item in SYNC_TYPE_OPTIONS"
                  :key="item.value"
                  :label="item.label"
                  :value="item.value" />
              </el-select>
            </el-form-item>
            <el-form-item label="状态">
              <el-select v-model="logFilter.status" clearable placeholder="全部" size="small" style="width: 140px">
                <el-option
                  v-for="item in LOG_STATUS_OPTIONS"
                  :key="item.value"
                  :label="item.label"
                  :value="item.value" />
              </el-select>
            </el-form-item>
            <el-form-item label="业务编码">
              <el-input
                v-model="logFilter.bizKey"
                placeholder="输入单号/编码"
                clearable
                size="small"
                style="width: 180px" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" native-type="submit" size="small" plain>查询</el-button>
              <el-button size="small" plain @click="resetLogFilter">重置</el-button>
            </el-form-item>
          </el-form>

          <el-table v-loading="logLoading" :data="logList" border size="small" row-key="id">
            <el-table-column prop="createTime" label="执行时间" width="165" align="center" />
            <el-table-column prop="syncType" label="同步类型" min-width="140" show-overflow-tooltip>
              <template #default="{ row }">{{ getSyncTypeLabel(row.syncType) }}</template>
            </el-table-column>
            <el-table-column prop="direction" label="方向" width="130" align="center">
              <template #default="{ row }">{{ getDirectionLabel(row.direction) }}</template>
            </el-table-column>
            <el-table-column prop="bizKey" label="业务主键" min-width="150" show-overflow-tooltip>
              <template #default="{ row }">{{ row.bizKey || "-" }}</template>
            </el-table-column>
            <el-table-column prop="status" label="状态" width="90" align="center">
              <template #default="{ row }">
                <el-tag size="small" effect="plain" :type="getLogStatusMeta(row.status).tagType">
                  {{ getLogStatusMeta(row.status).label }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="retryCount" label="重试次数" width="85" align="center" />
            <el-table-column prop="durationMs" label="耗时 (ms)" width="95" align="center" />
            <el-table-column prop="errorMessage" label="错误信息" min-width="220" show-overflow-tooltip>
              <template #default="{ row }">{{ row.errorMessage || "-" }}</template>
            </el-table-column>
            <el-table-column label="操作" width="90" align="center" fixed="right">
              <template #default="{ row }">
                <el-button
                  v-if="row.status === 'VERIFY_REQUIRED'"
                  link
                  type="primary"
                  @click="verifyOutbound(row.bizKey)">
                  查询核对
                </el-button>
                <el-button
                  v-else-if="row.status === 'FAILED' && row.bizKey"
                  type="primary"
                  link
                  size="small"
                  :loading="retryingLogId === row.id"
                  @click="retrySyncLog(row)">
                  重推
                </el-button>
                <span v-else>-</span>
              </template>
            </el-table-column>
          </el-table>

          <div class="flex justify-end mt-3">
            <el-pagination
              v-model:current-page="logPagination.currentPage"
              v-model:page-size="logPagination.pageSize"
              :page-sizes="logPagination.pageSizes"
              :total="logPagination.total"
              small
              background
              layout="total, sizes, prev, pager, next"
              @size-change="onLogSizeChange"
              @current-change="onLogCurrentChange" />
          </div>
        </el-tab-pane>
      </el-tabs>
    </el-card>

    <el-dialog
      v-model="mappingDialogVisible"
      :title="mappingDialogMode === 'create' ? '新增字段映射' : '编辑字段映射'"
      width="520px"
      :close-on-click-modal="false"
      destroy-on-close>
      <el-form ref="mappingFormRef" :model="mappingForm" :rules="mappingRules" label-width="120px">
        <el-form-item label="映射类型" prop="mappingType">
          <el-select v-model="mappingForm.mappingType" class="w-full">
            <el-option v-for="item in MAPPING_TYPE_OPTIONS" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="好业财源值" prop="hycKey">
          <el-input v-model="mappingForm.hycKey" placeholder="例如: 销售 / 成品仓 / AUDITED" clearable />
        </el-form-item>
        <el-form-item label="LANS 目标值" prop="lansValue">
          <el-input v-model="mappingForm.lansValue" :placeholder="lansValuePlaceholder" clearable />
        </el-form-item>
        <el-form-item label="LANS 展示名称" prop="lansLabel">
          <el-input v-model="mappingForm.lansLabel" placeholder="可选，便于人工核对" clearable />
        </el-form-item>
        <el-form-item label="默认规则" prop="isDefault">
          <el-switch v-model="mappingForm.isDefault" />
        </el-form-item>
        <el-form-item label="启用状态" prop="enabled">
          <el-switch v-model="mappingForm.enabled" />
        </el-form-item>
        <el-form-item label="备注" prop="remark">
          <el-input v-model="mappingForm.remark" type="textarea" :rows="2" placeholder="可选备注" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="mappingDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="mappingSaving" @click="submitMapping(mappingFormRef)">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped lang="scss">
:deep(.el-divider__text) {
  font-weight: 500;
}
</style>
