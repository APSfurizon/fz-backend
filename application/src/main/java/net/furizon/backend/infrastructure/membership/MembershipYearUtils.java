package net.furizon.backend.infrastructure.membership;

import lombok.RequiredArgsConstructor;
import net.furizon.backend.infrastructure.configuration.MembershipConfig;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.time.LocalDate;


@Component
@RequiredArgsConstructor
public class MembershipYearUtils {
    @NotNull private final MembershipConfig config;

    public short getCurrentMembershipYear() {
        return getMembershipYear(LocalDate.now());
    }

    private @NotNull LocalDate getResetDateWithYear(int year) {
        return LocalDate.of(
                year,
                config.getCardEnumerationResetMonth(),
                config.getCardEnumerationResetDay()
        );
    }

    public @NotNull LocalDate getResetDateOfMembershipYear(short year) {
        return getResetDateWithYear((int) year + 1);
    }

    public short getMembershipYear(LocalDate date) {
        int year = date.getYear();
        LocalDate reset = getResetDateWithYear(year);

        if (date.isBefore(reset)) {
            year--;
        }
        return (short) year;
    }
}
