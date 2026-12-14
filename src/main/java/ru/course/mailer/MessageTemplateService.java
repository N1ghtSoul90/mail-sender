package ru.course.mailer;

import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

@Component
public class MessageTemplateService {

    private final MailerProperties properties;

    public MessageTemplateService(MailerProperties properties) {
        this.properties = properties;
    }

    public String loadBody() throws IOException {
        String body = Files.readString(properties.messageFile(), StandardCharsets.UTF_8);
        if (body.startsWith("﻿")) {
            body = body.substring(1);
        }
        return body.strip();
    }

    public String render(String body, String name) {
        return properties.greeting().replace("{name}", name)
                + "\n\n"
                + body.replace("{name}", name);
    }
}
