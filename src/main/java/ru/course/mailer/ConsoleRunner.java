package ru.course.mailer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.ExitCodeGenerator;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;

@Component
public class ConsoleRunner implements ApplicationRunner, ExitCodeGenerator {

    private static final Logger log = LoggerFactory.getLogger(ConsoleRunner.class);

    private final MailerProperties properties;
    private final RecipientReader recipientReader;
    private final MessageTemplateService templates;
    private final CredentialsStore credentialsStore;
    private final MailService mailService;
    private final ConsoleInput input;

    private int exitCode;

    public ConsoleRunner(MailerProperties properties,
                         RecipientReader recipientReader,
                         MessageTemplateService templates,
                         CredentialsStore credentialsStore,
                         MailService mailService,
                         ConsoleInput input) {
        this.properties = properties;
        this.recipientReader = recipientReader;
        this.templates = templates;
        this.credentialsStore = credentialsStore;
        this.mailService = mailService;
        this.input = input;
    }

    @Override
    public void run(ApplicationArguments args) {
        List<String> commands = args.getNonOptionArgs();
        String command = commands.isEmpty() ? "" : commands.get(0);
        try {
            switch (command) {
                case "encrypt" -> encrypt();
                case "send" -> send(args.containsOption("dry-run"));
                default -> {
                    printUsage();
                    exitCode = 2;
                }
            }
        } catch (Exception e) {
            log.error("Ошибка: {}", e.getMessage());
            exitCode = 1;
        }
    }

    @Override
    public int getExitCode() {
        return exitCode;
    }

    private void encrypt() throws Exception {
        String login = input.readLine("Логин (e-mail): ");
        char[] password = input.readSecret("Пароль приложения: ");
        char[] master = input.masterPassword(true);

        credentialsStore.save(properties.credentialsFile(),
                new CredentialsStore.Credentials(login, new String(password)), master);
        Arrays.fill(password, ' ');
        Arrays.fill(master, ' ');
        log.info("Учётные данные сохранены (зашифрованы): {}", properties.credentialsFile());
    }

    private void send(boolean dryRun) throws Exception {
        List<Recipient> recipients = recipientReader.read(properties.recipientsFile());
        if (recipients.isEmpty()) {
            log.error("В файле нет ни одного корректного адресата.");
            exitCode = 1;
            return;
        }
        String body = templates.loadBody();
        log.info("Адресатов: {}", recipients.size());

        if (dryRun) {
            for (Recipient r : recipients) {
                System.out.println("==================================================");
                System.out.println("Кому:  " + r.name() + " <" + r.email() + ">");
                System.out.println("Тема:  " + properties.subject());
                System.out.println("--------------------------------------------------");
                System.out.println(templates.render(body, r.name()));
            }
            System.out.println();
            System.out.println("Пробный режим: письма НЕ отправлены.");
            return;
        }

        char[] master = input.masterPassword(false);
        CredentialsStore.Credentials credentials =
                credentialsStore.load(properties.credentialsFile(), master);
        Arrays.fill(master, ' ');

        int sent = mailService.sendAll(recipients, body, credentials);
        log.info("Готово. Отправлено {} из {}.", sent, recipients.size());
    }

    private void printUsage() {
        System.out.println("Использование:");
        System.out.println("  encrypt            сохранить логин и пароль в зашифрованном виде");
        System.out.println("  send [--dry-run]   выполнить рассылку (--dry-run: без отправки)");
    }
}
