package pro.sky.telegrambot.listener;

import pro.sky.telegrambot.configuration.TelegramBotConfiguration;
import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.UpdatesListener;
import com.pengrad.telegrambot.model.Update;
import com.pengrad.telegrambot.request.SendMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import pro.sky.telegrambot.model.NotificationTask;
import pro.sky.telegrambot.repository.NotificationTaskRepository;

import javax.annotation.PostConstruct;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class TelegramBotUpdatesListener implements UpdatesListener {

    private Logger logger = LoggerFactory.getLogger(TelegramBotUpdatesListener.class);

    @Autowired
    private TelegramBot telegramBot;

    @Autowired
    private NotificationTaskRepository notificationTaskRepository;

    private static final Pattern MESSAGE_PATTERN =
            Pattern.compile("(\\d{2}\\.\\d{2}\\.\\d{4}\\s\\d{2}:\\d{2})(\\s+)(.+)");

    private static final DateTimeFormatter DATE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    @PostConstruct
    public void init() {
        telegramBot.setUpdatesListener(this);
    }

    @Override
    public int process(List<Update> updates) {
        updates.forEach(update -> {
            logger.info("Processing update: {}", update);

            if (update.message() != null && update.message().text() != null) {
                String messageText = update.message().text();
                Long chatId = update.message().chat().id();

                if ("/start".equals(messageText)) {
                    sendWelcomeMessage(chatId);
                } else {
                    processReminderMessage(chatId, messageText);
                }
            }
        });
        return UpdatesListener.CONFIRMED_UPDATES_ALL;
    }

    private void sendWelcomeMessage(Long chatId) {
        String welcomeText = "Привет! \n\n" +
                "Я бот для напоминаний! \n\n" +
                "Чтобы создать напоминание, отправьте сообщение в формате:\n" +
                "*01.01.2022 20:00 Сделать домашнюю работу*\n\n" +
                "И я обязательно напомню вам в указанное время!\n" +
                "Начните прямо сейчас - отправьте ваше первое напоминание!";

        SendMessage message = new SendMessage(chatId, welcomeText);
        telegramBot.execute(message);

        logger.info("Sent welcome message to chat: {}", chatId);
    }

    private void sendMessage(Long chatId, String text) {
        SendMessage message = new SendMessage(chatId, text);
        telegramBot.execute(message);
    }

    private void processReminderMessage(Long chatID, String messageText) {
        Matcher matcher = MESSAGE_PATTERN.matcher(messageText);

        if (matcher.matches()) {
            String dateTimeString = matcher.group(1);
            String reminderText = matcher.group(3);

            try {
                LocalDateTime notificationDateTime = LocalDateTime.parse(
                        dateTimeString, DATE_TIME_FORMATTER
                );

                if (notificationDateTime.isBefore(LocalDateTime.now())) {
                    sendMessage(chatID, " Указанная дата и время уже прошли. Пожалуйста, укажите будущую дату.");
                    return;
                }

                NotificationTask task = new NotificationTask(chatID, reminderText, notificationDateTime);
                notificationTaskRepository.save(task);

                sendMessage(chatID, "Напоминание успешно создано на: " + dateTimeString);
                logger.info("Saved new notification task: {}", task);

            } catch (DateTimeParseException e) {
                sendMessage(chatID, "Неверный формат даты и времени. Используйте формат: дд.мм.гггг чч:мм");
                logger.error("Error parsing date: {}", dateTimeString, e);
            }
        } else {
            sendMessage(chatID, "Неверный формат сообщения.\n\n" +
                    "Используйте формат:\n" +
                    "*01.01.2024 20:00 Сделать домашнюю работу*\n\n" +
                    "Где:\n" +
                    "• 01.01.2024 20:00 - дата и время напоминания\n" +
                    "• Сделать домашнюю работу - текст напоминания");
        }
    }
}
