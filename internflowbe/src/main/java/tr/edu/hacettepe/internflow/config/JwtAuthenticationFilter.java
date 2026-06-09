package tr.edu.hacettepe.internflow.config; // veya .security

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import tr.edu.hacettepe.internflow.service.JwtService;
import io.jsonwebtoken.Claims;

import java.io.IOException;
import java.util.Collections;

@Component
@RequiredArgsConstructor

public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {

        // 1. İstek başlığından (Header) Authorization kısmını al
        final String authHeader = request.getHeader("Authorization");
        final String jwt;
        final String userEmail;

        // 2. Token yoksa veya "Bearer " ile başlamıyorsa filtreyi geç (Kayıt/Giriş sayfaları için normaldir)
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        // 3. "Bearer " kısmını atıp sadece token metnini al (7 karakter sonrasını alıyoruz)
        jwt = authHeader.substring(7);

        try {
            // 4. Token'dan e-postayı çıkar
            userEmail = jwtService.extractEmail(jwt);

            // 5. E-posta varsa ve kullanıcı henüz Spring Security Context'e eklenmemişse işlemlere başla
            if (userEmail != null && SecurityContextHolder.getContext().getAuthentication() == null) {

                // Token geçerliliğini kontrol et
                if (jwtService.isTokenValid(jwt)) {

                    // Token içindeki rolü alıyoruz (Önceki JwtService kodunda "role" olarak eklemiştik)
                    Claims claims = jwtService.extractAllClaims(jwt);
                    String role = claims.get("role", String.class);

                    // Spring Security'nin anlayacağı formatta yetki (rol) oluşturuyoruz
                    SimpleGrantedAuthority authority = new SimpleGrantedAuthority("ROLE_" + role);

                    // Kullanıcıyı sisteme yetkilendirilmiş olarak tanıtıyoruz
                    UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
                            userEmail,
                            null, // Şifreye artık gerek yok, token işimizi çözdü
                            Collections.singletonList(authority)
                    );

                    authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

                    // 6. Kullanıcıyı Security Context'e (Sistemin hafızasına) kaydet
                    SecurityContextHolder.getContext().setAuthentication(authToken);
                }
            }
        } catch (Exception e) {
            // Token süresi geçmiş veya hatalıysa, güvenlik nedeniyle SecurityContext'i temizliyoruz
            SecurityContextHolder.clearContext();
        }

        // 7. Filtre zincirine devam et (İsteği asıl gideceği Controller'a yolla)
        filterChain.doFilter(request, response);
    }
}