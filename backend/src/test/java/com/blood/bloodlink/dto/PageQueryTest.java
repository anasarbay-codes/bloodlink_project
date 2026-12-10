package com.blood.bloodlink.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.blood.bloodlink.exception.ApiException;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.util.LinkedMultiValueMap;

class PageQueryTest {
    @Test
    void appliesDefaultsAndSortsByDateThenPrimaryKeyDescending() {
        var query = new LinkedMultiValueMap<String, String>();
        query.add("bloodType", "O_POS");

        var page = PageQuery.parse(query, Set.of("bloodType")).toPageRequest("userId");

        assertEquals(0, page.getPageNumber());
        assertEquals(20, page.getPageSize());
        assertEquals(Sort.by(Sort.Direction.DESC, "createdAt", "userId"), page.getSort());
    }

    @Test
    void rejectsUnknownAndRepeatedParameters() {
        var query = new LinkedMultiValueMap<String, String>();
        query.add("sort", "createdAt");
        assertThrows(ApiException.class, () -> PageQuery.parse(query, Set.of()));

        query.clear();
        query.add("city", "Rabat");
        query.add("city", "Fès");
        assertThrows(ApiException.class, () -> PageQuery.parse(query, Set.of("city")));
    }

    @Test
    void rejectsMalformedNumbersAndSizeOutsideTheContract() {
        var query = new LinkedMultiValueMap<String, String>();
        for (String value : List.of("", "-1", "+1", " 1", "1.5", "2147483648")) {
            query.set("page", value);
            var error = assertThrows(ApiException.class, () -> PageQuery.parse(query, Set.of()));
            assertEquals(400, error.status());
            assertEquals("VALIDATION_ERROR", error.code());
        }

        query.clear();
        query.set("size", "0");
        assertThrows(ApiException.class, () -> PageQuery.parse(query, Set.of()));
        query.set("size", "101");
        assertThrows(ApiException.class, () -> PageQuery.parse(query, Set.of()));
    }

    @Test
    void preservesRequestedPaginationForAnEmptyResult() {
        var query = new LinkedMultiValueMap<String, String>();
        query.set("page", "9");
        query.set("size", "100");
        var request = PageQuery.parse(query, Set.of()).toPageRequest("id");

        assertEquals(new PageResponse<String>(List.of(), 9, 100, 0, 0),
                PageResponse.from(Page.<String>empty(request)));
    }
}
