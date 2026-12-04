
package com.example.kda.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

@Component
public class AuthFilter extends OncePerRequestFilter {

 private final JwtService jwt;

 public AuthFilter(JwtService jwt) {
  this.jwt = jwt;
 }

 @Override
 protected void doFilterInternal(
         HttpServletRequest req,
         HttpServletResponse res,
         FilterChain chain
 ) throws ServletException, IOException {

  String header = req.getHeader("Authorization");

  if (header != null && header.startsWith("Bearer ")) {

   String token = header.substring(7);

   Optional<String> subject = jwt.subject(token);

   if (subject.isEmpty()) {
    res.sendError(
            HttpServletResponse.SC_UNAUTHORIZED,
            "Invalid or expired JWT token"
    );
    return;
   }

   String orgId = subject.get();

   // Store organization ID for controller access
   req.setAttribute("orgId", Long.valueOf(orgId));

   // Create authenticated Spring Security user
   UsernamePasswordAuthenticationToken authentication =
           new UsernamePasswordAuthenticationToken(
                   orgId,
                   null,
                   List.of(
                           new SimpleGrantedAuthority("ROLE_ADMIN")
                   )
           );

   // Set authentication in SecurityContext
   SecurityContext context =
           SecurityContextHolder.createEmptyContext();

   context.setAuthentication(authentication);

   SecurityContextHolder.setContext(context);
  }

  chain.doFilter(req, res);
 }
}
