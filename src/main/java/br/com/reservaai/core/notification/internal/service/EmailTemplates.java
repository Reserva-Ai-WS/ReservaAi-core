package br.com.reservaai.core.notification.internal.service;

import org.springframework.web.util.HtmlUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/**
 * HTML bodies of the e-mails sent by the notification module.
 * <p>
 * The look follows the Reserva Aí front-end: Poppins, navy title ({@code #00004D}), primary
 * button ({@code #003078}), purple accent ({@code #4b3f8a}) and light panel ({@code #f6f5fb}).
 * Layout is table-based with inline styles so it renders the same on Gmail and Outlook.
 * Every dynamic value is HTML-escaped. The header logo is the inline image with CID {@value #LOGO_CID}.
 * </p>
 *
 * @since v1.0
 */
final class EmailTemplates {

    static final String LOGO_CID = "logo";

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm");

    private static final String FONT = "Poppins,'Segoe UI',Arial,sans-serif";
    private static final String NAVY = "#00004D";
    private static final String PRIMARY = "#003078";
    private static final String ACCENT = "#4b3f8a";
    private static final String PANEL = "#f6f5fb";
    private static final String TEXT = "#151520";
    private static final String MUTED = "#979797";

    private EmailTemplates() {
    }

    static String reservationApproved(String name, String resource, LocalDateTime startAt, LocalDateTime endAt,
                                      UUID reservationId, String loginUrl) {
        return layout("Reserva aprovada", name,
                pill("Aprovada", "#d1fae5", "#065f46")
                        + paragraph("Boa notícia! Sua reserva foi aprovada e já está garantida no calendário.")
                        + details(
                        "Recurso", resource,
                        "Início", DATE_TIME.format(startAt),
                        "Fim", DATE_TIME.format(endAt),
                        "Código da reserva", reservationId.toString())
                        + button("Ver minhas reservas", loginUrl));
    }

    static String reservationRejected(String name, String resource, LocalDateTime startAt, String reason,
                                      UUID reservationId, String loginUrl) {
        return layout("Reserva recusada", name,
                pill("Recusada", "#fee2e2", "#991b1b")
                        + paragraph("Infelizmente sua reserva não foi aprovada. Você pode fazer uma nova solicitação quando quiser.")
                        + details(
                        "Recurso", resource,
                        "Início previsto", DATE_TIME.format(startAt),
                        "Motivo", (reason == null || reason.isBlank()) ? "Não informado" : reason,
                        "Código da reserva", reservationId.toString())
                        + button("Fazer nova reserva", loginUrl));
    }

    static String reservationCancelled(String name, LocalDateTime reservationDate, UUID reservationId,
                                       String loginUrl) {
        return layout("Reserva cancelada", name,
                pill("Cancelada", "#e2e8f0", "#334155")
                        + paragraph("Sua reserva foi cancelada e o horário voltou a ficar disponível.")
                        + details(
                        "Data da reserva", DATE_TIME.format(reservationDate),
                        "Código da reserva", reservationId.toString())
                        + button("Acessar o Reserva Aí", loginUrl));
    }

    static String accountCreated(String name, String registration, String email, String provisionalPassword,
                                 String loginUrl) {
        return layout("Bem-vindo ao Reserva Aí!", name,
                paragraph("Sua conta foi criada. Use os dados abaixo para acessar e reservar espaços e equipamentos.")
                        + details(
                        "Identificação de usuário", registration,
                        "E-mail", email,
                        "Senha provisória", provisionalPassword)
                        + paragraph("Esta é uma senha provisória: no primeiro acesso você vai criar a sua própria senha.")
                        + button("Acessar", loginUrl));
    }

    static String passwordReset(String name, String loginUrl) {
        return layout("Senha redefinida", name,
                paragraph("A senha da sua conta foi redefinida com sucesso.")
                        + paragraph("Se não foi você, procure o administrador imediatamente.")
                        + button("Acessar", loginUrl));
    }

    static String passwordResetCode(String name, String code) {
        return layout("Recuperação de senha", name,
                paragraph("Recebemos um pedido para redefinir a sua senha. Digite o código abaixo na tela de recuperação.")
                        + details("Código de recuperação", code)
                        + paragraph("O código vale por 10 minutos. Se não foi você, ignore este e-mail: a sua senha continua a mesma."));
    }

    private static String paragraph(String text) {
        return "<p style=\"margin:0 0 16px;font-size:15px;line-height:1.6;color:" + TEXT + "\">" + e(text) + "</p>";
    }

    private static String pill(String label, String background, String color) {
        return "<p style=\"margin:0 0 16px\"><span style=\"display:inline-block;padding:4px 14px;border-radius:999px;"
                + "background:" + background + ";color:" + color + ";font-size:12px;font-weight:600\">"
                + e(label) + "</span></p>";
    }

    private static String details(String... labelAndValue) {
        StringBuilder rows = new StringBuilder();
        for (int i = 0; i < labelAndValue.length; i += 2) {
            rows.append("<tr><td style=\"padding:6px 0\">")
                    .append("<div style=\"font-size:12px;color:").append(MUTED).append("\">")
                    .append(e(labelAndValue[i])).append("</div>")
                    .append("<div style=\"font-size:15px;font-weight:600;color:").append(TEXT)
                    .append(";word-break:break-word\">").append(e(labelAndValue[i + 1])).append("</div>")
                    .append("</td></tr>");
        }
        return "<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" "
                + "style=\"margin:8px 0 20px;background:" + PANEL + ";border-left:4px solid " + ACCENT
                + ";border-radius:8px\"><tr><td style=\"padding:12px 16px\">"
                + "<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\">" + rows
                + "</table></td></tr></table>";
    }

    private static String button(String label, String url) {
        return "<table role=\"presentation\" cellpadding=\"0\" cellspacing=\"0\" style=\"margin:8px 0 4px\"><tr>"
                + "<td style=\"border-radius:8px;background:" + PRIMARY + "\">"
                + "<a href=\"" + e(url) + "\" style=\"display:inline-block;padding:12px 28px;font-family:" + FONT
                + ";font-size:15px;font-weight:600;color:#ffffff;text-decoration:none;border-radius:8px\">"
                + e(label) + "</a></td></tr></table>";
    }

    private static String layout(String title, String name, String content) {
        return "<!DOCTYPE html><html lang=\"pt-BR\"><head><meta charset=\"UTF-8\">"
                + "<meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">"
                + "<link href=\"https://fonts.googleapis.com/css2?family=Poppins:wght@400;500;600;700&display=swap\" rel=\"stylesheet\">"
                + "<title>" + e(title) + "</title></head>"
                + "<body style=\"margin:0;padding:0;background:" + PANEL + ";font-family:" + FONT + "\">"
                + "<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" style=\"background:"
                + PANEL + "\"><tr><td align=\"center\" style=\"padding:24px 12px\">"
                + "<table role=\"presentation\" width=\"560\" cellpadding=\"0\" cellspacing=\"0\" "
                + "style=\"width:100%;max-width:560px;background:#ffffff;border-radius:16px;overflow:hidden\">"
                // header
                + "<tr><td align=\"center\" style=\"background:" + NAVY + ";padding:20px 24px\">"
                + "<img src=\"cid:" + LOGO_CID + "\" alt=\"Reserva Aí\" height=\"56\" "
                + "style=\"display:block;height:56px;width:auto;border:0\"></td></tr>"
                // body
                + "<tr><td style=\"padding:32px 32px 24px;font-family:" + FONT + "\">"
                + "<h1 style=\"margin:0 0 4px;font-size:26px;line-height:1.25;font-weight:700;color:" + NAVY + "\">"
                + e(title) + "</h1>"
                + "<p style=\"margin:0 0 20px;font-size:15px;color:" + TEXT + "\">Olá, <strong>" + e(name)
                + "</strong>!</p>"
                + content + "</td></tr>"
                // footer
                + "<tr><td style=\"padding:16px 32px 28px;border-top:1px solid #ececf3;font-family:" + FONT + "\">"
                + "<p style=\"margin:0;font-size:12px;line-height:1.5;color:" + MUTED + "\">"
                + "Reserva Aí &middot; Reserva de salas e dispositivos &ndash; WEG e SENAI<br>"
                + "Este é um e-mail automático, não responda.</p></td></tr>"
                + "</table></td></tr></table></body></html>";
    }

    private static String e(String value) {
        return HtmlUtils.htmlEscape(value == null ? "" : value);
    }
}
