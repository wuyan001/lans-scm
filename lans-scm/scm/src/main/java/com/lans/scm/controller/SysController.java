package com.lans.scm.controller;

import com.lans.scm.common.Constant;
import com.lans.scm.json.TokenPojo;
import com.lans.scm.util.JwtUtils;
import com.lans.scm.util.Result;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@RestController
public class SysController {

    /**
     * refreshToken的失效时间是固定的---从申请下60s---那么他最多使用60s
     *
     * 1.登陆成功,返回token,refreshToken---token时效:30s; refreshToken时效:60s
     * 2.当token过期后,使用refreshToken请求新的token---只返回新的token(refreshToken不能刷新,返回)
     * 3.当token又过期后,使用refreshToken请求新的token(超过60s了)---但是refreshToken也过期了,那么就返回401---pc端返回到登陆页
     */



    /**
     * refreshToken的失效时长不一定是固定的---可动态持续的刷新
     * 只要在refreshToken没有失效时长内,只要刷新token,那么refreshToken也会刷新,他的过期时间就会顺延---那么refreshToken也会持续刷新,可做到永不失效
     *
     * 1.登陆成功,返回token,refreshToken---token时效:30s; refreshToken时效:60s
     * 2.当token过期后,使用refreshToken请求新的token---只返回新的token和新的refreshToken
     * 2.当token过期后,使用refreshToken请求新的token(只要距离上次请求在60s内,那么就可以使用)---只返回新的token和新的refreshToken
     * 3.当token又过期后,使用refreshToken请求新的token(距离上一次请求超过60s了)---但是refreshToken也过期了,那么就返回401---pc端返回到登陆页
     */

    @PostMapping("/refreshToken2")
    public Result refreshToken(@RequestBody TokenPojo   pojo){
        Map<String, Object> data = new HashMap<>();
        //直接重新生成token即可
        String token = JwtUtils.refreshToken(pojo.getRefreshToken());
        String refreshToken = JwtUtils.refreshRefreshToken(pojo.getRefreshToken());
        data.put("accessToken", token);
        data.put("refreshToken", refreshToken);
        data.put("expires", System.currentTimeMillis() + Constant.token_expires_time); //token的过期时间--12小时后
        return Result.success(data);
    }
}
