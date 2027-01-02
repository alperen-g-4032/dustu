package com.dustu.product;

import com.dustu.common.error.ConstraintErrors;
import com.dustu.common.error.ErrorCode;
import java.util.Map;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class ProductModuleConfig {

    @Bean
    ConstraintErrors productConstraintErrors() {
        return new ConstraintErrors(Map.of(
                "ux_category_name", ErrorCode.CATEGORY_NAME_EXISTS,
                "fk_categories_parent_id", ErrorCode.CATEGORY_IN_USE,
                "fk_products_category_id", ErrorCode.CATEGORY_IN_USE));
    }
}
