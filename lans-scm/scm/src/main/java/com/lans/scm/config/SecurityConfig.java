package com.lans.scm.config;

import com.lans.scm.common.Constant;
import com.lans.scm.security.filter.JwtAuthenticationTokenFilter;
import com.lans.scm.security.filter.LoginAuthenticationFilter;
import com.lans.scm.security.handler.LocationEntryPoint;
import com.lans.scm.security.handler.LoginFaileHandler;
import com.lans.scm.security.handler.LoginSuccessHandler;
import com.lans.scm.security.handler.NoAuthAccessDeniedHandler;
import jakarta.annotation.Resource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.CorsConfigurer;
import org.springframework.security.config.annotation.web.configurers.CsrfConfigurer;
import org.springframework.security.crypto.password.NoOpPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;

@Configuration
@EnableWebSecurity
public class SecurityConfig {
    @Autowired
    LoginSuccessHandler loginSuccessHandler;


    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        // 任何请求都可绕过security,但是login有限制--会触发security--其他的不会
        http.authorizeHttpRequests(e ->
//                e.requestMatchers("/login").hasRole("role_sys") //无效的,默认就是/login
//                        .requestMatchers("/dept/getMdList").hasRole("role_sys") //生效的
                        e.requestMatchers(Constant.annos).permitAll()
                        .anyRequest().authenticated());
        //将JWT拦截器添加到UsernamePasswordAuthenticationFilter之前
        //登录之前验证token 从token中获取到登录凭证
        http.addFilterBefore(new JwtAuthenticationTokenFilter(), UsernamePasswordAuthenticationFilter.class);

        //重写登陆---当重写登陆过滤器后,那么认证成功后,访问其他api,需要有认证信息--需要配合token使用
        //监测到登陆请求,才会进入到这里--登陆成功会存起来??
        http.addFilterAt(loginAuthenticationFilter(), UsernamePasswordAuthenticationFilter.class);
        //表单设置---必须的
        http.formLogin(e ->
                e.successHandler(loginSuccessHandler)
//                        .loginProcessingUrl("/login").permitAll(false)
                        .failureHandler(new LoginFaileHandler()));
        //未认证就请求/认证后无权限
        http.exceptionHandling(e -> e.authenticationEntryPoint(new LocationEntryPoint()).accessDeniedHandler(new NoAuthAccessDeniedHandler()));

        //退出登陆
        http.logout(logout -> logout.invalidateHttpSession(true));
        http.csrf(CsrfConfigurer::disable);
        http.cors(CorsConfigurer::disable);//这是不允许跨域的---只是服务器上使用了ngixn代理,相当于允许跨域了而已


//        http.csrf(e -> e.disable());
//        http.cors(e -> e.disable());

        return http.build();
    }

    @Resource
    AuthenticationConfiguration authenticationConfiguration;

    private LoginAuthenticationFilter loginAuthenticationFilter() throws Exception {
        LoginAuthenticationFilter filter = new LoginAuthenticationFilter();
//        filter.setAuthenticationSuccessHandler(new LoginSuccessHandler());
        filter.setAuthenticationSuccessHandler(loginSuccessHandler);
        filter.setAuthenticationFailureHandler(new LoginFaileHandler());
        filter.setAuthenticationManager(authenticationConfiguration.getAuthenticationManager());
        //配置下面---认证成功后,那么后续api请求就不需要再认证了
        //不配置下面----认证成功后,后续api请求,还需要再次认证了----除非配合token使用才可
        filter.setSecurityContextRepository(new HttpSessionSecurityContextRepository());
        return filter;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        //明文加密
        return NoOpPasswordEncoder.getInstance();
    }
}
