package com.starbank.recommender;

import com.starbank.recommender.dto.RecommendationDto;
import com.starbank.recommender.dto.UserRecommendationsDto;
import com.starbank.recommender.repository.RecommendationsRepository;
import com.starbank.recommender.service.RecommendationService;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.bots.DefaultBotOptions;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
public class RecommendationBot extends TelegramLongPollingBot {

    private final RecommendationService recommendationService;
    private final RecommendationsRepository recommendationsRepository;

    public RecommendationBot(RecommendationService recommendationService,
                             RecommendationsRepository recommendationsRepository) {
        super(new DefaultBotOptions());
        this.recommendationService = recommendationService;
        this.recommendationsRepository = recommendationsRepository;
    }

    @Override
    public String getBotUsername() {
        String name = System.getenv("BOT_NAME");
        return (name == null || name.isBlank()) ? "starbank-recommender-bot" : name;
    }

    @Override
    public String getBotToken() {
        String token = System.getenv("TELEGRAM_BOT_TOKEN");
        return (token == null || token.isBlank()) ? "" : token;
    }

    @Override
    public void onUpdateReceived(Update update) {
        if (update.hasMessage() && update.getMessage().hasText()) {
            String text = update.getMessage().getText();
            long chatId = update.getMessage().getChatId();

            if ("/start".equals(text)) {
                sendMsg(chatId, "Привет! Я бот StarBank. Напиши /recommend <username>");
                return;
            }

            if (text.startsWith("/recommend ")) {
                String username = text.substring(10).trim();
                if (username.isEmpty()) {
                    sendMsg(chatId, "Укажите username после /recommend");
                    return;
                }
                handleRecommendation(chatId, username);
                return;
            }

            sendMsg(chatId, "Неизвестная команда. Попробуй /start или /recommend <username>");
        }
    }

    private void handleRecommendation(long chatId, String username) {
        // Ищем пользователя в H2 через JDBC
        Optional<String> fullName = recommendationsRepository.findFullNameByUsername(username);

        if (fullName.isEmpty()) {
            sendMsg(chatId, "Пользователь не найден");
            return;
        }

        // id пользователя тоже берём из H2 — нужно получить его тем же запросом
        UUID userId = recommendationsRepository.findUserIdByUsername(username)
                .orElse(null);
        if (userId == null) {
            sendMsg(chatId, "Пользователь не найден");
            return;
        }

        UserRecommendationsDto dto = recommendationService.getRecommendations(userId);

        StringBuilder sb = new StringBuilder();
        sb.append("Здравствуйте, ").append(fullName.get()).append("!\n\nНовые продукты для вас:\n");

        List<RecommendationDto> recs = dto.recommendations();
        if (recs.isEmpty()) {
            sb.append("Пока нет подходящих рекомендаций.");
        } else {
            for (RecommendationDto r : recs) {
                sb.append("- ").append(r.name()).append(": ").append(r.text()).append("\n");
            }
        }

        sendMsg(chatId, sb.toString());
    }

    private void sendMsg(long chatId, String text) {
        SendMessage message = new SendMessage();
        message.setChatId(String.valueOf(chatId));
        message.setText(text);
        try {
            execute(message);
        } catch (TelegramApiException e) {
            e.printStackTrace();
        }
    }
}