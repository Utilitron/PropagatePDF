package io.propagatepdf.engine.paginator;

import io.propagatepdf.api.unit.PageSize;
import io.propagatepdf.model.geometry.ResolvedFragment;
import io.propagatepdf.model.geometry.ResolvedPage;

import java.util.ArrayList;
import java.util.List;

/**
 * Cuts the flat list of fragments into pages at each {@link ResolvedFragment.PageBoundary}.
 */
public final class FragmentSlicer {

    private FragmentSlicer() {}

    /**
     * @param defaultSize  size of the first page, and of pages whose boundary names no size
     * @return the pages in order, blank ones included; never empty
     */
    public static List<ResolvedPage> slice(List<ResolvedFragment> fragments, PageSize defaultSize) {
        var pages       = new ArrayList<ResolvedPage>();
        var current     = new ArrayList<ResolvedFragment>();
        var currentSize = defaultSize;

        for (var fragment : fragments) {
            if (fragment instanceof ResolvedFragment.PageBoundary boundary) {
                pages.add(new ResolvedPage(currentSize, pages.size() + 1, current));
                current.clear();
                currentSize = boundary.pageSize() != null ? boundary.pageSize() : defaultSize;
            } else {
                current.add(fragment);
            }
        }
        pages.add(new ResolvedPage(currentSize, pages.size() + 1, current));
        return pages;
    }
}
