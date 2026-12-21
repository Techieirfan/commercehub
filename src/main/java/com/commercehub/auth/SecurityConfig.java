package com.commercehub.auth;

import io.jsonwebtoken.JwtException;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.List;
import org.springframework.context.annotation.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.filter.OncePerRequestFilter;

@Configuration
public class SecurityConfig {
    @Bean PasswordEncoder passwordEncoder(){return new BCryptPasswordEncoder();}
    @Bean SecurityFilterChain filterChain(HttpSecurity http,AuthService auth)throws Exception{
        return http.csrf(c->c.disable()).sessionManagement(s->s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(a->a
                .requestMatchers("/api/auth/signup","/api/auth/login","/actuator/health","/error").permitAll()
                .requestMatchers(org.springframework.http.HttpMethod.GET,"/api/products/**","/api/categories/**","/api/pickup-points/**").permitAll()
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                .anyRequest().authenticated())
            .exceptionHandling(e->e.authenticationEntryPoint((req,res,ex)->res.sendError(401)))
            .addFilterBefore(new BearerFilter(auth),UsernamePasswordAuthenticationFilter.class).build();
    }
    @Bean CommandLineRunner bootstrapAdmin(AccountRepository accounts, PasswordEncoder encoder,
            @Value("${app.admin.email}") String email,@Value("${app.admin.password}") String password){
        return args->{if(!email.isBlank()&&!password.isBlank()&&!accounts.existsByEmail(AuthService.normalize(email))){
            if(password.length()<10)throw new IllegalArgumentException("Admin password must be at least 10 characters");
            accounts.save(new Account(AuthService.normalize(email),"CommerceHub Admin",encoder.encode(password),Account.Role.ADMIN));
        }};
    }
    private static class BearerFilter extends OncePerRequestFilter{
        private final AuthService auth;
        BearerFilter(AuthService auth){this.auth=auth;}
        @Override protected void doFilterInternal(HttpServletRequest req,HttpServletResponse res,FilterChain chain)throws ServletException,IOException{
            String header=req.getHeader("Authorization");
            if(header!=null && header.startsWith("Bearer ")){
                try {
                    var claims=auth.verify(header.substring(7));
                    var role=claims.get("role",String.class);
                    SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                        claims.getSubject(),null,List.of(new SimpleGrantedAuthority("ROLE_"+role))));
                } catch(JwtException|IllegalArgumentException ex){SecurityContextHolder.clearContext();res.sendError(401,"Invalid or expired session");return;}
            }
            chain.doFilter(req,res);
        }
    }
}
