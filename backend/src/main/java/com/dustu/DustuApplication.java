package com.dustu;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;

/** Oturum JWT ile yürür, Spring Security'nin kendi kullanıcı listesi kullanılmaz. */
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
@ConfigurationPropertiesScan
public class DustuApplication {

    public static void main(String[] args) {
        SpringApplication.run(DustuApplication.class, args);
    }
}
