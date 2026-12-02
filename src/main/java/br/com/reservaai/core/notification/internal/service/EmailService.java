package br.com.reservaai.core.notification.internal.service;

import br.com.reservaai.core.notification.internal.config.MailProperties;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.io.ClassPathResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;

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

    private final ObjectProvider<JavaMailSender> mailSender;
    private final MailProperties properties;

    EmailService(ObjectProvider<JavaMailSender> mailSender, MailProperties properties) {
        this.mailSender = mailSender;
        this.properties = properties;
    }

    /**
     * Sends an HTML e-mail.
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
        try {
            MimeMessage message = sender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, StandardCharsets.UTF_8.name());
            helper.setFrom(new InternetAddress(properties.from(), properties.fromName(), StandardCharsets.UTF_8.name()));
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(htmlBody, true);
            helper.addInline(EmailTemplates.LOGO_CID, new ClassPathResource("email/logo.png"), "image/png");
            sender.send(message);
            log.info("E-mail '{}' enviado para {}.", subject, mask(to));
        } catch (Exception exception) {
            log.error("Falha ao enviar o e-mail '{}' para {}.", subject, mask(to), exception);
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
