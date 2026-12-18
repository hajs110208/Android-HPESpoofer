# Keep the user's config across updates.
OLD=/data/adb/modules/hpe_experience
for f in targets.txt spoof.conf; do
  [ -f "$OLD/$f" ] && cp "$OLD/$f" "$MODPATH/$f"
done
set_perm "$MODPATH/system/etc/permissions/hpe_experience.xml" 0 0 0644 u:object_r:system_file:s0
set_perm "$MODPATH/system/etc/permissions/app-inputmapping.xml" 0 0 0644 u:object_r:system_file:s0
set_perm "$MODPATH/system/framework/app-inputmapping.jar" 0 0 0644 u:object_r:system_file:s0
