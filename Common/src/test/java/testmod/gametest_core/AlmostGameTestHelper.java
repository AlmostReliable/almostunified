package testmod.gametest_core;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.resources.ResourceKey;

/**
 * A custom implementation of {@link GameTestHelper} that can be used to
 * add more utility methods for game tests.
 */
public class AlmostGameTestHelper extends GameTestHelper {

    public AlmostGameTestHelper(GameTestInfo testInfo) {
        super(testInfo);
    }

    /**
     * Runs the given task at the given tick time and then succeeds the test.
     * <p>
     * Avoids expected tick time failures that come with {@link #succeedOnTickWhen(int, Runnable)}.
     *
     * @param tickTime The tick time to run the task at.
     * @param task     The task to run.
     */
    public void succeedAtTickTime(long tickTime, Runnable task) {
        runAtTickTime(
            tickTime, () -> {
                task.run();
                succeed();
            }
        );
    }

    /**
     * Returns the {@link Holder} for the given {@link ResourceKey}.
     *
     * @param key The {@link ResourceKey} of the entry.
     * @param <T> The type of the entry.
     * @return The {@link Holder} for the given {@link ResourceKey}.
     */
    public <T> Holder<T> getHolder(ResourceKey<T> key) {
        Registry<T> registry = getLevel().registryAccess().lookupOrThrow(key.registryKey());
        return registry.getOrThrow(key);
    }
}
