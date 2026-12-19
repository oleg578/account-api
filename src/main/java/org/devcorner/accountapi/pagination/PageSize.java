package org.devcorner.accountapi.pagination;

/**
 * Limits of the {@code size} request parameter.
 */
public final class PageSize {

    public static final String DEFAULT = "5";
    public static final int MAX = 100;

    private PageSize() {
    }
}
