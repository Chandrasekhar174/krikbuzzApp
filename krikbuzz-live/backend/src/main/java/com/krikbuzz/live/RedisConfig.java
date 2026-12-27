package com.krikbuzz.live;

import java.util.concurrent.Executors;
import org.springframework.context.annotation.*;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.listener.*;
import tools.jackson.databind.ObjectMapper;

@Configuration
public class RedisConfig {
    @Bean
    RedisMessageListenerContainer listener(RedisConnectionFactory factory, LiveHub hub, ObjectMapper json) {
        var container = new RedisMessageListenerContainer();
        container.setConnectionFactory(factory);
        container.setTaskExecutor(Executors.newSingleThreadExecutor()); // keeps messages in order
        container.addMessageListener(
            (message, pattern) -> hub.deliver(json.readValue(message.getBody(), LiveHub.Envelope.class)),
            new ChannelTopic("live"));
        return container;
    }
}
