package com.skillsync.config;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.skillsync.dto.ApiResponse;
import com.skillsync.security.UserDetailsServiceImpl;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.*;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.*;
import org.springframework.security.web.csrf.*;
import org.springframework.web.cors.*;
import java.util.*;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {
    private final UserDetailsServiceImpl userDetailsService;
    private final ObjectMapper objectMapper;
    @Value("${skillsync.cors.allowed-origin-patterns}")
    private String origins;
    public SecurityConfig(UserDetailsServiceImpl userDetailsService,ObjectMapper objectMapper){this.userDetailsService=userDetailsService;this.objectMapper=objectMapper;}
    @Bean public PasswordEncoder passwordEncoder(){return new BCryptPasswordEncoder();}
    @Bean public AuthenticationProvider authenticationProvider(PasswordEncoder encoder){
        DaoAuthenticationProvider provider=new DaoAuthenticationProvider(userDetailsService);
        provider.setPasswordEncoder(encoder);
        return provider;
    }
    @Bean public AuthenticationManager authenticationManager(AuthenticationConfiguration configuration)throws Exception{return configuration.getAuthenticationManager();}
    @Bean public SecurityFilterChain filterChain(HttpSecurity http)throws Exception{
        CookieCsrfTokenRepository csrfRepo=CookieCsrfTokenRepository.withHttpOnlyFalse();
        csrfRepo.setCookieName("XSRF-TOKEN");
        csrfRepo.setHeaderName("X-CSRF-TOKEN");
        CsrfTokenRequestAttributeHandler handler=new CsrfTokenRequestAttributeHandler();
        handler.setCsrfRequestAttributeName(null);
        HttpSessionSecurityContextRepository sessionRepo=new HttpSessionSecurityContextRepository();
        sessionRepo.setAllowSessionCreation(true);
        http.cors(cors->cors.configurationSource(corsSource()))
            .csrf(csrf->csrf.csrfTokenRepository(csrfRepo).csrfTokenRequestHandler(handler))
            .sessionManagement(session->session.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED).maximumSessions(1).maxSessionsPreventsLogin(false))
            .securityContext(context->context.securityContextRepository(new DelegatingSecurityContextRepository(sessionRepo,new RequestAttributeSecurityContextRepository())))
            .authorizeHttpRequests(auth->auth
                .requestMatchers("/api/auth/register","/api/auth/verify-email","/api/auth/resend-otp","/api/auth/login","/api/auth/forgot-password","/api/auth/verify-reset-otp","/api/auth/reset-password","/api/auth/csrf").permitAll()
                .requestMatchers(org.springframework.http.HttpMethod.GET, "/api/career-roles", "/api/career-roles/**").permitAll()
                .requestMatchers("/api/auth/logout","/api/auth/change-password","/api/auth/me").authenticated()
                .anyRequest().authenticated())
            .exceptionHandling(ex->ex.authenticationEntryPoint((request,response,exception)->write(response,HttpStatus.UNAUTHORIZED,"Authentication is required"))
                .accessDeniedHandler((request,response,exception)->write(response,HttpStatus.FORBIDDEN,"You do not have permission")));
        return http.build();
    }
    @Bean public CorsConfigurationSource corsSource(){
        CorsConfiguration config=new CorsConfiguration();
        config.setAllowedOriginPatterns(Arrays.stream(origins.split(",")).map(String::trim).filter(v->!v.isEmpty()).toList());
        config.setAllowedMethods(List.of("GET","POST","PUT","PATCH","DELETE","OPTIONS"));
        config.setAllowedHeaders(List.of("Content-Type", "X-CSRF-TOKEN"));
        config.setExposedHeaders(List.of("Set-Cookie","X-CSRF-TOKEN"));
        config.setAllowCredentials(true);
        UrlBasedCorsConfigurationSource source=new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**",config);
        return source;
    }
    private void write(HttpServletResponse response,HttpStatus status,String message)throws java.io.IOException{
        response.setStatus(status.value());response.setContentType("application/json");response.setCharacterEncoding("UTF-8");
        objectMapper.writeValue(response.getOutputStream(),ApiResponse.failure(message));
    }
}
