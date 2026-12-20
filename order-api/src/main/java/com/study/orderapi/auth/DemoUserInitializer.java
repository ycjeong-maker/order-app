package com.study.orderapi.auth;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** 부하 테스트(k6)와 시연용 demo 계정을 자동으로 만들어요. 운영에서는 DEMO_USER_ENABLED=false */
@Component
@ConditionalOnProperty(name = "app.demo-user.enabled", havingValue = "true")
public class DemoUserInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoUserInitializer.class);

    private final AuthService authService;
    private final UserRepository userRepository;
    private final String username;
    private final String password;

    public DemoUserInitializer(AuthService authService,
                               UserRepository userRepository,
                               @Value("${app.demo-user.username}") String username,
                               @Value("${app.demo-user.password}") String password) {
        this.authService = authService;
        this.userRepository = userRepository;
        this.username = username;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            if (!userRepository.existsByUsername(username)) {
                authService.signup(username, password);
                log.info("데모 계정 생성 username={}", username);
            }
        } catch (Exception e) {
            log.warn("데모 계정 생성 실패 (앱은 계속 실행): {}", e.getMessage());
        }
    }
}
