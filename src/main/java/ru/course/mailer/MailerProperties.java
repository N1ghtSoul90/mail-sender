package ru.course.mailer;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.nio.file.Path;
import java.util.Objects;

@ConfigurationProperties(prefix = "app")
public record MailerProperties(
        String subject,
        String greeting,
        @DefaultValue("") String fromName,
        @DefaultValue("2000") long delayMs,
        Path recipientsFile,
        Path messageFile,
        Path credentialsFile) {

    public MailerProperties {
        Objects.requireNonNull(subject, "Не задан параметр app.subject");
        Objects.requireNonNull(greeting, "Не задан параметр app.greeting");
        Objects.requireNonNull(recipientsFile, "Не задан параметр app.recipients-file");
        Objects.requireNonNull(messageFile, "Не задан параметр app.message-file");
        Objects.requireNonNull(credentialsFile, "Не задан параметр app.credentials-file");
    }
}
