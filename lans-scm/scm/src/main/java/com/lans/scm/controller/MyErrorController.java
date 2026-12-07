package com.lans.scm.controller;


import com.lans.scm.util.Result;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.web.servlet.error.ErrorAttributes;
import org.springframework.boot.web.servlet.error.ErrorController;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.PrintWriter;
import java.io.StringWriter;

@Slf4j
@RestController
public class MyErrorController implements ErrorController {
    @Autowired
    ErrorAttributes errorAttributes;

    @RequestMapping("/error")
    public Result handleError(HttpServletRequest request) {
        // 1. 拿到原始异常，打日志（完整堆栈进服务端日志）
        Throwable exception = (Throwable) request.getAttribute(RequestDispatcher.ERROR_EXCEPTION);
        Object uri = request.getAttribute(RequestDispatcher.ERROR_REQUEST_URI);
        if (exception != null) {
//            String trace = getStackTrace(exception);
//            log.info("trace::"+trace);
            log.error("请求 {} 出错", uri, exception);//输出完整信息---识别exception是异常对象,会自动调用printStackTrace，输出完整堆栈--类名,消息,caused by等
            //toString---输出的是message或者异常类的className
//            log.error("异常详情 {} ", exception.toString());//jakarta.servlet.ServletException: Request processing failed: java.lang.NullPointerException: Cannot read field "intCompact" because "augend" is null
        }

        // 2. 用 Spring Boot 的 ErrorAttributes 组装所有错误信息（含 trace）
//        Map<String, Object> body = errorAttributes.getErrorAttributes(
//                new ServletWebRequest(request),
//                ErrorAttributeOptions.of(
//                        ErrorAttributeOptions.Include.MESSAGE,//Cannot read field "intCompact" because "augend" is null
//                        ErrorAttributeOptions.Include.EXCEPTION,//java.lang.NullPointerException
//                        ErrorAttributeOptions.Include.STACK_TRACE,//.....
//                     //   ErrorAttributeOptions.Include.BINDING_ERRORS,//空的-----参数校验失败的详细信息
//                      //  ErrorAttributeOptions.Include.ERROR, //Internal Server Error----http状态码对应的描述文本
//                        ErrorAttributeOptions.Include.STATUS,//500
//                        ErrorAttributeOptions.Include.PATH//mordersale/goods/list
//                        //timestamp --不需要专门设置--因为他始终是会返回的
//                )
//        );
//
//        // 3. 返回统一格式
//        int code = body.get("status") != null ? (int) body.get("status") : 500;
//        String msg = body.get("message") != null ? body.get("message").toString() : "系统异常";
//
//        log.info("data::"+body.toString());
//        assert exception != null; //断言exception不为null,如果为空,那么就直接抛出异常--程序崩溃
        return Result.error(exception!=null ?  exception.toString() : "系统异常");
    }



    // 方式 2：自己写工具方法
    public static String getStackTrace(Throwable t) {
        StringWriter sw = new StringWriter();
        PrintWriter pw = new PrintWriter(sw);
        t.printStackTrace(pw);
        pw.flush();
        return sw.toString();
    }
}
