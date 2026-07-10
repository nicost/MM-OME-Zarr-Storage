package org.micromanager.mmomezarr;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CustomMetadataTest {

   private static Map<String, Object> axes(int t) {
      Map<String, Object> a = new LinkedHashMap<>();
      a.put("time", t);
      return a;
   }

   @Test
   void summaryCustomAndPerImageMetadataRoundTrip(@TempDir Path dir) throws Exception {
      String summary = "{\"ChannelGroup\":\"Camera\",\"IntervalMs\":100}";
      OMEZarrStorage store = new OMEZarrStorage(dir.toString(), "meta", summary, null);
      store.putImage(new short[]{1, 2, 3, 4}, "{\"ImageNumber\":0}", axes(0), false, 16, 2, 2);
      store.setCustomMetadata("stagePositions", "{\"x\":10.5,\"y\":-3.2}");
      store.finishedWriting();

      assertEquals(summary, store.getSummaryMetadata());
      assertTrue(store.getCustomMetadata("stagePositions").contains("10.5"));
      assertTrue(store.getImageMetadata(axes(0)).contains("ImageNumber"));
      store.close();

      OMEZarrStorage reopened = OMEZarrStorage.load(dir.resolve("meta.ome.zarr").toString());
      assertTrue(reopened.getSummaryMetadata().contains("ChannelGroup"));
      assertTrue(reopened.getCustomMetadata("stagePositions").contains("10.5"));
      assertTrue(reopened.getImageMetadata(axes(0)).contains("ImageNumber"));
      reopened.close();
   }
}
