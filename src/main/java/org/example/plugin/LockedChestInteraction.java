package org.example.plugin;
import java.awt.List;
import java.util.ArrayList;
import java.util.Random;

import javax.annotation.Nonnull;

import com.hypixel.hytale.builtin.hytalegenerator.props.ManualProp;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.Component;
import com.hypixel.hytale.component.Holder;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.protocol.BlockPosition;
import com.hypixel.hytale.protocol.InteractionState;
import com.hypixel.hytale.protocol.InteractionType;
import com.hypixel.hytale.protocol.ItemQuantity;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.BlockType;
import com.hypixel.hytale.server.core.asset.type.blocktype.config.RotationTuple;
import com.hypixel.hytale.server.core.entity.InteractionContext;
import com.hypixel.hytale.server.core.inventory.Inventory;
import com.hypixel.hytale.server.core.inventory.InventoryComponent;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.inventory.container.ItemContainer;
import com.hypixel.hytale.server.core.inventory.container.SimpleItemContainer;
import com.hypixel.hytale.server.core.modules.block.BlockModule;
import com.hypixel.hytale.server.core.modules.block.components.ItemContainerBlock;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.modules.interaction.interaction.CooldownHandler;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.RootInteraction;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.SimpleInteraction;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.storage.ChunkStore;



public class LockedChestInteraction extends SimpleInteraction {

    private ItemStack[] savedItems = null;
    private BlockModule.BlockStateInfo state;

    public static final BuilderCodec<LockedChestInteraction> CODEC = BuilderCodec
        .builder(LockedChestInteraction.class, () -> new LockedChestInteraction())
        .build();

    public LockedChestInteraction() {
        super();
    }
    private SimpleItemContainer oldInventory;

    Random random = new Random();

// 2. Настраиваем пул возможных предметов (ID предметов из Hytale)
    java.util.List<String> lootPool = new ArrayList<>();
    java.util.List<String> lootPoolTool = new ArrayList<>();



    @Override
    protected void tick0(
        boolean firstRun, 
        float time, 
        @Nonnull InteractionType type, 
        @Nonnull InteractionContext context, 
        @Nonnull CooldownHandler cooldownHandler
    ) {
        lootPoolTool.add("Tool_Hammer_Crude");
    lootPoolTool.add("Tool_Repair_Kit_Crude");
    lootPoolTool.add("Tool_Pickaxe_Wood");
    lootPoolTool.add("Tool_Pickaxe_Copper");
    lootPoolTool.add("Tool_Hatchet_Wood");
    lootPoolTool.add("Tool_Hatchet_Copper");
    lootPoolTool.add("Tool_Shovel_Copper");
// Базовая броня
    lootPoolTool.add("Armor_Wood_Head");
    lootPoolTool.add("Armor_Wood_Chest");
    lootPoolTool.add("Armor_Wood_Hands");
    lootPoolTool.add("Armor_Wood_Legs");
    lootPoolTool.add("Armor_Cloth_Cotton_Head");
    lootPoolTool.add("Armor_Cloth_Cotton_Chest");
// Провизия
    lootPool.add("Food_Bread");
    lootPool.add("Food_Popcorn");
    lootPool.add("Food_Fish_Grilled");
    lootPool.add("Food_Vegetable_Cooked");
// Ресурсы
    lootPool.add("Ingredient_Stick");
    lootPool.add("Ingredient_Fibre");
    lootPool.add("Ingredient_Bone_Fragment");
    lootPool.add("Ingredient_Bar_Copper");
    lootPool.add("Tool_Repair_Kit_Iron");
lootPoolTool.add("Tool_Pickaxe_Iron");
lootPoolTool.add("Tool_Pickaxe_Cobalt");
lootPoolTool.add("Tool_Hatchet_Iron");
lootPoolTool.add("Tool_Hatchet_Cobalt");
// Железная и кобальтовая броня
lootPoolTool.add("Armor_Iron_Head");
lootPoolTool.add("Armor_Iron_Chest");
lootPoolTool.add("Armor_Iron_Hands");
lootPoolTool.add("Armor_Iron_Legs");
lootPoolTool.add("Armor_Cobalt_Chest");
lootPoolTool.add("Armor_Cobalt_Legs");
// Редкая экипировка фракций
lootPoolTool.add("Armor_Trork_Chest");
lootPoolTool.add("Armor_Trork_Head");
lootPoolTool.add("Armor_Trooper_Chest");
// Магические эссенции и металлы
lootPool.add("Ingredient_Life_Essence");
lootPool.add("Ingredient_Ice_Essence");
lootPool.add("Ingredient_Fire_Essence");
lootPool.add("Ingredient_Bar_Iron");
lootPool.add("Ingredient_Bar_Cobalt");
lootPool.add("Ingredient_Bar_Mithril");
// Качественная еда
lootPool.add("Food_Pie_Meat");
lootPool.add("Food_Salad_Caesar");
lootPool.add("Food_Kebab_Meat");

        var owningEntity = context.getOwningEntity();
        if (owningEntity == null || owningEntity.getStore() == null) {
            context.getState().state = InteractionState.Finished;
            return;
        }

        var store = owningEntity.getStore();

        // 1. Извлекаем позиции и инстанс чанка
        var transformComponent = (TransformComponent) store.getComponent(
            owningEntity, 
            TransformComponent.getComponentType()
        );

        if (transformComponent == null || transformComponent.getChunk() == null) {
            context.getState().state = InteractionState.Finished;
            return;
        }

        var chunk = transformComponent.getChunk();
        var blockPos = context.getTargetBlock();

        // 3. Извлекаем холдер старого сундука
        Holder oldHolder = chunk.getBlockComponentHolder(
            blockPos.x, 
            blockPos.y, 
            blockPos.z
        );


    if (context.getHeldItem() == null || !"Key".equals(context.getHeldItem().getItemId())) {
            // Выводим уведомление и досрочно выходим, блокируя открытие
            ExamplePlugin.LOGGER.info("server.interactionHints.locked");
            Universe.get().sendMessage(Message.raw("Chest close"));
            context.getState().state = InteractionState.Finished;
            return; 
        }
        Universe.get().sendMessage(Message.raw("Chest open"));
        chunk.getWorld().execute(() ->{
            RotationTuple old = chunk.getRotation(blockPos.x, 
            blockPos.y, 
            blockPos.z);
            int old_set = chunk.getBlock(blockPos.x, blockPos.y, blockPos.z);
            chunk.breakBlock(blockPos.x, blockPos.y, blockPos.z, old_set);
            if(!chunk.placeBlock(blockPos.x, blockPos.y, blockPos.z, 
            "Furniture_Temple_Emerald_Chest_Large", old, old_set, false))
            {
                chunk.placeBlock(blockPos.x, blockPos.y, blockPos.z, 
                "Furniture_Temple_Emerald_Chest_Large", old, old_set, true);
            }
            Holder newHolder = chunk.getBlockComponentHolder(
            blockPos.x, 
            blockPos.y, 
            blockPos.z);
            ExamplePlugin.LOGGER.info(String.valueOf(newHolder));
                try {
    // 1. Проверяем сам holder
    if (newHolder == null) {
        ExamplePlugin.LOGGER.info("[DEBUG] newHolder IS NULL!");
        return;
    }
    ExamplePlugin.LOGGER.info("[DEBUG] Holder ID: " + newHolder.getArchetype().toString() + " | Type: " + newHolder.getClass().getSimpleName());

    // 2. Проверяем наличие компонента
    ItemContainerBlock containerBlock = (ItemContainerBlock) newHolder.getComponent(ItemContainerBlock.getComponentType());
    if (containerBlock == null) {
        ExamplePlugin.LOGGER.info("[DEBUG] ItemContainerBlock COMPONENT MISSING on this holder!");
        return;
    }

    // 3. Проверяем инвентарь
    SimpleItemContainer inventory = containerBlock.getItemContainer();
    if (inventory == null) {
        ExamplePlugin.LOGGER.info("[DEBUG] Inventory object inside component IS NULL!");
        return;
    }

    // 4. Проверяем состояние инвентаря ДО добавления
    short sizeBefore = inventory.getCapacity(); // или inventory.getFilledSlotsCount() в зависимости от API
    ExamplePlugin.LOGGER.info("[DEBUG] Inventory slots count: " + sizeBefore);

    // 5. Создаем ItemStack и проверяем его валидность
    int randi = random.nextInt(2);
    ExamplePlugin.LOGGER.info("[DEBUG] newHolder IS NULL!"+ String.valueOf(randi));
    ItemStack item = ItemStack.EMPTY;
    if(randi != 0){
        item = new ItemStack("Key", randi);
    }
    if (item == null || item.getItemId() == null) {
        ExamplePlugin.LOGGER.info("[DEBUG] Failed to create ItemStack 'Metal_Iron'. ID might be invalid!");
        return;
    }
    // 6. Пробуем добавить и смотрим на результат метода (многие API возвращают boolean или оставшийся стек)
    var added = inventory.addItemStack(item); 
    ExamplePlugin.LOGGER.info("[DEBUG] Method addItemStack returned execution status: " + added.toString());

    for (int i = 0; i < lootPool.size(); i++) {
        // Выбираем случайный ID предмета из нашего пула
        String randomItemId = lootPool.get(random.nextInt(lootPool.size()));
        ExamplePlugin.LOGGER.info(randomItemId);
        // Задаем случайное КОЛИЧЕСТВО предметов в стаке (например, от 1 to 5)
        int randomQuantity = random.nextInt(5);
        ItemStack items = ItemStack.EMPTY;
        if (randomQuantity > 0)  items = new ItemStack(randomItemId, randomQuantity);

        // Создаем ItemStack (если API позволяет передать количество в конструктор)
        // item.setQuantity(randomQuantity); // Раскомментируйте, если у ItemStack есть метод установки количества

        // Добавляем в инвентарь
        added = inventory.addItemStack(items); 
        ExamplePlugin.LOGGER.info("[DEBUG] Method addItemStack returned execution status: " + added.toString());
    }
    for (int i = 0; i < lootPoolTool.size(); i++) {
        // Выбираем случайный ID предмета из нашего пула
        String randomItemId = lootPoolTool.get(i);
        ExamplePlugin.LOGGER.info(randomItemId);
        // Задаем случайное КОЛИЧЕСТВО предметов в стаке (например, от 1 to 5)
        int randomQuantity = random.nextInt(10);
        ItemStack items = ItemStack.EMPTY;
        if (randomQuantity == 1)  items = new ItemStack(randomItemId, randomQuantity);

        // Создаем ItemStack (если API позволяет передать количество в конструктор)
        // item.setQuantity(randomQuantity); // Раскомментируйте, если у ItemStack есть метод установки количества

        // Добавляем в инвентарь
        added = inventory.addItemStack(items); 
        ExamplePlugin.LOGGER.info("[DEBUG] Method addItemStack returned execution status: " + added.toString());
    }
    

    // 7. Проверяем состояние ПОСЛЕ добавления
    newHolder.replaceComponent(ItemContainerBlock.getComponentType(), containerBlock);
    chunk.setState(blockPos.x, blockPos.y, blockPos.z, BlockType.fromString("Furniture_Temple_Emerald_Chest_Large"), old.index(), newHolder);
    ExamplePlugin.LOGGER.info("[DEBUG] Inventory Hash after: " + inventory.hashCode());

} catch (Exception e) {
    ExamplePlugin.LOGGER.info("[DEBUG] Exception occurred during inventory modification"+e);
}
        // 5. ПЕРЕНОС ПРЕДМЕТОВ: Получаем холдер нового (только что созданного) блока
        ExamplePlugin.LOGGER.info(String.valueOf(newHolder));
    });
    context.getHeldItemContainer().setItemStackForSlot((short) context.getHeldItemSlot(), ItemStack.EMPTY);
    }

public final static void next_to(String id, InteractionContext interactionContext){
        RootInteraction ddf = RootInteraction.getRootInteractionOrUnknown(id);
        ExamplePlugin.LOGGER.info(ddf.toString());
        if(ddf != null)interactionContext.execute(ddf);
        else ExamplePlugin.LOGGER.info("у нас проблемы");
    }
}
