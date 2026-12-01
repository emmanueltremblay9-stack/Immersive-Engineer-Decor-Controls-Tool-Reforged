package com.oblixorprime.iedctrtest.solar;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.oblixorprime.engineersdecorreforged.EngineersDecorReforged;
import com.oblixorprime.engineersdecorreforged.client.SolarV2ReferenceScreen;
import com.oblixorprime.engineersdecorreforged.utility.SolarGui11Geometry;
import com.oblixorprime.engineersdecorreforged.utility.SolarV2ReferenceGeometry;
import com.oblixorprime.engineersdecorreforged.utility.SolarV2ReferenceState;
import com.oblixorprime.engineersdecorreforged.menu.MachineMenu;
import com.oblixorprime.engineersdecorreforged.utility.MachineLayout;
import com.oblixorprime.engineersdecorreforged.utility.MachineBlockEntity;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.zip.ZipFile;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.ModList;

/** Fails closed if production code or the active artwork comes from source output or another pack. */
public final class PackagedRuntimeProof {
    static final String R3_ART_SHA = "40630bd8360abb4c21170db2fca6d098359319225c5050b7c8783d8a50b01385";

    private PackagedRuntimeProof() {}
    public static JsonObject verify(Minecraft mc) throws Exception {
        boolean legacyV2 = Boolean.getBoolean("iedctr.solarPackagedLegacyV2");
        String selector = System.getProperty(MachineMenu.DEV_SOLAR_GUI11_R3_PROPERTY);
        require(legacyV2 ? "false".equals(selector) : selector == null,
            "R3 must run without a selector; legacy V2 requires the explicit opt-out");
        var selectors = new JsonArray();
        for (String key : System.getProperties().stringPropertyNames()) {
            if (legacyV2 && key.equals(MachineMenu.DEV_SOLAR_GUI11_R3_PROPERTY)) {
                selectors.add(key + "=" + selector);
                continue;
            }
            require(!key.startsWith("iedctr.") || !key.endsWith("Native") || key.equals("iedctr.solarPackagedNative"),
                "Other native validation selector must be absent: " + key);
            require(!key.startsWith("iedctr.dev.") && !key.equals("iedctr.fluidGestureNative") && !key.equals("iedctr.barrelPackagedNative") && !key.equals("iedctr.barrelReferenceNative")
                && !key.equals("iedctr.factoryPlacerV2ReferenceNative") && !key.equals("iedctr.fluidPackagedNative")
                && !key.equals("iedctr.clientGameplay") && !key.equals("iedctr.smelterGuiOnly")
                && !key.equals("iedctr.correctedMachineGuiOnly")
                && !key.endsWith("Only") && !key.endsWith("Validation"), "Production selector/legacy driver must be absent: " + key);
        }
        String expectedHash = System.getProperty("iedctr.expectedModJarSha256", "");
        require(expectedHash.matches("[a-f0-9]{64}"), "Missing expected normal JAR SHA-256");
        String expectedName = System.getProperty("iedctr.expectedModJar", "");
        require(!expectedName.isBlank(), "Missing expected normal JAR path");
        Path expected = Path.of(expectedName).toRealPath();
        require(Files.isRegularFile(expected) && expected.toString().endsWith(".jar"), "Expected artifact is not a normal JAR");
        var modInfo = ModList.get().getModFileById(EngineersDecorReforged.MOD_ID);
        require(modInfo != null, "Production mod not loaded");
        var mod = modInfo.getFile();
        Path actual = mod.getFilePath().toRealPath();
        require(actual.equals(expected) && hash(Files.readAllBytes(actual)).equals(expectedHash), "Loaded production artifact differs");
        var harness = ModList.get().getModFileById(SolarValidationMod.MOD_ID);
        require(harness != null && harness.getFile() != mod, "Harness is not a separate mod file");
        String rootUri = mod.getSecureJar().getRootPath().toUri().toString();
        var origins = new JsonArray();
        try (var zip = new ZipFile(actual.toFile())) {
            require(zip.stream().map(e -> e.getName()).distinct().count() == zip.size(), "Duplicate entries in normal JAR");
            require(zip.stream().noneMatch(e -> e.getName().startsWith("com/oblixorprime/iedctrtest/")
                || e.getName().contains("client/validation/NativeSolarV2ReferenceValidation")), "Harness leaked into normal JAR");
            var productionClasses = new java.util.ArrayList<>(java.util.List.of(EngineersDecorReforged.class,
                SolarV2ReferenceScreen.class, SolarV2ReferenceGeometry.class, SolarV2ReferenceState.class,
                MachineMenu.class, MachineLayout.class, MachineBlockEntity.class));
            if (!legacyV2) productionClasses.add(SolarGui11Geometry.class);
            for (Class<?> type : productionClasses) {
                String entry = type.getName().replace('.', '/') + ".class";
                var url = type.getResource('/' + entry);
                var source = type.getProtectionDomain().getCodeSource();
                require(url != null && source != null, "Missing production class provenance: " + type.getName());
                String resourceUri = url.toURI().toString();
                String codeSource = source.getLocation().toURI().toString();
                // SecureJarHandler uses union: URLs; compare authoritative roots, never substring-match filenames.
                require(url.toURI().equals(mod.findResource(entry).toUri()), "Class resource not from production mod file: " + type.getName());
                require(source.getLocation().toURI().equals(mod.getSecureJar().getRootPath().toUri()) || source.getLocation().toURI().equals(actual.toUri()),
                    "Class code source not the production JAR: " + type.getName() + " (" + codeSource + ", expected " + rootUri + ")");
                require(type.getModule() == EngineersDecorReforged.class.getModule()
                    && type.getModule() != SolarValidationMod.class.getModule(), "Production/harness module isolation differs");
                var zipEntry = zip.getEntry(entry);
                require(zipEntry != null, "Missing production class in normal JAR");
                String resourceHash;
                try (var input = url.openStream(); var archive = zip.getInputStream(zipEntry)) {
                    resourceHash = hash(input.readAllBytes());
                    require(resourceHash.equals(hash(archive.readAllBytes())), "Class resource bytes differ from normal JAR");
                }
                var origin = new JsonObject(); origin.addProperty("class", type.getName());
                origin.addProperty("resource_uri", resourceUri); origin.addProperty("code_source_uri", codeSource);
                origin.addProperty("sha256", resourceHash); origins.add(origin);
            }
            var textures = new JsonArray();
            String path = legacyV2 ? "solar_v2_reference/background.png" : "solar_gui11_r3/background.png";
            String artHash = legacyV2 ? SolarV2ReferenceGeometry.SOURCE_SHA256 : R3_ART_SHA;
            {
                var texture = ResourceLocation.fromNamespaceAndPath(EngineersDecorReforged.MOD_ID,"textures/gui/"+path);
                var active = mc.getResourceManager().getResource(texture).orElseThrow();
                require(active.sourcePackId().equals("mod/"+EngineersDecorReforged.MOD_ID),"Artwork overridden by another resource pack");
                var entry=zip.getEntry("assets/"+texture.getNamespace()+"/"+texture.getPath());
                require(entry!=null,"Missing retained artwork");
                try(var input=active.open();var archived=zip.getInputStream(entry)) {
                    String digest=hash(input.readAllBytes());
                    require(digest.equals(hash(archived.readAllBytes()))&&digest.equals(artHash),"Active artwork differs from retained source");
                    var row=new JsonObject();row.addProperty("path",texture.getPath());row.addProperty("sha256",digest);
                    row.addProperty("pack",active.sourcePackId());textures.add(row);
                }
            }
            var proof = new JsonObject();
            proof.addProperty("jar_path", actual.toString()); proof.addProperty("jar_sha256", expectedHash);
            proof.addProperty("mod_root_uri", rootUri); proof.addProperty("harness_mod_id", SolarValidationMod.MOD_ID);
            proof.addProperty("harness_mod_path", harness.getFile().getFilePath().toString());
            // Historical opt-in production validation classes may exist. This flag only excludes the separate harness namespace.
            proof.addProperty("fixture_free_jar", true);
            proof.addProperty("fixture_free_scope", "Separate com/oblixorprime/iedctrtest harness excluded; historical main validation classes may exist but their activation selectors are absent"); proof.addProperty("separate_harness_module", true);
            proof.add("active_textures",textures);proof.addProperty("production_selectors_absent",selectors.isEmpty());
            proof.add("production_selectors",selectors);
            proof.add("class_origins", origins);
            return proof;
        }
    }
    static String hash(byte[] bytes) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    }
    static void require(boolean condition, String message) {
        if (!condition) throw new IllegalStateException(message);
    }
}
