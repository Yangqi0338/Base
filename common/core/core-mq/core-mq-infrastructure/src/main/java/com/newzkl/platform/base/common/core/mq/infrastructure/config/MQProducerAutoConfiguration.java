package com.newzkl.platform.base.common.core.mq.infrastructure.config;

import com.newzkl.platform.base.common.core.mq.infrastructure.annotation.MQProducer;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.producer.DefaultMQProducer;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.Assert;
import org.springframework.util.ObjectUtils;

/**
 * 自动装配消息生产者
 *
 * <p>仅装配普通生产者: 事务语义(事务内落库、提交后投递)由
 * {@code AbstractMQTransactionProducer} 以本地消息表模式实现。</p>
 */
@Slf4j
@Configuration
@ConditionalOnBean(MQBaseAutoConfiguration.class)
public class MQProducerAutoConfiguration extends MQBaseAutoConfiguration {

    @Setter
    private static DefaultMQProducer producer;

    /**
     * 暴露默认生产者。仅存在消费者的项目无需构建生产者。
     *
     * @return 默认生产者，无生产者 Bean 时返回 null
     * @throws Exception 生产者启动异常
     */
    @Bean
    public DefaultMQProducer exposeProducer() throws Exception {
        // 仅按 bean 定义查询类型, 不实例化匹配 bean —— 避免在自身创建过程中拉起生产者形成循环依赖
        String[] beans = applicationContext.getBeanNamesForAnnotation(MQProducer.class);
        if (ObjectUtils.isEmpty(beans)) {
            return null;
        }
        if (producer == null) {
            Assert.notNull(mqProperties.getProducerGroup(), "producer group must be defined");
            Assert.notNull(mqProperties.getNameServerAddress(), "name server address must be defined");
            producer = new DefaultMQProducer(mqProperties.getProducerGroup());
            producer.setNamesrvAddr(mqProperties.getNameServerAddress());
            producer.setSendMsgTimeout(mqProperties.getSendMsgTimeout());
            producer.setSendMessageWithVIPChannel(mqProperties.getVipChannelEnabled());
            producer.start();
        }
        return producer;
    }
}
