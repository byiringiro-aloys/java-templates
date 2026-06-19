package work.aloys.store.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

@Data
public class SaleRequest {

    private String customerName;

    @NotEmpty(message = "A sale must have at least one item")
    @Valid
    private List<SaleItemRequest> items;
}
