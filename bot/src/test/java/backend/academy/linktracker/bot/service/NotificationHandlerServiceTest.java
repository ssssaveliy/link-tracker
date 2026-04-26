package backend.academy.linktracker.bot.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import backend.academy.linktracker.bot.dto.LinkUpdate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class NotificationHandlerServiceTest {

    @Test
    void handle_skipsAlreadyDeliveredChatIdForSameEvent() {
        TelegramDeliveryService deliveryService = Mockito.mock(TelegramDeliveryService.class);
        InMemoryProcessedNotificationStore store = new InMemoryProcessedNotificationStore();
        NotificationHandlerService service = new NotificationHandlerService(deliveryService, store);
        LinkUpdate update = new LinkUpdate(1L, "https://example.com", "desc", List.of(1L));

        service.handle(update, "event-1");
        service.handle(update, "event-1");

        verify(deliveryService).deliver(eq(1L), anyString(), eq("https://example.com"));
    }

    @Test
    void handle_partialDeliveryRetriesOnlyFailedChatIds() {
        TelegramDeliveryService deliveryService = Mockito.mock(TelegramDeliveryService.class);
        InMemoryProcessedNotificationStore store = new InMemoryProcessedNotificationStore();
        NotificationHandlerService service = new NotificationHandlerService(deliveryService, store);
        LinkUpdate update = new LinkUpdate(1L, "https://example.com", "desc", List.of(1L, 2L));
        doThrow(new NotificationProcessingException("failed", new RuntimeException("boom")))
                .doNothing()
                .when(deliveryService)
                .deliver(eq(2L), anyString(), eq("https://example.com"));

        assertThatThrownBy(() -> service.handle(update, "event-1")).isInstanceOf(NotificationProcessingException.class);
        service.handle(update, "event-1");

        verify(deliveryService).deliver(eq(1L), anyString(), eq("https://example.com"));
        verify(deliveryService, Mockito.times(2)).deliver(eq(2L), anyString(), eq("https://example.com"));
        assertThat(store.isDelivered("event-1", 1L)).isTrue();
        assertThat(store.isDelivered("event-1", 2L)).isTrue();
    }

    @Test
    void handle_invalidNotificationThrowsValidationExceptionBeforeTelegramCall() {
        TelegramDeliveryService deliveryService = Mockito.mock(TelegramDeliveryService.class);
        NotificationHandlerService service =
                new NotificationHandlerService(deliveryService, new InMemoryProcessedNotificationStore());
        LinkUpdate update = new LinkUpdate(0L, "https://example.com", "desc", List.of(1L));

        assertThatThrownBy(() -> service.handle(update, "event-1")).isInstanceOf(NotificationValidationException.class);
        verify(deliveryService, never()).deliver(eq(1L), anyString(), eq("https://example.com"));
    }
}
