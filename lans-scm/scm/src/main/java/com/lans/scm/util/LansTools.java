package com.lans.scm.util;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.StrUtil;
import com.lans.scm.bean.Role;
import com.lans.scm.bean.User;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class LansTools {
    public static boolean contains(String str, String... args) {
        for (String arg : args) {
            if (str.contains(arg)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 在Spring Security中，User对象是通过UserDetailsService接口来加载的。
     * 在你的代码中，auth.getPrincipal() 返回的对象是 UserDetails 接口的实现类，
     * 而在Spring Security内部，org.springframework.security.core.userdetails.User 类是一个常用的 UserDetails 实现。
     * <p>
     * 当用户成功进行身份验证时，Spring Security会使用 UserDetailsService 加载用户信息，
     * 通常是从数据库中查询用户信息。这就是为什么在你的 LoginSuccessHandler 类中可以通过 auth.getPrincipal()
     * 获取到 User 对象的原因。Spring Security会在后台处理验证并将用户信息注入到 Authentication 对象中。
     * <p>
     * 简而言之，User 对象的获取是通过 Spring Security
     * 在身份验证成功时使用 UserDetailsService 加载用户信息，并将其封装为 UserDetails 对象，最终通过 auth.getPrincipal() 获取到。
     */
    public static User getUser() {
        if (SecurityContextHolder.getContext().getAuthentication() == null) {
            return null;
        }

        if (SecurityContextHolder.getContext().getAuthentication().getPrincipal() instanceof User) {
            User user = (User) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
            return user;
        }
        return null;
    }

    //    public static User getUser() {
//        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
//        if (authentication == null || authentication.getPrincipal().equals("anonymousUser")) {
//            return null;
//        }
//        return ((User)authentication.getPrincipal());
//    }
    /**当前登陆者是否拥有指定角色*/
    public static boolean hasRole(String roleTag) {
        List<Role> roles = getUser().getRoles();
        if (CollUtil.isEmpty(roles)) {
            return false;
        }
        Set<String> roleTags = roles.stream().map(Role::getTag).collect(Collectors.toSet());
        if (CollUtil.isEmpty(roleTags)) {
            return false;
        }
        return roleTags.contains(roleTag);
    }

    /**当前登陆者是否没有指定角色*/
    public static boolean hasNoRole(String roleTag) {
        return !hasRole(roleTag);
    }

    public static String getUserNickName() {
        User user = getUser();
        return user == null ? "" : user.getNickname();
    }

    public static int getEnterPriseId() {
        User user = getUser();
        return user == null ? 0 : user.getEnterpriseId();
    }

    /**
     * 解析逗号分隔的id字符串----忽略空串、"null"等历史脏值
     * 例如:"12,34" 返回 [12,34]，"null" 返回空集合
     */
    public static List<Long> toLongIds(String ids) {
        if (StrUtil.isBlank(ids)) {
            return new ArrayList<>();
        }
        return Arrays.stream(ids.split(","))
                .map(String::trim)
                .filter(NumberUtil::isLong)
                .map(Long::valueOf)
                .distinct()
                .collect(Collectors.toList());
    }
}
