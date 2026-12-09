package eiu.officehours.infrastructure.integration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.net.URI;

@Service
public class NotificationMailService implements eiu.officehours.application.port.MailLinks {
    private final JavaMailSender sender;
    private final String from;
    private final String frontendUrl;

    public NotificationMailService(
            JavaMailSender sender,
            @Value("${app.mail.from}") String from,
            @Value("${app.frontend-url}") String frontendUrl) {
        URI uri = URI.create(frontendUrl);
        if (uri.getHost() == null
                || !("http".equals(uri.getScheme()) || "https".equals(uri.getScheme()))
                || uri.getQuery() != null
                || uri.getFragment() != null
                || uri.getUserInfo() != null)
            throw new IllegalArgumentException("FRONTEND_URL must be an absolute HTTP(S) base URL");
        this.sender = sender;
        this.from = from;
        this.frontendUrl = frontendUrl.replaceAll("/+$", "");
    }

    public String link(String path) {
        return frontendUrl + path;
    }

    public void send(String to, String subject, String text) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(to);
        message.setSubject(subject);
        message.setText(text);
        // CẦN GIỮ: gọi sau khi commit claim/preparation, không bọc SMTP trong DB transaction.
        // Không nuốt lỗi ở đây: worker cần lỗi để lưu retry/dead state; không log nội dung mail.
        sender.send(message);
    }
}
