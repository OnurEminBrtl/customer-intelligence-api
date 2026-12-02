package com.novashop.customerintelligence.security;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import java.io.IOException;
import java.util.ArrayList;
@Configuration
public class SecurityConfig {
    @Bean org.springframework.security.crypto.password.PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(); }
    @Bean UserDetailsService users(@Value("${marketflow.auth.admin-password:}") String admin,
                                  @Value("${marketflow.auth.reader-password:}") String reader, org.springframework.security.crypto.password.PasswordEncoder encoder) {
        var users=new ArrayList<UserDetails>();
        if(!admin.isBlank()) { checkPassword(admin); users.add(User.withUsername("admin").password(encoder.encode(admin)).roles("ADMIN").build()); }
        if(!reader.isBlank()) { checkPassword(reader); users.add(User.withUsername("reader").password(encoder.encode(reader)).roles("READER").build()); }
        return new InMemoryUserDetailsManager(users);
    }
    private void checkPassword(String password) {
        if(password.length()<16 || password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>72)
            throw new IllegalArgumentException("Configured passwords must have at least 16 characters and at most 72 UTF-8 bytes.");
    }
    @Bean SecurityFilterChain security(HttpSecurity http) throws Exception {
        http.authorizeHttpRequests(auth->auth
                .requestMatchers("/api/v1/auth/csrf").permitAll()
                .requestMatchers(HttpMethod.GET,"/api/v1/**").hasAnyRole("ADMIN","READER")
                .requestMatchers("/api/v1/**").hasRole("ADMIN")
                .anyRequest().permitAll())
            .requestCache(cache->cache.disable())
            .formLogin(form->form.loginProcessingUrl("/api/v1/auth/login")
                    .successHandler((req,res,auth)->res.setStatus(204))
                    .failureHandler((req,res,e)->problem(res,401,"AUTHENTICATION_FAILED","Sign-in failed."))
                    .permitAll())
            .logout(logout->logout.logoutUrl("/api/v1/auth/logout")
                    .logoutSuccessHandler((req,res,auth)->res.setStatus(204)).permitAll())
            .exceptionHandling(errors->errors
                    .authenticationEntryPoint((req,res,e)->problem(res,401,"AUTHENTICATION_REQUIRED","Sign in to use the local API."))
                    .accessDeniedHandler((req,res,e)->problem(res,403,"ACCESS_DENIED","Permission denied or security token expired. Reload and try again.")));
        return http.build();
    }
    private static void problem(HttpServletResponse response,int status,String code,String detail) throws IOException {
        response.setStatus(status); response.setContentType("application/problem+json");
        response.getWriter().write("{\"type\":\"about:blank\",\"title\":\""+(status==401?"Unauthorized":"Forbidden")+"\",\"status\":"+status+",\"code\":\""+code+"\",\"detail\":\""+detail+"\"}");
    }
}
