package vn.edu.ptithcm.consulting.security;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.Base64;
/** SHA-256 prehash avoids BCrypt's 72-byte truncation for long and Vietnamese passwords. */
public final class BcryptPasswordEncoder implements PasswordEncoder {
 private final BCryptPasswordEncoder bcrypt=new BCryptPasswordEncoder();
 private String digest(CharSequence raw) { try { return Base64.getEncoder().encodeToString(MessageDigest.getInstance("SHA-256").digest(raw.toString().getBytes(StandardCharsets.UTF_8))); } catch(NoSuchAlgorithmException e) { throw new IllegalStateException(e); } }
 @Override public String encode(CharSequence raw) { return bcrypt.encode(digest(raw)); }
 @Override public boolean matches(CharSequence raw,String encoded) { return bcrypt.matches(digest(raw),encoded); }
}
