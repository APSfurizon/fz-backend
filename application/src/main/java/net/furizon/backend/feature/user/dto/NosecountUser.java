package net.furizon.backend.feature.user.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import net.furizon.backend.infrastructure.pretix.model.ExtraDays;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

@Data
@AllArgsConstructor
public class NosecountUser {
    @NotNull private final UserDisplayData user;
    @NotNull private ExtraDays extraDays;
    @Nullable private List<String> roleNames;
}
