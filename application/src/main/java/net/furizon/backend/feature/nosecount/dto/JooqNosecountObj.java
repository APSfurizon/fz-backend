package net.furizon.backend.feature.nosecount.dto;

import lombok.Builder;
import lombok.Data;
import net.furizon.backend.infrastructure.media.dto.MediaResponse;
import net.furizon.backend.infrastructure.pretix.model.ExtraDays;
import net.furizon.backend.infrastructure.pretix.model.Sponsorship;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;

@Data
@Builder
public class JooqNosecountObj {
    private final long userId;
    @NotNull private final String fursonaName;
    @NotNull private final String userLocale;
    @NotNull private final Locale userLanguage;
    @Nullable private final MediaResponse media;
    @NotNull private final Sponsorship sponsorship;
    @NotNull private final ExtraDays extraDays;
    private final long dailyDays;

    // Room related data
    @Nullable private final Long roomId;
    @Nullable private final String roomName;
    @Nullable private final Short roomCapacity;
    @Nullable private final Long roomPretixItemId;
    @Nullable private final String roomInternalName;
    @Nullable private final String hotelInternalName;
    @Nullable private final Long roomOwnerUserId;

    // Roles related data
    @Nullable private final List<String> roleNames;
}
