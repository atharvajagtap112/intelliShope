package com.atharva.ecommerce.Config;

import io.jsonwebtoken.Claims;

import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.crypto.SecretKey;
import java.io.IOException;
import java.util.List;

public class JwtValidator extends OncePerRequestFilter {
    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return path.startsWith("/login/oauth2/")
                || path.startsWith("/oauth2/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
        String jwt= request.getHeader(JwtConstant.JWT_HEADER);








        if (jwt!=null){
           jwt=jwt.substring(7);
           try {
               SecretKey key= Keys.hmacShaKeyFor(JwtConstant.SECRET_KEY.getBytes());

               Claims claims= Jwts.parserBuilder().setSigningKey(key).build().parseClaimsJws(jwt).getBody();

               String email= String.valueOf( claims.get("email"));

               String authorities=String.valueOf( claims.get("authorities"));

               List<GrantedAuthority> auths= AuthorityUtils.commaSeparatedStringToAuthorityList(authorities);
               Authentication authentication=new UsernamePasswordAuthenticationToken(email,null,auths);

               SecurityContextHolder.getContext().setAuthentication(authentication);

           }
           catch (Exception e){
               // An expired or bad token must not break public pages (it used to
               // throw, giving a 500). Protected routes get a 401, which is what
               // makes the frontend refresh the token and retry.
               if (request.getRequestURI().startsWith("/api/")) {
                   response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                   return;
               }
           }
        }
        filterChain.doFilter(request, response);
    }


}
