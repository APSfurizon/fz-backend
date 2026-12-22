package net.furizon.backend.feature.nosecount.dto;

import lombok.Builder;
import lombok.Data;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

@Data
@Builder
public class NosecountRole {
    @NotNull private final String internalName;
    @NotNull private final String displayName;
    @Nullable private final String color;
}
