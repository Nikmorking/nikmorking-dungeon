package org.example.plugin;

import javax.annotation.Nonnull;

import com.hypixel.hytale.component.Component;
import com.hypixel.hytale.component.ComponentType;
import com.hypixel.hytale.component.RemoveReason;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

public class PendingRemovalComponent implements Component<EntityStore> {
    
    // Статический токен типа компонента
    public static ComponentType<EntityStore, PendingRemovalComponent> TYPE;

    public final RemoveReason reason;

    public PendingRemovalComponent(RemoveReason reason) {
        this.reason = reason;
    }

    /**
     * Реализация обязательного метода клонирования из интерфейса Component.
     */
    @Override
    @Nonnull
    public PendingRemovalComponent clone() {
        // Возвращаем новую копию компонента с той же причиной удаления
        return new PendingRemovalComponent(this.reason);
    }
}