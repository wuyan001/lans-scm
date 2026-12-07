<script setup>
import { ref, nextTick, computed, onMounted } from "vue";
import { ElMessageBox, ElMessage } from "element-plus";
import { getList, http_get, http_get_array, http_post } from "@/api/system";
import { message } from "@/utils/message";
import { handleTree } from "@/utils/tree";

const specs = ref([
  // {
  //   label: "颜色",
  //   isEditingLabel: false,
  //   values: [
  //     { text: "红色", isEditing: false },
  //     { text: "蓝色", isEditing: false },
  //     { text: "绿色", isEditing: false }
  //   ],
  //   newValue: ""
  // },
  // {
  //   label: "尺寸",
  //   isEditingLabel: false,
  //   values: [
  //     { text: "S", isEditing: false },
  //     { text: "M", isEditing: false },
  //     { text: "L", isEditing: false }
  //   ],
  //   newValue: ""
  // }
]);
onMounted(() => {
  onSearch();
});
const onSearch = async () => {
  const { data } = await http_get_array("/optionSet/list");
  specs.value = data;
};
const newSpecLabel = ref("");
const searchKeyword = ref("");
const labelInputs = ref([]);
const valueInputs = ref([]);

// 标签操作
const enableLabelEdit = index => {
  const spec = filteredSpecs.value[index];
  const originalIndex = spec.originalIndex ?? index;
  specs.value[originalIndex].isEditingLabel = true;
  nextTick(() => {
    labelInputs.value[index]?.focus();
  });
};

const saveLabelEdit = index => {
  const spec = filteredSpecs.value[index];
  const originalIndex = spec.originalIndex ?? index;
  const originalSpec = specs.value[originalIndex];
  if (!originalSpec.label.trim()) {
    ElMessage.warning("标签不能为空！");
    return;
  }
  //进行保存
  http_post("/optionSet/saveOrUpdateOptionSet", originalSpec)
    .then(res => {
      if (res.code == 200) {
        ElMessage.success("标签更新成功");
      } else {
        ElMessage.error("标签更新失败");
      }
    })
    .finally(() => {
      originalSpec.isEditingLabel = false;
    });
};

const deleteSpec = async index => {
  const spec = filteredSpecs.value[index];
  const originalIndex = spec.originalIndex ?? index;
  try {
    let currentSpec = specs.value[originalIndex];
    await ElMessageBox.confirm(`确定删除标签 "${currentSpec.label}" 及其所有值吗？`, "删除确认", {
      confirmButtonText: "确定",
      cancelButtonText: "取消",
      type: "warning"
    });
    http_get("/optionSet/deleteOptionSet", { id: currentSpec.id }).then(res => {
      if (res.code == 200) {
        ElMessage.success("删除成功");
        specs.value.splice(originalIndex, 1);
      } else {
        ElMessage.error("删除失败");
      }
    });
  } catch {
    // 用户取消删除，不做任何操作
  }
};

const addSpec = () => {
  const label = newSpecLabel.value.trim();
  if (!label) {
    ElMessage.warning("请输入标签名称！");
    return;
  }

  const obj = {
    label,
    isEditingLabel: false,
    values: [],
    newValue: ""
  };
  http_post("/optionSet/saveOrUpdateOptionSet", obj).then(res => {
    if (res.code == 200) {
      ElMessage.success("标签添加成功");
      obj.id = res.data;
      specs.value.unshift(obj);
      newSpecLabel.value = "";
    } else {
      ElMessage.error("添加失败");
    }
  });
};

// 搜索功能
const clearSearch = () => {
  searchKeyword.value = "";
};

// 过滤标签列表
const filteredSpecs = computed(() => {
  if (!searchKeyword.value.trim()) {
    return specs.value.map((spec, index) => ({
      ...spec,
      originalIndex: index,
      // 保持原始值的引用
      values: spec.values.map((v, vi) => ({ ...v, originalValueIndex: vi }))
    }));
  }

  const keyword = searchKeyword.value.trim().toLowerCase();

  return specs.value
    .map((spec, originalIndex) => {
      // 检查标签名称是否匹配
      const labelMatch = spec.label.toLowerCase().includes(keyword);

      // 检查值是否匹配
      const matchedValues = spec.values
        .map((value, vi) => ({ value, index: vi }))
        .filter(({ value }) => value.text.toLowerCase().includes(keyword))
        .map(({ value, index }) => ({ ...value, originalValueIndex: index }));

      // 如果标签名称匹配，返回所有值；如果只有值匹配，返回匹配的值
      if (labelMatch) {
        return {
          ...spec,
          values: spec.values.map((v, vi) => ({ ...v, originalValueIndex: vi })),
          originalIndex
        };
      } else if (matchedValues.length > 0) {
        return {
          ...spec,
          values: matchedValues,
          originalIndex
        };
      }
      return null;
    })
    .filter(spec => spec !== null);
});

// 值操作
const enableValueEdit = (itemIndex, valueIndex) => {
  const spec = filteredSpecs.value[itemIndex];
  const originalIndex = spec.originalIndex ?? itemIndex;
  const value = spec.values[valueIndex];
  const originalSpec = specs.value[originalIndex];

  // 使用保存的原始值索引
  const originalValueIndex = value.originalValueIndex ?? valueIndex;

  if (originalSpec.values[originalValueIndex]) {
    originalSpec.values[originalValueIndex].isEditing = true;
    nextTick(() => {
      valueInputs.value[itemIndex]?.[valueIndex]?.focus();
    });
  }
};

const saveValueEdit = (itemIndex, valueIndex) => {
  const spec = filteredSpecs.value[itemIndex];
  const originalIndex = spec.originalIndex ?? itemIndex;
  const value = spec.values[valueIndex];
  const originalSpec = specs.value[originalIndex];

  // 使用保存的原始值索引
  const originalValueIndex = value.originalValueIndex ?? valueIndex;

  if (originalSpec.values[originalValueIndex]) {
    const originalValue = originalSpec.values[originalValueIndex];
    if (!originalValue.text.trim()) {
      ElMessage.warning("值不能为空！");
      return;
    }

    http_post("/optionSet/saveOrUpdateOptionValue", originalValue)
      .then(res => {
        if (res.code == 200) {
          ElMessage.success("值修改成功");
        } else {
          ElMessage.error("值修改失败");
        }
      })
      .finally(() => {
        originalValue.isEditing = false;
      });
  }
};

const deleteValue = async (itemIndex, valueIndex) => {
  const spec = filteredSpecs.value[itemIndex];
  const originalIndex = spec.originalIndex ?? itemIndex;
  const value = spec.values[valueIndex];
  const originalSpec = specs.value[originalIndex];

  // 使用保存的原始值索引
  const originalValueIndex = value.originalValueIndex ?? valueIndex;

  if (originalSpec.values[originalValueIndex]) {
    const obj = originalSpec.values[originalValueIndex];
    try {
      let currentSpec = specs.value[originalIndex];
      await ElMessageBox.confirm(`确定删除值 "${obj.text}" 吗？`, "删除确认", {
        confirmButtonText: "确定",
        cancelButtonText: "取消",
        type: "warning"
      });
      http_get("/optionSet/deleteOptionValue", { id: obj.id }).then(res => {
        if (res.code == 200) {
          ElMessage.success("删除成功");
          originalSpec.values.splice(originalValueIndex, 1);
        } else {
          ElMessage.error("删除失败");
        }
      });
    } catch {
      // 用户取消删除，不做任何操作
    }
  }
};

const addValue = itemIndex => {
  const spec = filteredSpecs.value[itemIndex];
  const originalIndex = spec.originalIndex ?? itemIndex;
  const newValue = specs.value[originalIndex].newValue.trim();
  if (!newValue) {
    ElMessage.warning("请输入有效值！");
    return;
  }
  let obj = { text: newValue, isEditing: false, pid: spec.id };
  http_post("/optionSet/saveOrUpdateOptionValue", obj).then(res => {
    if (res.code == 200) {
      ElMessage.success("值添加成功");
      obj.id = res.data;
      specs.value[originalIndex].values.push(obj);
      specs.value[originalIndex].newValue = "";
    } else {
      ElMessage.error("添加失败");
    }
  });
  // specs.value[originalIndex].values.push();
  // specs.value[originalIndex].newValue = "";
  // ElMessage.success("值添加成功");
};
const dialogTableVisible = ref(false);
const currSpec = ref({});
const listdata_tree_goodsTypes = ref([]);
const list_goodsType_origin = ref([]);
const openCategoryDialog = spec => {
  currSpec.value = spec;
  if (listdata_tree_goodsTypes.value.length === 0) {
    //1.获取类别
    getList("/goodsType/list").then(res => {
      if (res.code == 200) {
        list_goodsType_origin.value = res.data;
        const newGoodstypeData = handleTree(res.data);
        listdata_tree_goodsTypes.value = formatHigherDeptOptions(newGoodstypeData);
        dialogTableVisible.value = true;
      } else {
        message(res.msg, { type: "error" });
      }
    });
  } else {
    dialogTableVisible.value = true;
  }
};
const sureGoodsType = () => {
  // console.log(currSpec.value);
  //专门绑定类别
  http_get("/optionSet/bindGoodsType", {
    setId: currSpec.value.id,
    // goodsTypeId: currSpec.value.goodsTypeId
    goodsTypeIds: currSpec.value.list_goodsTypeIds.join(",") || ""
  }).then(res => {
    if (res.code == 200) {
      dialogTableVisible.value;
      dialogTableVisible.value = false;
      message("绑定成功", { type: "success" });
      onSearch();
      // let select_type = list_goodsType_origin.value.find(item => item.id == currSpec.value.goodsTypeId);
      //
      // currSpec.value.goodsTypeName = select_type.name;
    } else {
      message(res.msg, { type: "error" });
    }
  });
};

function formatHigherDeptOptions(treeList) {
  // 根据返回数据的status字段值判断追加是否禁用disabled字段，返回处理后的树结构，用于上级部门级联选择器的展示（实际开发中也是如此，不可能前端需要的每个字段后端都会返回，这时需要前端自行根据后端返回的某些字段做逻辑处理）
  if (!treeList || !treeList.length) return;
  const newTreeList = [];
  for (let i = 0; i < treeList.length; i++) {
    treeList[i].disabled = treeList[i].status === 0 ? true : false;
    formatHigherDeptOptions(treeList[i].children);
    newTreeList.push(treeList[i]);
  }
  return newTreeList;
}
const changeGoodsType = val => {
  console.log(val);
};
</script>

<template>
  <div class="container">
    <!-- 标签管理（简化版，只保留添加功能） -->
    <div class="label-manager">
      <h3>
        <span class="title-icon">🏷️</span>
        标签管理
      </h3>
      <div class="search-label">
        <div class="search-icon">🔍</div>
        <input v-model="searchKeyword" placeholder="搜索标签或值..." class="search-input" />
        <button v-if="searchKeyword" class="clear-search-btn" @click="clearSearch">×</button>
      </div>
      <div class="add-label">
        <input v-model="newSpecLabel" placeholder="新增标签（如：颜色）" class="label-input" @keyup.enter="addSpec" />
        <button class="add-btn" @click="addSpec">
          <span class="btn-icon">+</span>
          添加
        </button>
      </div>
    </div>

    <!-- 值管理（整合标签编辑删除功能） -->
    <div class="value-manager-wrapper">
      <div class="value-manager">
        <h3>
          <span class="title-icon">📋</span>
          值管理
        </h3>
        <div v-if="filteredSpecs.length === 0" class="no-result">
          <div class="no-result-icon">🔍</div>
          <p>未找到匹配的标签</p>
        </div>
        <div v-for="(spec, index) in filteredSpecs" :key="index" class="spec-group">
          <div class="spec-header">
            <!--            @keyup.enter="saveLabelEdit(index)"-->
            <input
              v-if="spec.isEditingLabel"
              ref="labelInputs"
              v-model="specs[spec.originalIndex ?? index].label"
              class="label-edit-input"
              type="text"
              @blur="saveLabelEdit(index)"
              @keyup.enter="$event.target.blur()" />
            <span v-else class="spec-label" @click="enableLabelEdit(index)">
              {{ spec.label }}
            </span>
            <div class="mr-4 text-[16px] cursor-pointer select-none text-blue-700" @click="openCategoryDialog(spec)">
              <span>类别:</span>
              <span>{{ spec.goodsTypeNames || "无" }}</span>
            </div>
            <!--            <span class="mr-4 text-[16px] cursor-pointer select-none text-blue-700" @click="openCategoryDialog(spec)"-->
            <!--              >类别: xxxx</span-->
            <!--            >-->
            <button class="delete-spec-btn" title="删除标签" @click="deleteSpec(index)">
              <span class="delete-icon">🗑️</span>
            </button>
          </div>
          <div class="spec-values">
            <div v-for="(value, vIndex) in spec.values" :key="vIndex" class="value-item">
              <input
                v-if="value.isEditing"
                ref="valueInputs"
                v-model="specs[spec.originalIndex ?? index].values[value.originalValueIndex ?? vIndex].text"
                class="value-input"
                type="text"
                @blur="saveValueEdit(index, vIndex)"
                @keyup.enter="$event.target.blur()" />
              <span v-else class="value-text" @click="enableValueEdit(index, vIndex)">
                {{ value.text }}
              </span>
              <button class="delete-value-btn" title="删除值" @click="deleteValue(index, vIndex)">
                <span class="delete-icon-small">×</span>
              </button>
            </div>
            <div class="add-value">
              <input
                v-model="specs[spec.originalIndex ?? index].newValue"
                placeholder="新增值"
                class="value-input"
                @keyup.enter="addValue(index)" />
              <button class="add-btn" @click="addValue(index)">
                <span class="btn-icon">+</span>
                添加
              </button>
            </div>
          </div>
        </div>
      </div>
    </div>
    <!--    v-model="currSpec.goodsTypeIds"-->
    <el-dialog v-model="dialogTableVisible" title="采购类别" width="460">
      <div>
        <el-cascader
          v-model="currSpec.list_goodsTypeIds"
          class="w-full"
          collapse-tags-tooltip
          collapse-tags
          :options="listdata_tree_goodsTypes"
          :props="{
            value: 'id',
            label: 'name',
            multiple: true,
            emitPath: false
          }"
          clearable
          placeholder="请选择归属类别"
          @change="changeGoodsType">
          <template #default="{ node, data }">
            <span>{{ data.name }}</span>
            <span v-if="!node.isLeaf"> ({{ data.children.length }}) </span>
          </template>
        </el-cascader>
      </div>
      <template #footer>
        <div>
          <el-button @click="dialogTableVisible = false">取消</el-button>
          <el-button type="primary" @click="sureGoodsType"> 确定</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<style lang="scss" scoped>
.container {
  //margin: 0 auto;
  padding: 24px;
  background: linear-gradient(135deg, #f5f7fa 0%, #e8ecf1 100%);
  border-radius: 16px;
  box-shadow: 0 4px 24px rgba(0, 0, 0, 0.08);
  display: flex;
  flex-direction: column;
  height: 86vh;
  max-height: 100vh;
  box-sizing: border-box;
}

h3 {
  color: #1a237e;
  margin-bottom: 16px;
  font-size: 18px;
  font-weight: 600;
  display: flex;
  align-items: center;
  gap: 8px;

  .title-icon {
    font-size: 20px;
    filter: drop-shadow(0 2px 4px rgba(0, 0, 0, 0.1));
  }
}

/* 标签管理 - 简化版 */
.label-manager {
  background: linear-gradient(135deg, #ffffff 0%, #fafbfc 100%);
  padding: 20px;
  border-radius: 12px;
  margin-bottom: 16px;
  box-shadow:
    0 2px 12px rgba(0, 0, 0, 0.08),
    0 1px 3px rgba(0, 0, 0, 0.05);
  border: 1px solid rgba(255, 255, 255, 0.8);
  transition: all 0.3s ease;

  &:hover {
    box-shadow:
      0 4px 16px rgba(0, 0, 0, 0.12),
      0 2px 6px rgba(0, 0, 0, 0.08);
  }

  h3 {
    margin-bottom: 16px;
    font-size: 17px;
    color: #1a237e;
  }

  .search-label {
    position: relative;
    margin-bottom: 14px;
    display: flex;
    align-items: center;
    gap: 8px;

    .search-icon {
      position: absolute;
      left: 12px;
      font-size: 16px;
      z-index: 1;
      pointer-events: none;
      opacity: 0.7;
      filter: drop-shadow(0 1px 2px rgba(0, 0, 0, 0.1));
    }

    .search-input {
      flex: 1;
      max-width: 300px;
      padding: 6px 32px 6px 34px;
      border: 2px solid #e3e8ef;
      border-radius: 6px;
      font-size: 13px;
      background: linear-gradient(135deg, #ffffff 0%, #f8f9fa 100%);
      transition: all 0.3s ease;
      box-shadow: 0 1px 3px rgba(0, 0, 0, 0.05);

      &:focus {
        outline: none;
        border-color: #2196f3;
        background: #ffffff;
        box-shadow:
          0 2px 8px rgba(33, 150, 243, 0.2),
          0 0 0 3px rgba(33, 150, 243, 0.1);
        transform: translateY(-1px);
      }

      &::placeholder {
        color: #9e9e9e;
      }
    }

    .clear-search-btn {
      position: absolute;
      right: 8px;
      background: linear-gradient(135deg, #f5f5f5 0%, #eeeeee 100%);
      color: #666;
      border: none;
      border-radius: 50%;
      width: 18px;
      height: 18px;
      font-size: 14px;
      font-weight: bold;
      cursor: pointer;
      display: flex;
      align-items: center;
      justify-content: center;
      transition: all 0.3s ease;
      box-shadow: 0 1px 3px rgba(0, 0, 0, 0.1);

      &:hover {
        background: linear-gradient(135deg, #e0e0e0 0%, #d5d5d5 100%);
        color: #333;
        transform: scale(1.1);
        box-shadow: 0 2px 6px rgba(0, 0, 0, 0.15);
      }

      &:active {
        transform: scale(0.95);
      }
    }
  }

  .add-label {
    display: flex;
    gap: 10px;
    align-items: center;

    .label-input {
      flex: 1;
      max-width: 300px;
      padding: 6px 12px;
      border: 2px solid #e3e8ef;
      border-radius: 6px;
      font-size: 13px;
      background: linear-gradient(135deg, #ffffff 0%, #f8f9fa 100%);
      transition: all 0.3s ease;
      box-shadow: 0 1px 3px rgba(0, 0, 0, 0.05);

      &:focus {
        outline: none;
        border-color: #4caf50;
        background: #ffffff;
        box-shadow:
          0 2px 8px rgba(76, 175, 80, 0.2),
          0 0 0 3px rgba(76, 175, 80, 0.1);
        transform: translateY(-1px);
      }
    }
  }
}

/* 值管理 */
.value-manager-wrapper {
  flex: 1;
  overflow-y: auto;
  padding-right: 8px;
  margin-right: -8px;

  &::-webkit-scrollbar {
    width: 10px;
  }

  &::-webkit-scrollbar-track {
    background: linear-gradient(135deg, #f5f5f5 0%, #eeeeee 100%);
    border-radius: 10px;
    border: 1px solid rgba(0, 0, 0, 0.05);
  }

  &::-webkit-scrollbar-thumb {
    background: linear-gradient(135deg, #bdbdbd 0%, #9e9e9e 100%);
    border-radius: 10px;
    border: 2px solid transparent;
    background-clip: padding-box;
    transition: all 0.3s ease;

    &:hover {
      background: linear-gradient(135deg, #9e9e9e 0%, #757575 100%);
      background-clip: padding-box;
    }
  }
}

.value-manager {
  background: linear-gradient(135deg, #ffffff 0%, #fafbfc 100%);
  padding: 20px;
  border-radius: 12px;
  box-shadow:
    0 2px 12px rgba(0, 0, 0, 0.08),
    0 1px 3px rgba(0, 0, 0, 0.05);
  border: 1px solid rgba(255, 255, 255, 0.8);
  min-height: 100%;

  h3 {
    color: #1a237e;
  }

  .no-result {
    text-align: center;
    padding: 60px 20px;
    color: #9e9e9e;
    font-size: 15px;

    .no-result-icon {
      font-size: 48px;
      margin-bottom: 12px;
      opacity: 0.5;
    }

    p {
      margin: 0;
      font-weight: 500;
    }
  }
}

.spec-group {
  margin-bottom: 20px;
  padding: 18px;
  border-radius: 12px;
  background: linear-gradient(135deg, #ffffff 0%, #f8f9fa 100%);
  box-shadow:
    0 2px 8px rgba(0, 0, 0, 0.06),
    0 1px 2px rgba(0, 0, 0, 0.04);
  border: 1px solid rgba(0, 0, 0, 0.05);
  transition: all 0.3s ease;

  &:hover {
    box-shadow:
      0 4px 16px rgba(0, 0, 0, 0.1),
      0 2px 4px rgba(0, 0, 0, 0.06);
    transform: translateY(-2px);
  }

  .spec-header {
    display: flex;
    align-items: center;
    margin-bottom: 16px;
    padding-bottom: 12px;
    border-bottom: 2px solid #e8ecf1;

    .spec-label {
      font-weight: 600;
      color: #1a237e;
      cursor: pointer;
      flex-grow: 1;
      font-size: 16px;
      transition: color 0.2s ease;
      padding: 4px 8px;
      border-radius: 6px;

      &:hover {
        color: #303f9f;
        background: rgba(26, 35, 126, 0.05);
      }
    }

    .label-edit-input {
      flex-grow: 1;
      padding: 6px 10px;
      border: 2px solid #90caf9;
      border-radius: 6px;
      font-weight: 600;
      font-size: 15px;
      background: #ffffff;
      transition: all 0.3s ease;
      box-shadow: 0 1px 3px rgba(0, 0, 0, 0.1);

      &:focus {
        outline: none;
        border-color: #1976d2;
        box-shadow:
          0 2px 8px rgba(25, 118, 210, 0.2),
          0 0 0 3px rgba(25, 118, 210, 0.1);
      }
    }

    .delete-spec-btn {
      background: linear-gradient(135deg, #ffebee 0%, #ffcdd2 100%);
      color: #c62828;
      border: none;
      border-radius: 50%;
      width: 26px;
      height: 26px;
      font-size: 14px;
      cursor: pointer;
      transition: all 0.3s ease;
      display: flex;
      align-items: center;
      justify-content: center;
      box-shadow: 0 2px 4px rgba(198, 40, 40, 0.2);

      .delete-icon {
        font-size: 12px;
      }

      &:hover {
        background: linear-gradient(135deg, #ffcdd2 0%, #ef9a9a 100%);
        transform: scale(1.1) rotate(5deg);
        box-shadow: 0 4px 8px rgba(198, 40, 40, 0.3);
      }

      &:active {
        transform: scale(0.95);
      }
    }
  }
}

.spec-values {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;

  .value-item {
    display: flex;
    align-items: center;
    gap: 6px;
    background: linear-gradient(135deg, #e8f5e9 0%, #c8e6c9 100%);
    padding: 6px 12px;
    border-radius: 16px;
    transition: all 0.3s ease;
    box-shadow: 0 2px 4px rgba(46, 125, 50, 0.15);
    border: 1px solid rgba(46, 125, 50, 0.1);

    &:hover {
      background: linear-gradient(135deg, #c8e6c9 0%, #a5d6a7 100%);
      transform: translateY(-2px);
      box-shadow: 0 4px 8px rgba(46, 125, 50, 0.25);
    }

    .value-text {
      color: #1b5e20;
      cursor: pointer;
      font-weight: 500;
      font-size: 13px;
      transition: color 0.2s ease;
    }

    .value-input {
      padding: 4px 10px;
      border: 2px solid #a5d6a7;
      border-radius: 16px;
      font-size: 13px;
      max-width: 120px;
      background: #ffffff;
      transition: all 0.3s ease;
      font-weight: 500;

      &:focus {
        outline: none;
        border-color: #2e7d32;
        box-shadow: 0 2px 6px rgba(46, 125, 50, 0.3);
      }
    }

    .delete-value-btn {
      background: linear-gradient(135deg, #f3e5f5 0%, #e1bee7 100%);
      color: #7b1fa2;
      border: none;
      border-radius: 50%;
      width: 18px;
      height: 18px;
      font-size: 12px;
      font-weight: bold;
      cursor: pointer;
      opacity: 0;
      transition: all 0.3s ease;
      display: flex;
      align-items: center;
      justify-content: center;
      box-shadow: 0 1px 3px rgba(123, 31, 162, 0.2);

      .delete-icon-small {
        line-height: 1;
      }

      &:hover {
        background: linear-gradient(135deg, #e1bee7 0%, #ce93d8 100%);
        transform: scale(1.15);
        box-shadow: 0 2px 6px rgba(123, 31, 162, 0.3);
      }
    }

    &:hover .delete-value-btn {
      opacity: 1;
    }
  }

  .add-value {
    display: flex;
    gap: 10px;
    margin-top: 12px;
    width: 100%;

    .value-input {
      flex: 1;
      padding: 6px 12px;
      border: 2px solid #e3e8ef;
      border-radius: 6px;
      font-size: 13px;
      background: linear-gradient(135deg, #ffffff 0%, #f8f9fa 100%);
      transition: all 0.3s ease;
      box-shadow: 0 1px 3px rgba(0, 0, 0, 0.05);

      &:focus {
        outline: none;
        border-color: #4caf50;
        background: #ffffff;
        box-shadow:
          0 2px 8px rgba(76, 175, 80, 0.2),
          0 0 0 3px rgba(76, 175, 80, 0.1);
        transform: translateY(-1px);
      }
    }
  }
}

/* 通用按钮样式 */
.add-btn {
  background: linear-gradient(135deg, #4caf50 0%, #43a047 100%);
  color: white;
  border: none;
  border-radius: 6px;
  padding: 6px 14px;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.3s ease;
  white-space: nowrap;
  display: flex;
  align-items: center;
  gap: 4px;
  box-shadow: 0 2px 6px rgba(76, 175, 80, 0.3);

  .btn-icon {
    font-size: 16px;
    font-weight: bold;
    line-height: 1;
  }

  &:hover {
    background: linear-gradient(135deg, #43a047 0%, #388e3c 100%);
    transform: translateY(-2px);
    box-shadow: 0 4px 12px rgba(76, 175, 80, 0.4);
  }

  &:active {
    transform: translateY(0);
    box-shadow: 0 2px 4px rgba(76, 175, 80, 0.3);
  }
}
</style>
