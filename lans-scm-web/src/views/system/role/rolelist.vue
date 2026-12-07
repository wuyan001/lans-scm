<script setup lang="ts">
import { computed, ref, watch } from "vue";
import { useRole } from "./utils/hook";
import { PureTableBar } from "@/components/RePureTableBar";
import { useRenderIcon } from "@/components/ReIcon/src/hooks";
import Password from "@iconify-icons/ri/lock-password-line";

import Delete from "@iconify-icons/ep/delete";
import EditPen from "@iconify-icons/ep/edit-pen";
import Search from "@iconify-icons/ep/search";
import Refresh from "@iconify-icons/ep/refresh";
import AddFill from "@iconify-icons/ri/add-circle-line";
import Edit from "@iconify-icons/ep/edit";
import More from "@iconify-icons/ep/more-filled";
import Role from "@iconify-icons/ri/admin-line";
import { DeptType } from "@/utils/Common";

const formRef = ref();
const {
  loading,
  columns,
  dataList,
  pagination,
  updateRow,
  single,
  multiple,
  buttonClass,
  delByIds,
  onSearch,
  openAuthFormDialog,
  openDialog,
  list_data,
  list_roleCate,
  handleDelete,
  handleSizeChange,
  handleCurrentChange,
  handleSelectionChange
} = useRole();

const currCateId = ref(0);
const currDeptType = ref(9999);
const changeCate = val => {
  if (currCateId.value == 0) {
    if (currDeptType.value == 9999) {
      list_data.value = dataList.value;
    } else {
      list_data.value = dataList.value.filter(item => item.deptTypes && item.deptTypes.includes(currDeptType.value));
    }
  } else {
    //做过滤
    let filter_cate = dataList.value.filter(item => item.cateId == currCateId.value);
    if (currDeptType.value == 9999) {
      list_data.value = filter_cate;
    } else {
      sdfsdf;
      list_data.value = filter_cate.filter(item => item.deptTypes && item.deptTypes.includes(currDeptType.value));
    }
  }
};
const list_role_dept = [
  {
    deptTypeId: 9999,
    name: "全部"
  },
  {
    deptTypeId: DeptType.QY,
    name: "企业"
  },
  {
    deptTypeId: DeptType.PSZX,
    name: "配送中心"
  },
  {
    deptTypeId: DeptType.MD,
    name: "门店"
  },
  {
    deptTypeId: DeptType.DK,
    name: "档口"
  },
  {
    deptTypeId: DeptType.CK,
    name: "仓库"
  }
];
</script>

<template>
  <div>
    <div class="main">
      <PureTableBar title="用户角色列表" :columns="columns" @refresh="onSearch">
        <template #buttons>
          <el-select
            style="width: 200px; margin-right: 8px"
            @change="changeCate"
            v-model="currDeptType"
            placeholder="请选择">
            <el-option
              v-for="item in list_role_dept"
              :key="item.deptTypeId"
              :label="item.name"
              :value="item.deptTypeId" />
          </el-select>

          <el-select
            style="width: 200px; margin-right: 8px"
            @change="changeCate"
            v-model="currCateId"
            placeholder="请选择">
            <el-option v-for="item in list_roleCate" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>

          <el-button type="primary" :icon="useRenderIcon(AddFill)" @click="openDialog('新增')"> 新增 </el-button>

          <el-button type="warning" :icon="useRenderIcon(Edit)" :disabled="single" @click="updateRow"> 修改 </el-button>

          <el-button type="danger" :icon="useRenderIcon(Delete)" :disabled="multiple" @click="delByIds">
            删除
          </el-button>
        </template>
        <template v-slot="{ size, dynamicColumns }">
          <pure-table
            :border="true"
            align-whole="center"
            showOverflowTooltip
            table-layout="auto"
            :loading="loading"
            :size="size"
            adaptive
            :data="list_data"
            :columns="dynamicColumns"
            :pagination="pagination"
            :paginationSmall="size === 'small' ? true : false"
            :header-cell-style="{
              background: 'var(--el-table-row-hover-bg-color)',
              color: 'var(--el-text-color-primary)'
            }"
            @selection-change="handleSelectionChange"
            @page-size-change="handleSizeChange"
            @page-current-change="handleCurrentChange">
            <template #operation="{ row }">
              <el-button
                class="reset-margin"
                link
                type="primary"
                :size="size"
                :icon="useRenderIcon(EditPen)"
                @click="openDialog('编辑', row)">
                修改
              </el-button>

              <el-popconfirm :title="`是否确认删除ID为${row.id}的这条数据`" @confirm="handleDelete(row)">
                <template #reference>
                  <el-button class="reset-margin" link type="primary" :size="size" :icon="useRenderIcon(Delete)">
                    删除
                  </el-button>
                </template>
              </el-popconfirm>
              <el-dropdown>
                <el-button class="ml-3 mt-[2px]" link type="primary" :size="size" :icon="useRenderIcon(More)" />
                <template #dropdown>
                  <el-dropdown-menu>
                    <el-dropdown-item>
                      <el-button
                        :class="buttonClass"
                        link
                        type="primary"
                        :size="size"
                        :icon="useRenderIcon(Password)"
                        :disabled="true">
                        申请修改
                      </el-button>
                    </el-dropdown-item>
                    <el-dropdown-item>
                      <el-button
                        :class="buttonClass"
                        link
                        type="primary"
                        :size="size"
                        :icon="useRenderIcon(Role)"
                        @click="openAuthFormDialog('授权', row)">
                        分配权限
                      </el-button>
                    </el-dropdown-item>
                  </el-dropdown-menu>
                </template>
              </el-dropdown>
            </template>
          </pure-table>
        </template>
      </PureTableBar>
    </div>
  </div>
</template>

<style scoped lang="scss">
:deep(.el-dropdown-menu__item i) {
  margin: 0;
}

.search-form {
  :deep(.el-form-item) {
    margin-bottom: 12px;
  }
}
</style>
