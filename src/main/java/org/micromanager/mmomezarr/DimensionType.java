package org.micromanager.mmomezarr;

/**
 * Physical/semantic type of a dimension axis, mapped to the OME-NGFF axis {@code type}.
 */
public enum DimensionType {
   SPACE,
   TIME,
   CHANNEL,
   /** A stage-position axis; represented as separate OME-Zarr image groups, not an array axis. */
   POSITION,
   OTHER;

   /** OME-NGFF axis {@code type} string, or null if it should be omitted. */
   public String ngffType() {
      switch (this) {
         case SPACE:   return "space";
         case TIME:    return "time";
         case CHANNEL: return "channel";
         default:      return null; // POSITION and OTHER have no standard NGFF type
      }
   }
}
