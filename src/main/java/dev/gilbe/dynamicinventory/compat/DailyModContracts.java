package dev.gilbe.dynamicinventory.compat;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.google.common.hash.Hashing;
import com.google.common.io.ByteStreams;

/**
 * Accept a rolling mod build when the classes we integrate with match a reviewed implementation.
 * Unrelated classes, assets and the reported version have no bearing on this fallback.
 */
final class DailyModContracts {

    private static final Map<String, List<Contract>> CONTRACTS = load();
    private static final byte[] MISSING_CLASS = new byte[0];
    private static final Map<String, byte[]> CLASS_HASHES = new HashMap<>();
    private static final Map<String, Boolean> MOD_MATCHES = new HashMap<>();

    private DailyModContracts() {}

    static synchronized boolean matches(String modId) {
        return MOD_MATCHES.computeIfAbsent(modId, DailyModContracts::matchesReview);
    }

    private static boolean matchesReview(String modId) {
        for (Contract contract : CONTRACTS.getOrDefault(modId, Collections.emptyList())) {
            var combined = Hashing.sha256()
                .newHasher();
            boolean complete = true;
            for (String name : contract.classes) {
                byte[] hash = CLASS_HASHES.computeIfAbsent(name, DailyModContracts::classHash);
                if (hash == MISSING_CLASS) {
                    complete = false;
                    break;
                }
                combined.putBytes(hash);
            }
            if (complete && contract.hash.equals(
                combined.hash()
                    .toString()))
                return true;
        }
        return false;
    }

    private static byte[] classHash(String name) {
        try (InputStream input = ModBytecode.open(name)) {
            if (input == null) return MISSING_CLASS;
            return Hashing.sha256()
                .hashBytes(ByteStreams.toByteArray(input))
                .asBytes();
        } catch (IOException unreadable) {
            return MISSING_CLASS;
        }
    }

    private static Map<String, List<Contract>> load() {
        InputStream stream = DailyModContracts.class.getResourceAsStream("/daily-mod-contracts.tsv");
        if (stream == null) return Collections.emptyMap();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            Map<String, List<Contract>> contracts = new HashMap<>();
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isEmpty() || line.startsWith("#")) continue;
                String[] columns = line.split("\t", 3);
                if (columns.length != 3) throw new IOException("Invalid daily mod contract");
                contracts.computeIfAbsent(columns[0], ignored -> new ArrayList<>())
                    .add(new Contract(columns[1], columns[2].split(",")));
            }
            return contracts;
        } catch (IOException invalid) {
            throw new IllegalStateException("Could not read daily mod contracts", invalid);
        }
    }

    private static final class Contract {

        private final String hash;
        private final String[] classes;

        private Contract(String hash, String[] classes) {
            this.hash = hash;
            this.classes = classes;
        }
    }
}
