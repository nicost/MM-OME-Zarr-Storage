package org.micromanager.mmomezarr;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MultiPositionTest {

   private static Map<String, Object> axes(int p, int t) {
      Map<String, Object> a = new LinkedHashMap<>();
      a.put("position", p);
      a.put("time", t);
      return a;
   }

   private static short[] frame(int n, int v) {
      short[] px = new short[n];
      java.util.Arrays.fill(px, (short) v);
      return px;
   }

   @Test
   void separatePositionsBecomeSeparateGroups(@TempDir Path dir) throws Exception {
      OMEZarrStorage store = new OMEZarrStorage(dir.toString(), "mp", null, null);
      for (int p = 0; p < 2; p++) {
         for (int t = 0; t < 2; t++) {
            store.putImage(frame(16, p * 100 + t), null, axes(p, t), false, 16, 4, 4);
         }
      }
      store.finishedWriting();
      store.close();

      Path zarrRoot = dir.resolve("mp.ome.zarr");
      // bioformats2raw layout: numeric position sub-groups, each with its own arrays.
      assertTrue(Files.exists(zarrRoot.resolve("0").resolve("0").resolve("zarr.json")));
      assertTrue(Files.exists(zarrRoot.resolve("1").resolve("0").resolve("zarr.json")));

      OMEZarrStorage reopened = OMEZarrStorage.load(zarrRoot.toString());
      assertArrayEquals(frame(16, 101), (short[]) reopened.getImage(axes(1, 1)).pix);
      assertArrayEquals(frame(16, 0), (short[]) reopened.getImage(axes(0, 0)).pix);
      reopened.close();
   }
}
