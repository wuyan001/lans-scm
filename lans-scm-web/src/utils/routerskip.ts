import { isString, isEmpty } from "@pureadmin/utils";
import { useMultiTagsStoreHook } from "@/store/modules/multiTags";
import { useRouter, useRoute, type LocationQueryRaw, type RouteParamsRaw } from "vue-router";

export function useDetail() {
  const route = useRoute();
  const router = useRouter();
  const getParameter = isEmpty(route.params) ? route.query : route.params;
  let name2 = "";
  let path2 = "";
  let title2 = "";

  //重点:tsx文件名称中不能包含vue文件名称---否则会发生错误--路由跳转等
  //modulesRoutesKeys----一个一个文件的全路径---包含vue文件和tsx文件
  //会依据vue文件的名称-----去所有文件(vue,tsx)的全路径中使用includes进行过滤寻找具体的vue路径
  //如果tsx文件的全路径中正好包含了vue文件的名称----那么就会认为vue的全路径就是tsx文件的全路径---那么路由跳转等时,本来要跳转vue文件了,结果跳转到tsx文件了---就会报错
  // console.log("============");
  // console.log(v.component);
  //v.component指的是vue文件的名称----所以tsx文件中命名不能包含vue文件名称----否则发生错误

  //在router---utils中依据vue文件名查找对应vue文件的路径
  function toDetail(
    parameter: LocationQueryRaw | RouteParamsRaw,
    model: "query" | "params",
    name?: string,
    path?: string,
    title?: string
  ) {
    name2 = name;
    path2 = path;
    title2 = title;
    // ⚠️ 这里要特别注意下，因为vue-router在解析路由参数的时候会自动转化成字符串类型，比如在使用useRoute().route.query或useRoute().route.params时，得到的参数都是字符串类型
    // 所以在传参的时候，如果参数是数字类型，就需要在此处 toString() 一下，保证传参跟路由参数类型一致都是字符串，这是必不可少的环节！！！
    Object.keys(parameter).forEach(param => {
      if (!isString(parameter[param])) {
        parameter[param] = parameter[param].toString();
      }
    });
    if (model === "query") {
      // 保存信息到标签页
      useMultiTagsStoreHook().handleTags("push", {
        // path: `/tabs/query-detail`,
        // name: "TabQueryDetail",
        path: path2,
        name: name2,
        query: parameter,
        meta: {
          //  title: {
          // zh: `No.${parameter.id} - 详情信息`
          // en: `No.${parameter.id} - DetailInfo`
          // },
          // 如果使用的是非国际化精简版title可以像下面这么写
          title: `${title2}`,
          // 最大打开标签数
          dynamicLevel: 3
        }
      });
      // 路由跳转
      // router.push({ name: "TabQueryDetail", query: parameter });
      router.push({ name: name2, query: parameter });
    } else if (model === "params") {
      useMultiTagsStoreHook().handleTags("push", {
        path: path2,
        name: name2,
        params: parameter,
        meta: {
          // title: {
          //   zh: `No.${parameter.id} - 详情信息`,
          //   en: `No.${parameter.id} - DetailInfo`
          // }
          title: `${title2}`
          // 如果使用的是非国际化精简版title可以像下面这么写
          // title: `No.${index} - 详情信息`,
        }
      });
      router.push({ name: name2, params: parameter });
    }
  }

  // 用于页面刷新，重新获取浏览器地址栏参数并保存到标签页
  const initToDetail = (model: "query" | "params") => {
    if (getParameter) toDetail(getParameter, model, name2, path2, title2);
  };

  return { toDetail, initToDetail, getParameter, router };
}

export function goBack() {
  const router = useRouter();
  router.go(-1);
}
