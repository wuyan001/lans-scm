<script setup lang="ts">
import Tree from "@/views/system/info/tree.vue";
import MdInfo from "@/views/system/info/fragments/mdinfo.vue";
import DKInfo from "@/views/system/info/fragments/dkinfo.vue";
import PszxInfo from "@/views/system/info/fragments/pszxinfo.vue";
import QiYeInfo from "@/views/system/info/fragments/qiyeinfo.vue";
import CaiGouInfo from "@/views/system/info/fragments/caigouinfo.vue";
import ProcessCenter from "@/views/system/info/fragments/processcenterinfo.vue";
import ProcessWorkshop from "@/views/system/info/fragments/processworkshopinfo.vue";
import { ref, shallowRef } from "vue";
import { DeptType } from "@/utils/Common";
import Cangkuinfo from "@/views/system/info/fragments/cangkuinfo.vue";

defineOptions({
  name: "DeptInfo"
});
const currIndexFlag = ref(0);
const type = ref(DeptType.QY);
const currComponent = shallowRef(QiYeInfo);
const currDeptFlag = ref("企业");
const pageDeptInfo = ref<any>({});
const changeFlag = type2 => {
  currIndexFlag.value = type2;
  if (type2 == DeptType.QY) {
    currComponent.value = QiYeInfo;
  } else if (type2 == DeptType.PSZX) {
    currComponent.value = PszxInfo;
  } else if (type2 == DeptType.MD) {
    currComponent.value = MdInfo;
  } else if (type2 == DeptType.DK) {
    currComponent.value = DKInfo;
  } else if (type2 == DeptType.CK) {
    currComponent.value = Cangkuinfo;
  } else if (type2 == DeptType.ProcessingCenter) {
    currComponent.value = ProcessCenter;
  } else if (type2 == DeptType.ProcessingWorkshop) {
    currComponent.value = ProcessWorkshop;
  }
};
const pageDept = dept => {
  if (dept) {
    // console.log(dept)
    pageDeptInfo.value = dept;
    if (dept.type == DeptType.QY) {
      type.value = DeptType.QY;
      currComponent.value = QiYeInfo;
      currDeptFlag.value = "企业";
    } else if (dept.type == DeptType.PSZX) {
      type.value = DeptType.PSZX;
      currComponent.value = PszxInfo;
      currDeptFlag.value = "配送中心";
    } else if (dept.type == DeptType.CGZX) {
      type.value = DeptType.CGZX;
      currComponent.value = CaiGouInfo;
      currDeptFlag.value = "采购中心";
    } else if (dept.type == DeptType.MD) {
      type.value = DeptType.MD;
      currComponent.value = MdInfo;
      currDeptFlag.value = "门店";
    } else if (dept.type == DeptType.DK) {
      type.value = DeptType.DK;
      currComponent.value = DKInfo;
      currDeptFlag.value = "档口";
    } else if (dept.type == DeptType.CK) {
      type.value = DeptType.CK;
      currComponent.value = Cangkuinfo;
      currDeptFlag.value = "仓库";
    } else if (dept.type == DeptType.ProcessingCenter) {
      type.value = DeptType.ProcessingCenter;
      currComponent.value = ProcessCenter;
      currDeptFlag.value = "加工中心";
    } else if (dept.type == DeptType.ProcessingWorkshop) {
      type.value = DeptType.ProcessingWorkshop;
      currComponent.value = ProcessWorkshop;
      currDeptFlag.value = "加工车间";
    }
    currIndexFlag.value = 0;
  }
};
</script>

<template>
  <div>
    <div class="flex">
      <div class="w-[20%]">
        <Tree @page="pageDept" />
      </div>
      <div class="w-[80%] ml-4">
        <div class="flex h-[60px] items-center">
          <span>当前机构：</span>
          <span :class="[currIndexFlag === 0 ? 'btflag' : 'btflag2']" @click="changeFlag(0)">
            {{ currDeptFlag }}
          </span>
          <div class="border-r-gray-400 border-r-2 h-[100%] mr-4 ml-4" />
          <span>下属机构：</span>
          <span
            v-if="type == DeptType.QY"
            :class="[currIndexFlag === DeptType.PSZX ? 'btflag' : 'btflag2']"
            @click="changeFlag(DeptType.PSZX)">
            配送中心
          </span>
          <span
            v-if="type == DeptType.QY"
            :class="[currIndexFlag === DeptType.ProcessingCenter ? 'btflag' : 'btflag2']"
            @click="changeFlag(DeptType.ProcessingCenter)">
            加工中心
          </span>
          <span
            v-if="type == DeptType.ProcessingCenter"
            :class="[currIndexFlag === DeptType.ProcessingWorkshop ? 'btflag' : 'btflag2']"
            @click="changeFlag(DeptType.ProcessingWorkshop)">
            加工车间
          </span>
          <span
            v-if="type == DeptType.QY"
            :class="[currIndexFlag === DeptType.MD ? 'btflag' : 'btflag2']"
            @click="changeFlag(DeptType.MD)">
            门店
          </span>
          <span
            v-if="type == DeptType.MD"
            :class="[currIndexFlag === DeptType.DK ? 'btflag' : 'btflag2']"
            @click="changeFlag(DeptType.DK)">
            档口
          </span>
          <span
            v-if="type == DeptType.PSZX || type == DeptType.MD || type == DeptType.ProcessingCenter"
            :class="[currIndexFlag === DeptType.CK ? 'btflag' : 'btflag2']"
            @click="changeFlag(DeptType.CK)">
            仓库
          </span>
          <!--          <span-->
          <!--            v-if="type == DeptType.OTHER || DeptType.CK"-->
          <!--            :class="[currIndexFlag === DeptType.OTHER ? 'btflag' : 'btflag2']"-->
          <!--            @click="changeFlag(DeptType.OTHER)">-->
          <!--            质检部-->
          <!--          </span>-->
        </div>
        <component :is="currComponent" :deptId="pageDeptInfo.id" :inventoryId="pageDeptInfo.inventoryId" :type="type" />
      </div>
    </div>
  </div>
</template>

<style scoped lang="scss">
.btflag {
  width: 80px;
  height: 32px;
  border-radius: 4px;
  line-height: 32px;
  margin-right: 8px;
  cursor: pointer;
  background-color: #008cff;
  text-align: center;
}
.btflag2 {
  width: 80px;
  height: 32px;
  border-radius: 4px;
  margin-right: 8px;
  cursor: pointer;
  line-height: 32px;
  background-color: rgb(255, 255, 255);
  text-align: center;
  &:hover {
    background-color: rgba(238, 234, 234, 0.6);
  }
}
</style>
