package org.example.plugin;

import javax.annotation.Nonnull;

import com.hypixel.hytale.component.Archetype;
import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.tick.ArchetypeTickingSystem;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

public class EntityRemovalSystem extends ArchetypeTickingSystem<EntityStore> {

    /**
     * Определяет фильтр сущностей для этой системы.
     * Система будет срабатывать ТОЛЬКО для чанков, содержащих PendingRemovalComponent.
     */
    @Override
    @Nonnull
    public Query<EntityStore> getQuery() {
        return Archetype.empty();
    }

    @Override
    public void tick(
        float dt, 
        @Nonnull ArchetypeChunk<EntityStore> archetypeChunk, 
        @Nonnull Store<EntityStore> store, 
        @Nonnull CommandBuffer<EntityStore> commandBuffer
    ) {
        int size = archetypeChunk.size();
        
        for (int index = 0; index < size; index++) {
            // Получаем компонент удаления у сущности
            PendingRemovalComponent removal = archetypeChunk.getComponent(index, PendingRemovalComponent.TYPE);
            
            if (removal != null) {
                Ref<EntityStore> ref = archetypeChunk.getReferenceTo(index);
                
                // Удаляем сущность по указанной в маркере причине
                commandBuffer.tryRemoveEntity(ref, removal.reason);
            }
        }
    }
}