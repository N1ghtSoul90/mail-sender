package ru.course.mailer;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class MailerApplication {

    public static void main(String[] args) {
        System.exit(SpringApplication.exit(SpringApplication.run(MailerApplication.class, args)));
    }
}
