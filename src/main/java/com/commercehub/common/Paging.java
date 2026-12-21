package com.commercehub.common;

import java.util.Set;
import org.springframework.data.domain.*;

public final class Paging {
    private Paging() {}
    public static Pageable page(int page,int size,String sort,String direction,Set<String> allowed) {
        if(page < 0 || size < 1 || size > 100) throw ApiException.invalid("page must be nonnegative and size must be 1–100");
        String[] fields = sort.split(",", -1);
        String[] directions = direction.split(",", -1);
        if (directions.length != 1 && directions.length != fields.length) {
            throw ApiException.invalid("Specify one sort direction or one direction per field");
        }
        Set<String> seen = new java.util.HashSet<>();
        Sort sorting = Sort.unsorted();
        for (int index = 0; index < fields.length; index++) {
            String field = fields[index].trim();
            if (!allowed.contains(field)) throw ApiException.invalid("Unsupported sort field");
            if (!seen.add(field)) throw ApiException.invalid("Duplicate sort field");
            Sort.Direction order;
            try {
                order = Sort.Direction.fromString(directions[directions.length == 1 ? 0 : index].trim());
            } catch (IllegalArgumentException ex) {
                throw ApiException.invalid("Sort direction must be asc or desc");
            }
            sorting = sorting.and(Sort.by(order, field));
        }
        if (!seen.contains("id")) sorting = sorting.and(Sort.by("id"));
        return PageRequest.of(page,size,sorting);
    }
}
