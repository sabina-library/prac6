import java.util.*;
import java.util.concurrent.*;

public class TravelAndStockSystem {

    

    interface ICostCalculationStrategy {
        double calculate(TripData data);
    }

    static class TripData {
        double distance;
        String serviceClass;
        int passengers;
        boolean childDiscount;
        boolean seniorDiscount;
        boolean baggage;

        TripData(double d, String sc, int p, boolean cd, boolean sd, boolean b) {
            distance = d;
            serviceClass = sc;
            passengers = p;
            childDiscount = cd;
            seniorDiscount = sd;
            baggage = b;
        }
    }

    static class PlaneStrategy implements ICostCalculationStrategy {
        public double calculate(TripData d) {
            double base = d.distance * 0.5;
            if (d.serviceClass.equals("BUSINESS")) base *= 1.8;
            if (d.baggage) base += 50;
            return applyDiscounts(base, d) * d.passengers;
        }
    }

    static class TrainStrategy implements ICostCalculationStrategy {
        public double calculate(TripData d) {
            double base = d.distance * 0.3;
            if (d.serviceClass.equals("BUSINESS")) base *= 1.4;
            return applyDiscounts(base, d) * d.passengers;
        }
    }

    static class BusStrategy implements ICostCalculationStrategy {
        public double calculate(TripData d) {
            double base = d.distance * 0.15;
            return applyDiscounts(base, d) * d.passengers;
        }
    }

    static double applyDiscounts(double price, TripData d) {
        if (d.childDiscount) price *= 0.5;
        if (d.seniorDiscount) price *= 0.7;
        return price;
    }

    static class TravelBookingContext {
        private ICostCalculationStrategy strategy;

        void setStrategy(ICostCalculationStrategy s) {
            strategy = s;
        }

        double calculateCost(TripData data) {
            if (strategy == null) throw new IllegalStateException();
            return strategy.calculate(data);
        }
    }



    interface IObserver {
        void update(String stock, double price);
    }

    interface ISubject {
        void subscribe(String stock, IObserver o);
        void unsubscribe(String stock, IObserver o);
        void notifyObservers(String stock, double price);
    }

    static class StockExchange implements ISubject {
        private final Map<String, List<IObserver>> observers = new ConcurrentHashMap<>();
        private final Map<String, Double> prices = new ConcurrentHashMap<>();

        public void subscribe(String stock, IObserver o) {
            observers.computeIfAbsent(stock, k -> new CopyOnWriteArrayList<>()).add(o);
        }

        public void unsubscribe(String stock, IObserver o) {
            if (observers.containsKey(stock)) observers.get(stock).remove(o);
        }

        public void setPrice(String stock, double price) {
            prices.put(stock, price);
            notifyObservers(stock, price);
        }

        public void notifyObservers(String stock, double price) {
            if (observers.containsKey(stock)) {
                observers.get(stock).forEach(o ->
                        CompletableFuture.runAsync(() -> o.update(stock, price))
                );
            }
        }
    }

    static class Trader implements IObserver {
        String name;

        Trader(String n) {
            name = n;
        }

        public void update(String stock, double price) {
            System.out.println("Trader " + name + ": " + stock + " = " + price);
        }
    }

    static class TradingRobot implements IObserver {
        double buyLimit;
        double sellLimit;

        TradingRobot(double buy, double sell) {
            buyLimit = buy;
            sellLimit = sell;
        }

        public void update(String stock, double price) {
            if (price <= buyLimit)
                System.out.println("Robot BUY " + stock + " at " + price);
            else if (price >= sellLimit)
                System.out.println("Robot SELL " + stock + " at " + price);
        }
    }



    public static void main(String[] args) throws Exception {

        TravelBookingContext context = new TravelBookingContext();
        TripData trip = new TripData(1000, "BUSINESS", 2, false, true, true);

        context.setStrategy(new PlaneStrategy());
        System.out.println("Plane cost: " + context.calculateCost(trip));

        context.setStrategy(new TrainStrategy());
        System.out.println("Train cost: " + context.calculateCost(trip));

        context.setStrategy(new BusStrategy());
        System.out.println("Bus cost: " + context.calculateCost(trip));

        StockExchange exchange = new StockExchange();

        Trader t1 = new Trader("Alice");
        Trader t2 = new Trader("Bob");
        TradingRobot robot = new TradingRobot(90, 130);

        exchange.subscribe("AAPL", t1);
        exchange.subscribe("AAPL", robot);
        exchange.subscribe("GOOG", t2);

        exchange.setPrice("AAPL", 85);
        exchange.setPrice("AAPL", 140);
        exchange.setPrice("GOOG", 200);

        Thread.sleep(1000);
    }
}
