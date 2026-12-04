package com.example.kda.config;
import com.example.kda.security.AuthFilter;
import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.config.http.SessionCreationPolicy;
@Configuration
public class SecurityConfig {
 @Bean SecurityFilterChain filterChain(HttpSecurity http,AuthFilter filter)throws Exception
 {
  return http.csrf(c->c.disable())
          .sessionManagement(s->s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
   .authorizeHttpRequests(
           a->a.requestMatchers("/api/auth/**","/api/ask",
                           "/api/public/**","/assistant/**","/assistant.html",
                           "/h2-console/**").permitAll()
                   .anyRequest().authenticated())
   .headers(h->h.frameOptions(f->f.disable()))
   .addFilterBefore(filter,
           org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter.class)
          .build();
 }
}
