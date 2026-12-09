package com.example.windfix;

import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.AbstractWindCharge;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.ExplosionPrimeEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class WindFixPlugin extends JavaPlugin implements Listener {

    private final NamespacedKey bypassKey = new NamespacedKey(this, "wind_kb_bypass");
    private final Set<UUID> activeBypass = new HashSet<>();

    @Override
    public void onEnable() {
        getServer().getPluginManager().registerEvents(this, this);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onWindChargeHit(ProjectileHitEvent event) {
        if (event.getEntity() instanceof AbstractWindCharge charge) {
            bypassNearbyPlayers(charge, 6.5);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onWindChargePrime(ExplosionPrimeEvent event) {
        if (event.getEntity() instanceof AbstractWindCharge charge) {
            bypassNearbyPlayers(charge, 6.5);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onWindBurstSmash(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof Player attacker) {
            ItemStack weapon = attacker.getInventory().getItemInMainHand();
            if (weapon.containsEnchantment(Enchantment.WIND_BURST)) {
                bypassNearbyPlayers(attacker, 6.5);
            }
        }
    }

    private void bypassNearbyPlayers(Entity center, double radius) {
        // Include the center entity itself if it's a player (e.g., Mace Wind Burst user)
        if (center instanceof Player p) {
            applyTempBypass(p);
        }
        for (Entity nearby : center.getNearbyEntities(radius, radius, radius)) {
            if (nearby instanceof Player player) {
                applyTempBypass(player);
            }
        }
    }

    private void applyTempBypass(Player player) {
        AttributeInstance attr = player.getAttribute(Attribute.EXPLOSION_KNOCKBACK_RESISTANCE);
        if (attr == null) return;

        double current = attr.getValue();
        if (current <= 0.0) return;

        UUID id = player.getUniqueId();
        if (activeBypass.add(id)) {
            // Remove any stale modifier first
            attr.removeModifier(bypassKey);
            // Counteract current explosion knockback resistance down to 0.0
            AttributeModifier counter = new AttributeModifier(
                    bypassKey,
                    -current,
                    AttributeModifier.Operation.ADD_NUMBER,
                    EquipmentSlotGroup.ANY
            );
            attr.addTransientModifier(counter);

            // Restore normal Blast Protection knockback resistance on the very next tick
            getServer().getScheduler().runTask(this, () -> {
                AttributeInstance laterAttr = player.getAttribute(Attribute.EXPLOSION_KNOCKBACK_RESISTANCE);
                if (laterAttr != null) {
                    laterAttr.removeModifier(bypassKey);
                }
                activeBypass.remove(id);
            });
        }
    }
}
