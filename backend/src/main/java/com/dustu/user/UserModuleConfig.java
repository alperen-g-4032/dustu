package com.dustu.user;

import com.dustu.common.error.ConstraintErrors;
import com.dustu.common.error.ErrorCode;
import java.util.Map;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class UserModuleConfig {

    @Bean
    ConstraintErrors userConstraintErrors() {
        return new ConstraintErrors(Map.of("ux_user_email", ErrorCode.EMAIL_ALREADY_EXISTS));
    }
}
