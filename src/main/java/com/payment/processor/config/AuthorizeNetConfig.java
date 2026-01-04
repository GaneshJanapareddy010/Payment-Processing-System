package com.payment.processor.config;

import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

@Configuration
@Getter
public class AuthorizeNetConfig {
    
    @Value("${authorize.net.api.login.id}")
    private String apiLoginId;
    
    @Value("${authorize.net.transaction.key}")
    private String transactionKey;
    
    @Value("${authorize.net.environment}")
    private String environment;
    
    public boolean isSandbox() {
        return "sandbox".equalsIgnoreCase(environment);
    }
}

