package org.example.plugin;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

import javax.annotation.Nonnull;

import org.joml.Vector3d;
import org.joml.Vector3dc;

import com.hypixel.hytale.component.Archetype;
import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.CommandBuffer;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.component.query.Query;
import com.hypixel.hytale.component.system.EntityEventSystem;
import com.hypixel.hytale.math.vector.Rotation3f;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.event.events.ecs.DropItemEvent;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;

public class DropHandler extends EntityEventSystem<EntityStore, DropItemEvent.Drop> {

    private static final Logger LOGGER = Logger.getLogger("ExamplePlugin");
    private static final ScheduledExecutorService SCHEDULER = Executors.newSingleThreadScheduledExecutor();
    private final ExamplePlugin plugin;

    public DropHandler(ExamplePlugin plugin) {
        super(DropItemEvent.Drop.class);
        this.plugin = plugin;
    }

private boolean blisko(Vector3dc startPos){
    for (PlayerRef elem : Universe.get().getPlayers()) {
        if(elem.getTransform().getPosition().equals(startPos, 100)){
            if(ExamplePlugin.getFlag(elem) == 1.0){
                ExamplePlugin.setFlag(elem, 2.0);
                return true;
                }
        }
    }
    return false;
}


    @Override
    public void handle(int index, 
                @Nonnull ArchetypeChunk<EntityStore> archetypeChunk, 
                @Nonnull Store<EntityStore> store, 
                @Nonnull CommandBuffer<EntityStore> commandBuffer, 
                @Nonnull DropItemEvent.Drop dropEvent) {
        
        ItemStack itemStack = dropEvent.getItemStack();
        
        if (itemStack != null) {
            if ("Ingredient_Fenix".equals(itemStack.getItemId())) {
                LOGGER.info("--- ФЕНИКС ДРОПНУТ! Запускаем кастомную логику ---");
                
                try {
                    // 1. Получаем начальную позицию броска
                    Ref itemRef = archetypeChunk.getReferenceTo(index);
                    TransformComponent transform = (TransformComponent) store.getComponent(itemRef, TransformComponent.getComponentType());
                    
                    if (transform != null) {
                        final Vector3d startPos = new Vector3d(transform.getPosition());
                        final Rotation3f rotation = transform.getRotation();
                        if(!blisko(startPos)){ 
                            LOGGER.info("НЕТ");
                            return;
                        }
                        // Поле .y в Rotation3f отвечает за вращение вокруг вертикальной оси (Yaw)
                        float yaw = rotation.y; 
                        
                        // Вычисляем вектор направления броска вперед
                        double cosYaw = Math.cos(yaw);
                        double sinYaw = Math.sin(yaw);

                        // Прогнозируемое смещение вперед (например, на 4 блока)
                        double distance = 4.0; 
                        final Vector3d predictedPos = new Vector3d(
                            startPos.x - (sinYaw * distance),
                            startPos.y + 1.0, // Сдвиг немного вниз к поверхности земли
                            startPos.z + (cosYaw * distance)
                        );
                        
                        final Rotation3f spawnRot = new Rotation3f(rotation);

                        // 2. Ждем 2 секунды (пока предмет летит/падает визуально)
                        SCHEDULER.schedule(() -> {
                            
                            // 3. Возвращаемся в поток симуляции мира Hytale
                            for (World world : Universe.get().getWorlds().values()) {
                                if (world.getEntityStore().getStore() == store) {
                                    world.execute(() -> {
                                        try {
                                            Vector3d finalSpawnPos = predictedPos;

                                            // Проверяем: если сущность предмета ещё валидна в ECS, 
                                            // попробуем взять её новые координаты (вдруг они обновились)
                                            TransformComponent currentTransform = (TransformComponent) store.getComponent(itemRef, TransformComponent.getComponentType());
                                            if (currentTransform != null) {
                                                Vector3d currentPos = currentTransform.getPosition();
                                                // Если координаты изменились со времени броска, используем их
                                                if (currentPos.distance(startPos) > 0.1) {
                                                    finalSpawnPos = new Vector3d(currentPos);
                                                }
                                            }

                                            LOGGER.info("Спавн Голема на позицию: " + finalSpawnPos);
                                            plugin.findDroppedItemByName(store, itemStack.getItemId(), startPos, 100);
                                            // 4. Вызываем спавн на вычисленной точке1
                                            plugin.spawnGolem(finalSpawnPos, spawnRot, store, "golem");
                                            
                                            Universe.get().sendMessage(Message.raw("§a[Система] §fФеникс успешно призвал Голема!"));
                                        } catch (Exception ex) {
                                            LOGGER.severe("Ошибка при спавне Голема: " + ex.getMessage());
                                        }
                                    });
                                    break;
                                }
                            }
                            
                        }, 2, TimeUnit.SECONDS);
                    }

                } catch (Exception e) {
                    LOGGER.severe("Ошибка определения координат или направления: " + e.getMessage());
                }
            }
            LOGGER.info("---!!!!!!--- Дроп зафиксирован: " + itemStack.getQuantity() + "x " + itemStack.getItemId());
        } else {
            LOGGER.info("---!!!!!!--- Дроп зафиксирован, но ItemStack равен null!");
        }
    }

    @Override
    public Query<EntityStore> getQuery() {
        return Archetype.empty();
    }
}