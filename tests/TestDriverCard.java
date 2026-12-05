import com.orderhelper.demo.DriverCard;
import com.orderhelper.demo.Rules;

public class TestDriverCard {
    public static void main(String[] args) {
        check("35.39元 预估价 实时 距您 本单车程 1.8公里 25.4公里", false);
        check("预估价45元 距您1.8公里 本单车程25.4公里", true);
        check("30元预估价 距您3公里 本单车程20公里", true);
        if (DriverCard.parse("45元预估价 距您1.8公里") != null) throw new AssertionError();
        System.out.println("Driver card cases passed");
    }
    private static void check(String card, boolean expected) {
        double[] v = DriverCard.parse(card);
        if (v == null || Rules.evaluate(v[0], v[1], v[2], 30, 1.5, 3, 10, 100).isEmpty() != expected)
            throw new AssertionError(card);
    }
}
