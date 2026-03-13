package org.example;

import jakarta.mail.*;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;

import javax.swing.*;
import java.awt.*;
import java.util.Properties;

public class EmailSenderGUI extends JFrame {
    private JTextField fromField, passwordField, smtpField, portField, toField, subjectField;
    private JTextArea messageArea;
    private JButton sendButton;

    public EmailSenderGUI() {
        setTitle("Отправка почты");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(500, 400);
        setLayout(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // Строка 0: From
        gbc.gridx = 0; gbc.gridy = 0;
        add(new JLabel("From:"), gbc);
        gbc.gridx = 1;
        fromField = new JTextField(20);
        add(fromField, gbc);

        // Строка 1: Password
        gbc.gridx = 0; gbc.gridy = 1;
        add(new JLabel("Password:"), gbc);
        gbc.gridx = 1;
        passwordField = new JPasswordField(20);
        add(passwordField, gbc);

        // Строка 2: SMTP
        gbc.gridx = 0; gbc.gridy = 2;
        add(new JLabel("SMTP Host:"), gbc);
        gbc.gridx = 1;
        smtpField = new JTextField("smtp.yandex.ru");
        add(smtpField, gbc);

        // Строка 3: Port
        gbc.gridx = 0; gbc.gridy = 3;
        add(new JLabel("Port:"), gbc);
        gbc.gridx = 1;
        portField = new JTextField("587");
        add(portField, gbc);

        // Строка 4: To
        gbc.gridx = 0; gbc.gridy = 4;
        add(new JLabel("To:"), gbc);
        gbc.gridx = 1;
        toField = new JTextField("kristinka-malinca@yandex.ru");
        add(toField, gbc);

        // Строка 5: Subject
        gbc.gridx = 0; gbc.gridy = 5;
        add(new JLabel("Subject:"), gbc);
        gbc.gridx = 1;
        subjectField = new JTextField(20);
        add(subjectField, gbc);

        // Строка 6: Message
        gbc.gridx = 0; gbc.gridy = 6;
        add(new JLabel("Message:"), gbc);
        gbc.gridx = 1;
        messageArea = new JTextArea(5, 20);
        JScrollPane scrollPane = new JScrollPane(messageArea);
        add(scrollPane, gbc);

        // Строка 7: Кнопка
        gbc.gridx = 0; gbc.gridy = 7; gbc.gridwidth = 2;
        sendButton = new JButton("Отправить");
        sendButton.addActionListener(e -> sendEmail());
        add(sendButton, gbc);

        pack();
        setLocationRelativeTo(null);
    }

    private void sendEmail() {
        String from = fromField.getText().trim();
        String password = passwordField.getText().trim();
        String smtpHost = smtpField.getText().trim();
        String port = portField.getText().trim();
        String to = toField.getText().trim();
        String subject = subjectField.getText().trim();
        String text = messageArea.getText();

        Properties props = new Properties();
        props.put("mail.smtp.host", smtpHost);
        props.put("mail.smtp.port", port);
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.starttls.enable", "true"); // TLS

        Session session = Session.getInstance(props, new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(from, password);
            }
        });

        try {
            Message message = new MimeMessage(session);
            message.setFrom(new InternetAddress(from));
            message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(to));
            message.setSubject(subject);
            message.setText(text);

            Transport.send(message);
            JOptionPane.showMessageDialog(this, "Письмо отправлено успешно!");
        } catch (MessagingException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Ошибка: " + e.getMessage(), "Ошибка", JOptionPane.ERROR_MESSAGE);
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new EmailSenderGUI().setVisible(true));
    }
}