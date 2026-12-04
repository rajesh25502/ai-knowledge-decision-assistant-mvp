package com.example.kda.security;
import org.springframework.stereotype.Component; import java.util.*; import javax.crypto.Mac; import javax.crypto.spec.SecretKeySpec; import java.nio.charset.StandardCharsets;
@Component
public class JwtService {
 private static final String SECRET=System.getenv()
         .getOrDefault("JWT_SECRET","local-dev-secret-change-this-before-deploying-32chars");
 public String issue(String subject)
 {
  String head=enc("{\"alg\":\"HS256\",\"typ\":\"JWT\"}");
  String body=enc("{\"sub\":\""+subject+"\",\"exp\":"+(System.currentTimeMillis()/1000+86400)+"}");
  String data=head+"."+body;
  return data+"."+sign(data);
 }
 public Optional<String> subject(String token)
 {
  try
  {
   String[] p=token.split("\\.");
   if(p.length!=3||!sign(p[0]+"."+p[1]).equals(p[2]))
    return Optional.empty();
   String payload=new String(Base64.getUrlDecoder().decode(p[1]),StandardCharsets.UTF_8);
   String sub=payload.split("\\\"sub\\\":\\\"")[1].split("\\\"")[0];
   long exp=Long.parseLong(payload.split("\\\"exp\\\":")[1].split("[}]")[0]);
   return exp>System.currentTimeMillis()/1000?Optional.of(sub):Optional.empty();
  }
  catch(Exception e)
  {
   return Optional.empty();
  }
 }
 private String sign(String s)
 {
  try
  {
   Mac m=Mac.getInstance("HmacSHA256");
   m.init(new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8),"HmacSHA256"));
   return Base64.getUrlEncoder().withoutPadding().encodeToString(m.doFinal(s.getBytes(StandardCharsets.UTF_8)));
  }
  catch(Exception e)
  {
   throw new IllegalStateException(e);
  }
 }
 private String enc(String s)
 {
  return Base64.getUrlEncoder().withoutPadding().encodeToString(s.getBytes(StandardCharsets.UTF_8));
 }
}
