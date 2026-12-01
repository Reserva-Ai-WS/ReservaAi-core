package br.com.reservaai.core.notification.internal.service;

import br.com.reservaai.core.notification.internal.config.MailProperties;
import br.com.reservaai.core.shared.AccountMailSender;
import br.com.reservaai.core.shared.RequestOrigin;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Sends the account e-mails (new account and password reset) requested by the identity module.
 * <p>
 * When called inside a transaction, the e-mail is only sent after the commit, so a rollback
 * never produces an e-mail for something that did not happen.
 * </p>
 * <p>
 * The button link follows the front-end the person is using (header {@code X-App-Origin}),
 * read here, in the request thread, and only when it is on the allowed list.
 * </p>
 *
 * @since v1.0
 */
@Service
@RequiredArgsConstructor
class AccountMailService implements AccountMailSender {

    private final EmailService emailService;
    private final MailProperties properties;

    @Override
    public void sendAccountCreated(String name, String email, String registration, String provisionalPassword) {
        String loginUrl = properties.loginUrlFor(RequestOrigin.current());
        afterCommit(() -> emailService.send(
                email,
                "Bem-vindo ao Reserva Aí",
                EmailTemplates.accountCreated(name, registration, email, provisionalPassword, loginUrl)));
    }

    @Override
    public void sendPasswordReset(String name, String email) {
        String loginUrl = properties.loginUrlFor(RequestOrigin.current());
        afterCommit(() -> emailService.send(
                email,
                "Sua senha foi redefinida",
                EmailTemplates.passwordReset(name, loginUrl)));
    }

    @Override
    public void sendPasswordResetCode(String name, String email, String code) {
        afterCommit(() -> emailService.send(
                email,
                "Seu código de recuperação de senha",
                EmailTemplates.passwordResetCode(name, code)));
    }

    private void afterCommit(Runnable action) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    action.run();
                }
            });
        } else {
            action.run();
        }
    }
}
