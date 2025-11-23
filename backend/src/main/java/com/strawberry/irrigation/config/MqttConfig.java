package com.strawberry.irrigation.config;

import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.integration.mqtt.core.DefaultMqttPahoClientFactory;
import org.springframework.integration.mqtt.core.MqttPahoClientFactory;

/**
 * MQTT 客户端工厂配置
 * 提供 MqttPahoClientFactory 以供 MQTTCommandServiceImpl 注入使用。
 */
@Configuration
public class MqttConfig {

    @Bean
    public MqttConnectOptions mqttConnectOptions(
            @Value("${mqtt.url:tcp://localhost:1883}") String brokerUrl,
            @Value("${mqtt.username:}") String username,
            @Value("${mqtt.password:}") String password,
            @Value("${mqtt.connectionTimeout:5}") int connectionTimeoutSeconds,
            @Value("${mqtt.keepAliveInterval:20}") int keepAliveIntervalSeconds,
            @Value("${mqtt.automaticReconnect:true}") boolean automaticReconnect
    ) {
        MqttConnectOptions options = new MqttConnectOptions();
        options.setServerURIs(new String[]{brokerUrl});
        if (username != null && !username.isBlank()) {
            options.setUserName(username);
        }
        if (password != null && !password.isBlank()) {
            options.setPassword(password.toCharArray());
        }
        options.setAutomaticReconnect(automaticReconnect);
        options.setConnectionTimeout(connectionTimeoutSeconds);
        options.setKeepAliveInterval(keepAliveIntervalSeconds);
        return options;
    }

    @Bean
    public MqttPahoClientFactory mqttClientFactory(MqttConnectOptions options) {
        DefaultMqttPahoClientFactory factory = new DefaultMqttPahoClientFactory();
        factory.setConnectionOptions(options);
        return factory;
    }
}