<script setup lang="ts">
import Motion from "./utils/motion";
import { useRouter } from "vue-router";
import { message } from "@/utils/message";
import { loginRules } from "./utils/rule";
import { useNav } from "@/layout/hooks/useNav";
import type { FormInstance, TabsPaneContext } from "element-plus";
import { useLayout } from "@/layout/hooks/useLayout";
import { useUserStoreHook } from "@/store/modules/user";
import { initRouter, getTopMenu } from "@/router/utils";
import lans_bg2 from "@/assets/login/lans_bg2.jpg";
import { useRenderIcon } from "@/components/ReIcon/src/hooks";
import { ref, reactive, toRaw, onMounted, onBeforeUnmount } from "vue";
import { useDataThemeChange } from "@/layout/hooks/useDataThemeChange";
import LoginPhone from "./components/LoginPhone.vue";
import dayIcon from "@/assets/svg/day.svg?component";
import darkIcon from "@/assets/svg/dark.svg?component";
import Lock from "@iconify-icons/ri/lock-fill";
import User from "@iconify-icons/ri/user-3-fill";

const currentPage = ref(0);

defineOptions({
  name: "Login"
});
const router = useRouter();
const loading = ref(false);
const ruleFormRef = ref<FormInstance>();

const { initStorage } = useLayout();
initStorage();

const { dataTheme, dataThemeChange } = useDataThemeChange();
dataThemeChange();
const { title } = useNav();

const ruleForm = reactive({
  username: "",
  password: ""
});

const onLogin = async (formEl: FormInstance | undefined) => {
  loading.value = true;
  if (!formEl) return;
  await formEl.validate((valid, fields) => {
    if (valid) {
      useUserStoreHook()
        .loginByUsername({
          username: ruleForm.username,
          password: ruleForm.password
        })
        .then(res => {
          if (res.code == 200) {
            // 获取后端路由
            initRouter().then(() => {
              router.replace(getTopMenu(true).path);
              message("登录成功", { type: "success" });
            });
          } else {
            message("登录失败:" + res.msg, { type: "error" });
            loading.value = false;
          }
        })
        .catch(error => {
          loading.value = false;
        });
    } else {
      loading.value = false;
      return fields;
    }
  });
};

/** 使用公共函数，避免`removeEventListener`失效 */
function onkeypress({ code }: KeyboardEvent) {
  if (code === "Enter") {
    onLogin(ruleFormRef.value);
  }
}

onMounted(() => {
  window.document.addEventListener("keypress", onkeypress);
});

onBeforeUnmount(() => {
  window.document.removeEventListener("keypress", onkeypress);
});
const activeName = ref("account");
const handleClick = (tab: TabsPaneContext, event: Event) => {
  currentPage.value = toRaw(tab).index._value;
};
const forgetPassword = () => {
  message("功能暂未开通", { type: "warning" });
};
</script>

<template>
  <div class="select-none">
    <!--    <img :src="bg" class="wave"/>-->
    <img :src="lans_bg2" class="wave2" />
    <!--    <img :src="logo_company"  style="scale: 0.5"/>-->
    <div class="flex-c absolute right-5 top-3">
      <!-- 主题 -->
      <el-switch
        v-model="dataTheme"
        inline-prompt
        :active-icon="dayIcon"
        :inactive-icon="darkIcon"
        @change="dataThemeChange" />
    </div>
    <div class="login-container">
      <div class="login-box">
        <div class="text-[30px] text-gray-500">登陆</div>
        <el-tabs v-model="activeName" style="margin-top: 60px" @tab-click="handleClick">
          <el-tab-pane label="账号密码登陆" name="account">
            <div class="login-form" v-if="currentPage == 0">
              <el-form ref="ruleFormRef" :model="ruleForm" :rules="loginRules" size="large">
                <Motion :delay="100">
                  <el-form-item
                    :rules="[
                      {
                        required: true,
                        message: '请输入账号',
                        trigger: 'blur'
                      }
                    ]"
                    prop="username">
                    <el-input
                      v-model="ruleForm.username"
                      clearable
                      placeholder="账号"
                      :prefix-icon="useRenderIcon(User)" />
                  </el-form-item>
                </Motion>

                <Motion :delay="150">
                  <el-form-item>
                    <el-input
                      v-model="ruleForm.password"
                      clearable
                      show-password
                      placeholder="密码"
                      :prefix-icon="useRenderIcon(Lock)" />
                  </el-form-item>
                </Motion>

                <Motion :delay="250">
                  <el-button
                    class="w-full"
                    size="default"
                    type="primary"
                    :loading="loading"
                    @click="onLogin(ruleFormRef)">
                    登录
                  </el-button>
                </Motion>

                <Motion :delay="300">
                  <el-form-item>
                    <div
                      @click="forgetPassword"
                      class="mt-2 text-gray-400 w-full text-end hover:text-[#409eff] cursor-pointer">
                      忘记密码?
                    </div>
                  </el-form-item>
                </Motion>
              </el-form>
            </div>
          </el-tab-pane>
          <el-tab-pane label="手机号登陆" name="phone">
            <!-- 手机号登录 -->
            <div class="login-form" v-if="currentPage == 1">
              <LoginPhone />
            </div>
          </el-tab-pane>
        </el-tabs>
      </div>
    </div>

    <div class="fixed bottom-0 w-full text-center">
      <a class="hover:text-primary" href="https://beian.miit.gov.cn/" target="_blank"> &nbsp;晋ICP备2023000016号-3 </a>
    </div>
  </div>
</template>

<style scoped>
@import url("@/style/login.css");
</style>

<style lang="scss" scoped>
:deep(.el-input-group__append, .el-input-group__prepend) {
  padding: 0;
}

:deep(.el-input__wrapper) {
  background-color: transparent;
}

:deep(.el-tabs__nav-wrap:after) {
  background-color: transparent;
}
</style>
