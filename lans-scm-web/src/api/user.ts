import { http } from "@/utils/http";
export type UserResult = {
  code: number;
  data: {
    /** 用户名 */
    username: string;
    /** 当前登陆用户的角色 */
    roles: Array<string>;
    /** `token` */
    accessToken: string;
    /** 用于调用刷新`accessToken`的接口时所需的`token` */
    refreshToken: string;
    /** `accessToken`的过期时间（格式'xxxx/xx/xx xx:xx:xx'） */
    expires: number;
    /**当前的企业id*/
    enterpriseId: number;
    /** 所属行业：1 餐饮业 2 制造业 */
    enterpriseType: number;
  };
  msg: string;
};

export type RefreshTokenResult = {
  code: number;
  data: {
    /** `token` */
    accessToken: string;
    /** 用于调用刷新`accessToken`的接口时所需的`token` */
    refreshToken: string;
    /** `accessToken`的过期时间（格式'xxxx/xx/xx xx:xx:xx'） */
    expires: number;
  };
};

/** 登录 */
export const getLogin = (data?: object) => {
  return http.post<UserResult>("/login", { data });
};

/** 刷新token */
export const refreshTokenApi = (data?: object) => {
  return http.post<RefreshTokenResult>("/refreshToken2", { data });
};
