package vn.edu.ptithcm.consulting.security;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;
import com.fasterxml.jackson.databind.ObjectMapper;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.*;
import java.util.*;
import vn.edu.ptithcm.consulting.entity.User;
import vn.edu.ptithcm.consulting.entity.Role;
@Service
public class JwtService {
 private final byte[] secret; private final ObjectMapper json; private final Clock clock;
 public JwtService(@Value("${app.jwt-secret}") String secret,ObjectMapper json,Clock clock) {
  if(secret.getBytes(StandardCharsets.UTF_8).length<32) throw new IllegalArgumentException("JWT_SECRET phải có ít nhất 32 byte");
  this.secret=secret.getBytes(StandardCharsets.UTF_8); this.json=json; this.clock=clock;
 }
 private static String b64(byte[] data) { return Base64.getUrlEncoder().withoutPadding().encodeToString(data); }
 private byte[] sign(String data) throws Exception { Mac m=Mac.getInstance("HmacSHA256"); m.init(new SecretKeySpec(secret,"HmacSHA256")); return m.doFinal(data.getBytes(StandardCharsets.US_ASCII)); }
 public String issue(User u) {
  try { long now=clock.instant().getEpochSecond(); String head=b64(json.writeValueAsBytes(Map.of("alg","HS256","typ","JWT")));
   String body=b64(json.writeValueAsBytes(Map.of("sub",u.id.toString(),"userId",u.id,"role",u.role.name(),"iat",now,"exp",now+Duration.ofHours(8).toSeconds(),"iss","ptit-consulting")));
   return head+"."+body+"."+b64(sign(head+"."+body));
  } catch(Exception e) { throw new IllegalStateException(e); }
 }
 public Actor parse(String token) {
  try { String[] p=token.split("\\."); if(p.length!=3) throw new IllegalArgumentException();
   var h=json.readTree(Base64.getUrlDecoder().decode(p[0]));
   if(!"HS256".equals(h.path("alg").asText())||!MessageDigest.isEqual(sign(p[0]+"."+p[1]),Base64.getUrlDecoder().decode(p[2]))) throw new IllegalArgumentException();
   var c=json.readTree(Base64.getUrlDecoder().decode(p[1])); long now=clock.instant().getEpochSecond();
   if(!"ptit-consulting".equals(c.path("iss").asText())||!c.has("exp")||c.path("exp").asLong()<=now||c.path("iat").asLong()>now||c.path("exp").asLong()-c.path("iat").asLong()!=28800) throw new IllegalArgumentException();
   long id=c.path("userId").asLong(); if(id<1||!Long.toString(id).equals(c.path("sub").asText())) throw new IllegalArgumentException();
   return new Actor(id,Role.valueOf(c.path("role").asText()));
  } catch(Exception e) { throw new IllegalArgumentException("Token không hợp lệ hoặc đã hết hạn"); }
 }
}
