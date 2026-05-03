package com.ams.service;

import com.ams.config.AppConfig;
import jakarta.activation.DataHandler;
import jakarta.activation.FileDataSource;
import jakarta.mail.*;
import jakarta.mail.internet.*;
import jakarta.mail.util.ByteArrayDataSource;

import java.io.File;
import java.util.List;
import java.util.Properties;

public class EmailService {

    public boolean enabled() {
        return AppConfig.get().b("mail.enabled", false);
    }

    public void send(String to, String subject, String htmlBody) throws MessagingException {
        send(to, subject, htmlBody, List.of());
    }

    public void send(String to, String subject, String htmlBody, List<File> attachments) throws MessagingException {
        if (!enabled()) throw new MessagingException("Email is disabled in application.properties");

        AppConfig c = AppConfig.get();
        Properties p = new Properties();
        p.put("mail.smtp.host", c.s("mail.host"));
        p.put("mail.smtp.port", c.s("mail.port", "587"));
        p.put("mail.smtp.auth", "true");
        p.put("mail.smtp.starttls.enable", String.valueOf(c.b("mail.starttls", true)));

        Session sess = Session.getInstance(p, new Authenticator() {
            @Override protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(c.s("mail.username"), c.s("mail.password"));
            }
        });

        MimeMessage msg = new MimeMessage(sess);
        msg.setFrom(new InternetAddress(c.s("mail.from")));
        msg.setRecipients(Message.RecipientType.TO, InternetAddress.parse(to));
        msg.setSubject(subject, "UTF-8");

        Multipart mp = new MimeMultipart();
        MimeBodyPart htmlPart = new MimeBodyPart();
        htmlPart.setContent(htmlBody, "text/html; charset=utf-8");
        mp.addBodyPart(htmlPart);

        for (File f : attachments) {
            MimeBodyPart att = new MimeBodyPart();
            att.setDataHandler(new DataHandler(new FileDataSource(f)));
            att.setFileName(f.getName());
            mp.addBodyPart(att);
        }

        msg.setContent(mp);
        Transport.send(msg);
    }

    public void sendInvoiceBytes(String to, String subject, String htmlBody, byte[] pdf, String filename) throws MessagingException {
        if (!enabled()) throw new MessagingException("Email is disabled in application.properties");
        AppConfig c = AppConfig.get();
        Properties p = new Properties();
        p.put("mail.smtp.host", c.s("mail.host"));
        p.put("mail.smtp.port", c.s("mail.port", "587"));
        p.put("mail.smtp.auth", "true");
        p.put("mail.smtp.starttls.enable", String.valueOf(c.b("mail.starttls", true)));

        Session sess = Session.getInstance(p, new Authenticator() {
            @Override protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(c.s("mail.username"), c.s("mail.password"));
            }
        });

        MimeMessage msg = new MimeMessage(sess);
        msg.setFrom(new InternetAddress(c.s("mail.from")));
        msg.setRecipients(Message.RecipientType.TO, InternetAddress.parse(to));
        msg.setSubject(subject, "UTF-8");

        Multipart mp = new MimeMultipart();
        MimeBodyPart htmlPart = new MimeBodyPart();
        htmlPart.setContent(htmlBody, "text/html; charset=utf-8");
        mp.addBodyPart(htmlPart);

        MimeBodyPart att = new MimeBodyPart();
        att.setDataHandler(new DataHandler(new ByteArrayDataSource(pdf, "application/pdf")));
        att.setFileName(filename);
        mp.addBodyPart(att);

        msg.setContent(mp);
        Transport.send(msg);
    }
}
