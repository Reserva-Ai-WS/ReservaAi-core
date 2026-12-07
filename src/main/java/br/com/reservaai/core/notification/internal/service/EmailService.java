package br.com.reservaai.core.notification.internal.service;

import br.com.reservaai.core.notification.internal.config.MailProperties;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.io.ClassPathResource;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * Low-level e-mail sender of the notification module.
 * <p>
 * Sending is asynchronous and never throws: an SMTP failure is only logged, so it can never
 * undo a reservation decision or an account creation.
 * </p>
 *
 * @since v1.0
 */
@Slf4j
@Service
class EmailService {

    /** How many times a message is tried before giving up. */
    static final int MAX_ATTEMPTS = 3;

    /** Wait before the second attempt; it doubles before each new attempt. */
    static final Duration FIRST_RETRY_DELAY = Duration.ofSeconds(2);

    private final ObjectProvider<JavaMailSender> mailSender;
    private final MailProperties properties;

    EmailService(ObjectProvider<JavaMailSender> mailSender, MailProperties properties) {
        this.mailSender = mailSender;
        this.properties = properties;
    }

    /**
     * Sends an HTML e-mail.
     * <p>
     * A failure of the SMTP server is tried again up to {@link #MAX_ATTEMPTS} times, waiting
     * {@link #FIRST_RETRY_DELAY} and then twice as long before each new attempt. Errors in the message
     * itself are not retried.
     * </p>
     *
     * @param to       the recipient address
     * @param subject  the subject line
     * @param htmlBody the HTML body
     */
    @Async
    void send(String to, String subject, String htmlBody) {
        JavaMailSender sender = mailSender.getIfAvailable();
        if (!properties.enabled() || sender == null) {
            if (properties.logBody()) {
                log.info("E-mail desativado ou SMTP não configurado; e-mail '{}' para {} não enviado. Corpo:\n{}",
                        subject, mask(to), htmlBody);
            } else {
                log.info("E-mail desativado ou SMTP não configurado; e-mail '{}' para {} não enviado.",
                        subject, mask(to));
            }
            return;
        }
        MimeMessage message;
        try {
            message = sender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, StandardCharsets.UTF_8.name());
            helper.setFrom(new InternetAddress(properties.from(), properties.fromName(), StandardCharsets.UTF_8.name()));
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(htmlBody, true);
            helper.addInline(EmailTemplates.LOGO_CID, new ClassPathResource("email/logo.png"), "image/png");
        } catch (Exception exception) {
            log.error("Falha ao montar o e-mail '{}' para {}.", subject, mask(to), exception);
            return;
        }
        sendWithRetry(sender, message, subject, to);
    }

    /**
     * Sends a ready message, trying again when the SMTP server fails.
     *
     * @param sender  the mail sender
     * @param message the message to send
     * @param subject the subject line, used in the log
     * @param to      the recipient address, used (masked) in the log
     */
    private void sendWithRetry(JavaMailSender sender, MimeMessage message, String subject, String to) {
        Duration delay = FIRST_RETRY_DELAY;
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            try {
                sender.send(message);
                log.info("E-mail '{}' enviado para {}.", subject, mask(to));
                return;
            } catch (MailException exception) {
                if (attempt == MAX_ATTEMPTS) {
                    log.error("Falha ao enviar o e-mail '{}' para {} após {} tentativas.",
                            subject, mask(to), MAX_ATTEMPTS, exception);
                    return;
                }
                log.warn("Falha ao enviar o e-mail '{}' para {} (tentativa {} de {}); tentando de novo em {} s.",
                        subject, mask(to), attempt, MAX_ATTEMPTS, delay.toSeconds());
                if (!sleep(delay)) {
                    return;
                }
                delay = delay.multipliedBy(2);
            } catch (Exception exception) {
                log.error("Falha ao enviar o e-mail '{}' para {}.", subject, mask(to), exception);
                return;
            }
        }
    }

    /**
     * Waits before a new attempt.
     *
     * @param delay how long to wait
     * @return {@code false} if the thread was interrupted, so no new attempt should be made
     */
    private static boolean sleep(Duration delay) {
        try {
            Thread.sleep(delay);
            return true;
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    /**
     * Hides most of an e-mail address so it can be written to the log,
     * keeping only the first letter of the local part and the domain.
     *
     * @param address the e-mail address; may be {@code null}
     * @return the masked address, such as {@code j***@empresa.com}
     */
    static String mask(String address) {
        if (address == null || address.isBlank()) {
            return "(sem destinatário)";
        }
        int at = address.indexOf('@');
        if (at <= 0) {
            return "***";
        }
        return address.charAt(0) + "***" + address.substring(at);
    }
}
