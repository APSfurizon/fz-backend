package net.furizon.backend.feature.roles.mapper;

import net.furizon.backend.feature.nosecount.dto.NosecountRole;
import org.jooq.Record;
import static net.furizon.jooq.generated.Tables.ROLES;

public class NosecountRoleMapper {

    public static NosecountRole map(Record record) {
        return NosecountRole.builder()
                .internalName(record.get(ROLES.INTERNAL_NAME))
                .displayName(record.get(ROLES.DISPLAY_NAME))
                .color(record.get(ROLES.COLOR))
                .build();
    }

}
