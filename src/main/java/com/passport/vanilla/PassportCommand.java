package com.passport.vanilla;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public class PassportCommand implements CommandExecutor, TabCompleter {

    private final VanillaPassport plugin;

    public PassportCommand(VanillaPassport plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§cТолько для игроков!");
            return true;
        }

        if (args.length == 0) {
            sendHelp(player);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "create" -> handleCreate(player);
            case "show" -> handleShow(player, args);
            case "reissue" -> handleReissue(player);
            default -> sendHelp(player);
        }

        return true;
    }

    private void handleCreate(Player player) {
        PassportManager pm = plugin.getPassportManager();

        if (pm.hasPassport(player.getUniqueId())) {
            player.sendMessage("§cУ вас уже есть паспорт!");
            player.sendMessage("§7Если потеряли — используйте: §e/passport reissue");
            return;
        }

        // Запускаем процесс создания через чат
        ChatListener.startCreation(player);
        player.sendMessage("");
        player.sendMessage("§6§l  === СОЗДАНИЕ ПАСПОРТА ===");
        player.sendMessage("");
        player.sendMessage("§7Имя владельца: §f" + player.getName() + " §7(авто)");
        player.sendMessage("");
        player.sendMessage("§eВведите в чат дату рождения");
        player.sendMessage("§7Формат: §fДД.ММ.ГГГГ");
        player.sendMessage("§7Пример: §f12.03.2007");
        player.sendMessage("");
        player.sendMessage("§8(Напишите §7отмена §8для отмены)");
    }

    private void handleShow(Player player, String[] args) {
        PassportManager pm = plugin.getPassportManager();

        if (!pm.hasPassport(player.getUniqueId())) {
            player.sendMessage("§cУ вас нет паспорта!");
            player.sendMessage("§7Создайте: §e/passport create");
            return;
        }

        if (args.length < 2) {
            // Показываем себе
            pm.showPassport(player, player);
            return;
        }

        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) {
            player.sendMessage("§cИгрок не найден!");
            return;
        }

        if (target.equals(player)) {
            pm.showPassport(player, player);
            return;
        }

        pm.showPassport(player, target);
        player.sendMessage("§aВы показали паспорт игроку §e" + target.getName());
        target.sendMessage("§e" + player.getName() + " §aпоказал вам свой паспорт.");
    }

    private void handleReissue(Player player) {
        PassportManager pm = plugin.getPassportManager();

        if (!pm.hasPassport(player.getUniqueId())) {
            player.sendMessage("§cУ вас нет паспорта для перевыпуска!");
            player.sendMessage("§7Создайте новый: §e/passport create");
            return;
        }

        pm.reissuePassport(player);
        player.sendMessage("");
        player.sendMessage("§a✔ Паспорт перевыпущен!");
        player.sendMessage("§7Старый номер больше недействителен.");
        player.sendMessage("§7Новый паспорт выдан вам в инвентарь.");
    }

    private void sendHelp(Player player) {
        player.sendMessage("");
        player.sendMessage("§6§l  === ПАСПОРТ ===");
        player.sendMessage("");
        player.sendMessage("§e/passport create   §7— создать паспорт");
        player.sendMessage("§e/passport show      §7— открыть свой паспорт");
        player.sendMessage("§e/passport show <ник> §7— показать игроку");
        player.sendMessage("§e/passport reissue   §7— перевыпустить");
        player.sendMessage("");
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> completions = new ArrayList<>();

        if (args.length == 1) {
            List<String> subs = Arrays.asList("create", "show", "reissue");
            String input = args[0].toLowerCase();
            completions = subs.stream()
                .filter(s -> s.startsWith(input))
                .collect(Collectors.toList());
        } else if (args.length == 2 && args[0].equalsIgnoreCase("show")) {
            String input = args[1].toLowerCase();
            completions = Bukkit.getOnlinePlayers().stream()
                .map(Player::getName)
                .filter(name -> name.toLowerCase().startsWith(input))
                .collect(Collectors.toList());
        }

        return completions;
    }
}
