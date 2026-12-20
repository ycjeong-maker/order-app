package com.study.orderapi.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicConfig {

    /** 앱이 뜰 때 토픽이 없으면 만들어요. 운영(MSK)에서는 replicas를 3으로 올려요 */
    @Bean
    public NewTopic orderCreatedTopic(@Value("${app.kafka.topic}") String topic,
                                      @Value("${app.kafka.partitions}") int partitions,
                                      @Value("${app.kafka.replicas}") int replicas) {
        return TopicBuilder.name(topic).partitions(partitions).replicas(replicas).build();
    }
}
