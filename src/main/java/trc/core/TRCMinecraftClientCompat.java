package trc.core;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

public final class TRCMinecraftClientCompat {
    private TRCMinecraftClientCompat() {}

    public static KeyMapping createKeyMapping(String name, KeyMapping.Category category) {
        for (Constructor<?> constructor : KeyMapping.class.getConstructors()) {
            Class<?>[] parameters = constructor.getParameterTypes();
            try {
                if (parameters.length == 3
                        && parameters[0] == String.class
                        && parameters[1] == int.class
                        && parameters[2] == KeyMapping.Category.class) {
                    return (KeyMapping) constructor.newInstance(name, 24, category);
                }
                if (parameters.length == 4
                        && parameters[0] == String.class
                        && parameters[2] == int.class
                        && parameters[3] == KeyMapping.Category.class) {
                    Field keyTypeField;
                    try {
                        keyTypeField = parameters[1].getField("KEYSYM");
                    } catch (NoSuchFieldException ignored) {
                        continue;
                    }
                    Object keyType = keyTypeField.get(null);
                    return (KeyMapping) constructor.newInstance(name, keyType, 85, category);
                }
            } catch (ReflectiveOperationException exception) {
                throw new IllegalStateException("Could not create the TRC settings key mapping", exception);
            }
        }
        throw new IllegalStateException("No supported Minecraft key mapping constructor was found");
    }

    public static void setScreen(Minecraft client, Screen screen) {
        Method setter = findScreenSetter(client.getClass());
        Object target = client;

        if (setter == null) {
            for (Field field : client.getClass().getFields()) {
                if (Modifier.isStatic(field.getModifiers())) continue;
                Method guiSetter = findScreenSetter(field.getType());
                if (guiSetter == null) continue;

                try {
                    target = field.get(client);
                } catch (IllegalAccessException exception) {
                    throw new IllegalStateException("Could not access the Minecraft screen manager", exception);
                }
                setter = guiSetter;
                break;
            }
        }

        if (setter == null || target == null) {
            throw new IllegalStateException("No supported Minecraft screen setter was found");
        }

        try {
            setter.invoke(target, screen);
        } catch (IllegalAccessException | InvocationTargetException exception) {
            throw new IllegalStateException("Could not open the requested Minecraft screen", exception);
        }
    }

    private static Method findScreenSetter(Class<?> owner) {
        for (Method method : owner.getMethods()) {
            Class<?>[] parameters = method.getParameterTypes();
            if (method.getReturnType() == void.class
                    && parameters.length == 1
                    && parameters[0] == Screen.class) {
                return method;
            }
        }
        return null;
    }
}
