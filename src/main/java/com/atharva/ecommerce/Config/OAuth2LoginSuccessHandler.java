package com.atharva.ecommerce.Config;

import com.atharva.ecommerce.Model.User;
import com.atharva.ecommerce.Repository.UserRepository;
import com.atharva.ecommerce.Service.CartService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class OAuth2LoginSuccessHandler implements AuthenticationSuccessHandler {

    private final UserRepository userRepository;
    private final JwtProvider jwtProvider;
    private final CartService cartService;

    // Frontend URL — change for production
    private static final String FRONTEND_URL = "https://intellishopy.vercel.app";

    public OAuth2LoginSuccessHandler(UserRepository userRepository,
                                     JwtProvider jwtProvider,
                                     CartService cartService) {
        this.userRepository = userRepository;
        this.jwtProvider = jwtProvider;
        this.cartService = cartService;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request,
                                        HttpServletResponse response,
                                        Authentication authentication) throws IOException, ServletException {

        OAuth2User oAuth2User = (OAuth2User) authentication.getPrincipal();

        String email = oAuth2User.getAttribute("email");
        String firstName = oAuth2User.getAttribute("given_name");
        String lastName = oAuth2User.getAttribute("family_name");


        User user = userRepository.findByEmail(email);

        if (user == null) {

            user = new User();
            user.setEmail(email);
            user.setFirstName(firstName != null ? firstName : "");
            user.setLastName(lastName != null ? lastName : "");
            // No password for OAuth users — set a random unusable password
            user.setPassword("OAUTH2_USER_NO_PASSWORD");
            user.setRole("CUSTOMER");

            User savedUser = userRepository.save(user);


            cartService.createCart(savedUser);

            user = savedUser;
        }


        Authentication jwtAuth = new UsernamePasswordAuthenticationToken(
                user.getEmail(), null, new java.util.ArrayList<>()
        );
        String token = jwtProvider.generateToken(jwtAuth);

        // YOUR BACKEND tells the browser: "Go to this frontend URL"
        response.sendRedirect(FRONTEND_URL + "/oauth/callback?token=" + token);
        //       ^^^^^^^^^^^^^^
        //       This is a BACKEND redirect! The server sends an HTTP 302 response
        //       and the browser automatically navigates to this URL
    }
}