package com.ms.app.Security;

import com.ms.app.repository.UsersRepository;
import com.ms.app.repository.UserRoleRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private final JwtService jwtService;
    private final UsersRepository userRepo;
    private final UserRoleRepository userRoleRepository;

    public JwtAuthenticationFilter(
            JwtService jwtService,
            UsersRepository userRepo,
            UserRoleRepository userRoleRepository) {
        this.jwtService = jwtService;
        this.userRepo = userRepo;
        this.userRoleRepository = userRoleRepository;
    }
    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }
        String token = header.substring(7);
        var claims = jwtService.extractClaims(token);
        String username = claims.map(claim -> claim.getSubject()).orElse(null);
        if (username != null && !username.isBlank()
                && SecurityContextHolder.getContext().getAuthentication() == null) {
            var user = userRepo.findByUsername(username).orElse(null);
            if (user != null) {
                var authorities = userRoleRepository.findRoleNamesByUserId(user.getId()).stream()
                        .map(roleName -> new SimpleGrantedAuthority("ROLE_" + roleName))
                        .toList();
                UsernamePasswordAuthenticationToken auth =
                        new UsernamePasswordAuthenticationToken(
                                user, null, authorities
                        );
                auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(auth);
            }
        }
        filterChain.doFilter(request, response);
    }
}
