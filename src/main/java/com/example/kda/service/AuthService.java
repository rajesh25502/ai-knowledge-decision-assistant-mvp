
package com.example.kda.service;

import com.example.kda.model.Organization;
import com.example.kda.repo.OrganizationRepository;
import com.example.kda.security.JwtService;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@Service
public class AuthService {

 private final OrganizationRepository repo;
 private final JwtService jwt;
 private final BCryptPasswordEncoder encoder =
         new BCryptPasswordEncoder();

 public AuthService(OrganizationRepository r, JwtService j) {
  repo = r;
  jwt = j;
 }

 // Register new organization
 public Map<String, Object> register(
         String name, String email, String password) {

  // Check whether email is already registered
  if (repo.findByEmail(email.trim()).isPresent()) {
   throw new ResponseStatusException(
           HttpStatus.CONFLICT,
           "An account with this email already exists. Please login."
   );
  }

  Organization organization = repo.save(
          new Organization(
                  name,
                  email.trim(),
                  encoder.encode(password)
          )
  );

  return Map.of(
          "success", true,
          "message", "Registration successful",
          "token", jwt.issue(organization.getId().toString()),
          "organization", organization.getName()
  );
 }

 // Login existing organization
 public Map<String, Object> login(String email, String password) {

  Organization organization = repo.findByEmail(email.trim())
          .orElseThrow(() -> new ResponseStatusException(
                  HttpStatus.UNAUTHORIZED,
                  "Invalid email or password. Please check your credentials."
          ));

  // Verify password
  if (!encoder.matches(password, organization.getPasswordHash())) {
   throw new ResponseStatusException(
           HttpStatus.UNAUTHORIZED,
           "Invalid email or password. Please check your credentials."
   );
  }

  return Map.of(
          "success", true,
          "message", "Login successful",
          "token", jwt.issue(organization.getId().toString()),
          "organization", organization.getName()
  );
 }
}
