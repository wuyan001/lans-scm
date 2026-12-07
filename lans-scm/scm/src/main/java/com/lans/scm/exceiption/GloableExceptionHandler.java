package com.lans.scm.exceiption;

import com.auth0.jwt.exceptions.TokenExpiredException;
import com.lans.scm.util.Result;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.io.IOException;

//@RestControllerAdvice
@Slf4j
public class GloableExceptionHandler {
    /**
     * 权限校验异常
     */
    @ExceptionHandler(org.springframework.security.access.AccessDeniedException.class)
    public Result handleAccessDeniedException(AccessDeniedException e, HttpServletRequest request) {
        String requestURI = request.getRequestURI();
        log.error("请求地址1 {},权限校验失败 {}", requestURI, e.getMessage());
        return Result.error("没有权限，请联系管理员授权");
    }

    /**
     * 请求方式不支持
     */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public Result handleHttpRequestMethodNotSupported(HttpRequestMethodNotSupportedException e,
                                                      HttpServletRequest request) {
        String requestURI = request.getRequestURI();
        log.error("请求地址2 {},不支持 {} 请求", requestURI, e.getMethod());
        return Result.error(e.getMessage());
    }

    /**
     * 拦截未知的运行时异常---运行时异常
     */
    @ExceptionHandler(RuntimeException.class)
    public void handleRuntimeException(RuntimeException e, HttpServletRequest request, HttpServletResponse response) throws IOException {
        String requestURI = request.getRequestURI();
        log.error("请求地址3 {},异常: {}", requestURI, e.toString());
        response.setContentType("application/json;charset=UTF-8");
        response.setStatus(200); //status不等于code----response应当返回200---否则,retrofit请求就进入trycatch,无法获取到write内容--既然要write,那么status就应当是200

        String errMsg = e.getMessage();
       if (e instanceof DuplicateKeyException){
           errMsg = "当前项已存在,不可重复添加";
       }else if (e instanceof TokenExpiredException){
           response.setStatus(401);
           errMsg = "refreshToken过期,请重新登陆";
       }
        response.getWriter().write(Result.errorJSON(errMsg));
    }

    /**
     * 系统异常或者手动抛出了异常
     */
    @ExceptionHandler(Exception.class)
    public Result handleException(Exception e, HttpServletRequest request) {
        String requestURI = request.getRequestURI();
        log.error("请求地址4 {},发生系统异常{}", requestURI, e.toString());
        return Result.error(e.getMessage());
    }
}
