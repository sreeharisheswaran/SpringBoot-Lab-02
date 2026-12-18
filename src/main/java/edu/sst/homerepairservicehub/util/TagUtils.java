package edu.sst.homerepairservicehub.util;

import edu.sst.homerepairservicehub.exception.InvalidRequestException;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

/** Tags are stored trimmed and lower-cased, with duplicates removed. */
public final class TagUtils {

    private TagUtils() {
    }

    public static Set<String> normalizeAll(Collection<String> tags) {
        Set<String> result = new LinkedHashSet<>();
        if (tags != null) {
            for (String tag : tags) {
                if (tag != null && !tag.isBlank()) {
                    result.add(tag.trim().toLowerCase(Locale.ROOT));
                }
            }
        }
        return result;
    }

    /** Validates and trims the tag used in a search. */
    public static String requireTag(String tag) {
        if (tag == null || tag.isBlank()) {
            throw new InvalidRequestException("Query parameter 'tag' must not be blank");
        }
        return tag.trim();
    }
}
