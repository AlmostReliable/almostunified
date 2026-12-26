package testmod.old;

import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;

public class FakeResourceKeyRegistry {

    @SuppressWarnings("unchecked")
    public static <T> ResourceKey<Registry<T>> create(String name) {
        try {
            Constructor<?> c = ResourceKey.class.getDeclaredConstructor(Identifier.class, Identifier.class);
            c.setAccessible(true);
            return (ResourceKey<Registry<T>>) c.newInstance(
                Identifier.withDefaultNamespace("test_registry"),
                Identifier.parse(name)
            );
        } catch (NoSuchMethodException | InvocationTargetException | InstantiationException |
            IllegalAccessException e) {
            e.printStackTrace();
            return null;
        }
    }
}
