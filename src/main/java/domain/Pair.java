package domain;

/**
 * Immutable pair of two values.
 * Equality and hash code are based on both values.
 *
 * @param first  the first value
 * @param second the second value
 * @param <A>    the type of the first value
 * @param <B>    the type of the second value
 */
public record Pair<A, B>(A first, B second) {
}