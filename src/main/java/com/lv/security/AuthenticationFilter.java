package com.lv.security;

import com.lv.service.UsersService;
import com.lv.shared.SpringApplicationContext;
import com.lv.shared.UserDto;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.util.StreamUtils;
import tools.jackson.databind.ObjectMapper;

import javax.crypto.SecretKey;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Date;
import java.util.Map;

import static com.lv.security.SecurityConstants.HEADER_STRING;
import static com.lv.security.SecurityConstants.TOKEN_PREFIX;
import static com.lv.security.SecurityConstants.TOKEN_SECRET;

public class AuthenticationFilter extends UsernamePasswordAuthenticationFilter {
    private final AuthenticationManager authenticationManager;

    public AuthenticationFilter(AuthenticationManager authenticationManager) {
        this.authenticationManager = authenticationManager;
    }

    @Override
    public Authentication attemptAuthentication(HttpServletRequest request,
                                                HttpServletResponse response) throws AuthenticationException {
        try {
            byte[] inputStreamBytes = StreamUtils.copyToByteArray(request.getInputStream());
            Map<String, String> jsonRequest = new ObjectMapper().readValue(inputStreamBytes, Map.class);

            return authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            jsonRequest.get("email"),
                            jsonRequest.get("password"),
                            new ArrayList<>())
            );
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    protected void successfulAuthentication(HttpServletRequest request,
                                            HttpServletResponse response,
                                            FilterChain chain,
                                            Authentication authResult) throws IOException, ServletException {
        String username = ((UserDetails) authResult.getPrincipal()).getUsername();

        byte[] secretKyBytes = TOKEN_SECRET.getValue().getBytes();
        SecretKey secretKey = Keys.hmacShaKeyFor(secretKyBytes);

        String token = Jwts.builder()
                .subject(username)
                .expiration(new Date(System.currentTimeMillis() + (long) 864000000))
                .signWith(secretKey)
                .compact();

        // Get UserId:
        UsersService usersService = (UsersService) SpringApplicationContext.getBean("usersService");
        UserDto userDto = usersService.getUser(username);

        response.addHeader(HEADER_STRING.getValue(), TOKEN_PREFIX.getValue() + token);
        response.addHeader("UserID", userDto.getUserId());
    }
}
