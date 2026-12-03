package br.com.reservaai.core.notification.internal.service;

import org.springframework.web.util.HtmlUtils;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/**
 * HTML bodies of the e-mails sent by the notification module.
 * <p>
 * Every e-mail uses the same "ticket" mould, so the whole set looks standardized:
 * a navy canvas with the logo, and a white ticket with a colored status stripe, a chip,
 * a large title, a perforated divider (with side notches), a two-column details grid,
 * an optional highlight block and a full-width button. The footer sits on the canvas.
 * Brand colors and Poppins come from the Reserva Aí front-end.
 * </p>
 * <p>
 * Layout is table-based with inline styles so it renders the same on Gmail, Outlook and mobile.
 * Every dynamic value is HTML-escaped. The logo is the inline image with CID {@value #LOGO_CID}.
 * </p>
 *
 * @since v1.0
 */
final class EmailTemplates {

    static final String LOGO_CID = "logo";

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    private static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");

    private static final String FONT = "Poppins,'Segoe UI',Helvetica,Arial,sans-serif";
    private static final String MONO = "'SFMono-Regular',Consolas,'Liberation Mono',Menlo,monospace";
    private static final String CANVAS = "#00004D";
    private static final String PRIMARY = "#003078";
    private static final String ACCENT = "#4b3f8a";
    private static final String PANEL = "#f6f5fb";
    private static final String TEXT = "#151520";
    private static final String MUTED = "#8a8aa0";
    private static final String LINE = "#d9d6ec";
    private static final String ON_CANVAS = "#b9b9e3";

    /** Color of the status: stripe/text color and soft background of the chip. */
    private enum Tone {
        SUCCESS("#059669", "#d1fae5"),
        DANGER("#dc2626", "#fee2e2"),
        NEUTRAL("#64748b", "#e2e8f0"),
        BRAND(PRIMARY, "#dfe7f6"),
        SECURITY(ACCENT, "#e9e6f7");

        final String color;
        final String soft;

        Tone(String color, String soft) {
            this.color = color;
            this.soft = soft;
        }
    }

    private EmailTemplates() {
    }

    static String reservationPreApprovedBySenai(String name, String resource,
                                                UUID reservationId, String loginUrl) {
        return ticket(Tone.NEUTRAL, "Pre-Aprovada", "Reserva Pré-Aprovada", name,
                "Sua reserva foi Pré-Aprovada pela equipe SENAI.",
                grid("Recurso", resource),
                "", code(reservationId), "Ver minhas reservas", loginUrl);
    }

    static String reservationApproved(String name, String resource, LocalDateTime startAt, LocalDateTime endAt,
                                      UUID reservationId, String loginUrl) {
        return ticket(Tone.SUCCESS, "Aprovada", "Reserva aprovada", name,
                "Sua reserva está garantida no calendário. Anote os detalhes:",
                grid("Recurso", resource,
                        "Data", DATE.format(startAt),
                        "Início", TIME.format(startAt),
                        "Fim", TIME.format(endAt)),
                "", code(reservationId), "Ver minhas reservas", loginUrl);
    }

    static String reservationRejected(String name, String resource, LocalDateTime startAt, String reason,
                                      UUID reservationId, String loginUrl) {
        return ticket(Tone.DANGER, "Recusada", "Reserva recusada", name,
                "Dessa vez não foi possível aprovar sua reserva. Veja o motivo abaixo.",
                grid("Recurso", resource,
                        "Data prevista", DATE.format(startAt),
                        "Horário", TIME.format(startAt)),
                note("Motivo", (reason == null || reason.isBlank()) ? "Não informado" : reason, Tone.DANGER),
                code(reservationId), "Fazer nova reserva", loginUrl);
    }

    static String reservationCancelled(String name, LocalDateTime reservationDate, UUID reservationId,
                                       String loginUrl) {
        return ticket(Tone.NEUTRAL, "Cancelada", "Reserva cancelada", name,
                "Sua reserva foi cancelada e o horário voltou a ficar livre.",
                grid("Data", DATE.format(reservationDate),
                        "Horário", TIME.format(reservationDate)),
                "", code(reservationId), "Acessar o Reserva Aí", loginUrl);
    }

    static String accountCreated(String name, String registration, String email, String provisionalPassword,
                                 String loginUrl) {
        return ticket(Tone.BRAND, "Conta criada", "Bem-vindo ao Reserva Aí!", name,
                "Sua conta está pronta. Use o acesso abaixo para reservar salas e equipamentos.",
                grid("Usuário", registration,
                        "E-mail", email),
                credential("Senha provisória", provisionalPassword),
                "<p style=\"margin:0 0 4px;font-size:12px;color:" + MUTED
                        + "\">Por segurança, troque a senha assim que entrar.</p>",
                "Acessar o Reserva Aí", loginUrl);
    }

    static String passwordReset(String name, String loginUrl) {
        LocalDateTime now = LocalDateTime.now(ZONE);
        return ticket(Tone.SECURITY, "Segurança", "Senha redefinida", name,
                "A senha da sua conta foi alterada. Você já pode entrar com a nova senha.",
                grid("Alteração", "Senha redefinida",
                        "Quando", DATE.format(now) + " às " + TIME.format(now)),
                note("Não foi você?", "Procure o administrador imediatamente para proteger sua conta.",
                        Tone.SECURITY),
                "", "Acessar o Reserva Aí", loginUrl);
    }

    static String passwordResetCode(String name, String code) {
        return ticket(Tone.SECURITY, "Segurança", "Código de recuperação", name,
                "Use o código abaixo para criar uma nova senha. Ele vale por 10 minutos.",
                grid("Validade", "10 minutos"),
                credential("Seu código", code),
                note("Não pediu a recuperação?", "Ignore este e-mail. Sua senha continua a mesma.", Tone.SECURITY),
                null, null);
    }

    // ---------------------------------------------------------------- blocks

    /** Two-column grid: small label above a bold value. An odd last item takes the full row. */
    private static String grid(String... labelAndValue) {
        StringBuilder rows = new StringBuilder();
        int items = labelAndValue.length / 2;
        for (int i = 0; i < items; i += 2) {
            boolean single = i + 1 >= items;
            rows.append("<tr>").append(cell(labelAndValue[i * 2], labelAndValue[i * 2 + 1], single));
            if (!single) {
                rows.append(cell(labelAndValue[(i + 1) * 2], labelAndValue[(i + 1) * 2 + 1], false));
            }
            rows.append("</tr>");
        }
        return "<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" "
                + "style=\"margin:0 0 8px\">" + rows + "</table>";
    }

    private static String cell(String label, String value, boolean fullRow) {
        return "<td valign=\"top\" " + (fullRow ? "colspan=\"2\" " : "width=\"50%\" ")
                + "style=\"padding:0 12px 18px 0\">"
                + "<div style=\"font-size:10px;font-weight:600;letter-spacing:1.4px;text-transform:uppercase;color:"
                + MUTED + "\">" + e(label) + "</div>"
                + "<div style=\"margin-top:3px;font-size:16px;font-weight:600;line-height:1.35;color:" + TEXT
                + ";word-break:break-word\">" + e(value) + "</div></td>";
    }

    /** Highlighted note: soft block with a colored title. */
    private static String note(String title, String text, Tone tone) {
        return "<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" "
                + "style=\"margin:4px 0 20px\"><tr><td style=\"padding:16px 18px;background:" + tone.soft
                + ";border-radius:14px\">"
                + "<div style=\"font-size:11px;font-weight:700;letter-spacing:1.2px;text-transform:uppercase;color:"
                + tone.color + "\">" + e(title) + "</div>"
                + "<div style=\"margin-top:5px;font-size:14px;line-height:1.6;color:" + TEXT + "\">" + e(text)
                + "</div></td></tr></table>";
    }

    /** Credential block (provisional password) in monospace, easy to read and copy. */
    private static String credential(String label, String value) {
        return "<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" "
                + "style=\"margin:4px 0 14px\"><tr><td align=\"center\" style=\"padding:20px 12px;background:"
                + CANVAS + ";border-radius:14px\">"
                + "<div style=\"font-size:10px;font-weight:600;letter-spacing:1.6px;text-transform:uppercase;color:"
                + ON_CANVAS + "\">" + e(label) + "</div>"
                + "<div style=\"margin-top:8px;font-family:" + MONO + ";font-size:24px;font-weight:700;"
                + "letter-spacing:3px;color:#ffffff;word-break:break-all\">" + e(value) + "</div>"
                + "</td></tr></table>";
    }

    private static String code(UUID reservationId) {
        return "<p style=\"margin:0 0 4px;font-size:11px;color:" + MUTED + "\">Reserva &nbsp;<span style=\"font-family:"
                + MONO + "\">" + e(reservationId.toString()) + "</span></p>";
    }

    /** Dashed divider with a notch on each side, like a ticket stub. */
    private static String perforation() {
        return "<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\"><tr>"
                + "<td width=\"14\" height=\"28\" style=\"width:14px;height:28px;background:" + CANVAS
                + ";border-radius:0 14px 14px 0;font-size:0;line-height:0\">&nbsp;</td>"
                + "<td style=\"border-bottom:2px dashed " + LINE + ";height:14px;font-size:0;line-height:0\">&nbsp;</td>"
                + "<td width=\"14\" height=\"28\" style=\"width:14px;height:28px;background:" + CANVAS
                + ";border-radius:14px 0 0 14px;font-size:0;line-height:0\">&nbsp;</td>"
                + "</tr></table>";
    }

    private static String button(String label, String url) {
        return "<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" "
                + "style=\"margin:16px 0 0\"><tr><td align=\"center\" style=\"border-radius:14px;background:"
                + PRIMARY + "\"><a href=\"" + e(url) + "\" style=\"display:block;padding:16px 24px;font-family:" + FONT
                + ";font-size:15px;font-weight:600;color:#ffffff;text-decoration:none;border-radius:14px\">"
                + e(label) + " &nbsp;&rarr;</a></td></tr></table>";
    }

    // ---------------------------------------------------------------- mould

    private static String ticket(Tone tone, String badge, String title, String name, String lead, String grid,
                                 String highlight, String footnote, String buttonLabel, String url) {
        return "<!DOCTYPE html><html lang=\"pt-BR\"><head><meta charset=\"UTF-8\">"
                + "<meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">"
                + "<meta name=\"color-scheme\" content=\"light\"><meta name=\"supported-color-schemes\" content=\"light\">"
                + "<link href=\"https://fonts.googleapis.com/css2?family=Poppins:wght@400;500;600;700&display=swap\" rel=\"stylesheet\">"
                + "<title>" + e(title) + "</title></head>"
                + "<body style=\"margin:0;padding:0;background:" + CANVAS + ";font-family:" + FONT + "\">"
                // hidden inbox preview text
                + "<div style=\"display:none;max-height:0;overflow:hidden;opacity:0;color:" + CANVAS + "\">"
                + e(lead) + "</div>"
                + "<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" "
                + "style=\"background:" + CANVAS + "\"><tr><td align=\"center\" style=\"padding:28px 12px 36px\">"
                + "<table role=\"presentation\" width=\"600\" cellpadding=\"0\" cellspacing=\"0\" "
                + "style=\"width:100%;max-width:600px\">"
                // canvas header: logo + tagline
                + "<tr><td style=\"padding:0 6px 22px\"><table role=\"presentation\" width=\"100%\" cellpadding=\"0\" "
                + "cellspacing=\"0\"><tr><td valign=\"middle\"><img src=\"cid:" + LOGO_CID + "\" alt=\"Reserva Aí\" "
                + "height=\"46\" style=\"display:block;height:46px;width:auto;border:0\"></td>"
                + "<td align=\"right\" valign=\"middle\" style=\"font-family:" + FONT + ";font-size:11px;"
                + "letter-spacing:1.4px;text-transform:uppercase;color:" + ON_CANVAS + "\">Salas &middot; Dispositivos</td>"
                + "</tr></table></td></tr>"
                // ticket
                + "<tr><td style=\"background:#ffffff;border-radius:22px;overflow:hidden\">"
                + "<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\">"
                // status stripe
                + "<tr><td height=\"8\" style=\"height:8px;background:" + tone.color
                + ";font-size:0;line-height:0\">&nbsp;</td></tr>"
                // top: chip, title, lead
                + "<tr><td style=\"padding:30px 34px 26px;font-family:" + FONT + "\">"
                + "<span style=\"display:inline-block;padding:5px 13px;border-radius:999px;background:" + tone.soft
                + ";color:" + tone.color + ";font-size:11px;font-weight:700;letter-spacing:1.4px;"
                + "text-transform:uppercase\">&#9679;&nbsp; " + e(badge) + "</span>"
                + "<h1 style=\"margin:18px 0 8px;font-size:30px;line-height:1.15;font-weight:700;color:" + CANVAS
                + ";letter-spacing:-0.5px\">" + e(title) + "</h1>"
                + "<p style=\"margin:0;font-size:15px;line-height:1.65;color:#4a4a5e\"><strong style=\"color:" + TEXT
                + "\">" + e(name) + "</strong>, " + e(lowerFirst(lead)) + "</p></td></tr>"
                // perforation
                + "<tr><td>" + perforation() + "</td></tr>"
                // bottom: details, highlight, button
                + "<tr><td style=\"padding:24px 34px 32px;font-family:" + FONT + "\">"
                + grid + highlight + footnote + (buttonLabel == null ? "" : button(buttonLabel, url)) + "</td></tr>"
                + "</table></td></tr>"
                // footer on canvas
                + "<tr><td align=\"center\" style=\"padding:26px 12px 0;font-family:" + FONT
                + ";font-size:12px;line-height:1.7;color:" + ON_CANVAS + "\">"
                + "<strong style=\"color:#ffffff\">Reserva Aí</strong><br>"
                + "Reserva de salas e dispositivos &ndash; WEG e SENAI<br>"
                + "E-mail automático, por favor não responda.</td></tr>"
                + "</table></td></tr></table></body></html>";
    }

    private static String lowerFirst(String text) {
        return (text == null || text.isEmpty()) ? "" : Character.toLowerCase(text.charAt(0)) + text.substring(1);
    }

    private static String e(String value) {
        return HtmlUtils.htmlEscape(value == null ? "" : value);
    }
}
