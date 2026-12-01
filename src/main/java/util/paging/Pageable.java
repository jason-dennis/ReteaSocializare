package util.paging;

/**
 * Describes which page of results is requested.
 *
 * @param pageNumber the zero-based index of the page
 * @param pageSize   the maximum number of elements on a page
 */
public record Pageable(int pageNumber, int pageSize) {
}