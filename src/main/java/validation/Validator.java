package validation;

import exceptions.ValidationException;

/**
 * Validates entities of a given type.
 *
 * @param <T> the type of entity to validate
 */
@FunctionalInterface
public interface Validator<T> {

    /**
     * Checks whether the given entity is valid.
     *
     * @param entity the entity to validate
     * @throws ValidationException if the entity is invalid
     */
    void validate(T entity);

    default Validator<T> andThen(Validator<T> other) {
        return entity -> {
            validate(entity);
            other.validate(entity);
        };
    }
}
