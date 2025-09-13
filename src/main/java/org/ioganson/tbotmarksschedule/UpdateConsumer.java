package org.ioganson.tbotmarksschedule;

import lombok.SneakyThrows;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.client.okhttp.OkHttpTelegramClient;
import org.telegram.telegrambots.longpolling.util.LongPollingSingleThreadUpdateConsumer;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.CallbackQuery;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardRow;
import org.telegram.telegrambots.meta.generics.TelegramClient;


import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static java.time.DayOfWeek.*;


@Component
public class UpdateConsumer implements LongPollingSingleThreadUpdateConsumer {

    private final TelegramClient telegramClient;

    public UpdateConsumer() {
        this.telegramClient = new OkHttpTelegramClient("8187724746:AAFqYJNgBy1LEJrKEcq6FkXDkGxswLhIrzk");
    }

    private static final Map<DayOfWeek, List<String>> DAILY_SCHEDULE = Map.of(
            DayOfWeek.MONDAY, List.of("Разговоры о важном", "Литература", "Русский", "Физкультура", "Математика", "Английский"),
            DayOfWeek.TUESDAY, List.of("Окружающий мир", "Русский", "ИЗО", "Английский", "Математика", "Ф.Грамотность"),
            DayOfWeek.WEDNESDAY, List.of("Русский", "Окружающий мир", "Английский", "Математика", "Литература"),
            DayOfWeek.THURSDAY, List.of("Окружающий мир", "Литература", "Английский", "Русский", "Математика", "Обед"),
            DayOfWeek.FRIDAY, List.of("Литература", "Русский", "Физкультура", "Технология", "Обед", "Английский")
    );

    @SneakyThrows
    @Override
    public void consume(Update update) {
        if (update.hasMessage()) {
            String messageText = update.getMessage().getText();
            Long chatId = update.getMessage().getChatId();

            if (messageText.equals("/start")) {
                sendMainMenu(chatId);
            } else {
                sendMessage(chatId, "Я не понимаю");
            }
        } else if (update.hasCallbackQuery()) {
            hasCallbackQuery(update.getCallbackQuery());
        }
    }

    private void hasCallbackQuery(CallbackQuery callbackQuery) {
        var data = callbackQuery.getData();
        var chatId = callbackQuery.getMessage().getChatId();
        switch (data) {
            case "shedule_tomorrow" -> sendSheduleTomorrow(chatId, LocalDate.now().plusDays(1));
            case "shadule_week" -> sendSheduleWeek(chatId);
            default -> sendMessage(chatId, " Неизвестная команда.");
        }
    }

    @SneakyThrows
    private void sendMessage(Long chatId, String message) {
        SendMessage sendMessage = SendMessage.builder()
                .chatId(chatId)
                .text(message)
                .build();

        telegramClient.execute(sendMessage);

    }

    @SneakyThrows
    private void sendSheduleWeek(Long chatId) {
        StringBuilder messageBuilder = new StringBuilder();
        messageBuilder.append("📚 *Расписание на неделю:*\n\n");

        for (DayOfWeek day : DayOfWeek.values()) {
            List<String> subjects = DAILY_SCHEDULE.get(day);
            if (subjects != null && !subjects.isEmpty()) {
                messageBuilder.append("📌 *").append(getRussianDayName(day)).append("*:\n");

                for (int i = 0; i < subjects.size(); i++) {
                    messageBuilder.append("   ").append(i + 1).append(". ").append(subjects.get(i)).append("\n");
                }
                messageBuilder.append("\n");
            }
        }

        SendMessage message = SendMessage.builder()
                .chatId(chatId.toString())
                .text(messageBuilder.toString())
                .parseMode("Markdown")
                .build();

        telegramClient.execute(message);
    }

    private String getRussianDayName(DayOfWeek dayOfWeek) {
        return switch (dayOfWeek) {
            case MONDAY -> "Понедельник";
            case TUESDAY -> "Вторник";
            case WEDNESDAY -> "Среда";
            case THURSDAY -> "Четверг";
            case FRIDAY -> "Пятница";
            case SATURDAY -> "Суббота";
            case SUNDAY -> "Воскресенье";
        };
    }

    @SneakyThrows
    private void sendSheduleTomorrow(Long chatId, LocalDate date) {
        DayOfWeek dayOfWeek = date.getDayOfWeek();

        // Проверяем, есть ли день в расписании (понедельник-пятница)
        if (DAILY_SCHEDULE.containsKey(dayOfWeek)) {
            List<String> subjects = DAILY_SCHEDULE.get(dayOfWeek);

            StringBuilder messageBuilder = new StringBuilder();
            messageBuilder.append("📅 Расписание на ").append(getRussianDayName(dayOfWeek)).append(":\n\n");

            for (int i = 0; i < subjects.size(); i++) {
                messageBuilder.append(i + 1).append(". ").append(subjects.get(i)).append("\n");
            }

            sendMessage(chatId, messageBuilder.toString());
        } else {
            // Если день не найден в расписании (суббота/воскресенье)
            // Ищем следующий понедельник
            LocalDate nextMonday = findNextMonday(date);
            DayOfWeek monday = nextMonday.getDayOfWeek();
            List<String> mondaySubjects = DAILY_SCHEDULE.get(monday);

            StringBuilder message = new StringBuilder();
            message.append("🎉 ").append(getRussianDayName(dayOfWeek)).append(" - выходной!\n\n");
            message.append("📋 А вот расписание на ").append(getRussianDayName(monday)).append(":\n\n");

            if (mondaySubjects != null) {
                for (int i = 0; i < mondaySubjects.size(); i++) {
                    message.append(i + 1).append(". ").append(mondaySubjects.get(i)).append("\n");
                }
            }

            sendMessage(chatId, message.toString());
        }
    }
    // Метод для поиска следующего понедельника
    private LocalDate findNextMonday(LocalDate date) {
        int daysUntilMonday = DayOfWeek.MONDAY.getValue() - date.getDayOfWeek().getValue();
        if (daysUntilMonday <= 0) {
            daysUntilMonday += 7; // Переходим на следующую неделю
        }
        return date.plusDays(daysUntilMonday);
    }

    @SneakyThrows
    private void sendMainMenu(Long chatId) {
        SendMessage message = SendMessage.builder()
                .text("Выбери действие:")
                .chatId(chatId)
                .build();

        var button1 = InlineKeyboardButton.builder()
                .text("Расписание на завтра")
                .callbackData("shedule_tomorrow")
                .build();

        var button2 = InlineKeyboardButton.builder()
                .text("Расписание на неделю")
                .callbackData("shadule_week")
                .build();

        List<InlineKeyboardRow> keyboardRows = List.of(
                new InlineKeyboardRow(button1),
                new InlineKeyboardRow(button2)
        );


        InlineKeyboardMarkup markup = new InlineKeyboardMarkup(keyboardRows);
        message.setReplyMarkup(markup);

        telegramClient.execute(message);
    }
}
