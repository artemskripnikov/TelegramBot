package pro.sky.telegrambot.service;

import pro.sky.telegrambot.configuration.TelegramBotConfiguration;
import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.request.SendMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import pro.sky.telegrambot.model.NotificationTask;
import pro.sky.telegrambot.repository.NotificationTaskRepository;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;


@Service
public class NotificationScheduler {

    private Logger logger = (Logger) LoggerFactory.getLogger(NotificationScheduler.class);

    private final NotificationTaskRepository notificationTaskRepository;
    private final TelegramBot telegramBot;

    @Autowired
    public NotificationScheduler(NotificationTaskRepository notificationTaskRepository, TelegramBot telegramBot) {
        this.notificationTaskRepository = notificationTaskRepository;
        this.telegramBot = telegramBot;
    }

    @Scheduled(cron = "0 * * * * *")
    public void sendScheduledNotifications() {
        try {
            LocalDateTime currentTime = LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES);

            logger.info("Checking notifications for time: {}", currentTime);

            List<NotificationTask> tasks = notificationTaskRepository.findByNotificationDateTime(currentTime);

            logger.info("Found {} notifications to send", tasks.size());

            for (NotificationTask task : tasks) {
                sendNotification(task);
            }
        } catch (Exception e) {
            logger.error("Error in notification scheduler", e);
        }
    }

    private void sendNotification(NotificationTask task) {
        try {
            String message = "Напоминание!\n\n" + task.getMessageText();
            SendMessage sendMessage = new SendMessage(task.getChatId(), message);
            telegramBot.execute(sendMessage);

            logger.info("Notification sent to chat {}: {}", task.getChatId(), task.getMessageText());
        } catch (Exception e) {
            logger.error("Failed to send notification to chat {}: {}", task.getChatId(), task.getMessageText(), e);
        }
    }
}
