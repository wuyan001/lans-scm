import Axios, { type AxiosInstance, type AxiosRequestConfig, type CustomParamsSerializer } from "axios";
import type { PureHttpError, PureHttpResponse, PureHttpRequestConfig } from "./types.d";
import { stringify } from "qs";
import dayjs from "dayjs";
import NProgress from "../progress";
import { getToken, formatToken, removeToken } from "@/utils/auth";
import { useUserStoreHook } from "@/store/modules/user";
import { message } from "@/utils/message";
import router, { resetRouter } from "@/router/index";
import { storageLocal } from "@pureadmin/utils";
import { useMultiTagsStoreHook } from "@/store/modules/multiTags";
import { routerArrays } from "@/layout/types";
import axios from "axios";

const prefix = "/api";

// 相关配置请参考：www.axios-js.com/zh-cn/docs/#axios-request-config-1
const defaultConfig: AxiosRequestConfig = {
  // 请求超时时间
  timeout: 60 * 1000,
  headers: {
    Accept: "application/json, text/plain, */*",
    "Content-Type": "application/json",
    "X-Requested-With": "XMLHttpRequest"
  },
  // 数组格式参数序列化（https://github.com/axios/axios/issues/5142）
  paramsSerializer: {
    serialize: stringify as unknown as CustomParamsSerializer
  }
};

class PureHttp {
  constructor() {
    this.httpInterceptorsRequest();
    this.httpInterceptorsResponse();
  }

  /** token过期后，暂存待执行的请求 */
  private static requests = [];

  /** 防止重复刷新token */
  private static isRefreshing = false;

  /** 初始化配置对象 */
  private static initConfig: PureHttpRequestConfig = {};

  /** 保存当前Axios实例对象 */
  private static axiosInstance: AxiosInstance = Axios.create(defaultConfig);

  /** 重连原始请求---先存起来 */
  private static retryOriginalRequest(config: PureHttpRequestConfig) {
    return new Promise(resolve => {
      PureHttp.requests.push((token: string) => {
        config.headers["Authorization"] = formatToken(token);
        resolve(config);
      });
    });
  }

  /** 请求拦截 */
  private httpInterceptorsRequest(): void {
    PureHttp.axiosInstance.interceptors.request.use(
      async (config: PureHttpRequestConfig): Promise<any> => {
        // const today = dayjs().format('YYYY-MM-DD HH:mm:ss');
        // console.log(today,config.url)

        // 开启进度条动画
        NProgress.start();
        // 优先判断post/get等方法是否传入回调，否则执行初始化设置等回调
        if (typeof config.beforeRequestCallback === "function") {
          config.beforeRequestCallback(config);
          return config;
        }
        if (PureHttp.initConfig.beforeRequestCallback) {
          PureHttp.initConfig.beforeRequestCallback(config);
          return config;
        }
        /** 请求白名单，放置一些不需要token的接口（通过设置请求白名单，防止token过期后再请求造成的死循环问题） */
        const whiteList = ["/refreshToken", "/login"];
        return whiteList.some(v => config.url.indexOf(v) > -1)
          ? config
          : new Promise(resolve => {
              const data = getToken();
              if (data) {
                const now = new Date().getTime();
                const expired = parseInt(data.expires) - now <= 0;
                if (expired) {
                  if (!PureHttp.isRefreshing) {
                    PureHttp.isRefreshing = true;
                    // token过期刷新
                    useUserStoreHook()
                      .handRefreshToken({ refreshToken: data.refreshToken })
                      .then(res => {
                        const token = res.data.accessToken;
                        config.headers["Authorization"] = formatToken(token);
                        PureHttp.requests.forEach(cb => cb(token)); //获取到了新的token---执行缓存起来的请求
                        PureHttp.requests = [];
                      })
                      .finally(() => {
                        PureHttp.isRefreshing = false;
                      });
                  }
                  resolve(PureHttp.retryOriginalRequest(config)); //将原始请求先存起来
                } else {
                  config.headers["Authorization"] = formatToken(data.accessToken);
                  resolve(config);
                }
              } else {
                resolve(config);
              }
            });
      },
      error => {
        return Promise.reject(error);
      }
    );
  }

  /** 响应拦截 */
  private httpInterceptorsResponse(): void {
    const instance = PureHttp.axiosInstance;
    instance.interceptors.response.use(
      (response: PureHttpResponse) => {
        const $config = response.config;
        // 关闭进度条动画
        NProgress.done();

        // 优先判断post/get等方法是否传入回调，否则执行初始化设置等回调
        if (typeof $config.beforeResponseCallback === "function") {
          $config.beforeResponseCallback(response);
          return response.data;
        }
        if (PureHttp.initConfig.beforeResponseCallback) {
          PureHttp.initConfig.beforeResponseCallback(response);
          return response.data;
        }
        if (response.data.code === 200) {
          //外部不需要再判断是否等于200了--可以直接拿出使用了
          return response.data;
        } else if (response.data.code == 401) {
          //没有权限---token过期,非法token---企业过期
          //1.回到登陆首页
          gotoLogin();
          return Promise.reject(response.data);
        } else {
          return Promise.reject(response.data);
        }
      },
      (error: PureHttpError) => {
        const $error = error;
        $error.isCancelRequest = Axios.isCancel($error);
        // 关闭进度条动画
        NProgress.done();
        if (error.response && error.response.status == 401) {
          return gotoLogin();
        }
        // 所有的响应异常 区分来源为取消请求/非取消请求
        // if (error.response.data.message) {
        //   return Promise.reject(error.response.data.message);
        // }
        return Promise.reject($error); //这里会给到post的catch中---下方post中
      }
    );
  }

  /** 通用请求工具函数 */
  public post<T>(url: string, param?: AxiosRequestConfig, axiosConfig?: PureHttpRequestConfig): Promise<T> {
    url = prefix + url;
    const config = {
      method: "post",
      url,
      ...param,
      ...axiosConfig
    } as PureHttpRequestConfig;

    // 单独处理自定义请求/响应回调
    return new Promise((resolve, reject) => {
      PureHttp.axiosInstance
        .request(config)
        .then((response: undefined) => {
          resolve(response);
        })

        .catch(error => {
          console.log(error);
          if (error.msg) {
            //有消息--就是服务端正常返回的----没有消息,就是response中的status为404,501等,http本身拦截了的
            message(error.msg + "", { type: "error" });
            reject(error.msg);
          } else {
            if (error.response?.data?.message) {
              message(error.response?.data?.message, { type: "error" });
            } else {
              message(error.response?.statusText, { type: "error" });
            }
          }
          reject(error);
        });
    });
  }

  //   axios.get('/api/user/list', {
  //   params: {
  //     page: 1,
  //     size: 10,
  //     keyword: 'abc'
  //   }
  // });
  // 实际请求：/api/user/list?page=1&size=10&keyword=abc

  /** 通用请求工具函数----param是一个对象 */
  public get<T>(url: string, param?: any): Promise<T> {
    // 单独处理自定义请求/响应回调
    return new Promise((resolve, reject) => {
      url = prefix + url;
      PureHttp.axiosInstance
        .get(url, { params: param }) //param---是一个对象
        .then((response: undefined) => {
          resolve(response);
        })
        .catch(error => {
          if (error.msg) {
            //有消息--就是服务端正常返回的----没有消息,就是response中的status为404,501等,http本身拦截了的
            message(error.msg + "", { type: "error" });
          } else {
            // message("服务器启动中。。。", { type: "warning" });
            if (error?.response?.data?.message) {
              message(error?.response?.data?.message, { type: "error" });
            } else {
              message(error?.response?.statusText, { type: "error" });
            }
          }
          reject(error);
        });
    });
  }
}

function gotoLogin() {
  //参考注销逻辑----useDataThemeChange
  removeToken();
  // storageLocal().clear(); //保存着布局信息了--不能清空
  useMultiTagsStoreHook().multiTagsCacheChange(false); //清空tags
  router.push("/login");
  //再次进入时,直接显示哪个页面
  useMultiTagsStoreHook().handleTags("equal", [...routerArrays]); //手动添加一个tag
  resetRouter();
}

export const http = new PureHttp();
