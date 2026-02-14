package com.passport.vanilla;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BookMeta;

import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class PassportManager {

    private final VanillaPassport plugin;
    private final File dataFile;
    private FileConfiguration data;
    private final Random random = new Random();
    private static final String CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";

    public PassportManager(VanillaPassport plugin) {
        this.plugin = plugin;
        this.dataFile = new File(plugin.getDataFolder(), "passports.yml");
        loadData();
    }

    private void loadData() {
        if (!dataFile.exists()) {
            try {
                plugin.getDataFolder().mkdirs();
                dataFile.createNewFile();
            } catch (IOException e) {
                plugin.getLogger().severe("Не удалось создать passports.yml!");
            }
        }
        data = YamlConfiguration.loadConfiguration(dataFile);
    }

    public void saveAll() {
        try {
            data.save(dataFile);
        } catch (IOException e) {
            plugin.getLogger().severe("Не удалось сохранить passports.yml!");
        }
    }

    // --- Проверки ---

    public boolean hasPassport(UUID uuid) {
        return data.contains("passports." + uuid.toString());
    }

    // --- Генерация номера ---

    public String generateNumber() {
        String number;
        do {
            StringBuilder sb = new StringBuilder();
            sb.append('#');
            for (int i = 0; i < 4; i++) sb.append(CHARS.charAt(random.nextInt(CHARS.length())));
            sb.append('-');
            for (int i = 0; i < 4; i++) sb.append(CHARS.charAt(random.nextInt(CHARS.length())));
            number = sb.toString();
        } while (numberExists(number));
        return number;
    }

    private boolean numberExists(String number) {
        ConfigurationSection section = data.getConfigurationSection("passports");
        if (section == null) return false;
        for (String key : section.getKeys(false)) {
            if (number.equals(data.getString("passports." + key + ".number"))) {
                return true;
            }
        }
        return false;
    }

    // --- Создание паспорта ---

    public void createPassport(Player player, String birthDate, String info) {
        UUID uuid = player.getUniqueId();
        String number = generateNumber();
        String today = LocalDate.now().format(DateTimeFormatter.ofPattern("dd.MM.yyyy"));
        String serverName = plugin.getConfig().getString("server-name", "LanMain");

        // Сохраняем в YAML
        String path = "passports." + uuid;
        data.set(path + ".name", player.getName());
        data.set(path + ".number", number);
        data.set(path + ".birth", birthDate);
        data.set(path + ".info", info);
        data.set(path + ".date", today);
        data.set(path + ".valid", true);
        saveAll();

        // Создаём книгу
        ItemStack book = createBookItem(player.getName(), birthDate, number, serverName, today, info, false);
        giveItem(player, book);
    }

    // --- Перевыпуск ---

    public void reissuePassport(Player player) {
        UUID uuid = player.getUniqueId();
        String path = "passports." + uuid;

        // Помечаем старый как недействительный
        data.set(path + ".valid", false);
        String oldNumber = data.getString(path + ".number");

        // Генерируем новый номер
        String newNumber = generateNumber();
        String today = LocalDate.now().format(DateTimeFormatter.ofPattern("dd.MM.yyyy"));
        String birthDate = data.getString(path + ".birth", "—");
        String info = data.getString(path + ".info", "");
        String serverName = plugin.getConfig().getString("server-name", "LanMain");

        data.set(path + ".number", newNumber);
        data.set(path + ".date", today);
        data.set(path + ".valid", true);
        data.set(path + ".reissued_from", oldNumber);
        saveAll();

        // Удаляем старый паспорт из инвентаря
        removeOldPassport(player);

        // Выдаём новый
        ItemStack book = createBookItem(player.getName(), birthDate, newNumber, serverName, today, info, true);
        giveItem(player, book);
    }

    // --- Показ другому игроку ---

    public void showPassport(Player owner, Player viewer) {
        UUID uuid = owner.getUniqueId();
        String path = "passports." + uuid;

        String name = data.getString(path + ".name", owner.getName());
        String number = data.getString(path + ".number", "???");
        String birthDate = data.getString(path + ".birth", "—");
        String info = data.getString(path + ".info", "");
        String date = data.getString(path + ".date", "—");
        boolean valid = data.getBoolean(path + ".valid", true);
        String serverName = plugin.getConfig().getString("server-name", "LanMain");

        ItemStack book = createBookItem(name, birthDate, number, serverName, date, info, !valid);
        viewer.openBook(book);
    }

    // --- Создание книги ---

    private ItemStack createBookItem(String playerName, String birthDate, String number,
                                      String serverName, String date, String info, boolean reissued) {
        ItemStack book = new ItemStack(Material.WRITTEN_BOOK);
        BookMeta meta = (BookMeta) book.getItemMeta();

        if (meta != null) {
            meta.setTitle("§6Паспорт жителя");
            meta.setAuthor(serverName);
            meta.setGeneration(BookMeta.Generation.ORIGINAL);

            // Страница 1 — основные данные
            StringBuilder page1 = new StringBuilder();
            page1.append("§0§l   ПАСПОРТ ЖИТЕЛЯ\n");
            page1.append("§0\n");
            page1.append("§0§8━━━━━━━━━━━━━━━\n");
            page1.append("§0\n");
            page1.append("§0§lИмя: §r§0").append(playerName).append("\n");
            page1.append("§0\n");
            page1.append("§0§lДата рождения:\n");
            page1.append("§r§0").append(birthDate).append("\n");
            page1.append("§0\n");
            page1.append("§0§lНомер паспорта:\n");
            page1.append("§r§0").append(number).append("\n");
            page1.append("§0\n");
            page1.append("§0§8━━━━━━━━━━━━━━━\n");
            page1.append("§0\n");
            page1.append("§0Место регистрации:\n");
            page1.append("§0§l").append(serverName).append("\n");

            // Страница 2 — статус и доп. информация
            StringBuilder page2 = new StringBuilder();
            page2.append("§0§l   СВЕДЕНИЯ\n");
            page2.append("§0\n");
            page2.append("§0§8━━━━━━━━━━━━━━━\n");
            page2.append("§0\n");

            if (reissued) {
                page2.append("§0Статус:\n§4§lПеревыпущен\n");
            } else {
                page2.append("§0Статус:\n§2§lДействителен\n");
            }

            page2.append("§0\n");
            page2.append("§0Дата выдачи:\n§0").append(date).append("\n");
            page2.append("§0\n");

            if (info != null && !info.isEmpty()) {
                page2.append("§0§8━━━━━━━━━━━━━━━\n");
                page2.append("§0\n");
                page2.append("§0Доп. информация:\n");
                page2.append("§0§7").append(info).append("\n");
            }

            page2.append("§0\n");
            page2.append("§0§8━━━━━━━━━━━━━━━\n");
            page2.append("§0§7Выдан автоматически\n");
            page2.append("§0§7сервером.\n");

            meta.addPage(page1.toString());
            meta.addPage(page2.toString());

            // Lore предмета
            List<String> lore = new ArrayList<>();
            lore.add("§7Паспорт: §f" + number);
            lore.add("§7Владелец: §f" + playerName);
            if (reissued) {
                lore.add("§e[Перевыпущен]");
            }
            meta.setLore(lore);
            meta.setDisplayName("§6Паспорт жителя");

            book.setItemMeta(meta);
        }

        return book;
    }

    private void giveItem(Player player, ItemStack item) {
        if (player.getInventory().firstEmpty() != -1) {
            player.getInventory().addItem(item);
        } else {
            player.getWorld().dropItemNaturally(player.getLocation(), item);
            player.sendMessage("§eИнвентарь полон — паспорт упал на землю!");
        }
    }

    private void removeOldPassport(Player player) {
        for (int i = 0; i < player.getInventory().getSize(); i++) {
            ItemStack item = player.getInventory().getItem(i);
            if (item != null && item.getType() == Material.WRITTEN_BOOK) {
                BookMeta meta = (BookMeta) item.getItemMeta();
                if (meta != null && meta.hasTitle() && meta.getTitle().contains("Паспорт жителя")) {
                    player.getInventory().setItem(i, null);
                }
            }
        }
    }
}
