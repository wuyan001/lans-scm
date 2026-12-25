package com.lans.scm.security.handler;

import com.lans.scm.bean.Dept;
import com.lans.scm.bean.Role;
import com.lans.scm.bean.User;
import com.lans.scm.common.Constant;
import com.lans.scm.common.RoleTags;
import com.lans.scm.service.DeptService;
import com.lans.scm.service.EnterpriseService;
import com.lans.scm.service.RoleService;
import com.lans.scm.service.UserRoleService;
import com.lans.scm.util.DateUtils;
import com.lans.scm.util.JwtUtils;
import com.lans.scm.util.Result;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Component
public class LoginSuccessHandler implements AuthenticationSuccessHandler {
    @Autowired
    EnterpriseService enterpriseService;
    @Autowired
    RoleService roleService;
    @Autowired
    DeptService deptService;



    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response, Authentication auth) throws IOException, ServletException {
        User user = (User) auth.getPrincipal();
        response.setContentType("application/json;charset=UTF-8");
        if (!roleService.isRoleByUid(user.getId(), RoleTags.SYS) && enterpriseService.isExpire(user.getEnterpriseId())) {
            response.getWriter().write(Result.errorJSON("企业已过期"));
        } else {
            //token中可以获取到auth--auth中可以获取到user
            String token = JwtUtils.token(auth,Constant.token_expires_time);
            String refreshToken = JwtUtils.token(auth,Constant.token_refresh_expires_time);
            response.addHeader("token", token);
            Map<String, Object> data = new HashMap<>();
            data.put("username", user.getNickname());
            data.put("enterpriseId", user.getEnterpriseId());
            data.put("enterpriseType", user.getEnterpriseType());
            data.put("roles", user.getRoles().stream().map(Role::getTag).collect(Collectors.toList()));
            data.put("accessToken", token);
            data.put("uid", user.getId());
            data.put("mdId", user.getMdId());
            data.put("deptId",user.getDeptId());
            data.put("refreshToken", refreshToken);
            data.put("expires", System.currentTimeMillis() + Constant.token_expires_time); //token的过期时间--12小时后

            //门店信息
            if (user.getMdId() != null && user.getMdId() > 0){
                Dept dept_md = deptService.getById(user.getMdId());
                if (dept_md != null){
                    data.put("mdName", dept_md.getDeptName());
                }
            }
            //机构信息
            if (user.getDeptId() != null && user.getDeptId() > 0){
                Dept dept_dk = deptService.getById(user.getDeptId());
                if (dept_dk != null){
                    data.put("deptName", dept_dk.getDeptName());
                }
            }


            log.info("登录成功 {}", user.getUsername());

            response.getWriter().write(Result.okJSON(data));
        }


//        LoginResponse res = new LoginResponse();
////       UserBean bean = userMapper.selectById(1);
//        res.setCode(ResultCode.SUCCESS.getCode());
//        LoginResponse.Data data = new LoginResponse().new Data();
//        data.setRoles(new  String[]{"admin"});
//        data.setExpires("2024/10/24 10:00:00");
//        data.setAccessToken("eyJhbGciOiJIUzUxMiJ9.admin");
//        data.setRefreshToken("eyJhbGciOiJIUzUxMiJ9.adminRefresh");
//        res.setData(data);
//        String jsonString = JSON.toJSONString(res);
//        response.getWriter().println(jsonString);
    }
}
