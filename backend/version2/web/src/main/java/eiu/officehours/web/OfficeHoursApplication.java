package eiu.officehours.web;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = "eiu.officehours")
@org.springframework.data.jpa.repository.config.EnableJpaRepositories(
        basePackages = "eiu.officehours.infrastructure.persistence")
@org.springframework.boot.context.properties.EnableConfigurationProperties(
        eiu.officehours.web.configuration.CorsProperties.class)
public class OfficeHoursApplication {
    public static void main(String[] args) {
        SpringApplication.run(OfficeHoursApplication.class, args);
    }
}
