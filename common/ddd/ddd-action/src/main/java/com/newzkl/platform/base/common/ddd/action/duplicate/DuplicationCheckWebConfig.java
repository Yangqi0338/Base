package com.newzkl.platform.base.common.ddd.action.duplicate;

import com.newzkl.platform.base.common.ddd.model.duplicate.DuplicationCheckStore;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 重复提交拦截器注册
 *
 * @author KC
 */
@Configuration
@RequiredArgsConstructor
public class DuplicationCheckWebConfig implements WebMvcConfigurer {

    private final DuplicationCheckStore duplicationCheckStore;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new DuplicationCheckInterceptor(duplicationCheckStore)).addPathPatterns("/**");
    }
}
