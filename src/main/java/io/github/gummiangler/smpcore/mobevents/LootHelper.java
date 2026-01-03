package io.github.gummiangler.smpcore.mobevents;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.Style;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BundleMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class LootHelper {
    private static final Random rand = new Random();

    public static ItemStack getNewIronBossLoot(){
        ItemStack lootItem;
        double r = rand.nextDouble();
        if (r < 0.1) lootItem = new ItemStack(Material.GOLDEN_APPLE, 1);
        else if (r < 0.3) {
            lootItem = new ItemStack(Material.IRON_SWORD, 1);
            lootItem.addEnchantment(Enchantment.SHARPNESS, 1);
        } else if (r < 0.6) {
            lootItem = new ItemStack(Material.IRON_CHESTPLATE, 1);
            lootItem.addEnchantment(Enchantment.PROTECTION, 2);
            lootItem.addEnchantment(Enchantment.UNBREAKING, 1);
        }
        else lootItem = new ItemStack(Material.DIAMOND, 1);
        return getBundleWithItem(lootItem);
    }

    public static ItemStack getNewDiamondBossLoot(){
        ItemStack lootItem;
        double r = rand.nextDouble();
        if (r < 0.05) lootItem = new ItemStack(Material.ENCHANTED_GOLDEN_APPLE, 1);
        else if (r < 0.15) {
            lootItem = new ItemStack(Material.DIAMOND_SWORD, 1);
            lootItem.addEnchantment(Enchantment.SHARPNESS, 3);
        } else if (r < 0.25) {
            lootItem = new ItemStack(Material.DIAMOND_CHESTPLATE, 1);
            lootItem.addEnchantment(Enchantment.PROTECTION, 3);
        }
        else lootItem = new ItemStack(Material.DIAMOND, 4);
        return getBundleWithItem(lootItem);
    }

    public static ItemStack getNewNetheriteBossLoot(){
        ItemStack lootItem;
        double r = rand.nextDouble();
        if (r < 0.05) lootItem = new ItemStack(Material.TOTEM_OF_UNDYING, 1);
        else if (r < 0.15) {
            lootItem = new ItemStack(Material.NETHERITE_SWORD, 1);
            lootItem.addEnchantment(Enchantment.SHARPNESS, 3);
        } else if (r < 0.25) {
            lootItem = new ItemStack(Material.NETHERITE_CHESTPLATE, 1);
            lootItem.addEnchantment(Enchantment.PROTECTION, 4);
        }
        else lootItem = new ItemStack(Material.NETHERITE_INGOT, 1);
        return getBundleWithItem(lootItem);
    }

    public static ItemStack getBundleWithItem(ItemStack item){
        ItemStack bundle = new ItemStack(Material.BUNDLE, 1);
        BundleMeta bundleMeta = (BundleMeta) bundle.getItemMeta();
        List<ItemStack> bundleItems = new ArrayList<>();
        bundleItems.add(item);
        bundleMeta.setItems(bundleItems);
        bundleMeta.displayName(Component.text("LOOT", Style.style(TextDecoration.BOLD, TextColor.color(255, 0, 0))));
        bundle.setItemMeta(bundleMeta);
        return bundle;
    }
}
