import com.orderhelper.demo.DriverCard;
import com.orderhelper.demo.Rules;

public class TestDriverCard {
    public static void main(String[] args) {
        check("35.39元 预估价 实时 距您 本单车程 1.8公里 25.4公里", false);
        check("预估价45元 距您1.8公里 本单车程25.4公里", true);
        check("30元预估价 距您3公里 本单车程20公里", true);
        if (DriverCard.parse("45元预估价 距您1.8公里") != null) throw new AssertionError();
        String distances = "距您\n本单车程\n1.8公里\n25.4公里";
        for (String splitFare : new String[]{"1\n35.39元预估价", "1　35.39元预估价", "0.\n45元预估价", "预估价1\n35.39元"}) {
            if (DriverCard.parse(splitFare + distances) != null) throw new AssertionError(splitFare);
        }
        check("35.39\n元\n预估价\n" + distances, false);
        check("45\n元\n预估价\n" + distances, true);
        System.out.println("Driver card cases passed");
    }
    private static void check(String card, boolean expected) {
        double[] v = DriverCard.parse(card);
        if (v == null || Rules.evaluate(v[0], v[1], v[2], 30, 1.5, 3, 10, 100).isEmpty() != expected)
            throw new AssertionError(card);
    }
}
