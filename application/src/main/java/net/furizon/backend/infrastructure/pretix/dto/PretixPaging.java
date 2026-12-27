package net.furizon.backend.infrastructure.pretix.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Data
public class PretixPaging<R> {
    public static final int DEFAULT_PAGE = 1;

    @JsonIgnore
    private final Pattern pageNumberPatter = Pattern.compile("page=(\\d+)");

    private final int page;

    private final int count;

    @Nullable
    private final String next;

    @Nullable
    private final String previous;

    // Can't find any info if is nullable
    @Nullable
    private final List<R> results;

    public boolean hasNext() {
        return next != null;
    }

    @Nullable
    private Integer extractPageNumber(@Nullable String s, boolean crashOnNoPage) {
        if (s == null) {
            if (crashOnNoPage) {
                throw new NoSuchElementException("No more pages");
            }
            return null;
        }

        Matcher matcher = pageNumberPatter.matcher(s);
        if (!matcher.find()) {
            return 1;
            //throw new IllegalArgumentException("Couldn't find page from url");
        }

        return Integer.parseInt(matcher.group(1));
    }

    public @Nullable Integer nextPage(boolean crashOnNoPage) {
        return extractPageNumber(next, crashOnNoPage);
    }
    public int nextPage() {
        return extractPageNumber(next, true);
    }
    public @Nullable Integer previousPage(boolean crashOnNoPage) {
        return extractPageNumber(previous, crashOnNoPage);
    }
    public int previousPage() {
        return extractPageNumber(previous, true);
    }

    public static <R> PretixPaging<R> empty() {
        return new PretixPaging<>(
            0,
            1,
            null,
            null,
            null
        );
    }
}
