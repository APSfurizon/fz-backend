package net.furizon.backend.feature.roles.action.updateRoleInfo;

import net.furizon.backend.infrastructure.logging.LogCall;
import lombok.RequiredArgsConstructor;
import net.furizon.jooq.infrastructure.command.SqlCommand;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.jooq.util.postgres.PostgresDSL;
import org.springframework.stereotype.Component;

import static net.furizon.jooq.generated.Tables.ROLES;

@Component
@RequiredArgsConstructor
@LogCall
public class JooqUpdateRoleInfoAction implements UpdateRoleInformationAction {
    @NotNull private final SqlCommand command;

    @Override
    public boolean invoke(
            long roleId,
            @NotNull String roleInternalName,
            @Nullable String roleDisplayName,
            long roleAdmincountPriority,
            boolean showInAdminCount,
            String color) {

        return command.execute(
                PostgresDSL.update(ROLES)
                .set(ROLES.INTERNAL_NAME, roleInternalName)
                .set(ROLES.DISPLAY_NAME, roleDisplayName)
                .set(ROLES.ROLE_ADMINCOUNT_PRIORITY, roleAdmincountPriority)
                .set(ROLES.SHOW_IN_NOSECOUNT, showInAdminCount)
                .set(ROLES.COLOR, color)
                .where(ROLES.ROLE_ID.eq(roleId))
        ) > 0;
    }
}
