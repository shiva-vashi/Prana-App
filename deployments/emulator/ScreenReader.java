import android.app.UiAutomation;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.InputDevice;
import android.view.MotionEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.lang.reflect.Method;
import java.nio.file.Files;

/**
 * Prints the screen as `uiautomator dump` does, once for every line with its size (1080x2400) that it is sent,
 * without starting anew each time. For the line "clear" it empties the focused field instead,
 * and for "tap 540 1200" it taps there.
 * It uses the emulator's own uiautomator.jar, so nothing has to be installed. smoke-test.ps1 builds and runs it.
 */
public final class ScreenReader {
    private static final long STILL_MS = 80;
    private static final long LONGEST_WAIT_MS = 400;

    /** Delete keys sent one after another can get lost or out of order while the keyboard opens. */
    private static boolean clearFocusedField(UiAutomation automation) {
        automation.clearCache();
        // Not findFocus(): it can miss a field in a dialog that opened after the reader started.
        AccessibilityNodeInfo field = focusedField(automation.getRootInActiveWindow());
        if (field == null) return false;
        Bundle empty = new Bundle();
        empty.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, "");
        return field.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, empty);
    }

    /**
     * Unlike `input tap`, waits until windows have finished opening and closing, so that a dialog on its way
     * out can't take the touch, and until the app has handled it.
     */
    private static boolean tap(UiAutomation automation, float x, float y) {
        long down = SystemClock.uptimeMillis();
        boolean isDown = send(automation, down, down, MotionEvent.ACTION_DOWN, x, y);
        SystemClock.sleep(30);
        return send(automation, down, SystemClock.uptimeMillis(), MotionEvent.ACTION_UP, x, y) && isDown;
    }

    private static boolean send(UiAutomation automation, long down, long now, int action, float x, float y) {
        MotionEvent.PointerProperties finger = new MotionEvent.PointerProperties();
        finger.id = 0;
        // Android's file picker ignores a touch that doesn't say what made it.
        finger.toolType = MotionEvent.TOOL_TYPE_FINGER;
        MotionEvent.PointerCoords at = new MotionEvent.PointerCoords();
        at.x = x;
        at.y = y;
        at.pressure = action == MotionEvent.ACTION_UP ? 0 : 1;
        at.size = 1;
        MotionEvent event = MotionEvent.obtain(down, now, action, 1, new MotionEvent.PointerProperties[] {finger},
            new MotionEvent.PointerCoords[] {at}, 0, 0, 1, 1, 0, 0, InputDevice.SOURCE_TOUCHSCREEN, 0);
        boolean isSent = automation.injectInputEvent(event, true);
        event.recycle();
        return isSent;
    }

    private static AccessibilityNodeInfo focusedField(AccessibilityNodeInfo node) {
        if (node == null || (node.isFocused() && node.isEditable())) return node;
        for (int i = 0; i < node.getChildCount(); i++) {
            AccessibilityNodeInfo found = focusedField(node.getChild(i));
            if (found != null) return found;
        }
        return null;
    }

    public static void main(String[] args) throws Exception {
        PrintStream out = new PrintStream(System.out, true, "UTF-8");
        Class<?> shell = Class.forName("com.android.uiautomator.core.UiAutomationShellWrapper");
        Object wrapper = shell.getConstructor().newInstance();
        shell.getMethod("connect").invoke(wrapper);
        // As `uiautomator dump` does without --compressed.
        shell.getMethod("setCompressedLayoutHierarchy", boolean.class).invoke(wrapper, false);
        UiAutomation automation = (UiAutomation) shell.getMethod("getUiAutomation").invoke(wrapper);
        Method dump = null;
        for (Method m : Class.forName("com.android.uiautomator.core.AccessibilityNodeInfoDumper").getMethods()) {
            if (m.getName().equals("dumpWindowToFile") && m.getParameterCount() == 5) dump = m;
        }
        File file = new File("/data/local/tmp/prana-screen-" + android.os.Process.myPid() + ".xml");
        out.println("READY");
        BufferedReader in = new BufferedReader(new InputStreamReader(System.in));
        String size;
        while ((size = in.readLine()) != null) {
            if (size.trim().equals("clear")) {
                out.println(clearFocusedField(automation));
                continue;
            }
            if (size.startsWith("tap ")) {
                String[] at = size.trim().split(" ");
                out.println(tap(automation, Float.parseFloat(at[1]), Float.parseFloat(at[2])));
                continue;
            }
            String xml = "";
            try {
                String[] wh = size.trim().split("x");
                try {
                    automation.waitForIdle(STILL_MS, LONGEST_WAIT_MS);
                } catch (java.util.concurrent.TimeoutException e) {
                    // Something keeps moving, such as the breathing circle: read it as it is.
                }
                automation.clearCache();
                AccessibilityNodeInfo root = automation.getRootInActiveWindow();
                if (root != null) {
                    dump.invoke(null, root, file, 0, Integer.parseInt(wh[0]), Integer.parseInt(wh[1]));
                    xml = new String(Files.readAllBytes(file.toPath()), "UTF-8").replace('\n', ' ');
                }
            } catch (Exception e) {
                System.err.println(e);
            }
            out.println(xml);
        }
        file.delete();
        System.exit(0);
    }
}
