package com.example.kda.model;
import jakarta.persistence.*;
import java.util.UUID;
@Entity @Table(name="organizations")
public class Organization
{
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
 private Long id;
 @Column(nullable=false)
 private String name;
 @Column(nullable=false, unique=true)
 private String email;
 @Column(nullable=false)
 private String passwordHash;
 @Column(nullable=false, unique=true, length=64)
 private String assistantToken=UUID.randomUUID()
         .toString().replace("-","");
 protected Organization(){}
 public Organization(String name,String email,String passwordHash)
 {
  this.name=name;
  this.email=email;
  this.passwordHash=passwordHash;
 }
 public Long getId()
 {
  return id;
 }
 public String getName()
 {
  return name;
 }
 public String getEmail()
 {
  return email;
 }
 public String getPasswordHash()
 {
  return passwordHash;
 }
 public String getAssistantToken()
 {
  return assistantToken;
 }
 public void regenerateToken()
 {
  assistantToken=UUID.randomUUID().toString().replace("-","");
 }
}
