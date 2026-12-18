package com.shashi.expensesplit.security;

import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.util.Date;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.shashi.expensesplit.model.User;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;

/**
 * JWT (JSON Web Token) banane aur padhne ka kaam.
 *
 * JWT kya hai? Ek string jisme 3 parts hote hain: header.payload.signature
 *  - payload me hum likhte hain "ye token shashi@example.com ka hai, aur 2 ghante tak valid hai"
 *  - signature server ke secret se banta hai, isliye koi payload badal nahi sakta
 *    (badlega to signature match nahi karega)
 *
 * Server session yaad nahi rakhta - har request me token aata hai aur server
 * signature check karke maan leta hai. Isko "stateless authentication" kehte hain.
 */
@Service
public class JwtService {

    private final Key signingKey;
    private final long expiryMillis;

    public JwtService(@Value("${app.jwt.secret}") String secret,
                      @Value("${app.jwt.expiry-minutes:120}") long expiryMinutes) {
        // Secret string ko HMAC key me badal dete hain (kam se kam 32 characters ka hona chahiye)
        this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expiryMillis = expiryMinutes * 60_000L;
    }

    /** Naya token banao: subject me email, aur expire time */
    public String generateToken(User user) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + expiryMillis);

        return Jwts.builder()
                .setSubject(user.getEmail())
                .claim("name", user.getName())      // extra info (frontend me kaam aata hai)
                .setIssuedAt(now)
                .setExpiration(expiry)
                .signWith(signingKey, SignatureAlgorithm.HS256)
                .compact();
    }

    /** Token se email nikalo. Token galat/expire ho to exception aata hai. */
    public String extractEmail(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(signingKey)
                .build()
                .parseClaimsJws(token)
                .getBody()
                .getSubject();
    }

    /** Token valid hai ya nahi (signature sahi + expire nahi hua) */
    public boolean isValid(String token) {
        try {
            extractEmail(token);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }
}
