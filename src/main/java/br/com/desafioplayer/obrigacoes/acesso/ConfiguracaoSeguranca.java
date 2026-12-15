package br.com.desafioplayer.obrigacoes.acesso;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.RequestCacheConfigurer;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.csrf.CsrfFilter;

@Configuration(proxyBeanMethods = false)
class ConfiguracaoSeguranca {

    @Bean
    PasswordEncoder codificadorDeSenhas() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    @Bean
    SecurityFilterChain seguranca(HttpSecurity http, ContaService contas, PasswordEncoder senhas) throws Exception {
        DaoAuthenticationProvider provedor = new DaoAuthenticationProvider(contas);
        provedor.setPasswordEncoder(senhas);

        return http
                .authenticationProvider(provedor)
                .addFilterBefore(new SessaoAtivaFilter(contas), CsrfFilter.class)
                .requestCache(RequestCacheConfigurer::disable)
                .exceptionHandling(erros -> erros.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
                .authorizeHttpRequests(rotas -> rotas
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(HttpMethod.GET, "/actuator/health", "/api/sessao/csrf").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/sessao/cadastro").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/sessao/convite").hasAnyRole("FUNCIONARIO", "GESTOR_EMPRESA")
                        .requestMatchers("/api/acessos/**").hasRole("ADMINISTRADOR")
                        .requestMatchers(HttpMethod.GET, "/api/usuarios", "/api/usuarios/*")
                        .hasAnyRole("ADMINISTRADOR", "FUNCIONARIO", "GESTOR_EMPRESA")
                        .requestMatchers(HttpMethod.GET, "/api/sessao", "/api/empresas", "/api/empresas/*",
                                "/api/obrigacoes", "/api/obrigacoes/*",
                                "/api/obrigacoes/*/anexos", "/api/obrigacoes/*/anexos/*").authenticated()
                        .requestMatchers(HttpMethod.POST, "/api/empresas").hasRole("ADMINISTRADOR")
                        .requestMatchers(HttpMethod.POST, "/api/usuarios").hasAnyRole("ADMINISTRADOR", "GESTOR_EMPRESA")
                        .requestMatchers(HttpMethod.PUT, "/api/empresas/*", "/api/usuarios/*").hasAnyRole("ADMINISTRADOR", "GESTOR_EMPRESA")
                        .requestMatchers(HttpMethod.POST, "/api/obrigacoes").hasAnyRole("ADMINISTRADOR", "GESTOR_EMPRESA")
                        .requestMatchers(HttpMethod.POST, "/api/obrigacoes/*/anexos")
                        .hasAnyRole("ADMINISTRADOR", "FUNCIONARIO", "GESTOR_EMPRESA")
                        .requestMatchers(HttpMethod.PUT, "/api/obrigacoes/*")
                        .hasAnyRole("ADMINISTRADOR", "GESTOR_EMPRESA")
                        .requestMatchers(HttpMethod.PATCH, "/api/obrigacoes/*/status")
                        .hasAnyRole("ADMINISTRADOR", "GESTOR_EMPRESA")
                        .anyRequest().denyAll())
                .formLogin(login -> login
                        .loginPage("/api/sessao/login")
                        .loginProcessingUrl("/api/sessao/login")
                        .successHandler((requisicao, resposta, autenticacao) -> resposta.setStatus(HttpServletResponse.SC_NO_CONTENT))
                        .failureHandler((requisicao, resposta, excecao) -> resposta.setStatus(HttpServletResponse.SC_UNAUTHORIZED))
                        .permitAll())
                .logout(logout -> logout.logoutUrl("/api/sessao/sair")
                        .logoutSuccessHandler((requisicao, resposta, autenticacao) -> resposta.setStatus(HttpServletResponse.SC_NO_CONTENT)))
                .build();
    }
}
