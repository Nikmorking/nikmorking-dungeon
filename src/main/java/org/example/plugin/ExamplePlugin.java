package org.example.plugin;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.atomic.AtomicReference;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.annotation.Nonnull;

import org.joml.Vector3d;

import com.hypixel.hytale.component.ArchetypeChunk;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.math.vector.Rotation3f;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.entity.UUIDComponent;
import com.hypixel.hytale.server.core.event.events.player.PlayerChatEvent;
import com.hypixel.hytale.server.core.inventory.InventoryComponent;
import com.hypixel.hytale.server.core.inventory.InventorySystems;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.modules.entity.item.ItemComponent;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.Interaction;
import com.hypixel.hytale.server.core.plugin.JavaPlugin;
import com.hypixel.hytale.server.core.plugin.JavaPluginInit;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.npc.NPCPlugin;
import com.hypixel.hytale.server.spawning.ISpawnableWithModel;
import com.hypixel.hytale.server.spawning.SpawningContext;

public class ExamplePlugin extends JavaPlugin {

    public static Logger LOGGER = Logger.getLogger("ExamplePlugin");
    public int state = 0;
    private static final Map<UUID, Double> playerFlags = new ConcurrentHashMap<>();

    public ExamplePlugin(@Nonnull JavaPluginInit init) {
        super(init);
    }

    @Override
    protected void setup() {
        var registry = this.getCodecRegistry(Interaction.CODEC);
        registry.register("Kletka", Kletka.class, Kletka.CODEC);
        registry.register("Locked", LockedChestInteraction.class, LockedChestInteraction.CODEC);
        this.getChunkStoreRegistry().registerComponent(
            LockedChestComponent.class, 
            LockedChestComponent::new
        );
        //reg.register("Locked", LockedChestInteraction.class, LockedChestInteraction.CODEC);
        // register(", Kletka.class, (BuilderCodec) Kletka.CODEC);
        this.getEventRegistry().registerGlobal(PlayerChatEvent.class, event -> {
            if (event.getContent().toLowerCase().equals("start") || event.getContent().toLowerCase().equals("голем приди")) {
                PlayerRef playerRef = event.getSender();
                World world = Universe.get().getWorld(playerRef.getWorldUuid());
                world.execute(() -> {
                    safelySpawn(playerRef);
                });
            }});
        
        try {
            this.getEventRegistry().registerGlobal(InventorySystems.PlayerInventoryChangeEventSystem.class, event -> {
                LOGGER.info("--- [DEBUG] Инвентарь изменился! Возможно, предмет выброшен. ---");
            });
        } catch (Throwable t) {
            LOGGER.warning("Эвент PlayerInventoryChangeEvent не найден или имеет другой путь.");
        }
        
        // ПЕРЕДАЕМ ССЫЛКУ НА ПЛАГИН В ХЕНДЛЕР
        this.getEntityStoreRegistry().registerSystem(new DropHandler(this)); 
    }

    private void safelySpawn(PlayerRef playerRef) {
        if (getFlag(playerRef) == null){
            setFlag(playerRef, 0.0);
        }
        else{
            if(getFlag(playerRef) == 1.0)return;
        }
        try {
            Store store = playerRef.getReference().getStore();
            findDroppedItemByName(store, "Ingredient_Poop", playerRef.getTransform().getPosition(), 50.0);
            InventoryComponent.Hotbar hotbarComponent = (InventoryComponent.Hotbar) store.getComponent(playerRef.getReference(), InventoryComponent.Hotbar.getComponentType());
            hotbarComponent.getInventory().addItemStack(new ItemStack("Recipe_Fenix"));
            // Передаем store вместо мира
            spawnGolem(playerRef.getTransform().getPosition(), playerRef.getTransform().getRotation(), store, "bison");
            playerRef.sendMessage(Message.raw("Take recipe of portal key"));
            setFlag(playerRef, 1.0);
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Ошибка спавна Голема в основном потоке для игрока " + playerRef.getUsername() + e.getMessage(), e);
            playerRef.sendMessage(Message.raw("§cОшибка спавна: " + e.getMessage()));
        }
    }

    private int debugAvailableRoles(NPCPlugin npcPlugin, String name) {
        LOGGER.info("--- Поиск Голема в кэше ролей ---");
        for (int i = 0; i < 1000; i++) {
            try {
                var builder = npcPlugin.tryGetCachedValidRole(i);
                if (builder != null) {
                    for (java.lang.reflect.Method m : builder.getClass().getMethods()) {
                        if (m.getParameterCount() == 0 && (m.getName().toLowerCase().contains("name") || m.getName().toLowerCase().contains("id"))) {
                            Object result = m.invoke(builder);
                            if (result != null && result.toString().toLowerCase().contains(name)) {
                                LOGGER.info("!!! НАЙДЕНО !!! Индекс " + i + " имя: " + result.toString());
                                if(builder.isSpawnable()){return i;}
                            }
                        }
                    }
                }
            } catch (Exception ignored) {}
        }
        return -1;
    }

    public void findDroppedItemByName(Store store, String targetName, Vector3d playerPos, double radius) {
        AtomicReference<Ref> foundEntity = new AtomicReference<>(null);
        
        store.forEachChunk((Object rawChunk, Object commandBuffer) -> {
            if (foundEntity.get() != null) return;
            if (rawChunk instanceof ArchetypeChunk chunk) {
                for (int i = 0; i < chunk.size(); i++) {
                    Ref entityRef = chunk.getReferenceTo(i);
                    Object rawComp = store.getComponent(entityRef, ItemComponent.getComponentType());
                    Object rawTransform = store.getComponent(entityRef, TransformComponent.getComponentType());
                    if(!blisko(radius, rawTransform, playerPos)) return;
                    
                    if(rawComp == null) return;
                    if (rawComp instanceof ItemComponent matchedItemComp) {
                        LOGGER.info("item");
                        ItemStack stack = matchedItemComp.getItemStack();
                        if (stack != null) {
                            LOGGER.info(stack.getItemId());
                            if(stack.getItemId().equals(targetName)){
                                LOGGER.info("!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!");
                            }
                        }
                    }
                }
            }
        });
    }


    public boolean blisko(double radius, Object rawTransform, Vector3d playerPos) {
        if (rawTransform instanceof TransformComponent transform) {
            Vector3d itemPos = transform.getPosition();
            if (playerPos != null && itemPos != null) {
                double distanceSq = playerPos.distanceSquared(itemPos);
                if (distanceSq <= radius*radius) {
                    LOGGER.info("Предмет рядом! Точное расстояние в блоках: " + distanceSq);
                    return true;
                }
            }
        }
        return false;
    }

    // ИЗМЕНЕНО: теперь принимает Store напрямую
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void spawnGolem(Vector3d pos, Rotation3f rot, Store store, String name) {
        NPCPlugin npcPlugin = NPCPlugin.get();
        int roleIndex = debugAvailableRoles(npcPlugin, name);
        LOGGER.warning("Текущее кол-во сущностей в мире: "  + store.getEntityCount());

        if (roleIndex == -1) {
            LOGGER.warning("Использован резервный индекс роли (67).");
            roleIndex = 67; 
        }

        Object builder;
        try {
            builder = npcPlugin.tryGetCachedValidRole(roleIndex);
        } catch (Exception e) {
            throw new IllegalStateException("Указанный индекс " + roleIndex + " вызвал ошибку менеджера ассетов: " + e.getMessage());
        }

        if (builder == null) {
            throw new IllegalStateException("Роль под индексом " + roleIndex + " пуста.");
        }

        if (!(builder instanceof ISpawnableWithModel spawnable)) {
            throw new IllegalStateException("Выбранный ассет не является спавнящейся моделью.");
        }

        var spawningContext = new SpawningContext();
        spawningContext.setSpawnable(spawnable);
        var model = spawningContext.getModel();

        var npcPair = npcPlugin.spawnEntity(
            store,
            roleIndex,
            pos,
            rot,
            model,
            null
        );

        Ref npcRef = (Ref) npcPair.first();
        UUIDComponent uuidComp = (UUIDComponent) store.getComponent(npcRef, UUIDComponent.getComponentType());

        if (uuidComp != null) {
            LOGGER.info("Существо успешно заспавнено! Индекс: " + roleIndex + ", UUID: " + uuidComp.getUuid().toString());
        }
    }


public static void setFlag(PlayerRef playerRef, Double value) {
        if (playerRef != null) {
            playerFlags.put(playerRef.getUuid(), value);
        }
    }

    // Статический метод для проверки флага (если игрока нет в карте, вернет false)
    public static Double getFlag(PlayerRef playerRef) {
        if (playerRef == null) return -1.0;
        return playerFlags.get(playerRef.getUuid());
    }
    
    // Очистка при выходе игрока (вызывать в событии отключения, если необходимо)
    public static void clearPlayerData(PlayerRef playerRef) {
        if (playerRef != null) {
            playerFlags.remove(playerRef.getUuid());
        }
    }


private static final ScheduledExecutorService SCHEDULER = Executors.newSingleThreadScheduledExecutor();


}