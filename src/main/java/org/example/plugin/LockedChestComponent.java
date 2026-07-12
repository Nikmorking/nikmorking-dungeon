package org.example.plugin;

import javax.annotation.Nullable;

import com.hypixel.hytale.component.Component;
import com.hypixel.hytale.server.core.universe.world.chunk.BlockComponentChunk;


public class LockedChestComponent extends BlockComponentChunk {

    private int isPermanentlyOpen = 0;

    public LockedChestComponent() {
        super();
    }

    public int getOpened() {
        return this.isPermanentlyOpen;
    }

    public void setOpened(int value) {
        this.isPermanentlyOpen = value;
    }

    @Override
    @Nullable
    public Component clone() {
        LockedChestComponent cloned = new LockedChestComponent();
        cloned.setOpened(this.isPermanentlyOpen);
        return cloned;
    }
}

