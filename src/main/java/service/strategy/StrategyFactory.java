package service.strategy;

/**
 * Creates community strategies by type, so the rest of the application
 * does not depend on the concrete strategy classes.
 */
public final class StrategyFactory {

    /**
     * The available community strategies.
     */
    public enum StrategyType {
        BFS,
        UNION_FIND
    }

    private StrategyFactory() {
    }

    /**
     * Creates a new strategy of the given type.
     *
     * @param type the type of strategy
     * @return a new strategy
     */
    public static CommunityStrategy create(StrategyType type) {
        return switch (type) {
            case BFS -> new BfsCommunityStrategy(new LongestPathCalculator());
            case UNION_FIND -> new UnionFindCommunityStrategy(new LongestPathCalculator());
        };
    }
}