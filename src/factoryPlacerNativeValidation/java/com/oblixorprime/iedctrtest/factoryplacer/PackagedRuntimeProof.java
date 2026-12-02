package com.oblixorprime.iedctrtest.factoryplacer;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.oblixorprime.engineersdecorreforged.EngineersDecorReforged;
import com.oblixorprime.engineersdecorreforged.client.FactoryPlacerV2ReferenceScreen;
import com.oblixorprime.engineersdecorreforged.client.MachineScreen;
import com.oblixorprime.engineersdecorreforged.menu.MachineMenu;
import com.oblixorprime.engineersdecorreforged.utility.FactoryPlacerV2ReferenceGeometry;
import com.oblixorprime.engineersdecorreforged.utility.MachineBlockEntity;
import com.oblixorprime.engineersdecorreforged.utility.Gui11V5CRuntimeGeometry;
import com.oblixorprime.engineersdecorreforged.utility.MachineKind;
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
    private PackagedRuntimeProof() {}
    public static JsonObject verify(Minecraft mc) throws Exception {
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
        var harness = ModList.get().getModFileById(FactoryPlacerValidationMod.MOD_ID);
        require(harness != null && harness.getFile() != mod, "Harness is not a separate mod file");
        String rootUri = mod.getSecureJar().getRootPath().toUri().toString();
        var origins = new JsonArray();
        var mechanicalOrigins = new JsonArray();
        var mechanicalTextures = new JsonArray();
        try (var zip = new ZipFile(actual.toFile())) {
            require(zip.stream().noneMatch(e -> e.getName().startsWith("com/oblixorprime/iedctrtest/")
                || e.getName().contains("NativeFactoryPlacerV2ReferenceValidation")), "Harness leaked into normal JAR");
            // Preserve the historical six-class proof contract for all existing profiles.
            var productionTypes = new java.util.ArrayList<Class<?>>(java.util.List.of(
                EngineersDecorReforged.class, FactoryPlacerV2ReferenceScreen.class,
                MachineScreen.FactoryPlacerScreen.class, MachineMenu.class,
                FactoryPlacerV2ReferenceGeometry.class, MachineBlockEntity.class));
            if (Boolean.getBoolean("iedctr.crateLabelPackagedNative")) {
                productionTypes.add(com.oblixorprime.engineersdecorreforged.client.LabeledCrateEditScreen.class);
            }
            // Keep the historical class_origins shape consumed by unrelated
            // packaged profiles, while proving the two newly active classes too.
            var mechanicalTypes = java.util.List.of(
                Class.forName("com.oblixorprime.engineersdecorreforged.client.FactoryPlacerMechanicalArtwork"),
                Class.forName("com.oblixorprime.engineersdecorreforged.utility.FactoryPlacerButtonAnimation"));
            productionTypes.addAll(mechanicalTypes);
            for (Class<?> type : productionTypes) {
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
                    && type.getModule() != FactoryPlacerValidationMod.class.getModule(), "Production/harness module isolation differs");
                var zipEntry = zip.getEntry(entry);
                require(zipEntry != null, "Missing production class in normal JAR");
                String resourceHash;
                try (var input = url.openStream(); var archive = zip.getInputStream(zipEntry)) {
                    resourceHash = hash(input.readAllBytes());
                    require(resourceHash.equals(hash(archive.readAllBytes())), "Class resource bytes differ from normal JAR");
                }
                var origin = new JsonObject(); origin.addProperty("class", type.getName());
                origin.addProperty("resource_uri", resourceUri); origin.addProperty("code_source_uri", codeSource);
                origin.addProperty("sha256", resourceHash);
                (mechanicalTypes.contains(type) ? mechanicalOrigins : origins).add(origin);
            }
            var texture = ResourceLocation.fromNamespaceAndPath(EngineersDecorReforged.MOD_ID,
                Gui11V5CRuntimeGeometry.texturePath(MachineKind.FACTORY_PLACER));
            var active = mc.getResourceManager().getResource(texture).orElseThrow();
            require(active.sourcePackId().equals("mod/" + EngineersDecorReforged.MOD_ID), "Artwork overridden by another resource pack");
            String activeHash;
            try (var input = active.open(); var archived = zip.getInputStream(zip.getEntry("assets/" + texture.getNamespace() + "/" + texture.getPath()))) {
                activeHash = hash(input.readAllBytes());
                require(activeHash.equals(hash(archived.readAllBytes())) && activeHash.equals(FactoryPlacerV2ReferenceGeometry.SOURCE_SHA256),
                    "Active artwork bytes differ from normal JAR/source reference");
            }
            // The original 04.png remains the immutable master. The visible
            // presentation additionally requires a cutout base and all 3 atlases.
            for (String[] asset : new String[][] {
                {"base", "2c9eeaaeb75c8e3390a14d88e14675e7d13cc4135763a20e4652c0a3e6d28f18"},
                {"manual", "7d25c8a9b05b39828c9d709d82ce73ca636bc41dea57b36af7f20951ed5ec474"},
                {"redstone", "01f290871ab1aec3ad32c1972a09372fac631babaf640693686d522abb05bb43"},
                {"cycle", "5ab6c561a7f2826dca6fa1a3c10acf65bea31d406e53063453006d45d52afba9"},
                {"row_selection", "6aeb775fb708d9698424c365a2308fccd16a285f4c80e98eb1389e6a2ee1390d"}
            }) {
                var location = ResourceLocation.fromNamespaceAndPath(EngineersDecorReforged.MOD_ID,
                    "textures/gui/gui11_v5c/04_mechanical_r1/" + asset[0] + ".png");
                var resource = mc.getResourceManager().getResource(location).orElseThrow();
                require(resource.sourcePackId().equals("mod/" + EngineersDecorReforged.MOD_ID),
                    "Mechanical artwork overridden by another resource pack: " + asset[0]);
                var entry = zip.getEntry("assets/" + location.getNamespace() + "/" + location.getPath());
                require(entry != null, "Missing mechanical artwork in normal JAR: " + asset[0]);
                try (var input = resource.open(); var archived = zip.getInputStream(entry)) {
                    require(hash(input.readAllBytes()).equals(asset[1]) && hash(archived.readAllBytes()).equals(asset[1]),
                        "Mechanical artwork differs from R1/source JAR: " + asset[0]);
                }
                var origin = new JsonObject(); origin.addProperty("resource", location.toString());
                origin.addProperty("sha256", asset[1]); origin.addProperty("source_pack", resource.sourcePackId());
                mechanicalTextures.add(origin);
            }
            var proof = new JsonObject();
            proof.addProperty("jar_path", actual.toString()); proof.addProperty("jar_sha256", expectedHash);
            proof.addProperty("mod_root_uri", rootUri); proof.addProperty("harness_mod_id", FactoryPlacerValidationMod.MOD_ID);
            proof.addProperty("harness_mod_path", harness.getFile().getFilePath().toString());
            proof.addProperty("fixture_free_jar", true); proof.addProperty("separate_harness_module", true);
            proof.addProperty("active_texture_sha256", activeHash); proof.addProperty("active_texture_pack", active.sourcePackId());
            proof.add("class_origins", origins);
            proof.add("mechanical_class_origins", mechanicalOrigins);
            proof.add("mechanical_texture_origins", mechanicalTextures);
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
