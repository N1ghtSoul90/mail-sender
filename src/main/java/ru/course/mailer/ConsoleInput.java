package ru.course.mailer;

import org.springframework.stereotype.Component;

import java.io.Console;
import java.util.Arrays;
import java.util.Scanner;

@Component
public class ConsoleInput {

    private static final String MASTER_ENV = "MAIL_MASTER_PASSWORD";

    private Scanner scanner;

    public String readLine(String prompt) {
        Console console = System.console();
        if (console != null) {
            return console.readLine(prompt);
        }
        System.out.print(prompt);
        return scanner().nextLine().trim();
    }

    public char[] readSecret(String prompt) {
        Console console = System.console();
        if (console != null) {
            return console.readPassword(prompt);
        }
        System.out.print(prompt + "(ввод виден!) ");
        return scanner().nextLine().trim().toCharArray();
    }

    public char[] masterPassword(boolean confirm) {
        String env = System.getenv(MASTER_ENV);
        if (env != null && !env.isEmpty()) {
            return env.toCharArray();
        }
        char[] first = readSecret("Мастер-пароль: ");
        if (confirm) {
            char[] second = readSecret("Повторите мастер-пароль: ");
            if (!Arrays.equals(first, second)) {
                throw new IllegalArgumentException("Мастер-пароли не совпадают");
            }
        }
        return first;
    }

    private Scanner scanner() {
        if (scanner == null) {
            scanner = new Scanner(System.in);
        }
        return scanner;
    }
}
