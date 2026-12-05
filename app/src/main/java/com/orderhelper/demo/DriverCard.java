package com.orderhelper.demo;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class DriverCard {
    private static final String NUMBER = "(?<![0-9.,，负+−-])(?<![0-9.,，负+−-] )([0-9]+(?:[.][0-9]+)?)";
    private static final String KM = " *(?:公里|千米)";
    private static final Pattern FARE = Pattern.compile(NUMBER + " *元 *预估价|预估价 *[:：]? *[¥￥]? *" + NUMBER + " *元");
    private static final Pattern SEPARATE = Pattern.compile("距您 *[:：]? *" + NUMBER + KM + " *本单车程 *[:：]? *" + NUMBER + KM);
    private static final Pattern COLUMNS = Pattern.compile("距您 *本单车程 *" + NUMBER + KM + " *" + NUMBER + KM);

    public static double[] parse(String card) {
        String text = card.replaceAll("[\\p{Z}\\s]+", " ");
        Matcher fare = FARE.matcher(text);
        if (!fare.find()) return null;
        double amount = Double.parseDouble(fare.group(1) != null ? fare.group(1) : fare.group(2));
        if (fare.find() || text.indexOf("距您") != text.lastIndexOf("距您")
                || text.indexOf("本单车程") != text.lastIndexOf("本单车程")) return null;
        Matcher distance = SEPARATE.matcher(text);
        if (!distance.find()) {
            distance = COLUMNS.matcher(text);
            if (!distance.find()) return null;
        }
        return new double[]{amount, Double.parseDouble(distance.group(1)), Double.parseDouble(distance.group(2))};
    }
}
