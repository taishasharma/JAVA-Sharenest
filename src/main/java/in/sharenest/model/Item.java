package in.sharenest.model;
import java.math.BigDecimal;
public record Item(int id, String name, String category, String description, BigDecimal rentalPrice, String ownerName, boolean available) {}
