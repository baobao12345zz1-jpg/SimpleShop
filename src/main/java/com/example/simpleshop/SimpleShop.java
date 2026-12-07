package com.example.simpleshop;

import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;

public class SimpleShop extends JavaPlugin implements CommandExecutor, Listener {

    private Economy econ = null;

    @Override
    public void onEnable() {
        if (!setupEconomy()) {
            getLogger().severe("Không tìm thấy plugin Vault hoặc plugin kinh tế! Đang tắt plugin...");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        saveDefaultConfig();
        getCommand("shop").setExecutor(this);
        getServer().getPluginManager().registerEvents(this, this);
        getLogger().info("SimpleShop (Cửa hàng biến động giá) đã khởi động thành công!");
    }

    @Override
    public void onDisable() {
        saveConfig();
    }

    private boolean setupEconomy() {
        if (getServer().getPluginManager().getPlugin("Vault") == null) return false;
        RegisteredServiceProvider<Economy> rsp = getServer().getServicesManager().getRegistration(Economy.class);
        if (rsp == null) return false;
        econ = rsp.getProvider();
        return econ != null;
    }

    private String color(String text) {
        return ChatColor.translateAlternateColorCodes('&', text);
    }

    private double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length > 0) {
            if (args[0].equalsIgnoreCase("reload")) {
                if (!sender.hasPermission("simpleshop.admin")) {
                    sender.sendMessage(color("&cBạn không có quyền sử dụng lệnh này!"));
                    return true;
                }
                reloadConfig();
                sender.sendMessage(color("&aĐã tải lại cấu hình SimpleShop!"));
                return true;
            }

            if (args[0].equalsIgnoreCase("resetprice")) {
                if (!sender.hasPermission("simpleshop.admin")) {
                    sender.sendMessage(color("&cBạn không có quyền sử dụng lệnh này!"));
                    return true;
                }
                resetAllPrices();
                sender.sendMessage(color("&aĐã khôi phục toàn bộ giá về mức ban đầu!"));
                return true;
            }
        }

        if (!(sender instanceof Player)) {
            sender.sendMessage("Chỉ người chơi mới có thể mở cửa hàng!");
            return true;
        }

        openShop((Player) sender);
        return true;
    }

    private void resetAllPrices() {
        ConfigurationSection itemsSection = getConfig().getConfigurationSection("items");
        if (itemsSection == null) return;

        for (String key : itemsSection.getKeys(false)) {
            ConfigurationSection itemData = itemsSection.getConfigurationSection(key);
            if (itemData == null) continue;
            itemData.set("current-buy-price", itemData.getDouble("base-buy-price"));
            itemData.set("current-sell-price", itemData.getDouble("base-sell-price"));
        }
        saveConfig();
    }

    public void openShop(Player player) {
        String title = color(getConfig().getString("shop-title", "&8Cửa Hàng"));
        int size = getConfig().getInt("shop-size", 27);
        Inventory gui = Bukkit.createInventory(null, size, title);

        ConfigurationSection itemsSection = getConfig().getConfigurationSection("items");
        if (itemsSection != null) {
            for (String key : itemsSection.getKeys(false)) {
                ConfigurationSection itemData = itemsSection.getConfigurationSection(key);
                if (itemData == null) continue;

                int slot = itemData.getInt("slot");
                Material material = Material.matchMaterial(itemData.getString("material", "STONE"));
                if (material == null) continue;

                int amount = itemData.getInt("amount", 1);
                String name = color(itemData.getString("name", material.name()));
                double buyPrice = itemData.getDouble("current-buy-price", -1);
                double sellPrice = itemData.getDouble("current-sell-price", -1);
                double baseBuy = itemData.getDouble("base-buy-price", buyPrice);

                ItemStack item = new ItemStack(material, amount);
                ItemMeta meta = item.getItemMeta();
                if (meta != null) {
                    meta.setDisplayName(name);
                    List<String> lore = new ArrayList<>();
                    lore.add("");

                    if (buyPrice > baseBuy) {
                        lore.add(color("&7Tình hình thị trường: &c▲ Giá đang tăng"));
                    } else if (buyPrice < baseBuy) {
                        lore.add(color("&7Tình hình thị trường: &a▼ Giá đang giảm"));
                    } else {
                        lore.add(color("&7Tình hình thị trường: &e● Giá ổn định"));
                    }

                    lore.add("");
                    if (buyPrice >= 0) lore.add(color("&a▸ Nhấn chuột trái để MUA: &e" + buyPrice + "$"));
                    if (sellPrice >= 0) lore.add(color("&c▸ Nhấn chuột phải để BÁN: &e" + sellPrice + "$"));
                    meta.setLore(lore);
                    item.setItemMeta(meta);
                }
                gui.setItem(slot, item);
            }
        }
        player.openInventory(gui);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        String title = color(getConfig().getString("shop-title", "&8Cửa Hàng"));
        if (!event.getView().getTitle().equals(title)) return;

        event.setCancelled(true);
        if (event.getCurrentItem() == null || event.getCurrentItem().getType() == Material.AIR) return;
        if (!(event.getWhoClicked() instanceof Player)) return;

        Player player = (Player) event.getWhoClicked();
        int clickedSlot = event.getRawSlot();

        ConfigurationSection itemsSection = getConfig().getConfigurationSection("items");
        if (itemsSection == null) return;

        for (String key : itemsSection.getKeys(false)) {
            ConfigurationSection itemData = itemsSection.getConfigurationSection(key);
            if (itemData != null && itemData.getInt("slot") == clickedSlot) {
                Material material = Material.matchMaterial(itemData.getString("material", "STONE"));
                int amount = itemData.getInt("amount", 1);
                double buyPrice = itemData.getDouble("current-buy-price", -1);
                double sellPrice = itemData.getDouble("current-sell-price", -1);
                double minPrice = itemData.getDouble("min-price", 1.0);
                double maxPrice = itemData.getDouble("max-price", 100000.0);
                double change = itemData.getDouble("price-change", 0.0);

                if (material == null) return;

                if (event.getClick() == ClickType.LEFT && buyPrice >= 0) {
                    if (econ.getBalance(player) < buyPrice) {
                        player.sendMessage(color("&cBạn không đủ số dư! Bạn cần &e" + buyPrice + "$"));
                        return;
                    }
                    if (player.getInventory().firstEmpty() == -1) {
                        player.sendMessage(color("&cTúi đồ đã đầy! Hãy giải phóng ít nhất một ô trống."));
                        return;
                    }

                    econ.withdrawPlayer(player, buyPrice);
                    player.getInventory().addItem(new ItemStack(material, amount));
                    player.sendMessage(color("&aGiao dịch thành công! Bạn đã mua &f" + amount + "x " + material.name() + " &avới giá &e" + buyPrice + "$"));

                    double newBuy = round(Math.min(maxPrice, buyPrice + change));
                    double newSell = round(Math.min(maxPrice, sellPrice + change));
                    itemData.set("current-buy-price", newBuy);
                    if (sellPrice >= 0) itemData.set("current-sell-price", newSell);

                    saveConfig();
                    openShop(player);
                }
                else if (event.getClick() == ClickType.RIGHT && sellPrice >= 0) {
                    ItemStack itemToSell = new ItemStack(material, amount);
                    if (!player.getInventory().containsAtLeast(itemToSell, amount)) {
                        player.sendMessage(color("&cBạn không có đủ số lượng &f" + amount + "x " + material.name() + " &cđể bán!"));
                        return;
                    }

                    player.getInventory().removeItem(itemToSell);
                    econ.depositPlayer(player, sellPrice);
                    player.sendMessage(color("&aGiao dịch thành công! Bạn đã bán &f" + amount + "x " + material.name() + " &anhận được &e" + sellPrice + "$"));

                    double newBuy = round(Math.max(minPrice, buyPrice - change));
                    double newSell = round(Math.max(minPrice, sellPrice - change));
                    if (buyPrice >= 0) itemData.set("current-buy-price", newBuy);
                    itemData.set("current-sell-price", newSell);

                    saveConfig();
                    openShop(player);
                }
                break;
            }
        }
    }
}
