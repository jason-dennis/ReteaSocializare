package util.paging;

import java.util.List;

/**
 * One page of results, together with the total number of elements over all pages.
 *
 * @param elementsOnPage        the elements on this page
 * @param totalNumberOfElements the number of elements over all pages
 * @param <E>                   the type of the elements
 */
public record Page<E>(List<E> elementsOnPage, int totalNumberOfElements) {
}