package com.starbank.recommender;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.telegram.telegrambots.meta.TelegramBotsApi;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.updatesreceivers.DefaultBotSession;

@Configuration
public class BotInitializer {

    private final RecommendationBot bot;

    public BotInitializer(RecommendationBot bot) {
        this.bot = bot;
    }

    @Bean
    public TelegramBotsApi telegramBotsApi() throws TelegramApiException {
        TelegramBotsApi api = new TelegramBotsApi(DefaultBotSession.class);

        // Регистрируем бота только при наличии токена:
        if (bot.getBotToken() == null || bot.getBotToken().isBlank()) {
            return api;
        }

        api.registerBot(bot);
        return api;
    }
}