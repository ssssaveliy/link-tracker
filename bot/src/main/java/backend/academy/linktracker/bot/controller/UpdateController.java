package backend.academy.linktracker.bot.controller;

import backend.academy.linktracker.bot.dto.LinkUpdate;
import backend.academy.linktracker.bot.service.NotificationHandlerService;
import backend.academy.linktracker.bot.service.NotificationProcessingException;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/updates")
public class UpdateController {

    private static final Logger log = LoggerFactory.getLogger(UpdateController.class);

    private final NotificationHandlerService notificationHandlerService;

    public UpdateController(NotificationHandlerService notificationHandlerService) {
        this.notificationHandlerService = notificationHandlerService;
    }

    @PostMapping
    public ResponseEntity<Void> handleUpdate(@Valid @RequestBody LinkUpdate update) {
        try {
            notificationHandlerService.handle(update, null);
        } catch (NotificationProcessingException exception) {
            log.warn(
                    "event=http_update_delivery_partially_failed id={} url={}",
                    update.getId(),
                    update.getUrl(),
                    exception);
        }
        return ResponseEntity.ok().build();
    }
}
