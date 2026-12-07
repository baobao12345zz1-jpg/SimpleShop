package com.example.simpleshop;

import dev.lone.itemsadder.api.CustomStack;
import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.EconomyResponse;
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
import java.util.Map;

public class SimpleShop extends JavaPlugin implements CommandExecutor, Listener {

    private Economy econ;

    @Override
    public void onEnable() {
        if (!setupEconomy()) {
            getLogger().severe("Không tìm thấy Vault hoặc plugin kinh tế tương thích! Đang tắt plugin...");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        saveDefaultConfig();
        if (getCommand("shop") != null) {
            getCommand("shop").setExecutor(this);
        }
        getServer().getPluginManager().registerEvents(this, this);

        if (getServer().getPluginManager().getPlugin("ItemsAdder") == null) {
            getLogger().warning("Không tìm thấy ItemsAdder. Các mục dùng itemsadder-id sẽ không hiển thị cho đến khi cài ItemsAdder.");
        }
        getLogger().info("SimpleShop đã khởi động thành công!");
    }

    @Override
    public void onDisable() {
        saveConfig();
    }

    private boolean setupEconomy() {
        if (getServer().getPluginManager().getPlugin("Vault") == null) return false;
        RegisteredServiceProvider<Economy> rsp =
                getServer().getServicesManager().getRegistration(Economy.class);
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

    /**
     * Lấy bản sao vật phẩm từ ItemsAdder hoặc vật phẩm Minecraft thông thường.
     * Khóa itemsadder-id có dạng namespace:item_id.
     */
    private ItemStack createConfiguredItem(ConfigurationSection data) {
        String itemsAdderId = data.getString("itemsadder-id", "").trim();

        if (!itemsAdderId.isEmpty()) {
            if (getServer().getPluginManager().getPlugin("ItemsAdder") == null) {
                return null;
            }
            CustomStack customStack = CustomStack.getInstance(itemsAdderId);
            if (customStack == null) {
                getLogger().warning("Không tìm thấy vật phẩm ItemsAdder: " + itemsAdderId);
                return null;
            }
            return customStack.getItemStack();
        }

        Material material = Material.matchMaterial(data.getString("material", "STONE"));
        return material == null ? null : new ItemStack(material);
    }

    private String getItemDisplayName(ConfigurationSection data, ItemStack item) {
        String configuredName = data.getString("name");
        if (configuredName != null && !configuredName.isBlank()) {
            return color(configuredName);
        }
        ItemMeta meta = item.getItemMeta();
        if (meta != null && meta.hasDisplayName()) {
            return meta.getDisplayName();
        }
        return item.getType().name();
    }

    private boolean isSameConfiguredItem(ItemStack candidate, ItemStack template, String itemsAdderId) {
        if (candidate == null || candidate.getType() == Material.AIR || template == null) return false;

        if (itemsAdderId != null && !itemsAdderId.isBlank()) {
            CustomStack custom = CustomStack.byItemStack(candidate);
            return custom != null && itemsAdderId.equalsIgnoreCase(custom.getNamespacedID());
        }
        return candidate.isSimilar(template);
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
        if (size < 9 || size > 54 || size % 9 != 0) size = 27;

        Inventory gui = Bukkit.createInventory(null, size, title);
        ConfigurationSection itemsSection = getConfig().getConfigurationSection("items");

        if (itemsSection != null) {
            for (String key : itemsSection.getKeys(false)) {
                ConfigurationSection itemData = itemsSection.getConfigurationSection(key);
                if (itemData == null) continue;

                int slot = itemData.getInt("slot", -1);
                if (slot < 0 || slot >= size) continue;

                ItemStack template = createConfiguredItem(itemData);
                if (template == null) continue;

                int amount = Math.max(1, itemData.getInt("amount", 1));
                ItemStack displayItem = template.clone();
                displayItem.setAmount(Math.min(amount, displayItem.getMaxStackSize()));

                double buyPrice = itemData.getDouble("current-buy-price", -1);
                double sellPrice = itemData.getDouble("current-sell-price", -1);
                double baseBuy = itemData.getDouble("base-buy-price", buyPrice);

                ItemMeta meta = displayItem.getItemMeta();
                if (meta != null) {
                    meta.setDisplayName(getItemDisplayName(itemData, template));
                    List<String> lore = meta.hasLore() && meta.getLore() != null
                            ? new ArrayList<>(meta.getLore()) : new ArrayList<>();
                    lore.add("");

                    if (buyPrice > baseBuy) {
                        lore.add(color("&7Tình hình thị trường: &c▲ Giá đang tăng"));
                    } else if (buyPrice >= 0 && buyPrice < baseBuy) {
                        lore.add(color("&7Tình hình thị trường: &a▼ Giá đang giảm"));
                    } else {
                        lore.add(color("&7Tình hình thị trường: &e● Giá ổn định"));
                    }

                    lore.add("");
                    if (buyPrice >= 0) lore.add(color("&a▸ Chuột trái để MUA: &e" + buyPrice + "$"));
                    if (sellPrice >= 0) lore.add(color("&c▸ Chuột phải để BÁN: &e" + sellPrice + "$"));
                    meta.setLore(lore);
                    displayItem.setItemMeta(meta);
                }
                gui.setItem(slot, displayItem);
            }
        }
        player.openInventory(gui);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        String title = color(getConfig().getString("shop-title", "&8Cửa Hàng"));
        if (!event.getView().getTitle().equals(title)) return;

        event.setCancelled(true);
        int clickedSlot = event.getRawSlot();
        if (clickedSlot < 0 || clickedSlot >= event.getView().getTopInventory().getSize()) return;
        if (!(event.getWhoClicked() instanceof Player)) return;

        Player player = (Player) event.getWhoClicked();
        ConfigurationSection itemsSection = getConfig().getConfigurationSection("items");
        if (itemsSection == null) return;

        for (String key : itemsSection.getKeys(false)) {
            ConfigurationSection itemData = itemsSection.getConfigurationSection(key);
            if (itemData == null || itemData.getInt("slot", -1) != clickedSlot) continue;

            ItemStack template = createConfiguredItem(itemData);
            if (template == null) {
                player.sendMessage(color("&cVật phẩm cửa hàng chưa được nạp. Hãy báo quản trị viên kiểm tra ItemsAdder."));
                return;
            }

            String itemsAdderId = itemData.getString("itemsadder-id", "");
            String displayName = getItemDisplayName(itemData, template);
            int amount = Math.max(1, itemData.getInt("amount", 1));
            double buyPrice = itemData.getDouble("current-buy-price", -1);
            double sellPrice = itemData.getDouble("current-sell-price", -1);
            double minPrice = itemData.getDouble("min-price", 1.0);
            double maxPrice = itemData.getDouble("max-price", 100000.0);
            double change = itemData.getDouble("price-change", 0.0);

            if (event.getClick() == ClickType.LEFT && buyPrice >= 0) {
                if (econ.getBalance(player) < buyPrice) {
                    player.sendMessage(color("&cBạn không đủ số dư! Bạn cần &e" + buyPrice + "$"));
                    return;
                }

                EconomyResponse payment = econ.withdrawPlayer(player, buyPrice);
                if (!payment.transactionSuccess()) {
                    player.sendMessage(color("&cThanh toán thất bại: &f" + payment.errorMessage));
                    return;
                }

                ItemStack purchased = template.clone();
                int remaining = amount;
                while (remaining > 0) {
                    int stackAmount = Math.min(remaining, purchased.getMaxStackSize());
                    ItemStack stack = purchased.clone();
                    stack.setAmount(stackAmount);
                    Map<Integer, ItemStack> leftovers = player.getInventory().addItem(stack);
                    for (ItemStack leftover : leftovers.values()) {
                        player.getWorld().dropItemNaturally(player.getLocation(), leftover);
                    }
                    remaining -= stackAmount;
                }

                player.sendMessage(color("&aBạn đã mua &f" + amount + "x " + displayName
                        + " &avới giá &e" + buyPrice + "$"));

                double newBuy = round(Math.min(maxPrice, buyPrice + change));
                double newSell = round(Math.min(maxPrice, sellPrice + change));
                itemData.set("current-buy-price", newBuy);
                if (sellPrice >= 0) itemData.set("current-sell-price", newSell);
                saveConfig();
                openShop(player);
                return;
            }

            if (event.getClick() == ClickType.RIGHT && sellPrice >= 0) {
                ItemStack required = template.clone();
                required.setAmount(Math.min(amount, required.getMaxStackSize()));

                int totalAvailable = 0;
                for (ItemStack inventoryItem : player.getInventory().getStorageContents()) {
                    if (isSameConfiguredItem(inventoryItem, template, itemsAdderId)) {
                        totalAvailable += inventoryItem.getAmount();
                    }
                }
                if (totalAvailable < amount) {
                    player.sendMessage(color("&cBạn không có đủ &f" + amount + "x " + displayName + " &cđể bán!"));
                    return;
                }

                int toRemove = amount;
                ItemStack[] contents = player.getInventory().getStorageContents();
                for (int i = 0; i < contents.length && toRemove > 0; i++) {
                    ItemStack stack = contents[i];
                    if (!isSameConfiguredItem(stack, template, itemsAdderId)) continue;

                    int take = Math.min(toRemove, stack.getAmount());
                    int left = stack.getAmount() - take;
                    if (left <= 0) {
                        contents[i] = null;
                    } else {
                        stack.setAmount(left);
                        contents[i] = stack;
                    }
                    toRemove -= take;
                }
                player.getInventory().setStorageContents(contents);

                EconomyResponse deposit = econ.depositPlayer(player, sellPrice);
                if (!deposit.transactionSuccess()) {
                    // Hoàn lại vật phẩm nếu hệ thống kinh tế không thể trả tiền.
                    ItemStack refund = template.clone();
                    refund.setAmount(amount);
                    Map<Integer, ItemStack> leftovers = player.getInventory().addItem(refund);
                    for (ItemStack leftover : leftovers.values()) {
                        player.getWorld().dropItemNaturally(player.getLocation(), leftover);
                    }
                    player.sendMessage(color("&cKhông thể thanh toán giao dịch: &f" + deposit.errorMessage));
                    return;
                }

                player.sendMessage(color("&aBạn đã bán &f" + amount + "x " + displayName
                        + " &avà nhận được &e" + sellPrice + "$"));

                double newBuy = round(Math.max(minPrice, buyPrice - change));
                double newSell = round(Math.max(minPrice, sellPrice - change));
                if (buyPrice >= 0) itemData.set("current-buy-price", newBuy);
                itemData.set("current-sell-price", newSell);
                saveConfig();
                openShop(player);
                return;
            }
        }
    }
}
