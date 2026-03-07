package com.jaiagent.agent.config;

import java.io.File;

import org.simplejavamail.api.mailer.Mailer;
import org.simplejavamail.email.EmailBuilder;
import org.simplejavamail.mailer.MailerBuilder;

public class EmailService {

	private final Mailer mailer = MailerBuilder.withSMTPServer(
			AppConfig.getInstance().mailHost(), 
			AppConfig.getInstance().mailPort(), 
			AppConfig.getInstance().mailUser(), 
			AppConfig.getInstance().mailPassword()
			).buildMailer();

    public void sendTransactionAlert(String toEmail, String subject, String messageBody, File attachment) {
        // Java 25: Fire and forget on a virtual thread
        Thread.ofVirtual().start(() -> {
            var email = EmailBuilder.startingBlank()
                .from("Automated Support System", AppConfig.getInstance().mailUser())
                .to(toEmail)
                .withSubject(subject)
                .withHTMLText(messageBody)
                .withHTMLText(attachment)
                .buildEmail();
            
            mailer.sendMail(email);
        });
    }
    
}
