package com.lans.scm.security.handler;

import com.alibaba.fastjson.JSON;
import com.lans.scm.util.Result;
import com.lans.scm.util.ResultCode;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;

import java.io.IOException;

/**
 * 没有登陆,没有认证,直接访问api--那么默认是返回到security配置的登陆页--使用了重定向
 * 要不想使用重定向,只是返回一个错误信息---那么就重写commence方法即可
 */

/**
 * 404 也会触发这里
 */
public class LocationEntryPoint implements AuthenticationEntryPoint {
    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException authException) throws IOException, ServletException {
        int status = response.getStatus();
        String err_msg = "尚未登陆,请先登陆";
        if (status == 404){
            err_msg = "请求路径找不到";
        }
        response.setStatus(200);//手动修改status
        response.setContentType("application/json;charset=utf-8");
        response.getWriter().write(Result.errorJSON(ResultCode.NOAUTH.getCode(),err_msg));

    }
}
