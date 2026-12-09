package eiu.officehours.application.pagination;

import java.util.*;

public record Sort(List<Order> orders) implements Iterable<Sort.Order> {
    public java.util.Iterator<Order> iterator() {
        return orders.iterator();
    }

    public static Sort by(List<Order> orders) {
        return new Sort(List.copyOf(orders));
    }

    public enum Direction {
        ASC,
        DESC;

        public static Direction fromString(String value) {
            return valueOf(value.toUpperCase(Locale.ROOT));
        }
    }

    public record Order(Direction direction, String property) {
        public static Order asc(String p) {
            return new Order(Direction.ASC, p);
        }

        public static Order desc(String p) {
            return new Order(Direction.DESC, p);
        }

        public Direction getDirection() {
            return direction;
        }

        public String getProperty() {
            return property;
        }
    }

    public static Sort by(Direction d, String... names) {
        return new Sort(Arrays.stream(names).map(n -> new Order(d, n)).toList());
    }

    public static Sort by(String... names) {
        return by(Direction.ASC, names);
    }

    public static Sort by(Order... orders) {
        return new Sort(List.of(orders));
    }

    public static Sort unsorted() {
        return new Sort(List.of());
    }

    public Sort and(Sort other) {
        List<Order> all = new ArrayList<>(orders);
        all.addAll(other.orders);
        return new Sort(all);
    }
}
