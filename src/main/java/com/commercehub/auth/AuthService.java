package com.commercehub.auth;

import com.commercehub.common.ApiException;
import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import jakarta.validation.constraints.*;
import java.time.*;
import java.util.*;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    public record Signup(@NotBlank @Email @Size(max=160) String email,
        @NotBlank @Size(max=120) String name,@NotBlank @Size(min=10,max=72) String password){}
    public record Login(@NotBlank @Email @Size(max=160) String email,@NotBlank @Size(max=72) String password){}
    public record Profile(Long id,String email,String name,String role){}
    public record ProfileUpdate(@NotBlank @Size(max = 120) String name) {}
    public record Token(String token,String tokenType,long expiresInSeconds){}
    private final AccountRepository accounts;
    private final PasswordEncoder encoder;
    private final SessionStore sessions;
    private final SecretKey key;
    private final Duration ttl;
    public AuthService(AccountRepository accounts,PasswordEncoder encoder,SessionStore sessions,
                       @Value("${app.jwt.secret}") String encodedKey,@Value("${app.jwt.ttl-minutes}") long minutes){
        this.accounts=accounts;this.encoder=encoder;this.sessions=sessions;
        // A generated key is convenient for a single-process demo. Persistent deployments supply a base64 secret.
        key=encodedKey.isBlank()? Jwts.SIG.HS256.key().build():Keys.hmacShaKeyFor(Base64.getDecoder().decode(encodedKey));
        ttl=Duration.ofMinutes(minutes);
    }
    public static String normalize(String email){return email.strip().toLowerCase(Locale.ROOT);}
    @Transactional
    public Profile signup(Signup input){
        String email=normalize(input.email());
        if(accounts.existsByEmail(email))throw ApiException.conflict("Email already registered");
        return profile(accounts.save(new Account(email,input.name().strip(),encoder.encode(input.password()),Account.Role.CUSTOMER)));
    }
    public Token login(Login input){
        Account account=accounts.findByEmail(normalize(input.email())).orElseThrow(AuthService::invalidCredentials);
        if(!encoder.matches(input.password(),account.getPasswordHash()))throw invalidCredentials();
        Instant now=Instant.now();
        String jti=UUID.randomUUID().toString();
        String token=Jwts.builder().subject(account.getEmail()).id(jti).claim("role",account.getRole().name())
            .issuedAt(Date.from(now)).expiration(Date.from(now.plus(ttl))).signWith(key).compact();
        sessions.put(jti,account.getEmail(),ttl);
        return new Token(token,"Bearer",ttl.toSeconds());
    }
    public Profile profile(String email){return profile(accounts.findByEmail(email).orElseThrow(()->ApiException.missing("Account")));}
    @Transactional
    public Profile updateProfile(String email, ProfileUpdate update) {
        Account account = accounts.findByEmail(email).orElseThrow(() -> ApiException.missing("Account"));
        account.rename(update.name().strip());
        return profile(account);
    }
    private Profile profile(Account account){return new Profile(account.getId(),account.getEmail(),account.getName(),account.getRole().name());}
    public Claims verify(String token) {
        Claims claims=Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
        if(claims.getId()==null||!sessions.valid(claims.getId(),claims.getSubject()))throw new JwtException("Session expired");
        return claims;
    }
    public void logout(String token){sessions.remove(verify(token).getId());}
    private static ApiException invalidCredentials(){return new ApiException(HttpStatus.UNAUTHORIZED,"Invalid credentials");}
}
