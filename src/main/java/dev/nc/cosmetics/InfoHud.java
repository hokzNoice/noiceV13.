package dev.nc.cosmetics;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/** Convertisseur Nether/Overworld, totems restants et solidité de l'armure. */
final class InfoHud {
    private static final EquipmentSlot[] ARMOR = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    static void register() {
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("nccosmetics", "info"), (g, delta) -> {
            Minecraft mc = Minecraft.getInstance();
            Config c = NcClient.config;
            if (mc.player == null || mc.level == null || mc.options.hideGui) return;
            int y = 50;

            if (c.netherCoords && mc.level.dimension() != Level.END) {
                boolean nether = mc.level.dimension() == Level.NETHER;
                double k = nether ? 8.0 : 0.125;
                String text = (nether ? "Overworld: " : "Nether: ")
                        + (int) Math.floor(mc.player.getX() * k) + " " + (int) Math.floor(mc.player.getZ() * k);
                g.fill(4, y - 3, 12 + mc.font.width(text), y + 10, c.background());
                g.drawString(mc.font, text, 8, y, c.text(), false);
                y += 16;
            }
            if (c.totems) {
                int count = 0;
                for (int i = 0; i < mc.player.getInventory().getContainerSize(); i++) {
                    ItemStack stack = mc.player.getInventory().getItem(i);
                    if (stack.is(Items.TOTEM_OF_UNDYING)) count += stack.getCount();
                }
                g.fill(4, y - 2, 48, y + 18, c.background());
                g.renderItem(new ItemStack(Items.TOTEM_OF_UNDYING), 7, y);
                g.drawString(mc.font, "x" + count, 27, y + 5, c.text(), false);
                y += 24;
            }
            if (c.armorHp) {
                for (EquipmentSlot slot : ARMOR) {
                    ItemStack stack = mc.player.getItemBySlot(slot);
                    if (stack.isEmpty() || !stack.isDamageableItem()) continue;
                    int left = stack.getMaxDamage() - stack.getDamageValue();
                    String text = left + "/" + stack.getMaxDamage();
                    g.fill(4, y - 1, 30 + mc.font.width(text), y + 17, c.background());
                    g.renderItem(stack, 7, y);
                    // Rouge quand il reste moins de 20 %
                    g.drawString(mc.font, text, 26, y + 4,
                            left * 5 < stack.getMaxDamage() ? 0xFFFF4040 : c.text(), false);
                    y += 18;
                }
            }
        });
    }
}
