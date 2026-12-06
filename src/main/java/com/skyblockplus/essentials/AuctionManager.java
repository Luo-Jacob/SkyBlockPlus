package com.skyblockplus.essentials;

import com.skyblockplus.SkyBlockPlusPlugin;
import com.skyblockplus.config.ConfigManager;
import com.skyblockplus.lang.LangManager;
import com.skyblockplus.progression.IslandChestManager;
import com.skyblockplus.storage.DatabaseManager;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;

import java.sql.*;
import java.util.*;

public class AuctionManager {
    public record AuctionListing(
            int id,
            UUID sellerUuid,
            String sellerName,
            ItemStack item,
            double currentBid,
            double buyNow,
            UUID highestBidderUuid,
            String highestBidderName,
            long expiresAt
    ) {
        public String formatTimeLeft() {
            long remSec = Math.max(0, (expiresAt - System.currentTimeMillis()) / 1000L);
            long h = remSec / 3600;
            long m = (remSec % 3600) / 60;
            return h + "h " + m + "m";
        }
    }

    public record PendingClaim(int id, UUID playerUuid, ItemStack item, String reason, long createdAt) {}

    private final SkyBlockPlusPlugin plugin;
    private final ConfigManager config;
    private final LangManager lang;
    private final EconomyManager economy;
    private final DatabaseManager db;
    private BukkitTask expiryTask;

    public AuctionManager(SkyBlockPlusPlugin plugin, ConfigManager config, LangManager lang, EconomyManager economy, DatabaseManager db) {
        this.plugin = plugin;
        this.config = config;
        this.lang = lang;
        this.economy = economy;
        this.db = db;
    }

    public void startTask() {
        stopTask();
        expiryTask = Bukkit.getScheduler().runTaskTimer(plugin, this::settleExpiredListings, 20L * 30, 20L * 60);
    }

    public void stopTask() {
        if (expiryTask != null) {
            expiryTask.cancel();
            expiryTask = null;
        }
    }

    public synchronized void settleExpiredListings() {
        long now = System.currentTimeMillis();
        List<Integer> settledIds = new ArrayList<>();
        try (PreparedStatement ps = db.getConnection().prepareStatement(
                "SELECT * FROM auctions WHERE expires_at <= ?")) {
            ps.setLong(1, now);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int id = rs.getInt("id");
                    UUID sellerUuid = UUID.fromString(rs.getString("seller_uuid"));
                    String base64 = rs.getString("item_base64");
                    double currentBid = rs.getDouble("current_bid");
                    String bidderStr = rs.getString("highest_bidder_uuid");

                    if (bidderStr != null && !bidderStr.isBlank()) {
                        UUID winnerUuid = UUID.fromString(bidderStr);
                        double net = Math.round(currentBid * (1.0 - config.getAuctionTaxRate()) * 100.0) / 100.0;
                        economy.depositCoins(Bukkit.getOfflinePlayer(sellerUuid), net);
                        insertClaim(winnerUuid, base64, "Auction Won");
                    } else {
                        insertClaim(sellerUuid, base64, "Expired Return");
                    }
                    settledIds.add(id);
                }
            }
        } catch (SQLException ignored) {
        }
        for (int id : settledIds) {
            deleteListing(id);
        }
    }

    private void insertClaim(UUID playerUuid, String itemBase64, String reason) {
        try (PreparedStatement ps = db.getConnection().prepareStatement(
                "INSERT INTO auction_claims (player_uuid, item_base64, reason, created_at) VALUES (?, ?, ?, ?)")) {
            ps.setString(1, playerUuid.toString());
            ps.setString(2, itemBase64);
            ps.setString(3, reason);
            ps.setLong(4, System.currentTimeMillis());
            ps.executeUpdate();
        } catch (SQLException ignored) {
        }
    }

    public List<PendingClaim> getPendingClaims(UUID playerUuid) {
        List<PendingClaim> list = new ArrayList<>();
        try (PreparedStatement ps = db.getConnection().prepareStatement(
                "SELECT * FROM auction_claims WHERE player_uuid=? ORDER BY id ASC")) {
            ps.setString(1, playerUuid.toString());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ItemStack[] items = IslandChestManager.deserializeItems(rs.getString("item_base64"));
                    if (items == null || items.length == 0 || items[0] == null) continue;
                    list.add(new PendingClaim(
                            rs.getInt("id"),
                            playerUuid,
                            items[0],
                            rs.getString("reason"),
                            rs.getLong("created_at")
                    ));
                }
            }
        } catch (SQLException ignored) {
        }
        return list;
    }

    public boolean claimItem(Player player, PendingClaim claim) {
        try (PreparedStatement ps = db.getConnection().prepareStatement(
                "DELETE FROM auction_claims WHERE id=? AND player_uuid=?")) {
            ps.setInt(1, claim.id());
            ps.setString(2, player.getUniqueId().toString());
            if (ps.executeUpdate() <= 0) return false;
        } catch (SQLException e) {
            return false;
        }
        Map<Integer, ItemStack> left = player.getInventory().addItem(claim.item());
        for (ItemStack rem : left.values()) {
            player.getWorld().dropItemNaturally(player.getLocation(), rem);
        }
        lang.sendMessage(player, "messages.auction-claimed");
        return true;
    }

    public List<AuctionListing> getActiveListings() {
        List<AuctionListing> list = new ArrayList<>();
        long now = System.currentTimeMillis();
        try (PreparedStatement ps = db.getConnection().prepareStatement(
                "SELECT * FROM auctions WHERE expires_at > ? ORDER BY id DESC")) {
            ps.setLong(1, now);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ItemStack[] items = IslandChestManager.deserializeItems(rs.getString("item_base64"));
                    if (items == null || items.length == 0 || items[0] == null) continue;
                    String hbStr = rs.getString("highest_bidder_uuid");
                    list.add(new AuctionListing(
                            rs.getInt("id"),
                            UUID.fromString(rs.getString("seller_uuid")),
                            rs.getString("seller_name"),
                            items[0],
                            rs.getDouble("current_bid"),
                            rs.getDouble("buy_now"),
                            hbStr != null ? UUID.fromString(hbStr) : null,
                            rs.getString("highest_bidder_name"),
                            rs.getLong("expires_at")
                    ));
                }
            }
        } catch (SQLException ignored) {
        }
        return list;
    }

    public boolean listHandItem(Player player, double startPrice, double buyNow) {
        if (!config.isAuctionEnabled() || startPrice <= 0) {
            lang.sendMessage(player, "messages.invalid-number");
            return false;
        }
        ItemStack hand = player.getInventory().getItemInMainHand();
        if (hand.getType().isAir()) {
            lang.sendMessage(player, "messages.auction-sell-usage");
            return false;
        }
        long count = getActiveListings().stream().filter(a -> a.sellerUuid().equals(player.getUniqueId())).count();
        if (count >= config.getAuctionMaxListings()) {
            return false;
        }
        String base64 = IslandChestManager.serializeItems(new ItemStack[]{hand.clone()});
        if (base64 == null) return false;
        player.getInventory().setItemInMainHand(null);

        long expires = System.currentTimeMillis() + config.getAuctionDurationHours() * 3600_000L;
        try (PreparedStatement ps = db.getConnection().prepareStatement("""
                INSERT INTO auctions (seller_uuid, seller_name, item_base64, current_bid, buy_now, expires_at)
                VALUES (?, ?, ?, ?, ?, ?)
                """)) {
            ps.setString(1, player.getUniqueId().toString());
            ps.setString(2, player.getName());
            ps.setString(3, base64);
            ps.setDouble(4, startPrice);
            ps.setDouble(5, Math.max(0, buyNow));
            ps.setLong(6, expires);
            ps.executeUpdate();
        } catch (SQLException ignored) {
        }
        lang.sendMessage(player, "messages.auction-listed", startPrice);
        return true;
    }

    public boolean placeBid(Player player, AuctionListing listing) {
        if (listing.sellerUuid().equals(player.getUniqueId())) return false;
        double inc = Math.max(config.getAuctionMinBidIncrementFlat(),
                listing.currentBid() * config.getAuctionMinBidIncrementPercent());
        double nextBid = Math.round((listing.currentBid() + inc) * 100.0) / 100.0;
        if (!economy.withdrawCoins(player, nextBid)) {
            lang.sendMessage(player, "messages.not-enough-coins", nextBid);
            return false;
        }
        if (listing.highestBidderUuid() != null) {
            economy.depositCoins(Bukkit.getOfflinePlayer(listing.highestBidderUuid()), listing.currentBid());
        }
        try (PreparedStatement ps = db.getConnection().prepareStatement(
                "UPDATE auctions SET current_bid=?, highest_bidder_uuid=?, highest_bidder_name=? WHERE id=?")) {
            ps.setDouble(1, nextBid);
            ps.setString(2, player.getUniqueId().toString());
            ps.setString(3, player.getName());
            ps.setInt(4, listing.id());
            ps.executeUpdate();
        } catch (SQLException ignored) {
        }
        lang.sendMessage(player, "messages.auction-bid", nextBid);
        return true;
    }

    public boolean buyNow(Player player, AuctionListing listing) {
        if (listing.sellerUuid().equals(player.getUniqueId())) return false;
        double price = listing.buyNow() > 0 ? listing.buyNow() : listing.currentBid();
        if (!economy.withdrawCoins(player, price)) {
            lang.sendMessage(player, "messages.not-enough-coins", price);
            return false;
        }
        if (listing.highestBidderUuid() != null) {
            economy.depositCoins(Bukkit.getOfflinePlayer(listing.highestBidderUuid()), listing.currentBid());
        }
        double net = Math.round(price * (1.0 - config.getAuctionTaxRate()) * 100.0) / 100.0;
        economy.depositCoins(Bukkit.getOfflinePlayer(listing.sellerUuid()), net);

        deleteListing(listing.id());
        Map<Integer, ItemStack> left = player.getInventory().addItem(listing.item());
        for (ItemStack rem : left.values()) {
            player.getWorld().dropItemNaturally(player.getLocation(), rem);
        }
        lang.sendMessage(player, "messages.auction-bought", price);
        return true;
    }

    public boolean cancelListing(Player player, AuctionListing listing) {
        if (!listing.sellerUuid().equals(player.getUniqueId()) && !player.hasPermission("skyblockplus.admin")) {
            return false;
        }
        if (listing.highestBidderUuid() != null) {
            economy.depositCoins(Bukkit.getOfflinePlayer(listing.highestBidderUuid()), listing.currentBid());
        }
        deleteListing(listing.id());
        Map<Integer, ItemStack> left = player.getInventory().addItem(listing.item());
        for (ItemStack rem : left.values()) {
            player.getWorld().dropItemNaturally(player.getLocation(), rem);
        }
        lang.sendMessage(player, "messages.auction-cancelled");
        return true;
    }

    private void deleteListing(int id) {
        try (PreparedStatement ps = db.getConnection().prepareStatement("DELETE FROM auctions WHERE id=?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException ignored) {
        }
    }
}
