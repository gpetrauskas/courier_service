package gytis.courier.adapter.out.strategy.notification;

import gytis.courier.application.port.out.auth.PersonQueryPort;
import gytis.courier.application.port.out.notification.NotificationDeliveryPort;
import gytis.courier.application.port.out.websocket.WebSocketPublisherPort;
import gytis.courier.domain.notification.Notification;
import gytis.courier.domain.notification.NotificationTarget;
import gytis.courier.domain.exception.ResourceNotFoundException;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
    public class NotificationStrategyResolver implements NotificationDeliveryPort {
    private final Map<Class<? extends NotificationTarget>, NotificationDeliveryStrategy> strategies;
    private final WebSocketPublisherPort webSocketPublisherPort;
    private final PersonQueryPort personQueryPort;

    private static final String NOTIFICATION_TOPIC_PREFIX = "/topic/notifications/";
    private static final String NOTIFICATION_QUEUE_PREFIX = "/queue/notifications";

    public NotificationStrategyResolver(List<NotificationDeliveryStrategy> strategies, WebSocketPublisherPort webSocketPublisherPort, PersonQueryPort personQueryPort) {
        this.strategies = strategies.stream()
                .collect(Collectors.toMap(NotificationDeliveryStrategy::getSupportedType, s -> s));
        this.webSocketPublisherPort = webSocketPublisherPort;
        this.personQueryPort = personQueryPort;
    }

    @Override
    public void deliver(Notification notification) {
        NotificationDeliveryStrategy strategy = strategies.get(notification.getTarget().getClass());
        if (strategy == null) {
            throw new IllegalStateException( "No strategy found for target type: " + notification.getTarget().getClass());
        }

        switch (notification.getTarget()) {
            case NotificationTarget.Broadcast b -> webSocketPublisherPort.broadcast(NOTIFICATION_TOPIC_PREFIX + b.type().name(), notification);
            case NotificationTarget.Individual i -> webSocketPublisherPort.sendToUser(getEmail(i.personId()), NOTIFICATION_QUEUE_PREFIX, notification);
        }

        strategy.deliver(notification);
    }

    private String getEmail(Long id) {
        return personQueryPort.getEmailById(id)
                .orElseThrow(() -> new ResourceNotFoundException("email not found"));
    }
}
