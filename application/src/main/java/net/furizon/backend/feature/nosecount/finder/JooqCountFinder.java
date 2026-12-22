package net.furizon.backend.feature.nosecount.finder;

import net.furizon.backend.infrastructure.logging.LogCall;
import lombok.RequiredArgsConstructor;
import net.furizon.backend.feature.fursuits.dto.FursuitDisplayData;
import net.furizon.backend.feature.fursuits.mapper.JooqFursuitDisplayMapper;
import net.furizon.backend.feature.nosecount.dto.JooqAdmincountObj;
import net.furizon.backend.feature.nosecount.dto.JooqNosecountObj;
import net.furizon.backend.feature.nosecount.mapper.JooqAdmincountObjMapper;
import net.furizon.backend.feature.nosecount.mapper.JooqNosecountObjMapper;
import net.furizon.backend.feature.user.dto.UserDisplayData;
import net.furizon.backend.feature.user.mapper.JooqUserDisplayMapper;
import net.furizon.jooq.generated.tables.Orders;
import net.furizon.jooq.infrastructure.query.SqlQuery;
import org.jetbrains.annotations.NotNull;
import org.jooq.Field;
import org.jooq.Record1;
import org.jooq.util.postgres.PostgresDSL;
import org.springframework.stereotype.Component;

import java.util.List;

import static net.furizon.jooq.generated.Tables.FURSUITS;
import static net.furizon.jooq.generated.Tables.FURSUITS_ORDERS;
import static net.furizon.jooq.generated.Tables.MEDIA;
import static net.furizon.jooq.generated.Tables.ORDERS;
import static net.furizon.jooq.generated.Tables.ROLES;
import static net.furizon.jooq.generated.Tables.ROOMS;
import static net.furizon.jooq.generated.Tables.ROOM_GUESTS;
import static net.furizon.jooq.generated.Tables.USERS;
import static net.furizon.jooq.generated.Tables.USER_HAS_ROLE;

@Component
@RequiredArgsConstructor
@LogCall
public class JooqCountFinder implements CountsFinder {
    @NotNull private final SqlQuery sqlQuery;

    public static final Field<List<String>> ROLE_NAMES_COLUMN = PostgresDSL.multiset(
            PostgresDSL.select(ROLES.INTERNAL_NAME)
                    .from(USER_HAS_ROLE)
                    .join(ROLES).on(ROLES.ROLE_ID.eq(USER_HAS_ROLE.ROLE_ID))
                    .where(USER_HAS_ROLE.USER_ID.eq(USERS.USER_ID))
                    .orderBy(ROLES.ROLE_ADMINCOUNT_PRIORITY, ROLES.DISPLAY_NAME, ROLES.INTERNAL_NAME)
    ).convertFrom(r -> r.map(Record1::value1));

    @Override
    public @NotNull List<FursuitDisplayData> getFursuits(long eventId) {
        return sqlQuery.fetch(
            PostgresDSL.select(
                FURSUITS.FURSUIT_ID,
                FURSUITS.FURSUIT_NAME,
                FURSUITS.FURSUIT_SPECIES,
                FURSUITS.SHOW_OWNER,
                FURSUITS.USER_ID,
                ORDERS.ORDER_SPONSORSHIP_TYPE,
                MEDIA.MEDIA_ID,
                MEDIA.MEDIA_PATH,
                MEDIA.MEDIA_TYPE,
                MEDIA.MEDIA_STORE_METHOD
            )
            .from(FURSUITS)
            .innerJoin(USERS)
            .on(
                FURSUITS.USER_ID.eq(USERS.USER_ID)
                .and(USERS.SHOW_IN_NOSECOUNT.isTrue())
            )
            .innerJoin(FURSUITS_ORDERS)
            .on(
                FURSUITS.FURSUIT_ID.eq(FURSUITS_ORDERS.FURSUIT_ID)
                .and(FURSUITS.SHOW_IN_FURSUITCOUNT.isTrue())
            )
            .innerJoin(ORDERS)
            .on(
                FURSUITS_ORDERS.ORDER_ID.eq(ORDERS.ID)
                .and(ORDERS.EVENT_ID.eq(eventId))
            )
            .leftJoin(MEDIA)
            .on(FURSUITS.MEDIA_ID_PROPIC.eq(MEDIA.MEDIA_ID))
            .orderBy(FURSUITS.FURSUIT_NAME)
        ).stream().map(f -> JooqFursuitDisplayMapper.mapWithOrder(f, false)).toList();
    }

    @Override
    public @NotNull List<UserDisplayData> getSponsors(long eventId) {
        return sqlQuery.fetch(
            PostgresDSL.select(
                USERS.USER_ID,
                USERS.USER_FURSONA_NAME,
                USERS.USER_LOCALE,
                USERS.USER_LANGUAGE,
                MEDIA.MEDIA_PATH,
                MEDIA.MEDIA_TYPE,
                MEDIA.MEDIA_ID,
                MEDIA.MEDIA_STORE_METHOD,
                ORDERS.ORDER_SPONSORSHIP_TYPE
            )
            .from(USERS)
            .innerJoin(ORDERS)
            .on(
                USERS.USER_ID.eq(ORDERS.USER_ID)
                .and(USERS.SHOW_IN_NOSECOUNT.isTrue())
                .and(ORDERS.ORDER_SPONSORSHIP_TYPE.greaterThan((short) 0))
                .and(ORDERS.EVENT_ID.eq(eventId))
            )
            .leftJoin(MEDIA)
            .on(USERS.MEDIA_ID_PROPIC.eq(MEDIA.MEDIA_ID))
            .orderBy(USERS.USER_FURSONA_NAME)
        ).stream().map(JooqUserDisplayMapper::map).toList();
    }


    @Override
    public @NotNull List<JooqNosecountObj> getNosecount(long eventId) {
        Orders roomOwnerOrder = ORDERS.as("roomOwnerOrder");
        return sqlQuery.fetch(
            PostgresDSL.select(
                USERS.USER_ID,
                USERS.USER_FURSONA_NAME,
                USERS.USER_LOCALE,
                USERS.USER_LANGUAGE,
                MEDIA.MEDIA_PATH,
                MEDIA.MEDIA_TYPE,
                MEDIA.MEDIA_ID,
                MEDIA.MEDIA_STORE_METHOD,
                ORDERS.ORDER_SPONSORSHIP_TYPE,

                ORDERS.ORDER_DAILY_DAYS,
                ORDERS.ORDER_EXTRA_DAYS_TYPE,

                ROOMS.ROOM_ID,
                ROOMS.ROOM_NAME,
                roomOwnerOrder.USER_ID,
                roomOwnerOrder.ORDER_ROOM_CAPACITY,
                roomOwnerOrder.ORDER_ROOM_PRETIX_ITEM_ID,
                roomOwnerOrder.ORDER_ROOM_INTERNAL_NAME,
                roomOwnerOrder.ORDER_HOTEL_INTERNAL_NAME,

                ROLE_NAMES_COLUMN
            )
            .from(USERS)
            .innerJoin(ORDERS)
            .on(
                USERS.USER_ID.eq(ORDERS.USER_ID)
                .and(ORDERS.EVENT_ID.eq(eventId))
                .and(USERS.SHOW_IN_NOSECOUNT.isTrue())
            )
            .leftJoin(
                ROOM_GUESTS
                .innerJoin(ROOMS)
                .on(
                    ROOM_GUESTS.ROOM_ID.eq(ROOMS.ROOM_ID)
                    .and(ROOMS.SHOW_IN_NOSECOUNT.isTrue())
                )
                .innerJoin(roomOwnerOrder)
                .on(
                    ROOMS.ORDER_ID.eq(roomOwnerOrder.ID)
                    .and(roomOwnerOrder.EVENT_ID.eq(eventId))
                )
            )
            .on(
                USERS.USER_ID.eq(ROOM_GUESTS.USER_ID)
                .and(ROOM_GUESTS.CONFIRMED.isTrue())
            )
            .leftJoin(MEDIA)
            .on(USERS.MEDIA_ID_PROPIC.eq(MEDIA.MEDIA_ID))
            .orderBy(ROOMS.ROOM_ID, ROOM_GUESTS.ROOM_GUEST_ID)
        ).stream().map(r -> JooqNosecountObjMapper.map(r, roomOwnerOrder)).toList();
    }

    @Override
    public @NotNull List<JooqAdmincountObj> getAdmins() {
        return sqlQuery.fetch(
            PostgresDSL.select(
                USERS.USER_ID,
                USERS.USER_FURSONA_NAME,
                USERS.USER_LOCALE,
                USERS.USER_LANGUAGE,
                MEDIA.MEDIA_PATH,
                MEDIA.MEDIA_TYPE,
                MEDIA.MEDIA_ID,
                MEDIA.MEDIA_STORE_METHOD,
                ROLES.ROLE_ID,
                ROLES.DISPLAY_NAME,
                ROLES.INTERNAL_NAME
            )
            .from(USERS)
            .innerJoin(USER_HAS_ROLE)
            .on(USERS.USER_ID.eq(USER_HAS_ROLE.USER_ID))
            .innerJoin(ROLES)
            .on(
                USER_HAS_ROLE.ROLE_ID.eq(ROLES.ROLE_ID)
                .and(ROLES.SHOW_IN_NOSECOUNT.isTrue())
            )
            .leftJoin(MEDIA)
            .on(USERS.MEDIA_ID_PROPIC.eq(MEDIA.MEDIA_ID))
            .orderBy(
                ROLES.ROLE_ADMINCOUNT_PRIORITY,
                ROLES.DISPLAY_NAME,
                ROLES.INTERNAL_NAME,
                ROLES.ROLE_ID
            )
        ).stream().map(JooqAdmincountObjMapper::map).toList();
    }
}
