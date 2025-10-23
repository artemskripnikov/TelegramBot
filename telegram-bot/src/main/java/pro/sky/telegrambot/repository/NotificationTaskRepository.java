package pro.sky.telegrambot.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pro.sky.telegrambot.model.NotificationTask;

import java.time.LocalDateTime;
import java.util.List;

public interface NotificationTaskRepository extends JpaRepository<NotificationTask, Long> {

    List<NotificationTask> findByNotificationDateTime(LocalDateTime dateTime);

    List<NotificationTask> findByChatId(Long chatId);

    List<NotificationTask> findByNotificationDateTimeBetween(LocalDateTime start, LocalDateTime end);
}
