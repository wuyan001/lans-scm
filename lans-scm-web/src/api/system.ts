import { http } from "@/utils/http";
type ResultBase = {
  code: Number;
  msg: string;
  data?: object;
};
type ResultArray = {
  code: Number;
  data?: Array<any>;
  msg?: string;
};
type ResultPage = {
  code: Number;
  data?: {
    pageSize: number;
    /** 列表数据 */
    records: Array<any>;
    /** 总条目数 */
    total?: number;
    /** 每页显示条目个数 */
    size?: number;
    /** 当前页数 */
    currentPage?: number;
    /** 当前页数 */
    current?: number;
  };
  msg?: string;
};

/** 获取单个数据:url:请求接口 data:数据 **/
export const getOne = (url?: string, data?: object) => {
  return http.get<ResultBase>(url, data);
};

/** 获取List集合:url:请求接口 data:数据 **/
export const getList = (url?: string, data?: object) => {
  return http.get<ResultArray>(url, data);
};

/** 注:下面几个post请求实际上可以使用同一个 但是为了便于理解所以有了不同命名 **/
/** 新增或者更新:url:请求接口 data:数据 **/
export const saveOrUpdate = (url?: string, data?: object) => {
  return http.post<ResultBase>(url, { data });
};
/** 根据ID删除:url:请求接口 data:数据 **/
export const delById = (url?: string, data?: object) => {
  return http.post<ResultBase>(url, { data });
};

export const http_get = (url?: string, data?: object) => {
  return http.get<any>(url, data);
};
export const http_get_array = (url?: string, data?: object) => {
  return http.get<ResultArray>(url, data);
};
export const http_get_array_page = (url?: string, data?: object) => {
  return http.get<ResultPage>(url, data);
};
export const http_post = (url?: string, data?: object) => {
  return http.post<ResultBase>(url, { data });
};
export const http_post_array = (url?: string, data?: object) => {
  return http.post<ResultArray>(url, { data });
};
export const http_post_array_page = (url?: string, data?: object) => {
  return http.post<ResultPage>(url, { data });
};

export const removeById = (url?: string, data?: object) => {
  return http.get<ResultBase>(url, data);
};
export const removeBatchByIds = (url?: string, data?: object) => {
  return http.post<ResultBase>(url, { data });
};

export const delBatch = (url?: string, data?: object) => {
  return http.post<ResultBase>(url, { data });
};
/** 分页查询:url:请求接口 data:数据 **/
export const getPageList = (url?: string, data?: object) => {
  return http.get<ResultPage>(url, data);
};

/** 根据ID批量删除:url:请求接口 data:数据 **/

export const saveMenuRole = (url?: string, data?: object) => {
  return http.post<ResultBase>(url, { data });
};
