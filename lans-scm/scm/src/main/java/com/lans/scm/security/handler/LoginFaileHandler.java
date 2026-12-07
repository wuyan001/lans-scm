package com.lans.scm.security.handler;

import com.lans.scm.util.Result;
import com.lans.scm.util.ResultCode;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.util.Instantiator;
import org.springframework.security.authentication.*;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;

import java.io.IOException;

@Slf4j
public class LoginFaileHandler implements AuthenticationFailureHandler {
    @Override
    public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response, AuthenticationException e) throws IOException, ServletException {
        String result;
        if (e instanceof UsernameNotFoundException || e instanceof BadCredentialsException){
            result =e.getMessage();
        }else if (e instanceof LockedException){
            result = "账户被锁定，请联系管理员!";
        }else  if (e instanceof CredentialsExpiredException){
            result = "证书过期，请联系管理员!";
        }else if ( e instanceof AccountExpiredException){
            result = "账户过期，请联系管理员!";
        }else  if ( e instanceof DisabledException){
            result = "账户被禁用，请联系管理员!";
        }else {
            log.error("登录失败：", e);
            result = "登录失败!";
        }
        log.error(result);
        response.setStatus(200);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().println(Result.errorJSON(ResultCode.NOAUTH.getCode(), result));

    }
}























