package za.co.gracekin.discovery;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
@Configuration
public class DiscoveryConfig {
    @Bean DiscoveryStore discoveryStore() { return new DiscoveryStore(); }
}
