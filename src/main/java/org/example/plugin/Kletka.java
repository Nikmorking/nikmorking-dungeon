package org.example.plugin;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.protocol.InteractionState;
import com.hypixel.hytale.protocol.InteractionType;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.entity.InteractionContext;
import com.hypixel.hytale.server.core.inventory.InventoryComponent;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.hypixel.hytale.server.core.modules.interaction.interaction.CooldownHandler;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.RootInteraction;
import com.hypixel.hytale.server.core.modules.interaction.interaction.config.SimpleInteraction;
import com.hypixel.hytale.server.core.universe.Universe;





public class Kletka extends SimpleInteraction{
    public static final BuilderCodec<Kletka> CODEC = BuilderCodec
        .builder(Kletka.class, () -> new Kletka())
        .build();
    
    @Override
    protected void tick0(boolean tt, float time,InteractionType interactionType, InteractionContext interactionContext, CooldownHandler cooldownHandler) {
        // Custom behavior when the item is used
        ExamplePlugin.LOGGER.info("sdafdasfafasff");
        InventoryComponent.Hotbar hotbarComponent = (InventoryComponent.Hotbar) interactionContext.getOwningEntity().getStore().getComponent(interactionContext.getOwningEntity(), InventoryComponent.Hotbar.getComponentType());
        ItemStack stack = new ItemStack("Fenix");
        // Проверка наличия кастомного тега у ключа
        if (interactionContext.getHeldItem() == null || !"Ingredient_Fenix".equals(interactionContext.getHeldItem().getItemId())) {
            // Выводим уведомление и досрочно выходим, блокируя открытие
            ExamplePlugin.LOGGER.info("server.interactionHints.locked");
            Universe.get().sendMessage(Message.raw("Заперто"));
            stack = new ItemStack("Ingredient_Fenix");
            next_to("Spawn_It", interactionContext);
        }
        else next_to("Remove_It", interactionContext);
        short sho = hotbarComponent.getActiveSlot();
        hotbarComponent.getInventory().setItemStackForSlot(sho, stack);
        Universe.get().sendMessage(Message.raw("Открыто"));
        interactionContext.getState().state = InteractionState.Finished;
    }
    private void next_to(String id, InteractionContext interactionContext){
        RootInteraction ddf = RootInteraction.getRootInteractionOrUnknown(id);
        ExamplePlugin.LOGGER.info(ddf.toString());
        if(ddf != null)interactionContext.execute(ddf);
        else ExamplePlugin.LOGGER.info("у нас проблемы");
    }

    
}
