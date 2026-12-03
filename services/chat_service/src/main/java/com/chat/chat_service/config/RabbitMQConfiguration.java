package com.chat.chat_service.config;

import org.springframework.amqp.core.Queue;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class RabbitMQConfiguration {

	public static final String USER_QUEUE = "user.events.queue";
	public static final String CHAT_EVENTS_QUEUE = "chat.events.queue";

	@Bean
	Queue userEventsQueue() {
		return new Queue(USER_QUEUE, true);
	}

	@Bean
	Queue chatEventsQueue() {
		return new Queue(CHAT_EVENTS_QUEUE, true);
	}

	@Bean
	MessageConverter jsonMessageConverter() {
		return new JacksonJsonMessageConverter();
	}
}
