package com.example.kda.service;
import com.example.kda.model.Organization; import com.example.kda.repo.OrganizationRepository; import com.example.kda.security.JwtService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder; import org.springframework.stereotype.Service; import java.util.Map;
@Service public class AuthService {
 private final OrganizationRepository repo;
 private final JwtService jwt;
 private final BCryptPasswordEncoder encoder=new BCryptPasswordEncoder();
 public AuthService(OrganizationRepository r,JwtService j)
 {
  repo=r;
  jwt=j;
 }
 public Map<String,Object> register(String name,String email,String password)
 {
  if(repo.findByEmail(email).isPresent())
   throw new IllegalArgumentException("Email already registered");
  Organization o=repo.save(new Organization(name,email,encoder.encode(password)));
  return Map.of("token",jwt.issue(o.getId().toString()),"organization",o.getName());
 }
 public Map<String,Object> login(String email,String password)
 {
  Organization o=repo.findByEmail(email).orElseThrow(()->new IllegalArgumentException("Invalid email or password"));
  if(!encoder.matches(password,o.getPasswordHash()))
   throw new IllegalArgumentException("Invalid email or password");
  return Map.of("token",jwt.issue(o.getId().toString()),"organization",o.getName());
 }
}
