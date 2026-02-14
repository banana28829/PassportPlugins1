package com.passport.vanilla;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class ChatListener implements Listener {

    private final VanillaPassport plugin;

    // Этапы: 1 = ввод даты рождения, 2 = ввод доп. информации
    private static final Map<UUID, Integer> creationStep = new ConcurrentHashMap<>();
    private static final Map<UUID, String> birthDateCache = new ConcurrentHashMap<>();

    public ChatListener(VanillaPassport plugin) {
        this.plugin = plugin;
    }

    public static void startCreation(Player player) {
        creationStep.put(player.getUniqueId(), 1);
        birthDateCache.remove(player.getUniqueId());
    }

    public static boolean isCreating(UUID uuid) {
        return creationStep.containsKey(uuid);
    }

    private static void cancel(UUID uuid) {
        creationStep.remove(uuid);
        birthDateCache.remove(uuid);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();

        if (!isCreating(uuid)) return;

        event.setCancelled(true);
        String message = event.getMessage().trim();

        // Отмена
        if (message.equalsIgnoreCase("отмена") || message.equalsIgnoreCase("cancel")) {
            cancel(uuid);
            player.sendMessage("§cСоздание паспорта отменено.");
            return;
        }

        int step = creationStep.getOrDefault(uuid, 0);

        if (step == 1) {
            // Ввод даты рождения
            if (!message.matches("\\d{2}\\.\\d{2}\\.\\d{4}")) {
                player.sendMessage("§cНеверный формат! Введите дату: §fДД.ММ.ГГГГ");
                player.sendMessage("§7Пример: §f12.03.2007");
                return;
            }

            birthDateCache.put(uuid, message);
            creationStep.put(uuid, 2);

            player.sendMessage("");
            player.sendMessage("§aДата рождения: §f" + message + " §a✔");
            player.sendMessage("");
            player.sendMessage("§eВведите доп. информацию §7(или §fпропустить§7):");
            player.sendMessage("§7Например: место жительства, профессия и т.д.");

        } else if (step == 2) {
            // Ввод доп. информации
            String info = "";
            if (!message.equalsIgnoreCase("пропустить") && !message.equalsIgnoreCase("skip")) {
                info = message;
            }

            String birthDate = birthDateCache.getOrDefault(uuid, "—");
            cancel(uuid);

            // Создаём паспорт (синхронно на главном потоке)
            final String finalInfo = info;
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                plugin.getPassportManager().createPassport(player, birthDate, finalInfo);
                player.sendMessage("");
                player.sendMessage("§a§l✔ Паспорт создан!");
                player.sendMessage("§7Он выдан вам в инвентарь.");
                player.sendMessage("§7Откройте книгу, чтобы прочитать.");
                player.sendMessage("");
            });
        }
    }
}
