package com.vault.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import jakarta.mail.internet.MimeMessage;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username:}")
    private String fromAddress;

    @Value("${app.frontend.url:http://localhost:5173}")
    private String frontendUrl;

    private boolean isSmtpConfigured() {
        return fromAddress != null
            && !fromAddress.isBlank()
            && !fromAddress.equals("your-email@gmail.com");
    }

    @Async
    public void sendNewSecretNotification(String recipientEmail, String recipientUsername, String senderUsername) {
        if (!isSmtpConfigured()) {
            log.info("SMTP not configured — skipping email to {}", recipientEmail);
            return;
        }
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(fromAddress);
            helper.setTo(recipientEmail);
            helper.setSubject("🔐 New Secret Received — WhisperVault");
            helper.setText(buildNewSecretHtml(recipientUsername, senderUsername), true);
            mailSender.send(message);
            log.info("New secret notification sent to {}", recipientEmail);
        } catch (Exception e) {
            log.warn("Failed to send new-secret email (non-fatal): {}", e.getMessage());
        }
    }

    @Async
    public void sendSecretBurnedNotification(String senderEmail, String senderUsername, String recipientUsername) {
        if (!isSmtpConfigured()) {
            log.info("SMTP not configured — skipping burn email to {}", senderEmail);
            return;
        }
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(fromAddress);
            helper.setTo(senderEmail);
            helper.setSubject("🔥 Your Secret Was Read — WhisperVault");
            helper.setText(buildBurnedHtml(senderUsername, recipientUsername), true);
            mailSender.send(message);
            log.info("Burn notification sent to {}", senderEmail);
        } catch (Exception e) {
            log.warn("Failed to send burn email (non-fatal): {}", e.getMessage());
        }
    }

    private String buildNewSecretHtml(String recipient, String sender) {
        return """
            <div style="font-family:monospace;background:#0a0a0a;color:#e0e0e0;padding:40px;max-width:600px">
              <h1 style="color:#ff6b35">⚡ WHISPER VAULT</h1>
              <p>Hello <strong>%s</strong>,</p>
              <p><strong>%s</strong> has sent you a secret message.</p>
              <p style="color:#aaa">This message self-destructs on read.</p>
              <a href="%s/inbox" style="display:inline-block;background:#ff6b35;color:#000;padding:12px 24px;text-decoration:none;font-weight:bold;margin-top:16px">OPEN INBOX</a>
            </div>
            """.formatted(recipient, sender, frontendUrl);
    }

    private String buildBurnedHtml(String sender, String recipient) {
        return """
            <div style="font-family:monospace;background:#0a0a0a;color:#e0e0e0;padding:40px;max-width:600px">
              <h1 style="color:#ff6b35">⚡ WHISPER VAULT</h1>
              <p>Hello <strong>%s</strong>,</p>
              <p><strong>%s</strong> has read and destroyed your secret.</p>
              <p style="color:#aaa">No copy remains on our servers.</p>
            </div>
            """.formatted(sender, recipient);
    }
}