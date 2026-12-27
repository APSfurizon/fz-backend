package net.furizon.backend.feature.fursuits;


import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.furizon.backend.feature.fursuits.dto.FursuitData;
import net.furizon.backend.feature.fursuits.finder.FursuitFinder;
import net.furizon.backend.feature.pretix.objects.event.Event;
import net.furizon.backend.feature.pretix.objects.order.Order;
import net.furizon.backend.infrastructure.fursuits.FursuitConfig;
import net.furizon.backend.infrastructure.localization.TranslationService;
import net.furizon.backend.infrastructure.security.GeneralChecks;
import net.furizon.backend.infrastructure.security.GeneralResponseCodes;
import net.furizon.backend.infrastructure.security.permissions.Permission;
import net.furizon.backend.infrastructure.security.permissions.finder.PermissionFinder;
import net.furizon.backend.infrastructure.web.exception.ApiException;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;

@Slf4j
@Component
@RequiredArgsConstructor
public class FursuitChecks {
    @NotNull private final PermissionFinder permissionFinder;
    @NotNull private final GeneralChecks generalChecks;
    @NotNull private final FursuitFinder fursuitFinder;
    @NotNull private final FursuitConfig fursuitConfig;
    @NotNull private final TranslationService translationService;


    public static final Permission[] PERMISSIONS = {
        //If this changes, reminder to update the various @PermissionRequired in FursuitController
        Permission.CAN_MANAGE_USER_PUBLIC_INFO,
        Permission.CAN_PERFORM_CHECKINS
    };
    public boolean isAdmin(long userId) {
        return permissionFinder.userHasAnyPermission(userId, PERMISSIONS);
    }

    public void assertPermissionAndTimeframe(long userId, long fursuitId,
                                             @Nullable Event event, @Nullable OffsetDateTime deadline) {
        assertPermissionAndTimeframe(
            userId,
            fursuitId,
            event,
            deadline,
            isAdmin(userId)
        );
    }
    public void assertPermissionAndTimeframe(long userId, long fursuitId,
                                             @Nullable Event event, @Nullable OffsetDateTime deadline,
                                             @Nullable Boolean isAdminCached) {
        generalChecks.assertTimeframeForEventNotPassedAllowAdmin(
                deadline,
                event,
                fursuitId,
                userId,
                null,
                isAdminCached
        );
        assertUserHasPermissionOnFursuit(userId, fursuitId, isAdminCached);
    }

    public @NotNull FursuitData getFursuitAndAssertItExists(long fursuitId,
                                                            @Nullable Event event, @Nullable Long userId,
                                                            boolean isOwner) {
        FursuitData data = fursuitFinder.getFursuit(fursuitId, event, userId, isOwner);
        assertFursuitExists(data);
        return data;
    }
    @Contract("null -> fail")
    public void assertFursuitExists(@Nullable FursuitData fursuit) {
        assertFursuitObjExists(fursuit);
    }

    public void assertUserHasPermissionOnFursuit(long userId, @NotNull FursuitData fursuit) {
        assertUserHasPermissionOnFursuit(userId, fursuit, null);
    }
    public void assertUserHasPermissionOnFursuit(long userId,
                                                 @NotNull FursuitData fursuit,
                                                 @Nullable Boolean isAdminCached) {
        if (userId != fursuit.getOwnerId()) {
            if (isAdminCached == null) {
                isAdminCached = isAdmin(userId);
            }
            if (!isAdminCached) {
                log.error("User {} is trying to manage fursuit {} but it's not the owner! (1)",
                        userId, fursuit.getFursuit().getId());
                throw new ApiException(translationService.error("badge.fursuit.fail.not_owner"),
                        GeneralResponseCodes.USER_IS_NOT_ADMIN);
            }
        }
    }
    public void assertUserHasPermissionOnFursuit(long userId, long fursuitId) {
        assertUserHasPermissionOnFursuit(userId, fursuitId, null);
    }
    public void assertUserHasPermissionOnFursuit(long userId, long fursuitId, @Nullable Boolean isAdminCached) {
        Long fursuitOwnerId = fursuitFinder.getFursuitOwner(fursuitId);
        assertFursuitObjExists(fursuitOwnerId);
        if (isAdminCached == null) {
            isAdminCached = isAdmin(userId);
        }
        if (userId != fursuitOwnerId && !isAdminCached) {
            log.error("User {} is trying to manage fursuit {} but it's not the owner! (2)", userId, fursuitId);
            throw new ApiException(translationService.error("badge.fursuit.fail.not_owner"),
                GeneralResponseCodes.USER_IS_NOT_ADMIN);
        }
    }

    public void assertUserHasNotReachedMaxBackendFursuitNo(long userId) {
        //This suffers from race conditions
        int alreadyRegisteredSuits = fursuitFinder.countFursuitsOfUser(userId);
        if (alreadyRegisteredSuits >= fursuitConfig.getMaxBackendFursuitsNo()) {
            log.error("User {} has reached fursuit limits! Congrats!!!", userId);
            throw new ApiException(translationService.error(
                    "badge.fursuit.fail.limit_reached",
                    fursuitConfig.getMaxBackendFursuitsNo()
            ), FursuitErrorCodes.TOO_MANY_FURSUITS_ARE_YOU_A_MILLIONAIRE);
        }
    }

    public void assertUserHasNotReachedMaxFursuitBadges(long userId, @NotNull Order order) {
        int max = fursuitConfig.getDefaultFursuitsNo() + order.getExtraFursuits();
        int alreadyRegisteredSuits = fursuitFinder.countFursuitOfUserToEvent(userId, order);
        if (alreadyRegisteredSuits >= Math.min(max, (int) fursuitConfig.getMaxExtraFursuits())) {
            log.error("User {} has reached max fursuit badges. Max = {}", userId, max);
            throw new ApiException(translationService.error("badge.fursuit.fail.bring_to_event_limit_reached"),
                    FursuitErrorCodes.FURSUIT_BADGES_ENDED);
        }
    }

    public void assertFursuitNotAlreadyBroughtToCurrentEvent(long fursuitId, @NotNull Order order) {
        boolean b = fursuitFinder.isFursuitBroughtToEvent(fursuitId, order);
        if (b) {
            log.error("Fursuit {} is already brought to current event {}! (1)", fursuitId, order.getEventId());
            throw new ApiException(translationService.error("badge.fursuit.fail.already_bringing_to_event"),
                FursuitErrorCodes.FURSUIT_ALREADY_BROUGHT_TO_CURRENT_EVENT);
        }
    }
    public void assertFursuitNotAlreadyBroughtToCurrentEvent(@NotNull FursuitData fursuit, @NotNull Order order) {
        if (fursuit.isBringingToEvent()) {
            log.error("Fursuit {} is already brought to current event {}! (2)",
                    fursuit.getFursuit().getId(), order.getEventId());
            throw new ApiException(translationService.error("badge.fursuit.fail.already_bringing_to_event"),
                    FursuitErrorCodes.FURSUIT_ALREADY_BROUGHT_TO_CURRENT_EVENT);
        }
    }

    public void assertFursuitIsBroughtToCurrentEvent(long fursuitId, @NotNull Order order) {
        boolean b = fursuitFinder.isFursuitBroughtToEvent(fursuitId, order);
        if (!b) {
            log.error("Fursuit {} is not brought to current event {}!", fursuitId, order.getEventId());
            throw new ApiException(translationService.error("badge.fursuit.fail.not_bringing_to_event"),
                FursuitErrorCodes.FURSUIT_NOT_BROUGHT_TO_CURRENT_EVENT);
        }
    }

    @Contract("null -> fail")
    public <V> @NotNull V assertFursuitObjExists(@Nullable V object) {
        if (object == null) {
            log.error("Fursuit not found!");
            throw new ApiException(
                    HttpStatus.NOT_FOUND,
                    translationService.error("badge.fursuit.not_found"),
                    FursuitErrorCodes.FURSUIT_NOT_FOUND
            );
        }
        return object;
    }
}
