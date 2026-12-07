<script setup lang="ts">
import { inject, reactive, ref } from "vue";
import { useHookds } from "../hooks/computedhooks";
import { message } from "@/utils/message";
import { ElMessageBox, FormRules } from "element-plus";
import PureTable from "@pureadmin/table";

const { taskinfo, list_ly_count } = inject<any>("sharedata");
const { columns, list_data, loading, onSearch, showlevel, changelevel } = useHookds(taskinfo, list_ly_count);
const dialogFormVisible = ref(false);
const dialogFormVisible2 = ref(false);
const dialogFormVisible3 = ref(false);
const clickRow = ref<any>({});
const cellClick = (row, column, cell, event) => {
  // console.log(row);
  if (column.property == "lyCount") {
    //1.顶部的任务不允许领用
    if (!row.pid) {
      message("独立任务不允许领用", { type: "warning" });
      return;
    }

    if (!row.hasNodes) {
      //物料的话,不允许进行领用
      message("物料不能进行领用", { type: "warning" });
      return;
    }
    // if (row.inventoryCount > 0) {
    if (row.inventoryCanUseCount > 0) {
      //需要的可用量大于0才可以进行领用
      clickRow.value = { ...row };
      //计算允许的最大领用量
      // clickRow.value.maxZyCount = clickRow.value.inventoryCount - clickRow.value.historyZyCount;
      clickRow.value.maxZyCount = Math.max(0, clickRow.value.inventoryCount - clickRow.value.inventoryZyCount);
      //判断是否允许领用
      clickRow.value.canLy = clickRow.value.requireCount > 0;
      dialogFormVisible.value = true;
    } else {
      message("库存可用量为0,不能进行领用", { type: "warning" });
    }
  } else if (column.property == "inventoryCount") {
    clickRow.value = { ...row };
    //计算允许的最大领用量
    clickRow.value.maxZyCount = Math.max(0, clickRow.value.inventoryCount - clickRow.value.inventoryZyCount);
    dialogFormVisible2.value = true;
  } else if (column.property == "taskCount") {
    if (!row.hasNodes) {
      clickRow.value = { ...row };
      dialogFormVisible3.value = true;
    }
  }

  // console.log(row, column, cell, event);
};
const ref_ly_form = ref();
const validateLyCount = (rule, value, callback) => {
  if (value === undefined || value === null) {
    callback(new Error("请输入数值"));
  } else if (value < 0) {
    callback(new Error("数值必须大于等于0"));
  } else if (value > clickRow.value.maxZyCount) {
    callback(
      // new Error("数值必须小于仓库数量 < " + (clickRow.value.inventoryCount - clickRow.value.historyZyCount) + " >")
      new Error("数值必须小于等于 < " + clickRow.value.maxZyCount + " >")
    );
  } else {
    callback(); // 校验通过
  }
};
const formRules = reactive<FormRules>({
  lyCount: [
    { required: true, message: "数值不能为空", trigger: "blur" },
    { validator: validateLyCount } // 自定义校验
  ]
});

const onSureLyCount = () => {
  ref_ly_form.value.validate(valid => {
    if (valid) {
      let item = list_ly_count.value.find(item => item.goodsId == clickRow.value.goodsId);
      //1.先判断领用量
      if (clickRow.value.lyCount == 0) {
        //a.先判断已保存
        if (item == null) {
          //没有保存---不用做处理
          message("请输入领用量", { type: "warning" });
          return;
        } else {
          //进行移除
          let index = list_ly_count.value.indexOf(item);
          list_ly_count.value.splice(index, 1);
        }
      } else if (clickRow.value.lyCount > 0) {
        if (item == null) {
          //没有保存---进行保存
          list_ly_count.value.push({
            goodsId: clickRow.value.goodsId,
            lyCount: clickRow.value.lyCount
          });
        } else {
          //已保存进行修改
          item.lyCount = clickRow.value.lyCount;
        }
      } else {
        message("请输入合法的领用量", { type: "warning" });
      }

      dialogFormVisible.value = false;

      // if (item == null) {
      //   list_ly_count.value.push({
      //     goodsId: clickRow.value.goodsId,
      //     lyCount: clickRow.value.lyCount
      //   });
      // } else {
      //   if (item.lyCount == 0) {
      //     //进行移除
      //     let index = list_ly_count.value.indexOf(item);
      //     list_ly_count.value.splice(index, 1);
      //   } else {
      //     //进行修改
      //     item.lyCount = clickRow.value.lyCount;
      //   }
      // }
      onSearch();
    }
  });
};
const restMrp = () => {
  ElMessageBox.confirm("重新计算mrp,领用列表会重置,请确认!", "提示", {
    confirmButtonText: "确定",
    type: "warning",
    cancelButtonText: "取消"
  }).then(() => {
    list_ly_count.value = [];
    onSearch();
  });
};
const rowClassName = ({ row }) => {
  if (row.requireCount == 0) {
    return "rowclass";
  } else {
    return "";
  }
};
</script>

<template>
  <div>
    <div>
      <span class="border-l-4 border-l-blue-400" />
      <span class="ml-2">运算过程</span>
      <el-button class="ml-2" type="primary" @click="restMrp">初始计算</el-button>
      <div class="ml-8 inline-block">
        <span class="mr-2">层级显示:</span>
        <el-switch
          v-model="showlevel"
          inline-prompt
          active-text="&ensp;&ensp;开&ensp;&ensp;"
          inactive-text="&ensp;&ensp;关&ensp;&ensp;"
          @change="changelevel" />
      </div>
    </div>
    <div class="mt-2">
      <pure-table
        ref="tableRef"
        :data="list_data"
        :columns="columns"
        adaptive
        default-expand-all
        :border="true"
        align-whole="center"
        :row-class-name="rowClassName"
        size="small"
        :loading="loading"
        row-key="id"
        :header-cell-style="{
          background: 'var(--el-fill-color-light)',
          color: 'var(--el-text-color-primary)'
        }"
        @cell-dblclick="cellClick" />
    </div>

    <el-dialog v-model="dialogFormVisible" :draggable="true" :title="clickRow.goodsName" width="500">
      <el-form ref="ref_ly_form" :model="clickRow" :rules="formRules" :validate-on-rule-change="false">
        <div class="flex justify-between mx-4 mb-2">
          <span>库存量:{{ clickRow.inventoryCount }}</span>
          <span>占用量:{{ clickRow.inventoryZyCount }}</span>
          <span>需求量:{{ clickRow.requireCount }}</span>
          <!--          <span>任务量:{{ clickRow.taskCount }}</span>-->
          <span>单位:{{ clickRow.unit }}</span>
        </div>
        <el-form-item label="计划领用量" prop="lyCount">
          <el-input-number
            v-model="clickRow.lyCount"
            :disabled="!clickRow.canLy"
            controls-position="right"
            size="small"
            autocomplete="off" />
          <span class="ml-2 text-[12px] text-gray-500">
            <!--            ( 最大领用量:&ensp;{{ clickRow.inventoryCount - clickRow.historyZyCount }} )-->
            ( 最大领用量:&ensp;{{ clickRow.maxZyCount }} )
          </span>
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="dialogFormVisible = false">取消</el-button>
          <el-button type="primary" :disabled="!clickRow.canLy" @click="onSureLyCount">确认</el-button>
        </div>
      </template>
    </el-dialog>

    <el-dialog v-model="dialogFormVisible2" :draggable="true" :title="clickRow.goodsName" width="500">
      <div>
        <el-row>
          <el-col :span="8">
            <span>库存量:{{ clickRow.inventoryCount }}</span>
          </el-col>
          <el-col :span="8">
            <span>占用量:{{ clickRow.inventoryZyCount }}</span>
          </el-col>
          <!--          <el-col :span="8">-->
          <!--            <span>需求量:{{ clickRow.requireCount }}</span>-->
          <!--          </el-col>-->
          <el-col :span="8">
            <span>单位:{{ clickRow.unit }}</span>
          </el-col>
        </el-row>
        <el-row style="margin-top: 12px">
          <el-col v-if="clickRow.hasNodes" :span="8">
            <span>可领用量:{{ clickRow.maxZyCount }}</span>
          </el-col>
        </el-row>
      </div>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="dialogFormVisible2 = false">取消</el-button>
          <el-button type="primary" @click="dialogFormVisible2 = false">确定</el-button>
        </div>
      </template>
    </el-dialog>

    <el-dialog v-model="dialogFormVisible3" :draggable="true" :title="clickRow.goodsName" width="500">
      <div>
        <el-row>
          <el-col :span="8">
            <span>需求量:{{ clickRow.requireCount }}</span>
          </el-col>
          <el-col :span="8">
            <span>库存量:{{ clickRow.inventoryCount }}</span>
          </el-col>

          <el-col :span="8">
            <span>单位:{{ clickRow.unit }}</span>
          </el-col>
        </el-row>
        <el-row style="margin-top: 12px">
          <el-col :span="8">
            <span>计划采购数量:{{ clickRow.purchaseCount }}</span>
          </el-col>
          <el-col :span="8">
            <span>采购在途量:{{ clickRow.purchaseInTransitCount }}</span>
          </el-col>
          <el-col :span="8">
            <span>在途占用量:{{ clickRow.purchaseInTransitZyCount }}</span>
          </el-col>
        </el-row>
      </div>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="dialogFormVisible3 = false">取消</el-button>
          <el-button type="primary" @click="dialogFormVisible3 = false">确定</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped lang="scss">
/* 修改该行所有单元格的文字颜色 */
:deep(.el-table .rowclass .el-table__cell) {
  color: #9ca3af !important;
}
</style>
