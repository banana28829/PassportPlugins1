package com.passport.vanilla;

import org.bukkit.plugin.java.JavaPlugin;

public class VanillaPassport extends JavaPlugin {

    private static VanillaPassport instance;
    private PassportManager passportManager;

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();

        passportManager = new PassportManager(this);

        PassportCommand cmd = new PassportCommand(this);
        getCommand("passport").setExecutor(cmd);
        getCommand("passport").setTabCompleter(cmd);

        getServer().getPluginManager().registerEvents(new ChatListener(this), this);

        getLogger().info("VanillaPassport включён!");
    }

    @Override
    public void onDisable() {
        if (passportManager != null) {
            passportManager.saveAll();
        }
        getLogger().info("VanillaPassport выключен.");
    }

    public static VanillaPassport getInstance() {
        return instance;
    }

    public PassportManager getPassportManager() {
        return passportManager;
    }
}
