package ru.course.mailer;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.io.UnsupportedEncodingException;
import java.util.List;

@Service
public class MailService {

    private static final Logger log = LoggerFactory.getLogger(MailService.class);

    private final JavaMailSenderImpl mailSender;
    private final MailerProperties properties;
    private final MessageTemplateService templates;

    public MailService(JavaMailSenderImpl mailSender,
                       MailerProperties properties,
                       MessageTemplateService templates) {
        this.mailSender = mailSender;
        this.properties = properties;
        this.templates = templates;
    }

    public int sendAll(List<Recipient> recipients, String body, CredentialsStore.Credentials credentials) {
        mailSender.setUsername(credentials.login());
        mailSender.setPassword(credentials.password());

        int sent = 0;
        for (int i = 0; i < recipients.size(); i++) {
            Recipient recipient = recipients.get(i);
            try {
                mailSender.send(buildMessage(recipient, body, credentials.login()));
                sent++;
                log.info("[OK]     {} <{}>", recipient.name(), recipient.email());
            } catch (Exception e) {
                log.error("[ОШИБКА] {} <{}>: {}", recipient.name(), recipient.email(), describe(e));
            }
            if (i < recipients.size() - 1) {
                pause();
            }
        }
        return sent;
    }

    private MimeMessage buildMessage(Recipient recipient, String body, String login)
            throws MessagingException, UnsupportedEncodingException {
        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, "UTF-8");
        helper.setFrom(new InternetAddress(login, properties.fromName(), "UTF-8"));
        helper.setTo(new InternetAddress(recipient.email(), recipient.name(), "UTF-8"));
        helper.setSubject(properties.subject());
        helper.setText(templates.render(body, recipient.name()), false);
        return message;
    }

    private String describe(Throwable error) {
        Throwable root = error;
        while (root.getCause() != null && root.getCause() != root) {
            root = root.getCause();
        }
        if (root == error) {
            return error.getMessage();
        }
        return error.getMessage() + " | причина: " + root.getMessage();
    }

    private void pause() {
        try {
            Thread.sleep(properties.delayMs());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
