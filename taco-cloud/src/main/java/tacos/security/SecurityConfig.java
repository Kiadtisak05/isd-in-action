package tacos.security;

import java.util.Set;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.savedrequest.HttpSessionRequestCache;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.AndRequestMatcher;
import org.springframework.security.web.util.matcher.MediaTypeRequestMatcher;

import tacos.User;
import tacos.data.UserRepository;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

  @Bean
  public PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder();
  }

  @Bean
  public UserDetailsService userDetailsService(UserRepository userRepo) {
    return username -> {
      User user = userRepo.findByUsername(username);
      if (user != null) {
        return user;
      }
      throw new UsernameNotFoundException("User '" + username + "' not found");
    };
  }

  @Bean
  public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
    return http
        .requestCache(cache -> cache.requestCache(pageRequestCache()))
        .authorizeHttpRequests(auth -> auth
            .requestMatchers("/design", "/cart/**", "/orders/**").hasRole("USER")
            .requestMatchers("/", "/login", "/register").permitAll()
            .requestMatchers("/styles.css", "/images/**", "/favicon.ico").permitAll()
            // "/error" must be public: otherwise a missing public file (e.g. an image)
            // makes Spring forward an anonymous user to /error, which is then
            // treated as a protected page and sends them to the login form
            .requestMatchers("/error").permitAll()
            .anyRequest().authenticated())
        .formLogin(form -> form
            .loginPage("/login")
            .defaultSuccessUrl("/design"))
        .logout(logout -> logout.logoutSuccessUrl("/"))
        .build();
  }

  /**
   * Remembers the page an anonymous user tried to open, so login can send them back.
   *
   * Only real page navigations (GET asking for HTML) are remembered. A custom
   * cache does not get Spring Security's default filter, so without this the
   * browser's own background requests (favicon.ico, icons, JSON) would become
   * the after-login target. It also leaves "?continue" off the redirect URL.
   */
  private static HttpSessionRequestCache pageRequestCache() {
    MediaTypeRequestMatcher acceptsHtml = new MediaTypeRequestMatcher(MediaType.TEXT_HTML);
    acceptsHtml.setIgnoredMediaTypes(Set.of(MediaType.ALL));

    HttpSessionRequestCache requestCache = new HttpSessionRequestCache();
    requestCache.setRequestMatcher(new AndRequestMatcher(
        PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.GET, "/**"),
        acceptsHtml));
    requestCache.setMatchingRequestParameterName(null);
    return requestCache;
  }

}
