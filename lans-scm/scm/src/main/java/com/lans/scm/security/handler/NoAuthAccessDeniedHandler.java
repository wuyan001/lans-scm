package com.lans.scm.security.handler;

import com.lans.scm.util.Result;
import com.lans.scm.util.ResultCode;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
@Slf4j
public class NoAuthAccessDeniedHandler implements AccessDeniedHandler {
    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response, AccessDeniedException accessDeniedException) throws IOException, ServletException {
        log.info("无权限访问:->{}", request.getRequestURI());
        response.setContentType("application/json;charset=UTF-8");
        response.setStatus(200);
        response.getWriter().println(Result.errorJSON(ResultCode.ERROR.getCode(), "无权限访问当前API"));


    }
}
