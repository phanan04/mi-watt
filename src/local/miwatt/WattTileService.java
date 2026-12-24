package local.miwatt;

import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.drawable.Icon;
import android.os.BatteryManager;
import android.os.Handler;
import android.os.Looper;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

/** Quick Settings tile showing the power going into the battery while charging. */
public class WattTileService extends TileService {
    private final Handler handler = new Handler(Looper.getMainLooper());

    private final Runnable refresh = new Runnable() {
        @Override
        public void run() {
            show();
            handler.postDelayed(this, 1000);
        }
    };

    // The system calls these two as the panel opens and closes, so nothing runs while it is shut.
    @Override
    public void onStartListening() {
        handler.removeCallbacks(refresh);
        refresh.run();
    }

    @Override
    public void onStopListening() {
        handler.removeCallbacks(refresh);
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacks(refresh);
    }

    @Override
    public void onClick() {
        show();
    }

    private void show() {
        Tile tile = getQsTile();
        if (tile == null) return;

        Intent battery = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        boolean charging = battery != null
                && battery.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
                && battery.getIntExtra(BatteryManager.EXTRA_STATUS, 0) == BatteryManager.BATTERY_STATUS_CHARGING;

        long current = getSystemService(BatteryManager.class)
                .getLongProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW);
        if (current == Long.MIN_VALUE) current = 0; // the phone does not report it
        if (battery != null && battery.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) == 0) {
            learn(current);
        }

        if (charging) {
            int millivolts = battery.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0);
            // A weak source can leave the battery draining while plugged in: that counts as 0.
            SharedPreferences prefs = prefs();
            long microamps = Math.max(0, current * prefs.getInt(SIGN, -1)) * prefs.getInt(SCALE, 1);
            double watts = millivolts / 1000.0 * microamps / 1_000_000.0;
            String text = Long.toString(Math.round(watts));
            tile.setLabel(text + " W");
            tile.setIcon(numberIcon(text));
            tile.setState(Tile.STATE_ACTIVE);
        } else {
            tile.setLabel("miWatt");
            tile.setIcon(Icon.createWithResource(this, R.drawable.ic_bolt));
            tile.setState(Tile.STATE_INACTIVE);
        }
        tile.updateTile();
    }

    private static final String SIGN = "chargeSign", SCALE = "scale";

    private SharedPreferences prefs() {
        return getSharedPreferences("current", MODE_PRIVATE);
    }

    /**
     * Xiaomi, Redmi and POCO phones do not all report current the same way. Unplugged, the
     * battery can only be draining, so that reading shows which sign means charging and whether
     * the unit is micro or milliamps. Until then the Redmi K70's way is assumed.
     */
    private void learn(long current) {
        long size = Math.abs(current);
        // A draining phone takes tens of mA or more; anything in between is ambiguous.
        boolean milliamps = size >= 30 && size < 20_000;
        if (!milliamps && size < 30_000) return;
        prefs().edit()
                .putInt(SIGN, current > 0 ? -1 : 1)
                .putInt(SCALE, milliamps ? 1000 : 1)
                .apply();
    }

    // Segments lit for each digit: bit 0 top, then clockwise, bit 6 middle.
    private static final int[] SEGMENTS = {0x3F, 0x06, 0x5B, 0x4F, 0x66, 0x6D, 0x7D, 0x07, 0x7F, 0x6F};

    private static final float WIDTH = 22, GAP = 12, TOP = 26, MID = 48, BOTTOM = 70;

    /** HyperOS shows no label under a tile, so the number is drawn as its icon. */
    private static Icon numberIcon(String text) {
        float total = GAP * (text.length() - 1);
        for (char c : text.toCharArray()) total += widthOf(c);

        Bitmap bitmap = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(Color.WHITE);
        paint.setStrokeWidth(8);
        paint.setStrokeCap(Paint.Cap.ROUND);

        float x = (96 - total) / 2;
        for (char c : text.toCharArray()) {
            float left = x, right = x + widthOf(c);
            x = right + GAP;
            float[][] lines = {
                    {left, TOP, right, TOP}, {right, TOP, right, MID}, {right, MID, right, BOTTOM},
                    {left, BOTTOM, right, BOTTOM}, {left, MID, left, BOTTOM}, {left, TOP, left, MID},
                    {left, MID, right, MID}};
            for (int i = 0; i < lines.length; i++) {
                if ((SEGMENTS[c - '0'] & (1 << i)) != 0) {
                    canvas.drawLine(lines[i][0], lines[i][1], lines[i][2], lines[i][3], paint);
                }
            }
        }
        return Icon.createWithBitmap(bitmap);
    }

    private static float widthOf(char c) {
        return c == '1' ? 0 : WIDTH;
    }
}
