package com.dustu.store;

import com.dustu.common.error.ConstraintErrors;
import com.dustu.common.error.ErrorCode;
import java.util.Map;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class StoreModuleConfig {

    @Bean
    ConstraintErrors storeConstraintErrors() {
        return new ConstraintErrors(Map.of("ux_store_application_pending", ErrorCode.APPLICATION_ALREADY_PENDING));
    }
}
