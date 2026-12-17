
package TipidBuddy.example.demo.dto;

import java.math.BigDecimal;

public record ProductResponse(
    Long id,
    String name,
    String category,
    BigDecimal price,
    Integer stockQuantity,
    String storeName
) {
}
