package repository;

import domain.Entity;
import validation.Validator;
import exceptions.ValidationException;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import exceptions.DuplicateEntityException;
import exceptions.RepositoryException;
import java.time.format.DateTimeParseException;

/**
 * Repository that keeps entities in memory and mirrors them in a text file.
 * The file is read once, when the repository is created, and rewritten after every change.
 * Each entity is stored on one line; subclasses define the conversion between lines and entities.
 *
 * @param <ID> the type of the entity identifier
 * @param <E>  the type of entity stored
 */
public abstract class FileRepository<ID, E extends Entity<ID>> extends InMemoryRepository<ID, E> {
    private final Path filePath;
    private final Validator<E> validator;

    /**
     * Creates the repository and loads the existing entities from the file.
     * If the file does not exist, the repository starts empty.
     *
     * @param filePath the path of the file
     * @param validator the validator applied to every entity read from the file
     * @throws ValidationException if an entity in the file is invalid
     */
    protected FileRepository(String filePath, Validator<E> validator) {
        this.filePath = Path.of(filePath);
        this.validator = validator;
        loadFromFile();
    }

    /**
     * Converts a line of the file into an entity.
     *
     * @param line the line, without leading and trailing spaces
     * @return the entity described by the line
     */
    protected abstract E lineToEntity(String line);

    /**
     * Converts an entity into a line of the file.
     *
     * @param entity the entity
     * @return the line describing the entity
     */
    protected abstract String entityToLine(E entity);

    /**
     * Saves a new entity and updates the file.
     *
     * @param entity the entity to save
     */
    @Override
    public void save(E entity) {
        super.save(entity);
        writeToFile();
    }

    /**
     * Deletes the entity with the given id and updates the file.
     *
     * @param id the id of the entity to delete
     * @return the deleted entity
     */
    @Override
    public E delete(ID id) {
        E removed = super.delete(id);
        writeToFile();
        return removed;
    }

    /**
     * Reads all entities from the file into memory, validating each one.
     * The file is read with {@link Files#lines(Path)} inside a try-with-resources,
     * because the stream keeps the file open until it is closed.
     * Empty lines are ignored. Loading stops at the first invalid line,
     * with a message that gives the line number and the reason.
     *
     * @throws RepositoryException if the file cannot be read or a line is invalid
     */
    private void loadFromFile() {
        if (!Files.exists(filePath)) {
            return;
        }
        try (Stream<String> stream = Files.lines(filePath)) {
            List<String> lines = stream.collect(Collectors.toList());
            IntStream.range(0, lines.size())
                    .filter(index -> !lines.get(index).isBlank())
                    .forEach(index -> loadLine(lines.get(index), index + 1));
        } catch (IOException | UncheckedIOException e) {
            throw new RepositoryException("Could not read " + filePath, e);
        }
    }

    /**
     * Converts one line of the file into an entity, validates it and stores it in memory.
     *
     * @param line       the line read from the file
     * @param lineNumber the number of the line in the file, starting from 1
     * @throws RepositoryException if the line is invalid
     */
    private void loadLine(String line, int lineNumber) {
        try {
            E entity = lineToEntity(line.trim());
            validator.validate(entity);
            super.save(entity);
        } catch (ValidationException | DuplicateEntityException
                 | IllegalArgumentException | DateTimeParseException e) {
            throw new RepositoryException("Invalid line " + lineNumber + " in " + filePath
                    + ": " + e.getMessage(), e);
        }
    }

    /**
     * Rewrites the file with all entities currently in memory.
     * The lines are obtained through a stream over the entities and written with
     * {@link Files#write(Path, Iterable, java.nio.file.OpenOption...)}.
     * Creates the parent folder if it does not exist.
     *
     * @throws RepositoryException if the file cannot be written
     */
    private void writeToFile() {
        List<String> lines = findAll().stream()
                .map(this::entityToLine)
                .collect(Collectors.toList());
        try {
            Path parent = filePath.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.write(filePath, lines);
        } catch (IOException e) {
            throw new RepositoryException("Could not write " + filePath, e);
        }
    }
}