package com.mytutorial.onlineexammodule;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync // Enables background worker thread execution
public class OnlineExamModuleApplication {

    public static void main(String[] args) {
        SpringApplication.run(OnlineExamModuleApplication.class, args);
    }

    @Bean
    CommandLineRunner initDatabase(UserRepository userRepository, AdminRepository adminRepository) {
        return args -> {
            if (userRepository.findByUsername("munib_se") == null) {
                User student = new User();
                student.setUsername("munib_se");
                student.setPassword("password123");
                student.setEmail("abdulmunib42006@gmail.com");
                userRepository.save(student);
            }

            if (adminRepository.findByUsername("admin") == null) {
                Admin admin = new Admin();
                admin.setUsername("admin");
                admin.setPassword("admin123");
                admin.setEmail("admin@nexa.com");
                adminRepository.save(admin);
            }
        };
    }
}