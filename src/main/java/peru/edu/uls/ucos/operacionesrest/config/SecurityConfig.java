package peru.edu.uls.ucos.operacionesrest.config;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.security.web.csrf.HttpSessionCsrfTokenRepository;

@Configuration
public class SecurityConfig {

    @Bean
    public AuthenticationManager authenticationManager(
            UserDetailsService userDetailsService,
            PasswordEncoder passwordEncoder) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder);
        return new ProviderManager(provider);
    }

    @Bean
    public SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    public CsrfTokenRepository csrfTokenRepository() {
        return new HttpSessionCsrfTokenRepository();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            SecurityContextRepository securityContextRepository,
            CsrfTokenRepository csrfTokenRepository) throws Exception {
        http
                .cors(cors -> {})
                .csrf(csrf -> csrf.csrfTokenRepository(csrfTokenRepository))
                .securityContext(context -> context.securityContextRepository(securityContextRepository))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED))
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                // Reglas por ROL. Las reglas de "dueño" (un cliente solo ve lo suyo)
                // se validan en los servicios con UsuarioActual.
                .authorizeHttpRequests(authorize -> authorize
                        // ---------- Público ----------
                        .requestMatchers("/api/auth/signup", "/api/auth/login", "/api/auth/csrf").permitAll()

                        // ---------- Solo EMPLEADO: abastecimiento ----------
                        .requestMatchers(
                                "/api/compras/**",
                                "/api/detalle-compras/**",
                                "/api/proveedores/**").hasRole("EMPLEADO")

                        // ---------- Solo EMPLEADO: catálogos (crear, editar, eliminar) ----------
                        .requestMatchers(HttpMethod.POST, "/api/categorias/**", "/api/productos/**").hasRole("EMPLEADO")
                        .requestMatchers(HttpMethod.PUT, "/api/categorias/**", "/api/productos/**").hasRole("EMPLEADO")
                        .requestMatchers(HttpMethod.DELETE, "/api/categorias/**", "/api/productos/**").hasRole("EMPLEADO")

                        // ---------- Solo EMPLEADO: gestión de clientes ----------
                        .requestMatchers(HttpMethod.GET,
                                "/api/clientes",
                                "/api/clientes/documento/**",
                                "/api/clientes/ventas-mayores/**",
                                "/api/clientes/compraron-producto/**").hasRole("EMPLEADO")
                        .requestMatchers(HttpMethod.PUT, "/api/clientes/*/rol/empleado").hasRole("EMPLEADO")
                        .requestMatchers(HttpMethod.DELETE, "/api/clientes/**").hasRole("EMPLEADO")

                        // ---------- Solo EMPLEADO: ver carritos, pedidos y ventas de TODOS los clientes ----------
                        .requestMatchers(HttpMethod.POST, "/api/carritos").hasRole("EMPLEADO")
                        .requestMatchers(HttpMethod.GET, "/api/carritos/documento/**").hasRole("EMPLEADO")
                        .requestMatchers(HttpMethod.GET,
                                "/api/pedidos",
                                "/api/pedidos/estado/**",
                                "/api/pedidos/documento/**").hasRole("EMPLEADO")
                        .requestMatchers(HttpMethod.GET,
                                "/api/ventas",
                                "/api/ventas/estado/**",
                                "/api/ventas/producto/**").hasRole("EMPLEADO")

                        // ---------- Cualquier usuario con sesión (CLIENTE o EMPLEADO) ----------
                        .anyRequest().authenticated())
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint((request, response, exception) ->
                                escribirError(response, HttpStatus.UNAUTHORIZED, "Debes iniciar sesión."))
                        .accessDeniedHandler((request, response, exception) ->
                                escribirError(response, HttpStatus.FORBIDDEN, "No tienes permiso para realizar esta operación.")));

        return http.build();
    }

    // Responde los errores de seguridad con el mismo formato JSON que GlobalExceptionHandler: {"error": "..."}
    private static void escribirError(HttpServletResponse response, HttpStatus status, String mensaje)
            throws IOException {
        response.setStatus(status.value());
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("{\"error\":\"" + mensaje + "\"}");
    }
}
