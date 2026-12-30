package io.propagatepdf.model.geometry;

import io.propagatepdf.api.unit.PageSize;

import java.util.List;

/**
 * A finished page and everything to draw on it, in drawing order.
 *
 * @param pageNumber  number of the page, starting at 1
 */
public record ResolvedPage(PageSize pageSize, int pageNumber, List<ResolvedFragment> fragments) {

    public ResolvedPage {
        if (pageSize   == null) throw new NullPointerException("pageSize");
        if (pageNumber <  1)    throw new IllegalArgumentException("pageNumber must be >= 1");
        fragments = List.copyOf(fragments);
    }

    public int fragmentCount() {
        return fragments.size();
    }
}
