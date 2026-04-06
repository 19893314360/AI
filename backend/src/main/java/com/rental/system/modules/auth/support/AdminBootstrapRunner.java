package com.rental.system.modules.auth.support;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.rental.system.modules.auth.entity.UserEntity;
import com.rental.system.modules.auth.mapper.UserMapper;
import java.time.LocalDateTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class AdminBootstrapRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrapRunner.class);

    private final AdminBootstrapProperties properties;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    public AdminBootstrapRunner(
        AdminBootstrapProperties properties,
        UserMapper userMapper,
        PasswordEncoder passwordEncoder
    ) {
        this.properties = properties;
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!properties.enabled()) {
            return;
        }

        Long count = userMapper.selectCount(new LambdaQueryWrapper<UserEntity>()
            .eq(UserEntity::getUsername, properties.username()));
        if (count != null && count > 0) {
            return;
        }

        UserEntity user = new UserEntity();
        user.setUsername(properties.username());
        user.setPasswordHash(passwordEncoder.encode(properties.password()));
        user.setRole(properties.role());
        user.setStatus("ENABLED");
        user.setCreatedAt(LocalDateTime.now());
        user.setUpdatedAt(LocalDateTime.now());
        userMapper.insert(user);

        log.info("Bootstrapped default admin account: {}", properties.username());
    }
}

