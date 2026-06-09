package tr.edu.hacettepe.internflow.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@RequiredArgsConstructor // JwtAuthenticationFilter'ı inject edebilmek için ekledik
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthFilter;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // 1. CORS ayarları
                .cors(Customizer.withDefaults())

                // 2. REST API olduğu için CSRF'ye gerek yok
                .csrf(AbstractHttpConfigurer::disable)

                // 3. Oturum tutmuyoruz (stateless REST). Her istekte token kontrol edilecek.
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

                // 4. Endpoint yetkilendirme kuralları
                .authorizeHttpRequests(auth -> auth
                        // Auth altındaki login vb. işlemlere herkes (token olmadan) erişebilir
                        .requestMatchers("/api/v1/auth/**").permitAll()

                        // Örnek: Sadece ADMIN rolündekiler erişebilir
                        // .requestMatchers("/api/v1/admin/**").hasRole("ADMIN")

                        // Geri kalan TÜM isteklere erişmek için geçerli bir token ŞARTTIR
                        .anyRequest().authenticated()
                )

                // 5. Filtremizi Spring Security'nin standart şifre kontrol filtresinden ÖNCE çalıştırıyoruz
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}