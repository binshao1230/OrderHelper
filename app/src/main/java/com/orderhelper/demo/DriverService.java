package com.orderhelper.demo;

import android.accessibilityservice.AccessibilityService;
import android.content.SharedPreferences;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public class DriverService extends AccessibilityService {
    private static final Pattern ACCEPT = Pattern.compile("抢单(?:[(（][1-9][0-9]*秒[)）])?");
    private String clickedCard;

    private String text(AccessibilityNodeInfo node) {
        CharSequence label = node.getText();
        if (label == null || label.length() == 0) label = node.getContentDescription();
        return label == null ? "" : label.toString().trim();
    }

    private boolean collect(AccessibilityNodeInfo node, StringBuilder labels,
                            List<AccessibilityNodeInfo> accepts, List<AccessibilityNodeInfo> declines, int depth) {
        if (depth > 40 || labels.length() > 24000) return false;
        if (!node.isVisibleToUser()) return true;
        String label = text(node);
        labels.append(label).append('\n');
        if (ACCEPT.matcher(label.replace(" ", "")).matches()) accepts.add(node);
        if ("不抢".equals(label)) declines.add(node);
        for (int i = 0; i < node.getChildCount(); i++) {
            AccessibilityNodeInfo child = node.getChild(i);
            if (child != null && !collect(child, labels, accepts, declines, depth + 1)) return false;
        }
        return true;
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent event) {
        SharedPreferences prefs = getSharedPreferences("MainActivity", MODE_PRIVATE);
        String pkg = prefs.getString("driverPackage", "");
        if (!prefs.getBoolean("auto", false) || pkg.isEmpty() || !pkg.contentEquals(
                event.getPackageName() == null ? "" : event.getPackageName())) return;
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null || !pkg.contentEquals(root.getPackageName() == null ? "" : root.getPackageName())) return;
        StringBuilder labels = new StringBuilder();
        List<AccessibilityNodeInfo> accepts = new ArrayList<>();
        List<AccessibilityNodeInfo> declines = new ArrayList<>();
        if (!collect(root, labels, accepts, declines, 0)) return;
        if (accepts.isEmpty() && declines.isEmpty()) { clickedCard = null; return; }
        if (accepts.size() != 1) return;
        String card = labels.toString();
        double[] values = DriverCard.parse(card);
        if (values == null || values[2] <= 0) return;
        boolean qualifies = Rules.evaluate(values[0], values[1], values[2],
                Double.parseDouble(prefs.getString("minFare", "30")),
                Double.parseDouble(prefs.getString("minRate", "1.5")),
                Double.parseDouble(prefs.getString("maxPickup", "3")),
                Double.parseDouble(prefs.getString("minTrip", "10")),
                Double.parseDouble(prefs.getString("maxTrip", "100"))).isEmpty();
        if (!qualifies && declines.size() != 1) return;
        String signature = java.util.Arrays.toString(values);
        if (signature.equals(clickedCard)) return;
        AccessibilityNodeInfo target = qualifies ? accepts.get(0) : declines.get(0);
        if (!target.refresh()) return;
        String liveLabel = text(target);
        if (qualifies ? !ACCEPT.matcher(liveLabel.replace(" ", "")).matches() : !"不抢".equals(liveLabel)) return;
        if (!target.isClickable()) {
            target = target.getParent();
            if (target == null || target.getChildCount() != 1) return;
        }
        if (target.isEnabled() && target.isVisibleToUser() && target.isClickable()
                && target.performAction(AccessibilityNodeInfo.ACTION_CLICK)) clickedCard = signature;
    }

    @Override public void onInterrupt() { }
}
