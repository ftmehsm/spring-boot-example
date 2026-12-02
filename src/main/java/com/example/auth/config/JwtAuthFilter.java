package com.example.auth.config;


import com.example.auth.services.JwtUtil;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

import static org.springframework.http.HttpHeaders.AUTHORIZATION;


//وظیفه آن این است که درخواست ورودی را بررسی کند، JWT را از Header استخراج کند و در صورت معتبر بودن، کاربر را در Spring Security احراز هویت کند.
//@Component
@RequiredArgsConstructor
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;
    private final UserDetailsService userDetailsService;


    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getServletPath();

        return path.startsWith("/auth/")
                || path.startsWith("/h2-console/")
                || path.startsWith("/swagger-ui/")
                || path.equals("/swagger-ui.html")
                || path.startsWith("/v3/api-docs/");
    }



    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
        final String authHeader = request.getHeader(AUTHORIZATION);
        final String userEmail;
        final String jwt;

        if(authHeader == null || !authHeader.startsWith("Bearer ")){
            filterChain.doFilter(request,response);
            return;
        }

        jwt = authHeader.substring(7);
        userEmail = jwtUtil.extractUsername(jwt);

        //«اگر از JWT شناسه کاربر استخراج شده و این درخواست هنوز احراز هویت نشده است، اطلاعات کاربر را از دیتابیس دریافت کن.»
        if(userEmail != null && SecurityContextHolder.getContext().getAuthentication() == null){

            UserDetails userDetails =
                    userDetailsService.loadUserByUsername(userEmail);
            if(jwtUtil.validateToken(jwt,userDetails)){
                //این شیء در اینجا برای ثبت Authentication بعد از اعتبارسنجی JWT استفاده می‌شود
                UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(userDetails,null , userDetails.getAuthorities());

                //این قسمت اطلاعات تکمیلی درخواست HTTP را به Authentication اضافه می‌کند.
                authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(authToken);
            }
        }
        //این دستور درخواست را به فیلتر بعدی در زنجیره Spring Security منتقل می‌کند.
        filterChain.doFilter(request,response);
    }
}
