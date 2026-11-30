package com.example.auth.services;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

@Service
public class JwtUtil {

    private final String secret = String.valueOf(Jwts.SIG.HS256.key().build());



    private SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(
                secret.getBytes(StandardCharsets.UTF_8)
        );
    }


    // Extract Username
    public String extractUsername(String token) {
        return extractClaim(token, Claims::getSubject);
    }

    public Date extractExpiration(String token) {
        return extractClaim(token, Claims::getExpiration);
    }


    //فقط اطلاعاتی را استخراج می‌کند که مشخص کرده‌ای.
    public <T> T extractClaim(
            String token,
            Function<Claims, T> claimsResolver) {

        final Claims claims = extractAllClaims(token);

        return claimsResolver.apply(claims);
    }

    // Extract Claims
    private Claims extractAllClaims(String token) {

        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    private boolean isTokenExpired(String token) {
        return extractExpiration(token).before(new Date());
    }

    //اطلاعات موردنیاز کاربر را دریافت می‌کند و توکن را درخواست می‌کند.
    public String generateToken(UserDetails userDetails) {
        //در این متد Map خالی است؛ بنابراین Claim اضافی به توکن داده نمی‌شود.
        Map<String,Object> claims = new HashMap<>();
        return createToken(claims , userDetails);
    }

    public String generateToken(UserDetails userDetails,Map<String , Object> claim) {
        //در اینجا می‌توانیم Claims دلخواه خودمان را به متد بدهیم.
        return createToken(claim , userDetails);
    }

    private String createToken(Map<String, Object> claims , UserDetails subject) {
        return Jwts.builder().claim("authorities",subject.getAuthorities()).claims(claims)
                .subject(subject.getUsername())
                .issuedAt(new Date(System.currentTimeMillis()))
                .expiration(new Date(System.currentTimeMillis() + TimeUnit.HOURS.toMillis(24)))
                .signWith(getSigningKey())
                .compact();
    }


    public Boolean validateToken(String token , UserDetails userDetails){
        final String ExtractedUserName = extractUsername(token);

        return (ExtractedUserName.equals(userDetails.getUsername()) && !isTokenExpired(token));
    }
}
