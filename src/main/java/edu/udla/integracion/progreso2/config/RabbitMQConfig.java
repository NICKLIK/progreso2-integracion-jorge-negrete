package edu.udla.integracion.progreso2.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.FanoutExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.boot.ApplicationRunner;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String BILLING_EXCHANGE = "billing.exchange";
    public static final String BILLING_QUEUE = "billing.queue";
    public static final String BILLING_ROUTING_KEY = "billing.created";

    public static final String APPOINTMENTS_EVENTS_EXCHANGE = "appointments.events";
    public static final String NOTIFICATIONS_QUEUE = "notifications.queue";
    public static final String ANALYTICS_QUEUE = "analytics.queue";

    @Bean
    public RabbitAdmin rabbitAdmin(ConnectionFactory connectionFactory) {
        RabbitAdmin rabbitAdmin = new RabbitAdmin(connectionFactory);
        rabbitAdmin.setAutoStartup(true);
        return rabbitAdmin;
    }

    @Bean
    public DirectExchange billingExchange() {
        return new DirectExchange(BILLING_EXCHANGE, true, false);
    }

    @Bean
    public Queue billingQueue() {
        return new Queue(BILLING_QUEUE, true);
    }

    @Bean
    public Binding billingBinding(
            @Qualifier("billingQueue") Queue billingQueue,
            @Qualifier("billingExchange") DirectExchange billingExchange
    ) {
        return BindingBuilder
                .bind(billingQueue)
                .to(billingExchange)
                .with(BILLING_ROUTING_KEY);
    }

    @Bean
    public FanoutExchange appointmentsEventsExchange() {
        return new FanoutExchange(APPOINTMENTS_EVENTS_EXCHANGE, true, false);
    }

    @Bean
    public Queue notificationsQueue() {
        return new Queue(NOTIFICATIONS_QUEUE, true);
    }

    @Bean
    public Queue analyticsQueue() {
        return new Queue(ANALYTICS_QUEUE, true);
    }

    @Bean
    public Binding notificationsBinding(
            @Qualifier("notificationsQueue") Queue notificationsQueue,
            @Qualifier("appointmentsEventsExchange") FanoutExchange appointmentsEventsExchange
    ) {
        return BindingBuilder
                .bind(notificationsQueue)
                .to(appointmentsEventsExchange);
    }

    @Bean
    public Binding analyticsBinding(
            @Qualifier("analyticsQueue") Queue analyticsQueue,
            @Qualifier("appointmentsEventsExchange") FanoutExchange appointmentsEventsExchange
    ) {
        return BindingBuilder
                .bind(analyticsQueue)
                .to(appointmentsEventsExchange);
    }

    @Bean
    public ApplicationRunner declararRabbitMQ(
            RabbitAdmin rabbitAdmin,
            @Qualifier("billingExchange") DirectExchange billingExchange,
            @Qualifier("billingQueue") Queue billingQueue,
            @Qualifier("billingBinding") Binding billingBinding,
            @Qualifier("appointmentsEventsExchange") FanoutExchange appointmentsEventsExchange,
            @Qualifier("notificationsQueue") Queue notificationsQueue,
            @Qualifier("analyticsQueue") Queue analyticsQueue,
            @Qualifier("notificationsBinding") Binding notificationsBinding,
            @Qualifier("analyticsBinding") Binding analyticsBinding
    ) {
        return args -> {
            rabbitAdmin.declareExchange(billingExchange);
            rabbitAdmin.declareQueue(billingQueue);
            rabbitAdmin.declareBinding(billingBinding);

            rabbitAdmin.declareExchange(appointmentsEventsExchange);
            rabbitAdmin.declareQueue(notificationsQueue);
            rabbitAdmin.declareQueue(analyticsQueue);
            rabbitAdmin.declareBinding(notificationsBinding);
            rabbitAdmin.declareBinding(analyticsBinding);

            System.out.println("RabbitMQ configurado: exchanges y colas declaradas correctamente.");
        };
    }
}