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
 * Creating and reading JWTs (JSON Web Tokens).
 *
 * What is a JWT? A string with three parts: header.payload.signature
 *  - the payload says "this token belongs to shashi@example.com and is valid for 2 hours"
 *  - the signature is built with the server's secret, so nobody can change the payload
 *    (if they do, the signature no longer matches)
 *
 * The server keeps no session: every request carries the token and the server
 * trusts it after checking the signature. This is called "stateless authentication".
 */
@Service
public class JwtService {

    private final Key signingKey;
    private final long expiryMillis;

    public JwtService(@Value("${app.jwt.secret}") String secret,
                      @Value("${app.jwt.expiry-minutes:120}") long expiryMinutes) {
        // Turn the secret string into an HMAC key (it must be at least 32 characters)
        this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expiryMillis = expiryMinutes * 60_000L;
    }

    /** Create a new token: email as the subject, plus an expiry time */
    public String generateToken(User user) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + expiryMillis);

        return Jwts.builder()
                .setSubject(user.getEmail())
                .claim("name", user.getName())      // extra info (the frontend can use it)
                .setIssuedAt(now)
                .setExpiration(expiry)
                .signWith(signingKey, SignatureAlgorithm.HS256)
                .compact();
    }

    /** Read the email out of a token. A bad or expired token throws an exception. */
    public String extractEmail(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(signingKey)
                .build()
                .parseClaimsJws(token)
                .getBody()
                .getSubject();
    }

    /** Is the token valid (correct signature and not expired)? */
    public boolean isValid(String token) {
        try {
            extractEmail(token);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }
}
