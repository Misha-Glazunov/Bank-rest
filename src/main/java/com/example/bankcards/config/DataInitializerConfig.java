package com.example.bankcards.config;

import com.example.bankcards.entity.User;
import com.example.bankcards.entity.enums.Role;
import com.example.bankcards.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
@RequiredArgsConstructor
@Slf4j
public class DataInitializerConfig {

    private final PasswordEncoder passwordEncoder;

    @Bean
    public CommandLineRunner initData(UserRepository userRepository) {
        return args -> {
            // Проверяем, существует ли администратор
            if (userRepository.findByUsername("admin").isEmpty()) {
                User admin = new User();
                admin.setUsername("admin");
                admin.setPassword(passwordEncoder.encode("admin123"));
                admin.setEmail("admin@bankcards.com");
                admin.setFirstName("Admin");
                admin.setLastName("System");
                admin.setRole(Role.ROLE_ADMIN);
                admin.setActive(true);

                userRepository.save(admin);
                log.info("Default admin user created: admin/admin123");
            }

            // Создаем тестового пользователя, если не существует
            if (userRepository.findByUsername("user").isEmpty()) {
                User user = new User();
                user.setUsername("user");
                user.setPassword(passwordEncoder.encode("user123"));
                user.setEmail("user@bankcards.com");
                user.setFirstName("John");
                user.setLastName("Doe");
                user.setRole(Role.ROLE_USER);
                user.setActive(true);

                userRepository.save(user);
                log.info("Default user created: user/user123");
            }
        };
    }
}