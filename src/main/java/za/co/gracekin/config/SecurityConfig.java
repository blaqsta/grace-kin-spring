package za.co.gracekin.config;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import za.co.gracekin.member.MemberRepository;
import za.co.gracekin.member.MemberService;
@Configuration
public class SecurityConfig {
    @Bean SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http.authorizeHttpRequests(auth->auth
            .requestMatchers("/","/login","/register","/css/**","/images/**","/js/**","/error").permitAll()
            .anyRequest().authenticated())
            .formLogin(form->form.loginPage("/login").loginProcessingUrl("/login").usernameParameter("email")
                .passwordParameter("password").defaultSuccessUrl("/dashboard",true).failureUrl("/login?error").permitAll())
            .logout(logout->logout.logoutUrl("/logout").logoutSuccessUrl("/login?logout")
                .invalidateHttpSession(true).deleteCookies("JSESSIONID").permitAll())
            .sessionManagement(session->session.sessionFixation(fixation->fixation.changeSessionId()))
            .headers(headers->headers.contentSecurityPolicy(csp->csp.policyDirectives(
                "default-src 'self'; img-src 'self'; style-src 'self'; script-src 'self'; object-src 'none'; base-uri 'self'; frame-ancestors 'none'; form-action 'self'")))
            .build();
    }
    @Bean PasswordEncoder passwordEncoder(){return new BCryptPasswordEncoder(12);}
    @Bean UserDetailsService userDetailsService(MemberRepository members){
        return email->members.findByEmail(MemberService.normalize(email))
            .map(m->User.withUsername(m.getEmail()).password(m.getPasswordHash()).roles("MEMBER").build())
            .orElseThrow(()->new UsernameNotFoundException("Invalid credentials"));
    }
}
