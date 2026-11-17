package net.furizon.backend.feature.gallery.cronjobs;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.furizon.backend.feature.gallery.finder.UploadFinder;
import net.furizon.backend.feature.pretix.objects.event.Event;
import net.furizon.backend.feature.pretix.objects.event.finder.EventFinder;
import net.furizon.backend.infrastructure.configuration.FrontendConfig;
import net.furizon.backend.infrastructure.email.EmailSenderService;
import net.furizon.backend.infrastructure.email.EmailVars;
import net.furizon.backend.infrastructure.email.MailVarPair;
import net.furizon.backend.infrastructure.localization.TranslationService;
import net.furizon.backend.infrastructure.localization.model.TranslatableValue;
import net.furizon.backend.infrastructure.security.permissions.Permission;
import org.jetbrains.annotations.NotNull;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

import static net.furizon.backend.feature.gallery.GalleryEmailTexts.TEMPLATE_UPLOAD_PENDING_NOTIFICATION;

@Slf4j
@Component
@RequiredArgsConstructor
public class SendGalleryPendingAdminEmailCronjob {
    @NotNull
    private final UploadFinder uploadFinder;
    @NotNull
    private final EventFinder eventFinder;
    @NotNull
    private final TranslationService translationService;
    @NotNull
    private final EmailSenderService emailSenderService;
    @NotNull
    private final FrontendConfig frontendConfig;

    @Scheduled(cron = "0 30 10 * * 6")
    public void run() {
        log.info("Pending medias notifier cronjob is running");
        List<String> eventNames = uploadFinder.getEventIdsWithPendingMedias().stream().map(id -> {
            Event e = eventFinder.findEventById(id);
            if (e == null) {
                return null;
            }
            var names = e.getEventNames();
            if (names == null || names.isEmpty()) {
                return null;
            }
            return e.getLocalizedName(translationService);
        }).filter(Objects::nonNull).toList();

        log.debug("Event names with pending medias: {}", eventNames);

        if (eventNames.isEmpty()) {
            return;
        }

        emailSenderService.prepareAndSendForPermission(
                Permission.UPLOADS_CAN_MANAGE_UPLOADS,
                TranslatableValue.ofEmail("mail.gallery_pending_upload_notification.title"),
                TEMPLATE_UPLOAD_PENDING_NOTIFICATION,

                MailVarPair.of(EmailVars.EVENT_NAME, String.join(", ", eventNames)),
                MailVarPair.of(EmailVars.LINK, frontendConfig.getGalleryPageUrl())
        );
    }
}
