package ru.course.mailer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

@Component
public class RecipientReader {

    private static final Logger log = LoggerFactory.getLogger(RecipientReader.class);
    private static final Pattern EMAIL =
            Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)+$");

    public List<Recipient> read(Path file) throws IOException {
        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        List<Recipient> result = new ArrayList<>();

        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            if (i == 0 && line.startsWith("﻿")) {
                line = line.substring(1);
            }
            line = line.trim();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }

            String[] parts = line.split("[;,]", 2);
            if (parts.length < 2 || parts[1].isBlank()) {
                log.warn("Строка {} пропущена (нет имени): {}", i + 1, line);
                continue;
            }

            String email = parts[0].trim();
            String name = parts[1].trim();
            if (!EMAIL.matcher(email).matches()) {
                log.warn("Строка {} пропущена (некорректный e-mail): {}", i + 1, email);
                continue;
            }
            result.add(new Recipient(name, email));
        }
        return result;
    }
}
