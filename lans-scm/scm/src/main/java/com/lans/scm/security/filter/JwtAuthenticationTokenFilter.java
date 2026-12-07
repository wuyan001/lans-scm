package com.lans.scm.security.filter;

import com.alibaba.fastjson.JSON;
import com.auth0.jwt.exceptions.JWTDecodeException;
import com.auth0.jwt.exceptions.TokenExpiredException;
import com.lans.scm.common.Constant;
import com.lans.scm.util.JwtUtils;
import com.lans.scm.util.LansTools;
import com.lans.scm.util.Result;
import com.lans.scm.util.ResultCode;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * 登录之前获取token校验:如果有token、再去校验token的合法性:如果没有报错 则认为登录成功
 * 【token是根据SpringSecurity的Authentication生成的,相当于token就是SpringSecurity认证后的凭证】
 */
@Slf4j
public class JwtAuthenticationTokenFilter extends OncePerRequestFilter {

    @SneakyThrows
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)  {
        String requestURI = request.getRequestURI();

        //匿名地址直接访问
        if(LansTools.contains(requestURI, Constant.annos)){
            filterChain.doFilter(request, response);
            return;
        }
        //获取JWT
        String token = request.getHeader("Authorization");
        if (token != null) {
            try {
                JwtUtils.tokenVerify(token);
            }
            catch (TokenExpiredException e){
                response.setStatus(200);
                response.setContentType("application/json;charset=UTF-8");
                response.getWriter().write(Result.errorJSON(ResultCode.NOAUTH.getCode(),"token过期,请重新登陆"));
                return;
            } catch (JWTDecodeException e){
                response.setStatus(200);
                response.setContentType("application/json;charset=UTF-8");
                response.getWriter().write(Result.errorJSON(ResultCode.NOAUTH.getCode(),"非法token"));
                return;
            }
        }
        //测试开放
        filterChain.doFilter(request, response);
    }
}
