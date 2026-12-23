package com.tudysmp.tudyhomes.storage;

import com.tudysmp.tudyhomes.model.Home;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * TudyHomes veri katmanı. Tüm işlemler asenkron çalışır.
 * İleride MySQL gibi farklı sürücüler bu arayüzü uygulayarak eklenebilir.
 */
public interface StorageProvider {

    CompletableFuture<Void> init();

    CompletableFuture<Map<String, Home>> loadHomes(UUID playerId);

    CompletableFuture<Void> saveHome(UUID playerId, String homeKey, Home home);

    CompletableFuture<Void> deleteHome(UUID playerId, String homeKey);

    void shutdown();
}
