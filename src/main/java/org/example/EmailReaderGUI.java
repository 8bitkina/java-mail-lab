package org.example;

import jakarta.mail.*;

import javax.swing.*;
import javax.swing.event.ListSelectionEvent;
import java.awt.*;
import java.util.ArrayList;
import java.util.Properties;

import java.io.InputStream;

import java.util.List;
import java.util.ArrayList;

public class EmailReaderGUI extends JFrame {
    private JList<String> messageList;
    private DefaultListModel<String> listModel;
    private JTextArea contentArea;
    private List<Email> emails = new ArrayList<>();
    private String user, password, imapHost;

    private static class Email {
        String from;
        String subject;
        String date;
        String content;

        Email(String from, String subject, String date, String content) {
            this.from = from;
            this.subject = subject;
            this.date = date;
            this.content = content;
        }
    }

    public EmailReaderGUI() {
        setTitle("Чтение писем (IMAP)");
        setSize(700, 500);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout());

        // Панель ввода учетных данных
        JPanel topPanel = new JPanel(new FlowLayout());
        topPanel.add(new JLabel("Email:"));
        JTextField userField = new JTextField(15);
        topPanel.add(userField);
        topPanel.add(new JLabel("Пароль:"));
        JPasswordField passwordField = new JPasswordField(15);
        topPanel.add(passwordField);
        topPanel.add(new JLabel("IMAP Host:"));
        JTextField hostField = new JTextField("imap.yandex.ru", 15);
        topPanel.add(hostField);
        JButton connectButton = new JButton("Подключиться");
        topPanel.add(connectButton);
        add(topPanel, BorderLayout.NORTH);

        // Список писем слева
        listModel = new DefaultListModel<>();
        messageList = new JList<>(listModel);
        messageList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JScrollPane listScroll = new JScrollPane(messageList);
        listScroll.setPreferredSize(new Dimension(250, 0));
        add(listScroll, BorderLayout.WEST);

        // Текст письма справа
        contentArea = new JTextArea();
        contentArea.setEditable(false);
        JScrollPane contentScroll = new JScrollPane(contentArea);
        add(contentScroll, BorderLayout.CENTER);

        // Обработчики
        connectButton.addActionListener(e -> {
            user = userField.getText().trim();
            password = new String(passwordField.getPassword());
            imapHost = hostField.getText().trim();
            loadMessages();
        });

        messageList.addListSelectionListener((ListSelectionEvent e) -> {
            if (!e.getValueIsAdjusting()) {
                int index = messageList.getSelectedIndex();
                if (index >= 0 && index < emails.size()) {
                    displayMessage(index);
                }
            }
        });
    }

    private void loadMessages() {
        Properties props = new Properties();
        props.put("mail.store.protocol", "imaps");
        props.put("mail.imaps.host", imapHost);
        props.put("mail.imaps.port", "993");
        props.put("mail.imaps.ssl.enable", "true");

        try {
            Session session = Session.getInstance(props, null);
            Store store = session.getStore("imaps");
            store.connect(imapHost, user, password);

            Folder inbox = store.getFolder("INBOX");
            inbox.open(Folder.READ_ONLY);

            Message[] msgs = inbox.getMessages();
            int total = msgs.length;
            int start = Math.max(0, total - 10);
            int end = total - 1;
            Message[] lastTen = inbox.getMessages(start + 1, end + 1);

            emails.clear();
            listModel.clear();

            for (int i = 0; i < lastTen.length; i++) {
                Message msg = lastTen[i];
                try {
                    // Отправитель
                    String from = "Неизвестно";
                    if (msg.getFrom() != null && msg.getFrom().length > 0) {
                        from = msg.getFrom()[0].toString();
                    }
                    // Тема
                    String subject = msg.getSubject();
                    if (subject == null) subject = "(без темы)";
                    // Дата
                    String date = msg.getSentDate() != null ? msg.getSentDate().toString() : "Дата неизвестна";
                    // Содержимое (читаем сейчас, пока папка открыта)
                    String content = extractText(msg.getContent());

                    emails.add(new Email(from, subject, date, content));
                    listModel.addElement((i + 1) + ": " + from + " - " + subject);

                } catch (Exception e) {
                    System.err.println("Ошибка при чтении письма " + i + ": " + e.getMessage());
                    emails.add(new Email("Ошибка", "Ошибка", "", "Не удалось загрузить письмо: " + e.getMessage()));
                    listModel.addElement((i + 1) + ": Ошибка загрузки");
                }
            }

            inbox.close(false);
            store.close();

            System.out.println("Загружено писем: " + emails.size());

        } catch (Exception ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(this, "Ошибка: " + ex.getMessage());
        }
    }

    private void displayMessage(int index) {
        if (index >= 0 && index < emails.size()) {
            Email email = emails.get(index);
            contentArea.setText("От: " + email.from + "\nТема: " + email.subject + "\nДата: " + email.date + "\n\n" + email.content);
        } else {
            contentArea.setText("Нет письма для отображения");
        }
    }

    private String extractText(Object content) throws Exception {
        if (content == null) {
            return "[Пустое сообщение]";
        }

        if (content instanceof String) {
            return (String) content;
        }

        if (content instanceof Multipart) {
            Multipart multipart = (Multipart) content;
            StringBuilder result = new StringBuilder();

            for (int i = 0; i < multipart.getCount(); i++) {
                BodyPart part = multipart.getBodyPart(i);
                String disposition = part.getDisposition();

                // Если это вложение, пропускаем его (или можно добавить информацию о вложении)
                if (disposition != null && (disposition.equalsIgnoreCase(Part.ATTACHMENT) || disposition.equalsIgnoreCase(Part.INLINE))) {
                    result.append("[Вложение: ").append(part.getFileName()).append("]\n");
                    continue;
                }

                // Рекурсивно обрабатываем содержимое part
                String partContent = extractText(part.getContent());

                // Предпочитаем text/plain, если нашли
                if (part.isMimeType("text/plain")) {
                    // Если уже есть другой текст, можно заменить или добавить
                    return partContent; // Возвращаем plain-text сразу, как наиболее читаемый
                } else if (part.isMimeType("text/html")) {
                    // Если нет plain, но есть html, сохраняем как запасной вариант
                    result.append("[HTML-версия]\n").append(partContent);
                } else {
                    result.append(partContent);
                }
            }
            return result.length() > 0 ? result.toString() : "[Нет текстового содержимого]";
        }

        if (content instanceof InputStream) {
            // Для редких случаев, можно прочитать InputStream
            return "[Двоичные данные]";
        }

        return content.toString();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new EmailReaderGUI().setVisible(true));
    }
}