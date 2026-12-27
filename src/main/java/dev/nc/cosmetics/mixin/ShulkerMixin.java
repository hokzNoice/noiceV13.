package dev.nc.cosmetics.mixin;

import dev.nc.cosmetics.NcClient;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerScreen.class)
public class ShulkerMixin {
    @Shadow protected Slot hoveredSlot;

    // Affiche le contenu de la shulker box survolée, en haut de l'écran
    @Inject(method = "renderTooltip", at = @At("HEAD"))
    private void nc$shulker(GuiGraphics g, int mouseX, int mouseY, CallbackInfo ci) {
        if (!NcClient.config.shulkerPreview || hoveredSlot == null) return;
        ItemStack box = hoveredSlot.getItem();
        if (!(box.getItem() instanceof BlockItem item) || !(item.getBlock() instanceof ShulkerBoxBlock)) return;
        ItemContainerContents contents = box.get(DataComponents.CONTAINER);
        if (contents == null) return;
        List<ItemStack> items = contents.stream().toList();

        int left = g.guiWidth() / 2 - 83, top = 4;
        g.fill(left, top, left + 166, top + 58, 0xF0100C1C);
        for (int i = 0; i < 27; i++) {
            int x = left + 3 + (i % 9) * 18, y = top + 3 + (i / 9) * 18;
            g.fill(x, y, x + 16, y + 16, 0xFF2D2445);
            if (i < items.size() && !items.get(i).isEmpty()) {
                g.renderItem(items.get(i), x, y);
                g.renderItemDecorations(Minecraft.getInstance().font, items.get(i), x, y);
            }
        }
    }
}
