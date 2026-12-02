package repository;

import config.AppConfig;
import domain.Entity;
import domain.FriendRequest;
import domain.Friendship;
import domain.Pair;
import domain.User;
import exceptions.ConfigurationException;
import validation.Validator;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Simple Factory for repositories. It is the only class that knows the concrete repository classes.
 * Each persistence type is mapped to the function that creates the repository for it.
 * The type and its parameters come from the configuration,
 * so both repositories are always created for the same type.
 */
public class RepositoryFactory {
    private final StorageType type;
    private final Map<StorageType, Function<Validator<User>, Repository<Long, User>>> userCreators =
            new EnumMap<>(StorageType.class);
    private final Map<StorageType, Function<Validator<Friendship>, Repository<Pair<Long, Long>, Friendship>>> friendshipCreators =
            new EnumMap<>(StorageType.class);
    private final Map<StorageType, Supplier<Repository<Long, FriendRequest>>> friendRequestCreators =
            new EnumMap<>(StorageType.class);

    /**
     * Creates the factory, reads the type of persistence from the configuration
     * and registers the creation function for each supported type.
     *
     * @param config the application configuration
     * @throws ConfigurationException if the repository type is missing or unknown
     */
    public RepositoryFactory(AppConfig config) {
        this.type = config.getStorageType();

        userCreators.put(StorageType.MEMORY, validator -> new UserInMemoryRepository());
        userCreators.put(StorageType.FILE,
                validator -> new UserFileRepository(config.getRequired("file.users"), validator));
        userCreators.put(StorageType.DATABASE,
                validator -> new UserDbRepository(validator, config.getRequired("db.url"),
                        config.getRequired("db.user"), config.getRequired("db.password")));

        friendshipCreators.put(StorageType.MEMORY, validator -> new InMemoryRepository<>());
        friendshipCreators.put(StorageType.FILE,
                validator -> new FriendshipFileRepository(config.getRequired("file.friendships"), validator));
        friendshipCreators.put(StorageType.DATABASE,
                validator -> new FriendshipDbRepository(validator, config.getRequired("db.url"),
                        config.getRequired("db.user"), config.getRequired("db.password")));

        friendRequestCreators.put(StorageType.DATABASE,
                () -> new FriendRequestDbRepository(config.getRequired("db.url"),
                        config.getRequired("db.user"), config.getRequired("db.password")));
    }

    /**
     * Creates the repository for users.
     *
     * @param validator the validator for users, applied to loaded data
     * @return a new user repository
     * @throws ConfigurationException if the type is not supported or a required setting is missing
     */
    public Repository<Long, User> createUserRepository(Validator<User> validator) {
        return create(userCreators, validator);
    }

    /**
     * Creates the repository for friendships.
     *
     * @param validator the validator for friendships, applied to loaded data
     * @return a new friendship repository
     * @throws ConfigurationException if the type is not supported or a required setting is missing
     */
    public Repository<Pair<Long, Long>, Friendship> createFriendshipRepository(Validator<Friendship> validator) {
        return create(friendshipCreators, validator);
    }

    /**
     * Creates the repository for friend requests. Friend requests are stored only in the database.
     *
     * @return a new friend request repository
     * @throws ConfigurationException if the type is not DATABASE or a required setting is missing
     */
    public Repository<Long, FriendRequest> createFriendRequestRepository() {
        Supplier<Repository<Long, FriendRequest>> creator = friendRequestCreators.get(type);
        if (creator == null) {
            throw new ConfigurationException("Friend requests are supported only for repository.type=DATABASE.");
        }
        return creator.get();
    }

    /**
     * Looks up the creation function for the configured type and applies it.
     *
     * @param creators  the creation functions, by persistence type
     * @param validator the validator passed to the new repository
     * @param <ID>      the type of the entity identifier
     * @param <E>       the type of entity stored
     * @return the new repository
     * @throws ConfigurationException if no function is registered for the configured type
     */
    private <ID, E extends Entity<ID>> Repository<ID, E> create(
            Map<StorageType, Function<Validator<E>, Repository<ID, E>>> creators,
            Validator<E> validator) {
        Function<Validator<E>, Repository<ID, E>> creator = creators.get(type);
        if (creator == null) {
            throw new ConfigurationException("Persistence type " + type + " is not supported yet.");
        }
        return creator.apply(validator);
    }
}