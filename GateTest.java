import org.rider.auroradrop.coex.CoexGate;

public class GateTest {
    static void check(String state, long time, int freq, boolean expected) {
        if (CoexGate.evaluate(state, time, freq).allowed != expected)
            throw new AssertionError("unexpected result at " + time + " ms, " + freq + " MHz");
    }

    public static void main(String[] args) {
        String ok = "aurora-coex5g/1;en=1;cap=keep5g+send+recv;rdy=1;hb=10000;ttl=1000;gen=1";
        check(ok, 11000, 5180, true);
        check(ok, 11001, 5180, false);
        check(ok, 10500, 2437, false);
        check(null, 10500, 5180, false);
        check(ok + ";gen=2", 10500, 5180, false);
        check(ok.replace("en=1", "en=0"), 10500, 5180, false);
        check(ok.replace("+recv", ""), 10500, 5180, false);
        check(ok.replace("rdy=1", "rdy=0"), 10500, 5180, false);
        System.out.println("8 gate checks passed");
    }
}
