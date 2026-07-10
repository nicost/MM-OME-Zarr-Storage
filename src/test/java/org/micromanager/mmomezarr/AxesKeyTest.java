package org.micromanager.mmomezarr;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AxesKeyTest {

   @Test
   void serializationIsOrderIndependent() {
      Map<String, Object> a = new LinkedHashMap<>();
      a.put("time", 1);
      a.put("channel", 0);
      Map<String, Object> b = new LinkedHashMap<>();
      b.put("channel", 0);
      b.put("time", 1);
      assertEquals(AxesKey.serialize(a), AxesKey.serialize(b));
   }

   @Test
   void roundTripsIntegerValues() {
      Map<String, Object> a = new LinkedHashMap<>();
      a.put("time", 3);
      a.put("z", 7);
      Map<String, Object> back = AxesKey.deserialize(AxesKey.serialize(a));
      assertEquals(3, back.get("time"));
      assertEquals(7, back.get("z"));
   }

   @Test
   void supportsStringAxisValues() {
      Map<String, Object> a = new LinkedHashMap<>();
      a.put("channel", "DAPI");
      Map<String, Object> back = AxesKey.deserialize(AxesKey.serialize(a));
      assertEquals("DAPI", back.get("channel"));
   }
}
