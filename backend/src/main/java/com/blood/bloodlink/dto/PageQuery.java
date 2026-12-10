package com.blood.bloodlink.dto;

import com.blood.bloodlink.exception.ApiException;
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.util.MultiValueMap;

public record PageQuery(int page, int size) {
    private static final Pattern DECIMAL = Pattern.compile("[0-9]+");

    public PageQuery {
        if (page < 0 || size < 1 || size > 100) {
            throw invalidQuery();
        }
    }

    public static PageQuery parse(MultiValueMap<String, String> query, Set<String> allowedFilters) {
        query.forEach((name, values) -> {
            if (values.size() != 1 || (!name.equals("page") && !name.equals("size")
                    && !allowedFilters.contains(name))) {
                throw invalidQuery();
            }
        });
        return new PageQuery(decimal(query.getFirst("page"), 0), decimal(query.getFirst("size"), 20));
    }

    public PageRequest toPageRequest(String idProperty) {
        return PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt", idProperty));
    }

    private static int decimal(String value, int defaultValue) {
        if (value == null) {
            return defaultValue;
        }
        if (!DECIMAL.matcher(value).matches()) {
            throw invalidQuery();
        }
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException exception) {
            throw invalidQuery();
        }
    }

    private static ApiException invalidQuery() {
        return new ApiException(400, "VALIDATION_ERROR", "Paramètres de requête invalides.");
    }
}
