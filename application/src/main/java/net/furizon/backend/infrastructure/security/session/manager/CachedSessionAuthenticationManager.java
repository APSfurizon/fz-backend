package net.furizon.backend.infrastructure.security.session.manager;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.f4b6a3.uuid.UuidCreator;
import net.furizon.backend.infrastructure.logging.LogCall;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.furizon.backend.feature.authentication.Authentication;
import net.furizon.backend.feature.authentication.AuthenticationCodes;
import net.furizon.backend.feature.authentication.mapper.JooqAuthenticationMapper;
import net.furizon.backend.infrastructure.localization.TranslationService;
import net.furizon.backend.infrastructure.localization.TranslationUtil;
import net.furizon.backend.infrastructure.security.SecurityConfig;
import net.furizon.backend.infrastructure.security.session.Session;
import net.furizon.backend.infrastructure.security.session.mapper.JooqSessionMapper;
import net.furizon.backend.infrastructure.web.exception.ApiException;
import net.furizon.jooq.infrastructure.command.SqlCommand;
import net.furizon.jooq.infrastructure.query.SqlQuery;
import org.apache.commons.lang3.tuple.Triple;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jooq.SelectJoinStep;
import org.jooq.util.postgres.PostgresDSL;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static net.furizon.jooq.generated.Tables.AUTHENTICATIONS;
import static net.furizon.jooq.generated.Tables.EMAIL_CONFIRMATION_REQUEST;
import static net.furizon.jooq.generated.Tables.RESET_PASSWORD_REQUESTS;
import static net.furizon.jooq.generated.Tables.SESSIONS;
import static net.furizon.jooq.generated.Tables.USERS;

@Slf4j
@Service
@RequiredArgsConstructor
@LogCall
public class CachedSessionAuthenticationManager implements SessionAuthenticationManager {
    private static final long SESSION_AUTHENTICATION_CACHE = 30L;
    private static final long SESSION_UPDATE_TIMEOUT = 30L;

    @NotNull private final SqlQuery sqlQuery;
    @NotNull private final SqlCommand sqlCommand;

    @NotNull private final SecurityConfig securityConfig;

    @NotNull private final PasswordEncoder encoder;

    @NotNull private final TranslationService translationService;

    private final Cache<@NotNull UUID, Triple<Session, Authentication, Locale>> sessionAuthenticationPairCache =
            Caffeine.newBuilder()
            .expireAfterAccess(SESSION_AUTHENTICATION_CACHE, TimeUnit.MINUTES)
            .build();


    @Override
    public int clearExpiredSessions() {
        int expired = sqlCommand.execute(
            PostgresDSL.deleteFrom(SESSIONS)
            .where(SESSIONS.EXPIRES_AT.lessOrEqual(OffsetDateTime.now()))
        );
        sessionAuthenticationPairCache.invalidateAll();
        return expired;
    }

    @Override
    public boolean updateSession(@NotNull Session session, @NotNull String clientIp, long userId) {
        UUID sessionId = session.getId();
        OffsetDateTime now = OffsetDateTime.now();
        OffsetDateTime lastModified = session.getModifiedAt();
        if (ChronoUnit.MINUTES.between(now, lastModified) < SESSION_UPDATE_TIMEOUT
                && session.getLastUsedByIpAddress().equals(clientIp)) {
            log.debug("Skipping session object update for {} (user = {}, ip = {})", sessionId, userId, clientIp);
            return true;
        }

        OffsetDateTime expireAt = now.plusSeconds(securityConfig.getSession().getExpiration().getSeconds());
        boolean res = sqlCommand.execute(
            PostgresDSL.update(SESSIONS)
            .set(SESSIONS.LAST_USED_BY_IP_ADDRESS, clientIp)
            .set(SESSIONS.MODIFIED_AT, now)
            .set(SESSIONS.EXPIRES_AT, expireAt)
            .where(SESSIONS.ID.eq(sessionId))
        ) > 0;
        sessionAuthenticationPairCache.invalidate(sessionId);
        return res;
    }
    @Override
    public boolean deleteSession(@NotNull UUID sessionId) {
        boolean res = sqlCommand.execute(
            PostgresDSL.deleteFrom(SESSIONS)
            .where(SESSIONS.ID.eq(sessionId))
        ) > 0;
        sessionAuthenticationPairCache.invalidate(sessionId);
        return res;
    }
    @Override
    public @NotNull UUID createSession(long userId, @NotNull String clientIp, @Nullable String userAgent) {
        final var sessionId = UuidCreator.getTimeOrderedEpoch();
        final var createdAt = OffsetDateTime.now();
        final var expiredAt = createdAt.plusSeconds(securityConfig.getSession().getExpiration().getSeconds());
        sqlCommand.execute(
            PostgresDSL.insertInto(
                SESSIONS,
                SESSIONS.ID,
                SESSIONS.USER_AGENT,
                SESSIONS.CREATED_BY_IP_ADDRESS,
                SESSIONS.LAST_USED_BY_IP_ADDRESS,
                SESSIONS.USER_ID,
                SESSIONS.CREATED_AT,
                SESSIONS.MODIFIED_AT,
                SESSIONS.EXPIRES_AT
            )
            .values(
                sessionId,
                userAgent,
                clientIp,
                clientIp,
                userId,
                createdAt,
                createdAt,
                expiredAt
            )
        );

        return sessionId;
    }

    @Override
    public void clearOldestSessions(long userId) {
        List<Session> sessions = getUserSessions(userId);
        final var oldestSessionIds = sessions.stream()
            .sorted(Comparator.comparing(Session::getExpiresAt).reversed())
            // -1 because we are planning to insert one more session after the clean
            .skip((long) (securityConfig.getSession().getMaxAllowedSessionsSize() - 1))
            .map(Session::getId)
            .toList();

        sqlCommand.execute(
            PostgresDSL.deleteFrom(SESSIONS)
            .where(SESSIONS.ID.in(oldestSessionIds))
        );

        sessionAuthenticationPairCache.invalidateAll(oldestSessionIds);
    }
    @Override
    public void clearAllSession(long userId) {
        final var oldSessions = sqlCommand
            .executeResult(
                PostgresDSL.deleteFrom(SESSIONS)
                .where(SESSIONS.USER_ID.eq(userId))
                .returning(SESSIONS.ID)
            )
            .stream()
            .map((it) -> it.get(SESSIONS.ID))
            .toList();

        sessionAuthenticationPairCache.invalidateAll(oldSessions);
    }

    @Override
    public @NotNull List<Session> getUserSessions(long userId) {
        return sqlQuery.fetch(
            PostgresDSL.select(
                SESSIONS.ID,
                SESSIONS.USER_AGENT,
                SESSIONS.CREATED_AT,
                SESSIONS.MODIFIED_AT,
                SESSIONS.EXPIRES_AT,
                SESSIONS.CREATED_BY_IP_ADDRESS,
                SESSIONS.LAST_USED_BY_IP_ADDRESS
            )
            .from(SESSIONS)
            .where(SESSIONS.USER_ID.eq(userId))
            .orderBy(SESSIONS.CREATED_AT.desc())
        ).stream().map(JooqSessionMapper::map).toList();
    }
    @Override
    public int getUserSessionsCount(long userId) {
        return sqlQuery.count(
            PostgresDSL.select(SESSIONS.ID)
            .from(SESSIONS)
            .where(SESSIONS.USER_ID.eq(userId))
        );
    }
    @Override
    public @Nullable Triple<Session, Authentication, Locale> findSessionWithAuthenticationById(UUID sessionId) {
        Triple<Session, Authentication, Locale> res = sessionAuthenticationPairCache.getIfPresent(sessionId);
        if (res == null) {
            res = sqlQuery.fetchFirst(
                PostgresDSL.select(
                    SESSIONS.ID,
                    SESSIONS.USER_AGENT,
                    SESSIONS.CREATED_AT,
                    SESSIONS.MODIFIED_AT,
                    SESSIONS.EXPIRES_AT,
                    SESSIONS.CREATED_BY_IP_ADDRESS,
                    SESSIONS.LAST_USED_BY_IP_ADDRESS,
                    AUTHENTICATIONS.AUTHENTICATION_ID,
                    AUTHENTICATIONS.AUTHENTICATION_EMAIL,
                    AUTHENTICATIONS.AUTHENTICATION_EMAIL_VERIFICATION_CREATION,
                    AUTHENTICATIONS.AUTHENTICATION_DISABLED,
                    AUTHENTICATIONS.AUTHENTICATION_HASHED_PASSWORD,
                    AUTHENTICATIONS.AUTHENTICATION_FAILED_ATTEMPTS,
                    AUTHENTICATIONS.AUTHENTICATION_TOKEN,
                    AUTHENTICATIONS.USER_ID,
                    USERS.USER_LANGUAGE
                )
                .from(SESSIONS)
                .innerJoin(AUTHENTICATIONS)
                .on(
                    AUTHENTICATIONS.USER_ID.eq(SESSIONS.USER_ID)
                    .and(SESSIONS.ID.eq(sessionId))
                    .and(AUTHENTICATIONS.AUTHENTICATION_EMAIL_VERIFICATION_CREATION.isNull())
                    .and(AUTHENTICATIONS.AUTHENTICATION_DISABLED.isFalse())
                ).innerJoin(USERS)
                .on(USERS.USER_ID.eq(AUTHENTICATIONS.USER_ID))
            )
            .mapOrNull(record ->
                Triple.of(
                    JooqSessionMapper.map(record),
                    JooqAuthenticationMapper.map(record),
                    TranslationUtil.parseLocale(record.get(USERS.USER_LANGUAGE))
                )
            );
            if (res != null) {
                sessionAuthenticationPairCache.put(sessionId, res);
            }
        }
        return res;
    }

    @Override
    public @Nullable Authentication findAuthenticationByEmail(@NotNull String email) {
        return sqlQuery.fetchFirst(
            selectAuthentication()
            .where(AUTHENTICATIONS.AUTHENTICATION_EMAIL.equalIgnoreCase(email))
        ).mapOrNull(JooqAuthenticationMapper::map);
    }
    @Override
    public @Nullable Authentication findAuthenticationByUserId(long userId) {
        return sqlQuery.fetchFirst(
            selectAuthentication()
            .where(AUTHENTICATIONS.USER_ID.eq(userId))
        ).mapOrNull(JooqAuthenticationMapper::map);
    }
    private @NotNull SelectJoinStep<?> selectAuthentication() {
        return PostgresDSL.select(
            AUTHENTICATIONS.AUTHENTICATION_ID,
            AUTHENTICATIONS.AUTHENTICATION_EMAIL,
            AUTHENTICATIONS.AUTHENTICATION_EMAIL_VERIFICATION_CREATION,
            AUTHENTICATIONS.AUTHENTICATION_DISABLED,
            AUTHENTICATIONS.AUTHENTICATION_HASHED_PASSWORD,
            AUTHENTICATIONS.AUTHENTICATION_FAILED_ATTEMPTS,
            AUTHENTICATIONS.AUTHENTICATION_TOKEN,
            AUTHENTICATIONS.USER_ID
        )
        .from(AUTHENTICATIONS);
    }

    @Override
    public UUID createAuthentication(long userId, @NotNull String email, @NotNull String password) {
        long authId = sqlCommand.executeResult(
            PostgresDSL.insertInto(
                AUTHENTICATIONS,
                AUTHENTICATIONS.USER_ID,
                AUTHENTICATIONS.AUTHENTICATION_EMAIL,
                AUTHENTICATIONS.AUTHENTICATION_HASHED_PASSWORD
            )
            .values(
                userId,
                email,
                encoder.encode(securityConfig.getPasswordSalt() + password)
            )
            .returning(AUTHENTICATIONS.AUTHENTICATION_ID)
        ).getFirst().get(AUTHENTICATIONS.AUTHENTICATION_ID);
        UUID reqId = UuidCreator.getTimeOrderedEpoch();
        sqlCommand.execute(
            PostgresDSL.insertInto(
                EMAIL_CONFIRMATION_REQUEST,
                EMAIL_CONFIRMATION_REQUEST.MAIL_CONFIRM_REQ_ID,
                EMAIL_CONFIRMATION_REQUEST.AUTHENTICATION_ID
            )
            .values(
                reqId,
                authId
            )
        );
        return reqId;
    }

    @Override
    public boolean markEmailAsVerified(@NotNull UUID reqId) {
        Optional<Long> authId = sqlCommand.executeResult(
            PostgresDSL.deleteFrom(EMAIL_CONFIRMATION_REQUEST)
            .where(EMAIL_CONFIRMATION_REQUEST.MAIL_CONFIRM_REQ_ID.eq(reqId))
            .returning(EMAIL_CONFIRMATION_REQUEST.AUTHENTICATION_ID)
        ).stream().map(r -> r.get(EMAIL_CONFIRMATION_REQUEST.AUTHENTICATION_ID)).findFirst();
        if (authId.isEmpty()) {
            return false;
        }

        Optional<Long> usrId = sqlCommand.executeResult(
                PostgresDSL.update(AUTHENTICATIONS)
                .setNull(AUTHENTICATIONS.AUTHENTICATION_EMAIL_VERIFICATION_CREATION)
                .where(AUTHENTICATIONS.AUTHENTICATION_ID.eq(authId.get()))
                .returning(AUTHENTICATIONS.USER_ID)
        ).stream().map(r -> r.get(AUTHENTICATIONS.USER_ID)).findFirst();
        if (usrId.isEmpty()) {
            return false;
        }

        invalidateCache(usrId.get());
        return true;
    }

    @Override
    public void disableUser(long userId) {
        sqlCommand.execute(
            PostgresDSL.update(AUTHENTICATIONS)
            .set(AUTHENTICATIONS.AUTHENTICATION_DISABLED, true)
            .where(AUTHENTICATIONS.USER_ID.eq(userId))
        );
        clearAllSession(userId);
    }
    @Override
    public void renableUser(long userId) {
        sqlCommand.execute(
            PostgresDSL.update(AUTHENTICATIONS)
            .set(AUTHENTICATIONS.AUTHENTICATION_DISABLED, false)
            .set(AUTHENTICATIONS.AUTHENTICATION_FAILED_ATTEMPTS, (short) 0)
            .where(AUTHENTICATIONS.USER_ID.eq(userId))
        );
        clearAllSession(userId);
    }

    @Override
    public void changeEmail(long userId, @NotNull String mail) {
        sqlCommand.execute(
            PostgresDSL.update(AUTHENTICATIONS)
            .set(AUTHENTICATIONS.AUTHENTICATION_EMAIL, mail)
            .where(AUTHENTICATIONS.USER_ID.eq(userId))
        );
        invalidateCache(userId);
    }
    @Override
    public void changePassword(long userId, @NotNull String password) {
        String pwEncoded = encoder.encode(securityConfig.getPasswordSalt() + password);

        boolean samePw = sqlQuery.fetchFirst(
            PostgresDSL.select(AUTHENTICATIONS.AUTHENTICATION_ID)
            .from(AUTHENTICATIONS)
            .where(
                AUTHENTICATIONS.USER_ID.eq(userId)
                .and(AUTHENTICATIONS.AUTHENTICATION_HASHED_PASSWORD.eq(pwEncoded))
            )
            .limit(1)
        ).isPresent();
        if (samePw) {
            throw new ApiException(translationService.error("authentication.reset.same_password"),
                    AuthenticationCodes.PW_CHAGE_SAME_PASSWORD);
        }

        sqlCommand.execute(
            PostgresDSL.update(AUTHENTICATIONS)
            .set(
                AUTHENTICATIONS.AUTHENTICATION_HASHED_PASSWORD,
                pwEncoded
            )
            .set(AUTHENTICATIONS.AUTHENTICATION_FAILED_ATTEMPTS, (short) 0)
            .where(AUTHENTICATIONS.USER_ID.eq(userId))
        );
        //Whoever knew the old password, or stole a login token, must not stay logged in
        clearAllSession(userId);
    }
    @Override
    public @Nullable Long getUserIdFromPasswordResetReqId(@Nullable UUID pwResetId) {
        return sqlQuery.fetchFirst(
            PostgresDSL.select(AUTHENTICATIONS.USER_ID)
            .from(AUTHENTICATIONS)
            .innerJoin(RESET_PASSWORD_REQUESTS)
            .on(
                RESET_PASSWORD_REQUESTS.AUTHENTICATION_ID.eq(AUTHENTICATIONS.AUTHENTICATION_ID)
                .and(RESET_PASSWORD_REQUESTS.RESETPW_REQ_ID.eq(pwResetId))
            )
        ).mapOrNull(r -> r.get(AUTHENTICATIONS.USER_ID));
    }
    @Override
    public boolean deletePasswordResetAttempt(@NotNull UUID pwResetId) {
        return sqlCommand.execute(
            PostgresDSL.deleteFrom(RESET_PASSWORD_REQUESTS)
            .where(RESET_PASSWORD_REQUESTS.RESETPW_REQ_ID.eq(pwResetId))
        ) > 0;
    }
    @Override
    public boolean isResetPwRequestPending(@NotNull UUID pwResetId) {
        return sqlQuery.fetchFirst(
            PostgresDSL.select(RESET_PASSWORD_REQUESTS.RESETPW_REQ_ID)
            .from(RESET_PASSWORD_REQUESTS)
            .where(RESET_PASSWORD_REQUESTS.RESETPW_REQ_ID.eq(pwResetId))
            .limit(1)
        ).isPresent();
    }
    @Override
    public @Nullable UUID initResetPassword(@NotNull String email) {
        Long authId = sqlQuery.fetchFirst(
            PostgresDSL.select(AUTHENTICATIONS.AUTHENTICATION_ID)
            .from(AUTHENTICATIONS)
            .where(AUTHENTICATIONS.AUTHENTICATION_EMAIL.eq(email))
        ).mapOrNull(r -> r.get(AUTHENTICATIONS.AUTHENTICATION_ID));
        if (authId == null) {
            return null;
        }

        boolean alreadyResettingPw = sqlQuery.fetchFirst(
            PostgresDSL.select(RESET_PASSWORD_REQUESTS.RESETPW_REQ_ID)
            .from(RESET_PASSWORD_REQUESTS)
            .where(RESET_PASSWORD_REQUESTS.AUTHENTICATION_ID.eq(authId))
        ).isPresent();
        if (alreadyResettingPw) {
            return null;
        }

        UUID resetPwId = UuidCreator.getTimeOrderedEpoch();
        sqlCommand.execute(
            PostgresDSL.insertInto(
                RESET_PASSWORD_REQUESTS,
                RESET_PASSWORD_REQUESTS.RESETPW_REQ_ID,
                RESET_PASSWORD_REQUESTS.AUTHENTICATION_ID
            ).values(
                resetPwId,
                authId
            )
        );
        return resetPwId;
    }
    @Override
    public void resetLoginAttempts(@NotNull String email) {
        Optional<Long> userId = sqlCommand.executeResult(
            PostgresDSL.update(AUTHENTICATIONS)
            .set(AUTHENTICATIONS.AUTHENTICATION_FAILED_ATTEMPTS, (short) 0)
            .where(AUTHENTICATIONS.AUTHENTICATION_EMAIL.eq(email))
            .returning(AUTHENTICATIONS.USER_ID)
        ).stream().map(r -> r.get(AUTHENTICATIONS.USER_ID)).findFirst();
        userId.ifPresent(this::invalidateCache);
    }
    @Override
    public void increaseLoginAttempts(@NotNull String email) {
        Optional<Long> userId = sqlCommand.executeResult(
            PostgresDSL.update(AUTHENTICATIONS)
            .set(AUTHENTICATIONS.AUTHENTICATION_FAILED_ATTEMPTS, AUTHENTICATIONS.AUTHENTICATION_FAILED_ATTEMPTS.plus(1))
            .where(AUTHENTICATIONS.AUTHENTICATION_EMAIL.eq(email))
            .returning(AUTHENTICATIONS.USER_ID)
        ).stream().map(r -> r.get(AUTHENTICATIONS.USER_ID)).findFirst();
        userId.ifPresent(this::invalidateCache);
    }

    @Override
    public int deleteUnverifiedEmailAccounts() {
        OffsetDateTime deleteFrom = OffsetDateTime.now().minusHours(securityConfig.getUnverifiedEmailExpireHours());
        return sqlCommand.execute(
            PostgresDSL.deleteFrom(USERS)
            .where(USERS.USER_ID.in(
                PostgresDSL.select(AUTHENTICATIONS.USER_ID)
                .from(AUTHENTICATIONS)
                .where(
                    AUTHENTICATIONS.AUTHENTICATION_EMAIL_VERIFICATION_CREATION.isNotNull()
                    .and(AUTHENTICATIONS.AUTHENTICATION_EMAIL_VERIFICATION_CREATION.lessThan(deleteFrom))
                )
            ))
        );
    }
    @Override
    public int deleteExpiredPasswordResets() {
        OffsetDateTime deleteFrom =
                OffsetDateTime.now().minusHours(securityConfig.getUnverifiedPasswordResetExpireHours());
        return sqlCommand.execute(
            PostgresDSL.deleteFrom(RESET_PASSWORD_REQUESTS)
            .where(RESET_PASSWORD_REQUESTS.CREATED_AT.lessThan(deleteFrom))
        );
    }

    private void invalidateCache(long userId) {
        List<UUID> sessions = sqlQuery.fetch(
            PostgresDSL.select(SESSIONS.ID)
            .from(SESSIONS)
            .where(SESSIONS.USER_ID.eq(userId))
        ).stream().map(q -> q.get(SESSIONS.ID)).toList();
        sessionAuthenticationPairCache.invalidateAll(sessions);
    }
}
