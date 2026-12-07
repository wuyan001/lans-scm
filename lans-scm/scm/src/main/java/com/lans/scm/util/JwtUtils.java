package com.lans.scm.util;

import com.alibaba.fastjson.JSON;
import com.auth0.jwt.JWT;
import com.auth0.jwt.JWTVerifier;
import com.auth0.jwt.algorithms.Algorithm;
import com.lans.scm.bean.User;
import com.lans.scm.common.Constant;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Date;
import java.util.List;

public class JwtUtils {
    private static final String secret = "lsg";

    /**
     *  生成JWT token
     */
    public static String token(Authentication authentication,Long expiresAt){
        return JWT.create()
//                .withExpiresAt(new Date(System.currentTimeMillis()+ 1000L * 60 * 60 * 24 * 30))  //30天
//                .withExpiresAt(new Date(System.currentTimeMillis()+1000L*12*60*60))  //12个小时过期
                .withExpiresAt(new Date(System.currentTimeMillis()+ expiresAt))  //12个小时过期
                .withAudience(JSON.toJSONString(authentication)) //设置接受方信息，一般时登录用户
                .sign(Algorithm.HMAC256(secret));
    }




    /**
     * 验证token合法性
     * 校验失败:全局捕获异常
     */
    public static void tokenVerify(String token){

        JWTVerifier jwtVerifier = JWT.require(Algorithm.HMAC256(secret)).build();
        jwtVerifier.verify(token);//没报错说明验证成功

        JWT.decode(token).getExpiresAt();
        String json = JWT.decode(token).getAudience().get(0);
        //token中能获取到auth--auth中能获取到user
        JwtAuthentication jwtAuthentication = JSON.parseObject(json, JwtAuthentication.class);
        //将认证信息,设置到security中---那么就不需要认证,也可直接访问了

        //token的作用--并不是只为了认证成功后,可继续访问其他api的--他可存储,可设置过期时间
        SecurityContextHolder.getContext().setAuthentication(jwtAuthentication);
    }

    /**
     * 刷新token---获取新的token
     * 校验一下refreshToken是否合法,如果合法就重新生成token
     */
    public static String refreshToken(String token){
        JwtUtils.tokenVerify(token);
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return JwtUtils.token(authentication,Constant.token_expires_time);
    }

    /**
     * 刷新refreshtoken--获取新的RefreshToken
     */
    public static String refreshRefreshToken(String token){
        JwtUtils.tokenVerify(token);
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return JwtUtils.token(authentication,Constant.token_refresh_expires_time);
    }



    /**
     * 解析token中信息
     */
    public static void decode(String token){
        String json = JWT.decode(token).getAudience().get(0);
        JwtAuthentication jwtAuthentication = JSON.parseObject(json, JwtAuthentication.class);
        //将认证信息,设置到security中---那么就不需要认证,也可直接访问了
        //token的作用--并不是只为了认证成功后,可继续访问其他api的--他可存储,可设置过期时间
        User user = jwtAuthentication.getPrincipal();
        System.out.println(user);
    }
}
