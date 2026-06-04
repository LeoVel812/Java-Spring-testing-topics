package com.lv.security;

import com.lv.io.UsersRepository;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.www.BasicAuthenticationFilter;

import javax.crypto.SecretKey;
import java.io.IOException;

import static com.lv.security.SecurityConstants.HEADER_STRING;
import static com.lv.security.SecurityConstants.TOKEN_PREFIX;
import static com.lv.security.SecurityConstants.TOKEN_SECRET;

public class AuthorizationFilter extends BasicAuthenticationFilter {
    private final UsersRepository usersRepository;

    public AuthorizationFilter(AuthenticationManager authenticationManager, UsersRepository usersRepository) {
        super(authenticationManager);
        this.usersRepository = usersRepository;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws IOException, ServletException {
        String header = request.getHeader(HEADER_STRING.getValue());

        if (header == null || !header.startsWith(TOKEN_PREFIX.getValue())) {
            chain.doFilter(request, response);
            return;
        }

        UsernamePasswordAuthenticationToken authentication = getAuthentication(request);
        SecurityContextHolder.getContext().setAuthentication(authentication);
        chain.doFilter(request, response);
    }

    private UsernamePasswordAuthenticationToken getAuthentication(HttpServletRequest request) {
        String token = request.getHeader(HEADER_STRING.getValue());

        if (token != null) {

            token = token.replace(TOKEN_PREFIX.getValue(), "");

            byte[] secretKeyBytes = TOKEN_SECRET.getValue().getBytes();
            SecretKey key = Keys.hmacShaKeyFor(secretKeyBytes);

            JwtParser parser = Jwts.parser()
                    .verifyWith(key)
                    .build();

            Claims claims = parser.parseSignedClaims(token).getPayload();
            String user = (String) claims.get("sub");

            if (user != null) {
                return new UsernamePasswordAuthenticationToken(user, null, null);
            }

            return null;
        }

        return null;
    }
}
