package br.com.reservaai.core.shared;

/**
 * Port used by the identity module to ask for account e-mails without depending on the
 * notification module.
 * <p>
 * It exists instead of a domain event on purpose: the provisional password must reach the
 * e-mail, and a Spring Modulith event would be serialized (with that password in clear text)
 * into the {@code event_publication} table.
 * </p>
 * <p>
 * Implementations must be fire-and-forget: they never throw and never block the caller.
 * </p>
 *
 * @since v1.0
 */
public interface AccountMailSender {

    /**
     * Sends the welcome e-mail with the login data and the provisional password.
     * It is only sent after the surrounding transaction commits.
     *
     * @param name              the user's full name
     * @param email             the address that receives the e-mail
     * @param registration      the user's registration, accepted as login
     * @param provisionalPassword the provisional password, in clear text
     */
    void sendAccountCreated(String name, String email, String registration, String provisionalPassword);

    /**
     * Sends the e-mail warning that the password was reset.
     * It is only sent after the surrounding transaction commits.
     *
     * @param name  the user's full name
     * @param email the address that receives the e-mail
     */
    void sendPasswordReset(String name, String email);

    /**
     * Sends the e-mail with the 6-digit code used to recover a forgotten password.
     * It is only sent after the surrounding transaction commits.
     *
     * @param name  the user's full name
     * @param email the address that receives the e-mail
     * @param code  the 6-digit recovery code
     */
    void sendPasswordResetCode(String name, String email, String code);
}
