package net.furizon.backend.infrastructure.security.permissions.finder;

import net.furizon.backend.feature.nosecount.dto.NosecountRole;
import net.furizon.backend.feature.roles.dto.responses.ListedRoleResponse;
import net.furizon.backend.feature.roles.dto.responses.UserHasRoleResponse;
import net.furizon.backend.infrastructure.security.permissions.Permission;
import net.furizon.backend.infrastructure.security.permissions.Role;
import net.furizon.backend.infrastructure.security.permissions.dto.JooqPermission;
import net.furizon.backend.infrastructure.security.permissions.dto.JooqUserHasRole;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;

public interface PermissionFinder {
    @NotNull Set<Permission> getUserPermissions(long userId);

    @NotNull List<JooqPermission> getPermissionsFromRoleId(long roleId);

    @NotNull List<JooqPermission> getPermissionsFromRoleInternalName(@NotNull String roleInternalName);

    @Nullable Role getRoleFromId(long roleId);

    @Nullable Role getRoleFromInternalName(@NotNull String roleInternalName);

    @NotNull List<Role> getRolesFromUserId(long userId);

    @NotNull List<Long> getUsersWithRoleInternalName(@NotNull String roleInternalName);

    @NotNull List<Long> getUsersWithRoleId(long roleId);

    @NotNull List<UserHasRoleResponse> getDisplayUsersWithRoleId(long roleId);

    @NotNull List<JooqUserHasRole> getUserHasRoleByRoleId(long roleId);

    @NotNull List<Long> getUsersWithPermission(@NotNull Permission permission);

    boolean userHasRole(long userId, long roleId);

    boolean userHasRole(long userId, @NotNull String roleInternalName);

    boolean userHasPermission(long userId, @NotNull Permission permission);
    boolean userHasAnyPermission(long userId, @NotNull Collection<Permission> permissions);
    boolean userHasAnyPermission(long userId, @NotNull Permission... permissions);
    boolean userHasAllPermissions(long userId, @NotNull Collection<Permission> permissions);
    boolean userHasAllPermissions(long userId, @NotNull Permission... permissions);

    @NotNull List<Role> searchRolesByName(@NotNull String name);

    @NotNull List<ListedRoleResponse> listPermissions();

    @NotNull Map<String, NosecountRole> getNosecountRoles();
}
