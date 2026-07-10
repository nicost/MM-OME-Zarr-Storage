package org.micromanager.mmomezarr.examples;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.micromanager.mmomezarr.OMEZarrImage;

import java.nio.file.Path;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Exercises the illustrative Micro-Manager adapter end-to-end against the stub SPI. */
class MmStorageAdapterExampleTest {

   private static MmStorageAdapterExample.MmCoords coords(Map<String, Integer> m) {
      return new MmStorageAdapterExample.MmCoords() {
         @Override
         public Iterable<String> getAxes() {
            return m.keySet();
         }

         @Override
         public int getIndex(String axis) {
            return m.getOrDefault(axis, -1);
         }
      };
   }

   private static MmStorageAdapterExample.MmImage image(short[] pix, int w, int h,
                                                        Map<String, Integer> c) {
      return new MmStorageAdapterExample.MmImage() {
         public Object getRawPixels() {
            return pix;
         }

         public int getWidth() {
            return w;
         }

         public int getHeight() {
            return h;
         }

         public int getBytesPerPixel() {
            return 2;
         }

         public int getNumComponents() {
            return 1;
         }

         public MmStorageAdapterExample.MmCoords getCoords() {
            return coords(c);
         }

         public String getMetadataJson() {
            return "{\"ImageNumber\":1}";
         }
      };
   }

   @Test
   void adapterWritesAndReadsThroughMmTypes(@TempDir Path dir) {
      MmStorageAdapterExample adapter =
            new MmStorageAdapterExample(dir.toString(), "mm", null);
      adapter.setSummaryMetadata("{\"ChannelGroup\":\"Camera\"}");

      List<Integer> channels = Arrays.asList(0, 1);
      for (int ch : channels) {
         Map<String, Integer> c = new LinkedHashMap<>();
         c.put("channel", ch);
         short[] px = new short[16];
         Arrays.fill(px, (short) (ch + 5));
         adapter.putImage(image(px, 4, 4, c));
      }
      adapter.finish();

      Map<String, Integer> c1 = new LinkedHashMap<>();
      c1.put("channel", 1);
      OMEZarrImage img = adapter.getImage(coords(c1));
      short[] expected = new short[16];
      Arrays.fill(expected, (short) 6);
      assertArrayEquals(expected, (short[]) img.pix);
      assertTrue(adapter.hasImage(coords(c1)));
      adapter.close();
   }
}
