package net.furizon.backend.feature.membership.finder;

import net.furizon.backend.feature.pretix.objects.event.Event;
import net.furizon.backend.infrastructure.logging.LogCall;
import lombok.RequiredArgsConstructor;
import net.furizon.backend.feature.membership.dto.PersonalUserInformation;
import net.furizon.backend.feature.membership.mapper.MembershipInfoMapper;
import net.furizon.jooq.infrastructure.query.SqlQuery;
import org.apache.commons.lang3.tuple.Pair;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jooq.exception.NoDataFoundException;
import org.jooq.util.postgres.PostgresDSL;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.Collection;
import java.util.Map;
import java.util.stream.Collectors;

import static net.furizon.jooq.generated.Tables.MEMBERSHIP_INFO;
import static net.furizon.jooq.generated.Tables.ORDERS;

@Component
@RequiredArgsConstructor
@LogCall
public class JooqPersonalInfoFinder implements PersonalInfoFinder {
    private final SqlQuery sqlQuery;

    @Override
    public @NotNull Map<Long, Pair<String, String>> getFullNameByUserIds(@NotNull Collection<Long> userIds) {
        return sqlQuery.fetch(
            PostgresDSL.select(
                MEMBERSHIP_INFO.INFO_FIRST_NAME,
                MEMBERSHIP_INFO.INFO_LAST_NAME,
                MEMBERSHIP_INFO.USER_ID
            )
            .from(MEMBERSHIP_INFO)
            .where(MEMBERSHIP_INFO.USER_ID.in(userIds))
        ).stream().collect(Collectors.toMap(
            r -> r.get(MEMBERSHIP_INFO.USER_ID),
            r -> Pair.of(r.get(MEMBERSHIP_INFO.INFO_FIRST_NAME), r.get(MEMBERSHIP_INFO.INFO_LAST_NAME))
        ));
    }

    @Override
    public @Nullable PersonalUserInformation findByUserId(long userId) {
        try {
            return sqlQuery
                .fetchSingle(
                    PostgresDSL
                        .select(
                            MEMBERSHIP_INFO.ID,
                            MEMBERSHIP_INFO.INFO_FIRST_NAME,
                            MEMBERSHIP_INFO.INFO_LAST_NAME,
                            MEMBERSHIP_INFO.INFO_FISCAL_CODE,
                            MEMBERSHIP_INFO.INFO_DOCUMENT_SEX,
                            MEMBERSHIP_INFO.INFO_GENDER,
                            MEMBERSHIP_INFO.INFO_BIRTH_CITY,
                            MEMBERSHIP_INFO.INFO_BIRTH_REGION,
                            MEMBERSHIP_INFO.INFO_BIRTH_COUNTRY,
                            MEMBERSHIP_INFO.INFO_BIRTHDAY,
                            MEMBERSHIP_INFO.INFO_CITIZENSHIP,
                            MEMBERSHIP_INFO.INFO_ADDRESS,
                            MEMBERSHIP_INFO.INFO_ZIP,
                            MEMBERSHIP_INFO.INFO_CITY,
                            MEMBERSHIP_INFO.INFO_REGION,
                            MEMBERSHIP_INFO.INFO_COUNTRY,
                            MEMBERSHIP_INFO.INFO_PHONE_PREFIX,
                            MEMBERSHIP_INFO.INFO_PHONE,
                            MEMBERSHIP_INFO.INFO_ALLERGIES,
                            MEMBERSHIP_INFO.LAST_UPDATED_EVENT_ID,
                            MEMBERSHIP_INFO.USER_ID,
                            MEMBERSHIP_INFO.INFO_ID_TYPE,
                            MEMBERSHIP_INFO.INFO_ID_NUMBER,
                            MEMBERSHIP_INFO.INFO_ID_ISSUER,
                            MEMBERSHIP_INFO.INFO_ID_EXPIRY,
                            MEMBERSHIP_INFO.INFO_SHIRT_SIZE,
                            MEMBERSHIP_INFO.INFO_TELEGRAM_USERNAME
                        )
                        .from(MEMBERSHIP_INFO)
                        .where(MEMBERSHIP_INFO.USER_ID.eq(userId))
                )
                .map(MembershipInfoMapper::map);
        } catch (NoDataFoundException e) {
            return null;
        }
    }

    @Override
    public @NotNull Map<Long, LocalDate> findAllUserIdsByExpiredId() {
        return findAllUserIdsByExpiredId(null);
    }

    @Override
    public @NotNull Map<Long, LocalDate> findAllUserIdsByExpiredId(@Nullable Event attendingEvent) {
        var q = PostgresDSL.select(
                MEMBERSHIP_INFO.USER_ID,
                MEMBERSHIP_INFO.INFO_ID_EXPIRY
            ).from(MEMBERSHIP_INFO);

        if (attendingEvent != null) {
            q = q
                .innerJoin(ORDERS)
                .on(
                    MEMBERSHIP_INFO.USER_ID.eq(ORDERS.USER_ID)
                    .and(ORDERS.EVENT_ID.eq(attendingEvent.getId()))
                );
        }

        return sqlQuery.fetch(
            q.where(MEMBERSHIP_INFO.INFO_ID_EXPIRY.lessThan(LocalDate.now()))
        ).stream()
        .map(r -> Pair.of(
            r.get(MEMBERSHIP_INFO.USER_ID),
            r.get(MEMBERSHIP_INFO.INFO_ID_EXPIRY))
        ).collect(Collectors.toMap(Pair::getLeft, Pair::getRight));
    }
}
