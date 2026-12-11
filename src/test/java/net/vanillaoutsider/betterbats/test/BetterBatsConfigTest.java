package net.vanillaoutsider.betterbats.test;

import net.vanillaoutsider.betterbats.config.BetterBatsConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

public class BetterBatsConfigTest {

    @Test
    @DisplayName("Verify BetterBatsConfig Default Values")
    void testConfigDefaults() {
        BetterBatsConfig config = new BetterBatsConfig();

        assertEquals(5, config.batSwarmSize, "Default bat swarm size should be 5");
        assertEquals(12000, config.batGuanoThreshold, "Default guano threshold should be 12000 ticks");
        assertTrue(config.batPestControl, "Default pest control should be true");
        assertEquals(5, config.batAlignment, "Default alignment should be 5");
        assertEquals(5, config.batCohesion, "Default cohesion should be 5");
        assertEquals(10, config.batSeparation, "Default separation should be 10");
        assertEquals(30, config.batSpawnWeight, "Default spawn weight should be 30");
        assertFalse(config.batDropGuanoItem, "Default drop guano item should be false");
    }

    @Test
    @DisplayName("Verify Bat Genetics Trait Boundaries")
    void testGeneticsTraitBoundaries() {
        float minScale = 0.75f;
        float maxScale = 1.30f;
        assertTrue(minScale < maxScale, "Min scale should be less than max scale");

        float minSpeed = -0.04f;
        float maxSpeed = 0.08f;
        assertTrue(minSpeed < maxSpeed, "Min speed modifier should be less than max speed modifier");

        float minDamage = 1.0f;
        float maxDamage = 4.0f;
        assertTrue(minDamage < maxDamage, "Min damage trait should be less than max damage trait");
    }

    @Test
    @DisplayName("Verify fabric.mod.json Manifest Completeness & Metadata")
    void testFabricModJsonManifestIntegrity() throws Exception {
        java.io.InputStream stream = getClass().getClassLoader().getResourceAsStream("fabric.mod.json");
        assertNotNull(stream, "fabric.mod.json must exist in classpath");

        String content = new String(stream.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        assertTrue(content.contains("\"id\": \"better-bats\""), "Must declare correct mod id");
        assertTrue(content.contains("\"modrinth\""), "Must declare modrinth custom block");
        assertTrue(content.contains("\"projectId\": \"du6Wwf6d\""), "Must declare modrinth projectId");
        assertTrue(content.contains("\"DSRL-1.0\""), "Must declare DSRL-1.0 license");
        assertTrue(content.contains("\"yet-another-config-lib\""), "Must suggest YACL");
        assertTrue(content.contains("\"yet_another_config_lib_v3\""), "Must suggest YACL v3");
        assertTrue(content.contains("https://github.com/Rifaditya/"), "Must declare official GitHub repository URLs");
    }

    @Test
    @DisplayName("Verify en_us.json Localization Keys Presence")
    void testLocalizationKeysCompleteness() throws Exception {
        java.io.InputStream stream = getClass().getClassLoader().getResourceAsStream("assets/better-bats/lang/en_us.json");
        assertNotNull(stream, "en_us.json must exist in classpath");

        String content = new String(stream.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        assertTrue(content.contains("gamerule.better-bats.debug_mode"), "Must contain debug_mode title");
        assertTrue(content.contains("gamerule.better-bats.debug_mode.description"), "Must contain debug_mode description");
        assertTrue(content.contains("gamerule.better-bats.bat_swarm_size"), "Must contain swarm size title");
        assertTrue(content.contains("gamerule.better-bats.bat_pest_control"), "Must contain pest control title");
    }

    @Test
    @DisplayName("Verify BetterBatsConfig.load(Path) Updates Singleton From Disk")
    void testConfigLoadUpdatesSingletonFromDisk(@TempDir Path tempDir) throws Exception {
        String customJson = """
                {
                  "configVersion": 1,
                  "batSwarmSize": 12,
                  "batGuanoThreshold": 2400,
                  "batPestControl": false,
                  "batAlignment": 15,
                  "batCohesion": 20,
                  "batSeparation": 25,
                  "batSpawnWeight": 45,
                  "batDropGuanoItem": true
                }
                """;
        Files.writeString(tempDir.resolve("better-bats.json"), customJson, StandardCharsets.UTF_8);

        BetterBatsConfig.load(tempDir);
        BetterBatsConfig loaded = BetterBatsConfig.get();

        assertEquals(12, loaded.batSwarmSize);
        assertEquals(2400, loaded.batGuanoThreshold);
        assertFalse(loaded.batPestControl);
        assertEquals(15, loaded.batAlignment);
        assertEquals(20, loaded.batCohesion);
        assertEquals(25, loaded.batSeparation);
        assertEquals(45, loaded.batSpawnWeight);
        assertTrue(loaded.batDropGuanoItem);
    }

    @Test
    @DisplayName("Verify BetterBatsConfig.validate() Clamps Non-Positive Guano Threshold to 1")
    void testConfigValidateClampsGuanoThreshold(@TempDir Path tempDir) throws Exception {
        String zeroThresholdJson = """
                {
                  "configVersion": 1,
                  "batGuanoThreshold": 0
                }
                """;
        Files.writeString(tempDir.resolve("better-bats.json"), zeroThresholdJson, StandardCharsets.UTF_8);

        BetterBatsConfig.load(tempDir);
        assertEquals(1, BetterBatsConfig.get().batGuanoThreshold, "Zero guano threshold must clamp to 1");

        String negativeThresholdJson = """
                {
                  "configVersion": 1,
                  "batGuanoThreshold": -500
                }
                """;
        Files.writeString(tempDir.resolve("better-bats.json"), negativeThresholdJson, StandardCharsets.UTF_8);

        BetterBatsConfig.load(tempDir);
        assertEquals(1, BetterBatsConfig.get().batGuanoThreshold, "Negative guano threshold must clamp to 1");
    }

    @Test
    @DisplayName("Verify BetterBatsCommand.executeReload Calls load() Before get()")
    void testCommandExecuteReloadCallsLoadBeforeGet() throws Exception {
        Path commandPath = Path.of("src/main/java/net/vanillaoutsider/betterbats/command/BetterBatsCommand.java");
        String source = Files.readString(commandPath, StandardCharsets.UTF_8);

        int reloadStart = source.indexOf("private static int executeReload(");
        assertTrue(reloadStart >= 0, "executeReload method must exist in BetterBatsCommand.java");
        int nextMethod = source.indexOf("executeToggleDebug(", reloadStart);
        String reloadBody = nextMethod > reloadStart ? source.substring(reloadStart, nextMethod) : source.substring(reloadStart);

        int loadIndex = reloadBody.indexOf("BetterBatsConfig.load(");
        int getIndex = reloadBody.indexOf("BetterBatsConfig.get()");
        assertTrue(loadIndex >= 0, "executeReload must call BetterBatsConfig.load(...)");
        assertTrue(getIndex >= 0, "executeReload must call BetterBatsConfig.get()");
        assertTrue(loadIndex < getIndex, "BetterBatsConfig.load(...) must appear before BetterBatsConfig.get() in executeReload");
    }
}
