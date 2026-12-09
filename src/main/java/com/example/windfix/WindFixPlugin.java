package com.example.windfix;

import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.AbstractWindCharge;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.Vector;

public class WindFixPlugin extends JavaPlugin implements Listener {

    @Override
    public void onEnable() {
        getServer().getPluginManager().registerEvents(this, this);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onWindExplosion(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;

        boolean isWindCharge = event.getDamager() instanceof AbstractWindCharge;
        boolean isWindBurst = false;

        if (event.getDamager() instanceof Player attacker) {
            ItemStack weapon = attacker.getInventory().getItemInMainHand();
            if (weapon.containsEnchantment(Enchantment.WIND_BURST)) {
                isWindBurst = true;
            }
        }

        if (!isWindCharge && !isWindBurst) return;

        int blastProtLevels = 0;
        for (ItemStack armor : player.getInventory().getArmorContents()) {
            if (armor != null && armor.containsEnchantment(Enchantment.BLAST_PROTECTION)) {
                blastProtLevels += armor.getEnchantmentLevel(Enchantment.BLAST_PROTECTION);
            }
        }

        AttributeInstance expKbAttr = player.getAttribute(Attribute.EXPLOSION_KNOCKBACK_RESISTANCE);
        double resistance = (expKbAttr != null) ? expKbAttr.getValue() : Math.min(1.0, blastProtLevels * 0.15);

        if (resistance <= 0.0) return;

        final boolean burst = isWindBurst;
        getServer().getScheduler().runTask(this, () -> {
            Vector vel = player.getVelocity();
            if (resistance < 0.99) {
                double scale = 1.0 / (1.0 - resistance);
                player.setVelocity(vel.multiply(scale));
            } else {
                double yBoost = burst ? 1.25 : 0.98;
                player.setVelocity(new Vector(vel.getX() * 1.5, Math.max(vel.getY(), yBoost), vel.getZ() * 1.5));
            }
        });
    }
}
