package org.micromanager.mmomezarr;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Writes a deterministic OME-Zarr fixture to {@code target/verify-fixture.ome.zarr} for
 * cross-language validation by {@code verify_zarr.py} (which reads it with zarr-python v3).
 *
 * <p>Fixture: axes time(3, scale 2.0 s) × channel(2: DAPI/GFP) × y(8) × x(8, scale 0.1 µm),
 * uint16, 3 pyramid levels (auto-downsampled), pixel value = t*10 + c (uniform per frame).
 */
class VerificationFixtureTest {

   @Test
   void writeFixture() throws Exception {
      Path parent = Paths.get("target");
      Files.createDirectories(parent);
      Path fixture = parent.resolve("verify-fixture.ome.zarr");
      deleteRecursively(fixture);

      OMEZarrStorageConfig cfg = new OMEZarrStorageConfig()
            .numResolutionLevels(3)
            .compression(Compression.ZSTD)
            .pixelSize(0.1)
            .spatialUnit("micrometer")
            .addAxis(AxisInfo.builder("time")
                  .type(DimensionType.TIME).scale(2.0).unit("second").count(3).build())
            .addAxis(AxisInfo.builder("channel").type(DimensionType.CHANNEL).count(2)
                  .channels(Arrays.asList(
                        Channel.builder("DAPI").color("#0000FF").build(),
                        Channel.builder("GFP").color("#00FF00").build()))
                  .build());

      OMEZarrStorage store = new OMEZarrStorage(
            parent.toString(), "verify-fixture",
            "{\"MicroManagerVersion\":\"test\"}", cfg);
      store.setCustomMetadata("acquisitionNote", "{\"operator\":\"tester\"}");

      int w = 8;
      int h = 8;
      for (int t = 0; t < 3; t++) {
         for (int c = 0; c < 2; c++) {
            short[] px = new short[w * h];
            Arrays.fill(px, (short) (t * 10 + c));
            Map<String, Object> axes = new LinkedHashMap<>();
            axes.put("time", t);
            axes.put("channel", c);
            store.putImage(px, "{\"t\":" + t + ",\"c\":" + c + "}", axes, false, 16, h, w);
         }
      }
      store.finishedWriting();
      store.close();

      assertTrue(Files.exists(fixture.resolve("zarr.json")));
      assertTrue(Files.exists(fixture.resolve("0").resolve("zarr.json")));
   }

   private static void deleteRecursively(Path path) throws Exception {
      if (!Files.exists(path)) {
         return;
      }
      try (java.util.stream.Stream<Path> s = Files.walk(path)) {
         s.sorted(Comparator.reverseOrder()).forEach(p -> {
            try {
               Files.delete(p);
            } catch (Exception ignored) {
               // best effort
            }
         });
      }
   }
}
