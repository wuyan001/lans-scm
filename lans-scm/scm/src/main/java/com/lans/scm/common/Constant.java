package com.lans.scm.common;

public class Constant {
    public static String[] annos = {
            "/register",
            "/login",
            "logout",
            "/error", //应用层--没处理异常时,会将错误上报给tomcat---tomcat会自动访问--应用层的/error--所以这里需要放行
            "/unAuth",
            "**.html",
            "/mobile/**", //移动端--下单app
            "/plug/**", //移动端--插件app
            "/xcx/**", //小程序
            "/test/**", //测试
            "/refreshToken",
            ".css",
            "**.css",
            ".js",
            "**.xlsx",
            "**.js",
            "/favicon.ico",
    };

    public final static long   token_expires_time = 1000*60*60*12; //12个小时
//    public final static long   token_expires_time = 1000*30; //30s
    public final static long   token_refresh_expires_time = 2*token_expires_time; //rereshetoken的过期时间---24小时

}
